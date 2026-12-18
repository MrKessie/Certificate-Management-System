package com.cms;

import com.cms.Repository.CertificateRepository;
import com.cms.Service.CertificateFileCleaner;
import com.cms.Service.FileStorageService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CertificateFileCleanerTests {

    private final CertificateRepository repository = mock(CertificateRepository.class);
    private final FileStorageService storage = mock(FileStorageService.class);
    private final CertificateFileCleaner cleaner = new CertificateFileCleaner(repository, storage);

    @Test
    void deletesOnlyFilesTheDeleteLeftUnused() {
        when(repository.findAllCertificatePaths())
                .thenReturn(List.of("certificates/a.pdf", "certificates/b.pdf", "C:\\old\\c.pdf"))
                .thenReturn(List.of("certificates/b.pdf"));

        String result = cleaner.deleteAndCleanUp(() -> "done");

        assertThat(result).isEqualTo("done");
        verify(storage).deleteCertificateFile("a.pdf");
        verify(storage).deleteCertificateFile("c.pdf");
        verify(storage, never()).deleteCertificateFile("b.pdf");
    }

    @Test
    void keepsAFileStillUsedByAnotherCertificate() {
        // Two records share x.pdf; deleting one of them must keep the file
        when(repository.findAllCertificatePaths())
                .thenReturn(List.of("certificates/x.pdf", "certificates/x.pdf"))
                .thenReturn(List.of("certificates/x.pdf"));

        cleaner.deleteAndCleanUp(() -> { });

        verify(storage, never()).deleteCertificateFile(anyString());
    }

    @Test
    void aFailedFileDeleteDoesNotFailTheRecordDelete() {
        when(repository.findAllCertificatePaths())
                .thenReturn(List.of("certificates/a.pdf"))
                .thenReturn(List.of());
        when(storage.deleteCertificateFile("a.pdf")).thenThrow(new RuntimeException("disk error"));

        assertThat(cleaner.deleteAndCleanUp(() -> true)).isTrue();
    }

    @Test
    void doesNothingWhenTheDeleteFails() {
        when(repository.findAllCertificatePaths()).thenReturn(List.of("certificates/a.pdf"));

        try {
            cleaner.deleteAndCleanUp(() -> { throw new IllegalStateException("constraint"); });
        } catch (IllegalStateException expected) {
            // the original error reaches the caller
        }

        verify(storage, never()).deleteCertificateFile(anyString());
    }
}
