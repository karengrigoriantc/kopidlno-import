package cz.trixi.kopidlno.kopidlnoimport.service;

import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.entity.Municipality;
import cz.trixi.kopidlno.kopidlnoimport.entity.MunicipalityPart;
import cz.trixi.kopidlno.kopidlnoimport.mapper.MunicipalityMapper;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityPartRepository;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service layer managing Municipality data lifecycle.
 * <p>
 * Responsibilities:
 * <ul>
 *     <li>Standard CRUD operations mapping Entities to DTOs.</li>
 *     <li>Transaction management (optimizing Read-Only vs. Read-Write operations).</li>
 *     <li>Enforcing referential integrity during deletion (Cascade Delete).</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MunicipalityService {

    private final MunicipalityRepository municipalityRepository;
    private final MunicipalityPartRepository municipalityPartRepository;
    private final MunicipalityMapper mapper;

    @Transactional(readOnly = true)
    public Map<String, Long> getStatistics() {
        return Map.of(
                "municipality_count", municipalityRepository.count(),
                "municipality_part_count", municipalityPartRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public List<MunicipalityDto> findAllMunicipalities() {
        return municipalityRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<MunicipalityDto> findMunicipalityByCode(String code) {
        return municipalityRepository.findByCode(code)
                .map(mapper::toDto);
    }

    @Transactional(readOnly = true)
    public List<MunicipalityPartDto> findAllMunicipalityParts() {
        return municipalityPartRepository.findAll().stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<MunicipalityPartDto> findMunicipalityPartByCode(String code) {
        return municipalityPartRepository.findByCode(code)
                .map(mapper::toDto);
    }

    /**
     * Updates municipality details (currently supports renaming).
     *
     * @throws RuntimeException if code not found.
     */
    @Transactional
    public void updateMunicipality(String code, MunicipalityDto dto) {
        Municipality municipality = municipalityRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Municipality not found with code: " + code));

        municipality.setName(dto.name());

        municipalityRepository.save(municipality);
        log.info("Manually updated municipality: {}", code);
    }

    /**
     * Performs a manual cascade delete.
     * <p>
     * Explicitly deletes all associated {@link MunicipalityPart} records before deleting
     * the parent {@link Municipality} to satisfy foreign key constraints.
     */
    @Transactional
    public void deleteMunicipality(String code) {
        Municipality municipality = municipalityRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Municipality not found with code: " + code));

        municipalityPartRepository.deleteAllByMunicipality(municipality);

        municipalityRepository.delete(municipality);
        log.info("Deleted municipality {} and all its parts.", code);
    }

    @Transactional
    public void deleteMunicipalityPart(String code) {
        MunicipalityPart part = municipalityPartRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Part not found with code: " + code));

        municipalityPartRepository.delete(part);
        log.info("Deleted municipality part {}", code);
    }
}