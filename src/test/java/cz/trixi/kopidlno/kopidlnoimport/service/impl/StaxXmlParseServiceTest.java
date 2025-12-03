package cz.trixi.kopidlno.kopidlnoimport.service.impl;

import cz.trixi.kopidlno.kopidlnoimport.config.XmlMappingProperties;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityPartDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.xml.stream.XMLStreamException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StaxXmlParseServiceTest {

    private StaxXmlParseService parseService;

    @BeforeEach
    void setUp() {
        XmlMappingProperties properties = new XmlMappingProperties();

        properties.getMunicipality().setRoot("Obec");
        properties.getMunicipality().setCode("Kod");
        properties.getMunicipality().setName("Nazev");

        properties.getMunicipalityPart().setRoot("CastObce");
        properties.getMunicipalityPart().setCode("Kod");
        properties.getMunicipalityPart().setName("Nazev");
        properties.getMunicipalityPart().setParentCode("KodObce");

        parseService = new StaxXmlParseService(properties);
    }

    @Test
    @DisplayName("Should successfully parse valid XML with nested elements")
    void parseAndStream_validXml_shouldInvokeConsumers() throws Exception {
        String validXml = """
                <Kopidlno>
                    <Obec>
                        <Kod>555111</Kod>
                        <Nazev>TestCity</Nazev>
                    </Obec>
                    <CastObce>
                        <Kod>001</Kod>
                        <Nazev>PartOne</Nazev>
                    </CastObce>
                    <CastObce>
                        <Kod>002</Kod>
                        <Nazev>PartTwo</Nazev>
                        <KodObce>999999</KodObce>
                    </CastObce>
                </Kopidlno>
                """;
        var inputStream = new ByteArrayInputStream(validXml.getBytes(StandardCharsets.UTF_8));

        List<ImportMunicipalityDto> capturedMunicipalities = new ArrayList<>();
        List<ImportMunicipalityPartDto> capturedParts = new ArrayList<>();

        parseService.parseAndStream(
                inputStream,
                capturedMunicipalities::add,
                capturedParts::addAll
        );

        assertEquals(1, capturedMunicipalities.size());
        assertEquals("555111", capturedMunicipalities.get(0).code());
        assertEquals("TestCity", capturedMunicipalities.get(0).name());

        assertEquals(2, capturedParts.size());

        assertEquals("001", capturedParts.get(0).code());
        assertEquals("555111", capturedParts.get(0).municipalityCode());

        assertEquals("002", capturedParts.get(1).code());
        assertEquals("999999", capturedParts.get(1).municipalityCode());
    }

    @Test
    @DisplayName("Should throw XMLStreamException when XML is malformed")
    void parseAndStream_malformedXml_shouldThrowException() {
        String malformedXml = "<Kopidlno><Obec><Kod>123</Kod>... unexpectedly ended";
        var inputStream = new ByteArrayInputStream(malformedXml.getBytes(StandardCharsets.UTF_8));

        assertThrows(XMLStreamException.class, () ->
                parseService.parseAndStream(
                        inputStream,
                        dto -> {},
                        list -> {}
                )
        );
    }
}