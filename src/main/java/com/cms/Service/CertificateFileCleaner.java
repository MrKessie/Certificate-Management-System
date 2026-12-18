package com.cms.Service;

import com.cms.Repository.CertificateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Removes certificate PDFs from the storage folder once no certificate record refers to them.
 *
 * Certificates disappear in several ways: deleted directly, with their student, or through the database's
 * ON DELETE CASCADE when a faculty, department, programme or academic year is deleted. Rather than follow
 * each path, a delete is wrapped: the file names in use are listed before and after, and the files that
 * stopped being used are deleted. Files the database never referred to are never touched.
 */
@Component
public class CertificateFileCleaner {

    private static final Logger log = LoggerFactory.getLogger(CertificateFileCleaner.class);

    private final CertificateRepository certificateRepository;
    private final FileStorageService fileStorageService;

    public CertificateFileCleaner(CertificateRepository certificateRepository, FileStorageService fileStorageService) {
        this.certificateRepository = certificateRepository;
        this.fileStorageService = fileStorageService;
    }

    /** Runs a delete (which must have committed when it returns), then removes the PDFs it left unused. */
    public <T> T deleteAndCleanUp(Supplier<T> delete) {
        Set<String> before = fileNamesInUse();
        T result = delete.get();
        try {
            Set<String> unused = new HashSet<>(before);
            unused.removeAll(fileNamesInUse());
            for (String fileName : unused) {
                if (fileStorageService.deleteCertificateFile(fileName)) {
                    log.info("Deleted certificate file {} (no certificate refers to it any more)", fileName);
                }
            }
        } catch (RuntimeException e) {
            // The records are already gone; a file left behind must not turn the delete into an error
            log.warn("Could not clean up certificate files after a delete", e);
        }
        return result;
    }

    public void deleteAndCleanUp(Runnable delete) {
        deleteAndCleanUp(() -> {
            delete.run();
            return null;
        });
    }

    private Set<String> fileNamesInUse() {
        return certificateRepository.findAllCertificatePaths().stream()
                .map(CertificateFileCleaner::fileName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private static String fileName(String certificatePath) {
        if (certificatePath == null || certificatePath.isBlank()) {
            return null;
        }
        Path name = Paths.get(certificatePath.replace('\\', '/')).getFileName();
        return name == null ? null : name.toString();
    }
}
