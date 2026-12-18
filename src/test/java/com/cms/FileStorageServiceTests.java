package com.cms;

import com.cms.Service.FileStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTests {

    @TempDir
    Path storageDir;

    private FileStorageService service() {
        return new FileStorageService(storageDir.toString());
    }

    private static MockMultipartFile upload(String originalName, String content) {
        return new MockMultipartFile("certificateFile", originalName, "application/pdf",
                content.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void storesPdfUnderGeneratedNameInsideStorageFolder() throws Exception {
        String storedPath = service().storeCertificate(upload("..\\..\\evil.php", "%PDF-1.7 test"));

        assertThat(storedPath).startsWith("certificates/").endsWith(".pdf").doesNotContain("evil");
        Path stored = service().resolveCertificate(storedPath).orElseThrow();
        assertThat(stored.getParent()).isEqualTo(storageDir.toAbsolutePath().normalize());
        assertThat(Files.readString(stored)).isEqualTo("%PDF-1.7 test");
    }

    @Test
    void rejectsFilesThatAreNotPdfs() {
        assertThatThrownBy(() -> service().storeCertificate(upload("cert.pdf", "<?php system($_GET['c']);")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsEmptyUploads() {
        assertThatThrownBy(() -> service().storeCertificate(upload("cert.pdf", "")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void storedPathsCannotEscapeStorageFolder() throws Exception {
        Path outside = Files.createTempFile("outside", ".pdf");
        try {
            assertThat(service().resolveCertificate("../" + outside.getFileName())).isEmpty();
            assertThat(service().resolveCertificate(outside.toString())).isEmpty();
            assertThat(service().resolveCertificate("..")).isEmpty();
            assertThat(service().resolveCertificate(null)).isEmpty();
        } finally {
            Files.deleteIfExists(outside);
        }
    }

    @Test
    void resolvesLegacyPathsByFileName() throws Exception {
        Files.writeString(storageDir.resolve("old-name.pdf"), "%PDF-1.4");
        assertThat(service().resolveCertificate("certificates/old-name.pdf")).isPresent();
    }

    @Test
    void deletesStoredCertificateFile() throws Exception {
        String storedPath = service().storeCertificate(upload("cert.pdf", "%PDF-1.7 test"));
        Path stored = service().resolveCertificate(storedPath).orElseThrow();

        assertThat(service().deleteCertificateFile(storedPath)).isTrue();
        assertThat(Files.exists(stored)).isFalse();
        assertThat(service().deleteCertificateFile(storedPath)).isFalse(); // already gone
    }

    @Test
    void deleteNeverLeavesTheStorageFolder() throws Exception {
        Path outside = Files.writeString(storageDir.getParent().resolve("keep-me-" + System.nanoTime() + ".pdf"), "%PDF-1.7");
        try {
            // Only the file name is used, so this looks for keep-me-*.pdf inside the storage folder
            assertThat(service().deleteCertificateFile("../" + outside.getFileName())).isFalse();
            assertThat(Files.exists(outside)).isTrue();
        } finally {
            Files.deleteIfExists(outside);
        }
    }
}
