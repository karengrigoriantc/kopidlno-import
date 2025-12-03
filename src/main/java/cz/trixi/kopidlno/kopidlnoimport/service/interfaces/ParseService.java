package cz.trixi.kopidlno.kopidlnoimport.service.interfaces;

import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityDto;
import cz.trixi.kopidlno.kopidlnoimport.dto.import_dto.ImportMunicipalityPartDto;

import java.io.InputStream;
import java.util.List;
import java.util.function.Consumer;

public interface ParseService {
    /**
     * Parses XML stream and triggers consumers for data processing.
     *
     * @param inputStream          The XML input stream.
     * @param municipalityConsumer Called immediately when a Municipality is found.
     * @param partsBatchConsumer   Called when a batch (e.g., 1000 items) of Parts is ready.
     */
    void parseAndStream(InputStream inputStream,
                        Consumer<ImportMunicipalityDto> municipalityConsumer,
                        Consumer<List<ImportMunicipalityPartDto>> partsBatchConsumer) throws Exception;
}