package cz.trixi.kopidlno.kopidlnoimport.service.interfaces;

import java.io.IOException;
import java.io.InputStream;

public interface DownloadService {
    /**
     * Checks if the remote resource exists and is reachable (e.g., HTTP HEAD request).
     */
    boolean validateSource(String url);

    /**
     * Downloads and unzips the stream on the fly.
     */
    InputStream downloadAndUnzip(String url) throws IOException, InterruptedException;
}