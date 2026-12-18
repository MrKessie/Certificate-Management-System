package com.cms.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Backs up the database (with PostgreSQL's pg_dump) and the certificate PDFs into one zip file:
 * every night by default, and whenever an administrator asks. Old backups beyond the number to keep
 * are deleted. See the README for how to restore one.
 *
 * Settings (all optional): cms.backup.dir, cms.backup.cron, cms.backup.keep, cms.backup.pg-dump
 * (environment variables CMS_BACKUP_DIR, CMS_BACKUP_CRON, CMS_BACKUP_KEEP, CMS_BACKUP_PG_DUMP).
 */
@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final Pattern BACKUP_NAME = Pattern.compile("cms-backup-\\d{8}-\\d{6}\\.zip");

    private final Path backupDir;
    private final int keep;
    private final String pgDumpSetting;
    private final String datasourceUrl;
    private final String dbUser;
    private final String dbPassword;
    private final FileStorageService fileStorageService;
    private final ReentrantLock running = new ReentrantLock();

    private volatile String lastError;
    private volatile LocalDateTime lastAttempt;

    public BackupService(@Value("${cms.backup.dir:backups}") String backupDir,
                         @Value("${cms.backup.keep:14}") int keep,
                         @Value("${cms.backup.pg-dump:}") String pgDump,
                         @Value("${spring.datasource.url}") String datasourceUrl,
                         @Value("${spring.datasource.username:}") String dbUser,
                         @Value("${spring.datasource.password:}") String dbPassword,
                         FileStorageService fileStorageService) {
        this.backupDir = Paths.get(backupDir).toAbsolutePath().normalize();
        this.keep = Math.max(1, keep);
        this.pgDumpSetting = pgDump == null ? "" : pgDump.trim();
        this.datasourceUrl = datasourceUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.fileStorageService = fileStorageService;
    }

    @Scheduled(cron = "${cms.backup.cron:0 0 2 * * *}")
    public void scheduledBackup() {
        try {
            Path file = runBackup();
            log.info("Scheduled backup written to {}", file);
        } catch (Exception e) {
            log.error("Scheduled backup failed: {}", e.getMessage());
        }
    }

    /**
     * Makes a backup now.
     *
     * @return the zip file
     * @throws IllegalStateException if another backup is running or pg_dump fails
     */
    public Path runBackup() throws IOException, InterruptedException {
        if (!running.tryLock()) {
            throw new IllegalStateException("A backup is already running.");
        }
        lastAttempt = LocalDateTime.now();
        Path dump = null;
        Path partial = null;
        try {
            Files.createDirectories(backupDir);
            dump = Files.createTempFile("cms-db-", ".sql");
            dumpDatabase(dump);

            String name = "cms-backup-" + LocalDateTime.now().format(STAMP) + ".zip";
            Path target = backupDir.resolve(name);
            partial = backupDir.resolve(name + ".part");
            int pdfs = 0;
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(partial))) {
                zip.putNextEntry(new ZipEntry("database.sql"));
                Files.copy(dump, zip);
                zip.closeEntry();
                Path storage = fileStorageService.getStorageDir();
                if (Files.isDirectory(storage)) {
                    try (Stream<Path> files = Files.list(storage)) {
                        for (Path pdf : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                            zip.putNextEntry(new ZipEntry("certificates/" + pdf.getFileName()));
                            Files.copy(pdf, zip);
                            zip.closeEntry();
                            pdfs++;
                        }
                    }
                }
                zip.putNextEntry(new ZipEntry("README.txt"));
                zip.write(("Certificate Management System backup made " + LocalDateTime.now() + "\n"
                        + "database.sql: plain SQL from pg_dump. Restore into an empty database with: psql -d cms -f database.sql\n"
                        + "certificates/: the " + pdfs + " certificate PDF(s). Copy them back into the certificates folder ("
                        + storage + ").\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                zip.closeEntry();
            }
            Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
            partial = null;
            deleteOldBackups();
            lastError = null;
            return target;
        } catch (IOException | InterruptedException | RuntimeException e) {
            lastError = e.getMessage();
            throw e;
        } finally {
            if (dump != null) {
                Files.deleteIfExists(dump);
            }
            if (partial != null) {
                Files.deleteIfExists(partial);
            }
            running.unlock();
        }
    }

    private void dumpDatabase(Path target) throws IOException, InterruptedException {
        Connection c = Connection.parse(datasourceUrl);
        List<String> command = new ArrayList<>(List.of(pgDump(), "--host", c.host, "--port", String.valueOf(c.port),
                "--dbname", c.database, "--format", "plain", "--no-owner", "--no-privileges", "--file", target.toString()));
        if (dbUser != null && !dbUser.isBlank()) {
            command.addAll(List.of("--username", dbUser));
        }
        ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true);
        builder.environment().put("PGPASSWORD", dbPassword == null ? "" : dbPassword);
        builder.environment().put("PGCONNECT_TIMEOUT", "15");
        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IllegalStateException("Could not start pg_dump (" + pgDump() + "). Install the PostgreSQL client tools "
                    + "or set CMS_BACKUP_PG_DUMP to the full path of pg_dump.");
        }
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes());
        if (!process.waitFor(30, TimeUnit.MINUTES)) {
            process.destroyForcibly();
            throw new IllegalStateException("pg_dump took longer than 30 minutes and was stopped.");
        }
        if (process.exitValue() != 0) {
            throw new IllegalStateException("pg_dump failed: " + output.trim().lines().reduce((a, b) -> b).orElse("exit code " + process.exitValue()));
        }
    }

    /** The pg_dump to run: the setting, else one on the PATH, else the newest PostgreSQL install on Windows. */
    String pgDump() {
        if (!pgDumpSetting.isEmpty()) {
            return pgDumpSetting;
        }
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        String exe = windows ? "pg_dump.exe" : "pg_dump";
        for (String dir : System.getenv().getOrDefault("PATH", "").split(java.io.File.pathSeparator)) {
            if (!dir.isBlank() && Files.isExecutable(Paths.get(dir.trim(), exe))) {
                return Paths.get(dir.trim(), exe).toString();
            }
        }
        if (windows) {
            Path root = Paths.get(System.getenv().getOrDefault("ProgramFiles", "C:\\Program Files"), "PostgreSQL");
            if (Files.isDirectory(root)) {
                try (Stream<Path> versions = Files.list(root)) {
                    Optional<Path> newest = versions
                            .filter(p -> Files.isExecutable(p.resolve("bin").resolve(exe)))
                            .max(Comparator.comparingInt(p -> parseVersion(p.getFileName().toString())));
                    if (newest.isPresent()) {
                        return newest.get().resolve("bin").resolve(exe).toString();
                    }
                } catch (IOException ignored) {
                    // fall through to the bare name
                }
            }
        }
        return exe;
    }

    private static int parseVersion(String s) {
        try {
            return Integer.parseInt(s.replaceAll("\\D.*", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void deleteOldBackups() throws IOException {
        List<Path> backups = listBackupFiles();
        for (int i = keep; i < backups.size(); i++) {
            Files.deleteIfExists(backups.get(i));
        }
    }

    /** Newest first. */
    private List<Path> listBackupFiles() throws IOException {
        if (!Files.isDirectory(backupDir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(backupDir)) {
            return files.filter(p -> BACKUP_NAME.matcher(p.getFileName().toString()).matches())
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString()).reversed())
                    .toList();
        }
    }

    public Map<String, Object> status() throws IOException {
        List<Map<String, Object>> backups = new ArrayList<>();
        for (Path p : listBackupFiles()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", p.getFileName().toString());
            row.put("size", Files.size(p));
            row.put("created", LocalDateTime.parse(p.getFileName().toString().substring(11, 26), STAMP));
            backups.add(row);
        }
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("directory", backupDir.toString());
        status.put("keep", keep);
        status.put("running", running.isLocked());
        status.put("lastAttempt", lastAttempt);
        status.put("lastError", lastError);
        status.put("backups", backups);
        return status;
    }

    /** Finds a backup by its file name; never anything outside the backup folder. */
    public Optional<Path> find(String name) {
        if (name == null || !BACKUP_NAME.matcher(name).matches()) {
            return Optional.empty();
        }
        Path file = backupDir.resolve(name).normalize();
        return file.startsWith(backupDir) && Files.isRegularFile(file) ? Optional.of(file) : Optional.empty();
    }

    /** Host, port and database name from a jdbc:postgresql:// URL. */
    record Connection(String host, int port, String database) {
        static Connection parse(String jdbcUrl) {
            if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:postgresql://")) {
                throw new IllegalStateException("Backups need a PostgreSQL database URL (jdbc:postgresql://host:port/database).");
            }
            URI uri = URI.create(jdbcUrl.substring("jdbc:".length()));
            String db = uri.getPath() == null ? "" : uri.getPath().replaceFirst("^/", "");
            if (uri.getHost() == null || db.isEmpty()) {
                throw new IllegalStateException("Cannot read the host and database from " + jdbcUrl.replaceAll("\\?.*", ""));
            }
            return new Connection(uri.getHost(), uri.getPort() == -1 ? 5432 : uri.getPort(), db);
        }
    }
}
