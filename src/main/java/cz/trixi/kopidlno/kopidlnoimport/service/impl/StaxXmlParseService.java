package cz.trixi.kopidlno.kopidlnoimport.service.impl;

import cz.trixi.kopidlno.kopidlnoimport.config.XmlMappingProperties;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityPartDto;
import cz.trixi.kopidlno.kopidlnoimport.service.interfaces.ParseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * StAX-based XML parser implementation.
 * <p>
 * Uses a cursor-based approach to handle large files with constant memory usage.
 * Accumulates child records in batches to optimize database writes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StaxXmlParseService implements ParseService {

    private static final int BATCH_SIZE = 1000;
    private final XmlMappingProperties mappingProps;

    @Override
    public void parseAndStream(InputStream inputStream,
                               Consumer<ImportMunicipalityDto> municipalityConsumer,
                               Consumer<List<ImportMunicipalityPartDto>> partsBatchConsumer) throws Exception {

        var mTags = mappingProps.getMunicipality();
        var pTags = mappingProps.getMunicipalityPart();

        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);

        XMLStreamReader reader = factory.createXMLStreamReader(inputStream);

        List<ImportMunicipalityPartDto> partsBuffer = new ArrayList<>(BATCH_SIZE);

        boolean inMunicipality = false;
        boolean inPart = false;

        String currentElement = null;
        String currentMunicipalityCode = null;

        String tempCode = null;
        String tempName = null;
        String tempParentCode = null;

        while (reader.hasNext()) {
            int event = reader.next();

            switch (event) {
                case XMLStreamConstants.START_ELEMENT -> {
                    String localName = reader.getLocalName();

                    if (mTags.getRoot().equals(localName)) {
                        inMunicipality = true;
                        tempCode = null;
                        tempName = null;
                    } else if (pTags.getRoot().equals(localName)) {
                        inPart = true;
                        tempCode = null;
                        tempName = null;
                        tempParentCode = null;
                    } else {
                        currentElement = localName;
                    }
                }

                case XMLStreamConstants.CHARACTERS -> {
                    if (reader.isWhiteSpace() || currentElement == null) break;
                    String text = reader.getText().trim();
                    if (text.isEmpty()) break;

                    if (inMunicipality) {
                        if (mTags.getCode().equals(currentElement)) tempCode = text;
                        else if (mTags.getName().equals(currentElement)) tempName = text;
                    } else if (inPart) {
                        if (pTags.getCode().equals(currentElement)) tempCode = text;
                        else if (pTags.getName().equals(currentElement)) tempName = text;
                        else if (pTags.getParentCode().equals(currentElement)) tempParentCode = text;
                    }
                }

                case XMLStreamConstants.END_ELEMENT -> {
                    String localName = reader.getLocalName();

                    if (mTags.getRoot().equals(localName)) {
                        if (tempCode != null && tempName != null) {
                            municipalityConsumer.accept(new ImportMunicipalityDto(tempCode, tempName));
                            currentMunicipalityCode = tempCode;
                        }
                        inMunicipality = false;
                    } else if (pTags.getRoot().equals(localName)) {
                        if (tempCode != null && tempName != null) {
                            String effectiveParent = (tempParentCode != null) ? tempParentCode : currentMunicipalityCode;

                            if (effectiveParent != null) {
                                partsBuffer.add(new ImportMunicipalityPartDto(tempCode, tempName, effectiveParent));

                                if (partsBuffer.size() >= BATCH_SIZE) {
                                    partsBatchConsumer.accept(new ArrayList<>(partsBuffer));
                                    partsBuffer.clear();
                                }
                            }
                        }
                        inPart = false;
                    }
                    currentElement = null;
                }
            }
        }

        if (!partsBuffer.isEmpty()) {
            partsBatchConsumer.accept(partsBuffer);
        }
        reader.close();
    }
}