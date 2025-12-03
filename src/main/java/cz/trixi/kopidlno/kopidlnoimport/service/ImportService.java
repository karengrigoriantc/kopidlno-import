package cz.trixi.kopidlno.kopidlnoimport.service;

import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.entity.ImportHistory;
import cz.trixi.kopidlno.kopidlnoimport.entity.Municipality;
import cz.trixi.kopidlno.kopidlnoimport.entity.MunicipalityPart;
import cz.trixi.kopidlno.kopidlnoimport.mapper.MunicipalityMapper;
import cz.trixi.kopidlno.kopidlnoimport.repository.ImportHistoryRepository;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityPartRepository;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityRepository;
import cz.trixi.kopidlno.kopidlnoimport.service.interfaces.DownloadService;
import cz.trixi.kopidlno.kopidlnoimport.service.interfaces.ParseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;

/**
 * Orchestrates the ETL (Extract, Transform, Load) process.
 * <p>
 * Responsibilities:
 * <ul>
 *     <li>Download and on-the-fly SHA-256 hashing (no intermediate file storage).</li>
 *     <li>Audit logging via {@link ImportHistory}.</li>
 *     <li>Delegating parsing to {@link ParseService}.</li>
 *     <li>Executing Idempotent Upserts using granular transactions to avoid memory pressure.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImportService {

    @Value("${app.download.url}")
    private String downloadUrl;

    private final DownloadService downloadService;
    private final ParseService parseService;
    private final MunicipalityRepository municipalityRepository;
    private final MunicipalityPartRepository municipalityPartRepository;
    private final ImportHistoryRepository historyRepository;
    private final MunicipalityMapper mapper;
    private final TransactionTemplate transactionTemplate;

    /**
     * Executes the full import workflow.
     * <p>
     * Flow: Validation -> History Init -> Stream Download & Hash -> Parse -> History Finalize.
     * <p>
     * Uses {@link DigestInputStream} to calculate the hash while reading the stream,
     * ensuring O(1) memory usage relative to file size.
     *
     * @throws RuntimeException if source is unreachable or critical parsing error occurs.
     */
    public void runImport() {
        log.info("Checking source availability: {}", downloadUrl);

        if (!downloadService.validateSource(downloadUrl)) {
            throw new RuntimeException("Source URL is unreachable: " + downloadUrl);
        }

        ImportHistory history = new ImportHistory();
        history.setStartTime(LocalDateTime.now());
        history.setStatus(ImportHistory.ImportStatus.STARTED);
        historyRepository.save(history);

        log.info("Starting import stream... Execution ID: {}", history.getId());

        try {
            InputStream zipStream = downloadService.downloadAndUnzip(downloadUrl);

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            DigestInputStream digestStream = new DigestInputStream(zipStream, digest);

            parseService.parseAndStream(
                    digestStream,
                    this::processMunicipality,
                    this::processPartsBatch
            );

            history.setEndTime(LocalDateTime.now());
            history.setStatus(ImportHistory.ImportStatus.SUCCESS);

            String hash = HexFormat.of().formatHex(digest.digest());
            history.setContentHash(hash);

            historyRepository.save(history);
            log.info("Import finished successfully. Content Hash: {}", hash);

        } catch (Exception e) {
            log.error("Import failed critically: {}", e.getMessage(), e);

            history.setEndTime(LocalDateTime.now());
            history.setStatus(ImportHistory.ImportStatus.FAILED);
            history.setErrorMessage(e.getMessage());
            historyRepository.save(history);

            throw new RuntimeException("Import process failed", e);
        }
    }

    /**
     * Processes a single Municipality using UPSERT strategy.
     * Executed in a separate transaction to ensure the parent entity exists before parts are processed.
     */
    private void processMunicipality(ImportMunicipalityDto dto) {
        transactionTemplate.executeWithoutResult(status -> {
            municipalityRepository.findByCode(dto.code())
                    .ifPresentOrElse(
                            existing -> {
                                log.debug("Updating municipality: {}", dto.code());
                                mapper.updateEntity(dto, existing);
                                municipalityRepository.save(existing);
                            },
                            () -> {
                                log.debug("Creating municipality: {}", dto.code());
                                Municipality newEntity = mapper.toEntity(dto);
                                municipalityRepository.save(newEntity);
                            }
                    );
        });
    }

    /**
     * Processes a batch of Municipality Parts in a single transaction.
     * <p>
     * Resolves parent relationships and performs upserts. Batching reduces database round-trips.
     */
    private void processPartsBatch(List<ImportMunicipalityPartDto> batch) {
        transactionTemplate.executeWithoutResult(status -> {
            log.info("Processing batch of {} parts...", batch.size());
            for (ImportMunicipalityPartDto dto : batch) {
                Municipality parent = municipalityRepository.findByCode(dto.municipalityCode())
                        .orElseThrow(() -> new IllegalStateException("Parent Municipality not found for code: " + dto.municipalityCode()));

                municipalityPartRepository.findByCode(dto.code())
                        .ifPresentOrElse(
                                existing -> {
                                    mapper.updateEntity(dto, existing);
                                    existing.setMunicipality(parent);
                                    municipalityPartRepository.save(existing);
                                },
                                () -> {
                                    MunicipalityPart newEntity = mapper.toEntity(dto);
                                    newEntity.setMunicipality(parent);
                                    municipalityPartRepository.save(newEntity);
                                }
                        );
            }
        });
    }
}