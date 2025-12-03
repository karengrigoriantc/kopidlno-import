package cz.trixi.kopidlno.kopidlnoimport.controller;

import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.ImportResponse;
import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.response_dto.MunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.service.ImportService;
import cz.trixi.kopidlno.kopidlnoimport.service.MunicipalityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MunicipalityController {

    private final ImportService importService;
    private final MunicipalityService municipalityService;

    /**
     * Triggers the external data import process.
     * Operation is <strong>idempotent</strong>: it performs an UPSERT (Update or Insert) on the data.
     *
     * @return 200 OK on success, 500 on critical failure.
     */
    @PostMapping("/import")
    public ResponseEntity<ImportResponse> runImport() {
        log.info("REST: Triggering import process.");
        try {
            importService.runImport();
            return ResponseEntity.ok(new ImportResponse("OK", "Import finished successfully (Upsert mode)."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(new ImportResponse("ERROR", e.getMessage()));
        }
    }

    @GetMapping("/stats")
    public Map<String, Long> getStats() {
        return municipalityService.getStatistics();
    }

    @GetMapping("/municipality")
    public List<MunicipalityDto> getAllMunicipalities() {
        return municipalityService.findAllMunicipalities();
    }

    /**
     * @param code Public business code (not internal UUID).
     * @return 200 OK or 404 Not Found.
     */
    @GetMapping("/municipality/{code}")
    public ResponseEntity<MunicipalityDto> getMunicipality(@PathVariable String code) {
        return municipalityService.findMunicipalityByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/municipality-part")
    public List<MunicipalityPartDto> getAllMunicipalityParts() {
        return municipalityService.findAllMunicipalityParts();
    }

    /**
     * @param code Public business code of the part.
     * @return 200 OK or 404 Not Found.
     */
    @GetMapping("/municipality-part/{code}")
    public ResponseEntity<MunicipalityPartDto> getMunicipalityPart(@PathVariable String code) {
        return municipalityService.findMunicipalityPartByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Manually updates municipality details.
     *
     * @return 200 OK or 404 Not Found.
     */
    @PutMapping("/municipality/{code}")
    public ResponseEntity<ImportResponse> updateMunicipality(@PathVariable String code,
                                                             @RequestBody MunicipalityDto dto) {
        log.info("REST: Manual update request for municipality: {}", code);
        try {
            municipalityService.updateMunicipality(code, dto);
            return ResponseEntity.ok(new ImportResponse("OK", "Municipality updated."));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Deletes a municipality and <strong>cascades</strong> delete to all its associated parts.
     *
     * @return 200 OK or 404 Not Found.
     */
    @DeleteMapping("/municipality/{code}")
    public ResponseEntity<ImportResponse> deleteMunicipality(@PathVariable String code) {
        log.info("REST: Delete request for municipality: {}", code);
        try {
            municipalityService.deleteMunicipality(code);
            return ResponseEntity.ok(new ImportResponse("OK", "Municipality and its parts deleted."));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Deletes a part-municipality and <strong>cascades</strong> delete to all its associated parts.
     *
     * @return 200 OK or 404 Not Found.
     */
    @DeleteMapping("/municipality-part/{code}")
    public ResponseEntity<ImportResponse> deleteMunicipalityPart(@PathVariable String code) {
        log.info("REST: Delete request for part: {}", code);
        try {
            municipalityService.deleteMunicipalityPart(code);
            return ResponseEntity.ok(new ImportResponse("OK", "Municipality part deleted."));
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}