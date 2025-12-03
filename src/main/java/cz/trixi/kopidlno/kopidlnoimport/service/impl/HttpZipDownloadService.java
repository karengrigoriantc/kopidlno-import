package cz.trixi.kopidlno.kopidlnoimport.service.impl;

import cz.trixi.kopidlno.kopidlnoimport.service.interfaces.DownloadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Service for streaming ZIP archives directly from an HTTP source.
 * <p>
 * Instead of downloading the full file to disk/memory, it processes the stream on-the-fly,
 * locating and extracting the first XML file found within the archive.
 */
@Slf4j
@Service
public class HttpZipDownloadService implements DownloadService {

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    /**
     * Uses a HEAD request to verify resource availability without downloading the payload.
     */
    @Override
    public boolean validateSource(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(5))
                    .build();

            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            boolean exists = response.statusCode() == 200;

            log.info("Source validation for {}: {} (Status: {})", url, exists ? "OK" : "FAILED", response.statusCode());
            return exists;
        } catch (Exception e) {
            log.warn("Failed to validate source URL: {}", url, e);
            return false;
        }
    }

    @Override
    public InputStream downloadAndUnzip(String zipUrl) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(zipUrl))
                .timeout(Duration.ofMinutes(2))
                .GET()
                .build();

        // Request the body as an InputStream to enable streaming processing
        HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());

        if (response.statusCode() != 200) {
            throw new IOException("Failed to download file. HTTP Code: " + response.statusCode());
        }

        InputStream httpStream = response.body();
        ZipInputStream zis = new ZipInputStream(new BufferedInputStream(httpStream));

        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            // We assume the first XML file found is the target data file
            if (!entry.isDirectory() && entry.getName().toLowerCase().endsWith(".xml")) {
                log.info("Found XML entry in ZIP: {}", entry.getName());

                // Return a wrapper that ensures the underlying HTTP connection is closed
                // when the parser finishes reading this specific ZipEntry.
                return new FilterInputStream(zis) {
                    @Override
                    public void close() throws IOException {
                        try {
                            super.close();
                        } finally {
                            httpStream.close();
                        }
                    }
                };
            }
        }

        zis.close();
        httpStream.close();
        throw new IOException("No XML file found inside the ZIP archive: " + zipUrl);
    }
}