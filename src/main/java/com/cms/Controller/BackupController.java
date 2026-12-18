package com.cms.Controller;

import com.cms.Service.BackupService;
import com.cms.Service.UserActivityService;
import com.cms.Service.UserService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/** Backups for administrators (see SecurityConfiguration: /backups/** is admin only). */
@RestController
@RequestMapping("/backups")
public class BackupController {

    private final BackupService backupService;
    private final UserService userService;
    private final UserActivityService userActivityService;

    public BackupController(BackupService backupService, UserService userService, UserActivityService userActivityService) {
        this.backupService = backupService;
        this.userService = userService;
        this.userActivityService = userActivityService;
    }

    @GetMapping
    public Map<String, Object> list() throws IOException {
        return backupService.status();
    }

    @PostMapping("/run")
    public ResponseEntity<Map<String, String>> run() {
        var user = userService.findById(Integer.parseInt(SecurityContextHolder.getContext().getAuthentication().getName()));
        try {
            Path file = backupService.runBackup();
            userActivityService.logActivity(user, "BACKUP_CREATED", "Made backup " + file.getFileName());
            return ResponseEntity.ok(Map.of("message", "Backup " + file.getFileName() + " is ready.", "name", file.getFileName().toString()));
        } catch (IllegalStateException e) {
            userActivityService.logActivity(user, "BACKUP_FAILED", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", e.getMessage()));
        } catch (IOException e) {
            userActivityService.logActivity(user, "BACKUP_FAILED", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "Could not write the backup: " + e.getMessage()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("message", "The backup was interrupted."));
        }
    }

    @GetMapping("/download/{name}")
    public ResponseEntity<Resource> download(@PathVariable String name) {
        return backupService.find(name)
                .<ResponseEntity<Resource>>map(file -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
                        .body(new FileSystemResource(file)))
                .orElse(ResponseEntity.notFound().build());
    }
}
