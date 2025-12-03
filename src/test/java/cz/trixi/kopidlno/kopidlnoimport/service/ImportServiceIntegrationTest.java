package cz.trixi.kopidlno.kopidlnoimport.service;

import cz.trixi.kopidlno.kopidlnoimport.entity.Municipality;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityPartRepository;
import cz.trixi.kopidlno.kopidlnoimport.repository.MunicipalityRepository;
import cz.trixi.kopidlno.kopidlnoimport.service.interfaces.DownloadService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Testcontainers
class ImportServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ImportService importService;

    @Autowired
    private MunicipalityRepository municipalityRepository;

    @Autowired
    private MunicipalityPartRepository municipalityPartRepository;

    @MockBean
    private DownloadService downloadService;

    @BeforeEach
    void setup() {
        municipalityPartRepository.deleteAll();
        municipalityRepository.deleteAll();
    }

    @Test
    @DisplayName("Should import data correctly from ZIP stream")
    void runImport_shouldPersistData() throws Exception {
        String xmlContent = """
                <Kopidlno>
                    <Obec>
                        <Kod>TEST_MUN_1</Kod>
                        <Nazev>Test Municipality</Nazev>
                    </Obec>
                    <CastObce>
                        <Kod>TEST_PART_1</Kod>
                        <Nazev>Test Part</Nazev>
                    </CastObce>
                </Kopidlno>
                """;

        when(downloadService.validateSource(anyString())).thenReturn(true);
        when(downloadService.downloadAndUnzip(anyString())).thenReturn(createZipStream(xmlContent));

        importService.runImport();

        assertEquals(1, municipalityRepository.count());
        assertEquals(1, municipalityPartRepository.count());

        Municipality mun = municipalityRepository.findByCode("TEST_MUN_1").orElseThrow();
        assertEquals("Test Municipality", mun.getName());
        assertTrue(municipalityPartRepository.findByCode("TEST_PART_1").isPresent());
    }

    @Test
    @DisplayName("Should update existing data (Idempotency check)")
    void runImport_shouldUpdateExistingData() throws Exception {
        Municipality existing = new Municipality();
        existing.setCode("TEST_MUN_1");
        existing.setName("Old Name");
        municipalityRepository.save(existing);

        String xmlContent = """
                <Kopidlno>
                    <Obec>
                        <Kod>TEST_MUN_1</Kod>
                        <Nazev>New Updated Name</Nazev>
                    </Obec>
                </Kopidlno>
                """;

        when(downloadService.validateSource(anyString())).thenReturn(true);
        when(downloadService.downloadAndUnzip(anyString())).thenReturn(createZipStream(xmlContent));

        importService.runImport();

        assertEquals(1, municipalityRepository.count()); // Count should not increase
        Municipality updated = municipalityRepository.findByCode("TEST_MUN_1").orElseThrow();
        assertEquals("New Updated Name", updated.getName()); // Name should be updated
    }

    private ByteArrayInputStream createZipStream(String xmlContent) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            ZipEntry entry = new ZipEntry("data.xml");
            zos.putNextEntry(entry);
            zos.write(xmlContent.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return new ByteArrayInputStream(baos.toByteArray());
    }
}