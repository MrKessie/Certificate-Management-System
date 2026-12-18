package com.cms.Service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BackupServiceTests {

    @Test
    void readsTheConnectionFromTheJdbcUrl() {
        var c = BackupService.Connection.parse("jdbc:postgresql://db.example.com:5433/cms?sslmode=require");
        assertThat(c.host()).isEqualTo("db.example.com");
        assertThat(c.port()).isEqualTo(5433);
        assertThat(c.database()).isEqualTo("cms");
        assertThat(BackupService.Connection.parse("jdbc:postgresql://localhost/cms").port()).isEqualTo(5432);
        assertThatThrownBy(() -> BackupService.Connection.parse("jdbc:mysql://localhost/cms"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void onlyServesBackupFilesFromItsOwnFolder(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("cms-backup-20260101-020000.zip"), "zip");
        Files.writeString(dir.resolve("secret.txt"), "no");
        BackupService service = new BackupService(dir.toString(), 3, "", "jdbc:postgresql://localhost/cms", "u", "p",
                mock(FileStorageService.class));
        assertThat(service.find("cms-backup-20260101-020000.zip")).isPresent();
        assertThat(service.find("secret.txt")).isEmpty();
        assertThat(service.find("../cms-backup-20260101-020000.zip")).isEmpty();
        assertThat(service.status().get("backups")).asList().hasSize(1);
    }
}
