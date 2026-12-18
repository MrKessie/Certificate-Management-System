package com.cms.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/**
 * Stores certificate PDFs in a single folder (cms.storage.certificates-dir) and reads them back.
 * File names are always generated here, never taken from the client, and lookups only use the
 * last part of a stored path, so no request can reach a file outside that folder.
 */
@Service
public class FileStorageService {

    /** Prefix kept in Certificate.certificatePath, so records written before this change still resolve. */
    private static final String PATH_PREFIX = "certificates/";
    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F', '-'};

    private final Path storageDir;

    public FileStorageService(@Value("${cms.storage.certificates-dir}") String storageDir) {
        this.storageDir = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    /**
     * Saves an uploaded certificate and returns the path to store on the Certificate record.
     *
     * @throws IllegalArgumentException if the upload is empty or is not a PDF
     */
    public String storeCertificate(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("No certificate file was uploaded.");
        }
        if (!isPdf(file)) {
            throw new IllegalArgumentException("The certificate file must be a PDF.");
        }

        Files.createDirectories(storageDir);
        String fileName = UUID.randomUUID() + ".pdf";
        Path target = storageDir.resolve(fileName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target);
        }
        return PATH_PREFIX + fileName;
    }

    /**
     * Saves certificate bytes (for example from a zip upload) and returns the path to store on the record.
     *
     * @throws IllegalArgumentException if the bytes are not a PDF
     */
    public String storeCertificate(byte[] pdf) throws IOException {
        if (pdf == null || pdf.length < PDF_MAGIC.length
                || !Arrays.equals(Arrays.copyOf(pdf, PDF_MAGIC.length), PDF_MAGIC)) {
            throw new IllegalArgumentException("The certificate file must be a PDF.");
        }
        Files.createDirectories(storageDir);
        String fileName = UUID.randomUUID() + ".pdf";
        Files.write(storageDir.resolve(fileName), pdf);
        return PATH_PREFIX + fileName;
    }

    /** The folder certificates are kept in (used by backups). */
    public Path getStorageDir() {
        return storageDir;
    }

    /** Finds the file for a stored certificate path, if it exists inside the storage folder. */
    public Optional<Path> resolveCertificate(String certificatePath) {
        if (certificatePath == null || certificatePath.isBlank()) {
            return Optional.empty();
        }
        Path fileName = Paths.get(certificatePath.replace('\\', '/')).getFileName();
        if (fileName == null) {
            return Optional.empty();
        }
        Path file = storageDir.resolve(fileName.toString()).normalize();
        if (!file.startsWith(storageDir) || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        return Optional.of(file);
    }

    /**
     * Deletes the file of a stored certificate path. Only files inside the storage folder can be deleted.
     *
     * @return true if a file was deleted
     */
    public boolean deleteCertificateFile(String certificatePath) {
        Optional<Path> file = resolveCertificate(certificatePath);
        if (file.isEmpty()) {
            return false;
        }
        try {
            return Files.deleteIfExists(file.get());
        } catch (IOException e) {
            throw new UncheckedIOException("Could not delete " + file.get(), e);
        }
    }

    private static boolean isPdf(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(PDF_MAGIC.length);
            return Arrays.equals(header, PDF_MAGIC);
        }
    }
}
