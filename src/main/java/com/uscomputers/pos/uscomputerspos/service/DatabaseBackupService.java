
package com.uscomputers.pos.uscomputerspos.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Comparator;

@Service
public class DatabaseBackupService {
    @Value("${app.backup.mysql-path}")
    private String mysqlPath;

    @Value("${app.backup.directory}")
    private String backupDirectory;

    @Value("${app.backup.mysqldump-path}")
    private String mysqldumpPath;

    @Value("${app.backup.database-name}")
    private String databaseName;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    public String createBackup()
            throws IOException, InterruptedException {

        // Create backup directory if it does not exist
        Path directory = Path.of(backupDirectory);

        Files.createDirectories(directory);

        // Generate a unique filename
        String timestamp = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS")
        );

        String fileName =
                "us_computers_pos_backup_" + timestamp + ".sql";

        Path backupFile = directory.resolve(fileName);

        // Build mysqldump command
        List<String> command = List.of(
                mysqldumpPath,
                "--host=localhost",
                "--port=3306",
                "--user=" + dbUsername,
                "--default-character-set=utf8mb4",
                "--single-transaction",
                "--quick",
                "--routines",
                "--triggers",
                "--events",
                "--hex-blob",
                "--set-gtid-purged=OFF",
                "--result-file=" + backupFile.toAbsolutePath(),
                "--databases",
                databaseName
        );

        ProcessBuilder processBuilder =
                new ProcessBuilder(command);

        processBuilder.redirectErrorStream(true);

        // Pass password through the child process environment,
        // not as a command-line argument.
        processBuilder.environment().put(
                "MYSQL_PWD", dbPassword
        );

        // Execute backup
        Process process = processBuilder.start();

        String output;

        try (var inputStream = process.getInputStream()) {
            output = new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }

        int exitCode = process.waitFor();

        // Check backup result
        if (exitCode != 0) {

            Files.deleteIfExists(backupFile);

            throw new IOException(
                    "Database backup failed. Exit code: "
                            + exitCode + ". " + output
            );
        }

        if (!Files.exists(backupFile)
                || Files.size(backupFile) == 0) {

            Files.deleteIfExists(backupFile);

            throw new IOException(
                    "Backup file was not created correctly."
            );
        }

        // Generate SHA-256 checksum
        String checksum = calculateSha256(backupFile);

// Create checksum file alongside SQL backup
        Path checksumFile = backupFile.resolveSibling(
                backupFile.getFileName() + ".sha256"
        );

        try {
            Files.writeString(
                    checksumFile,
                    checksum + "  " + backupFile.getFileName()
                            + System.lineSeparator(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {

            Files.deleteIfExists(backupFile);
            Files.deleteIfExists(checksumFile);

            throw new IOException(
                    "Unable to create backup checksum file!",
                    e
            );
        }

        return backupFile.toAbsolutePath().toString();
    }
    // Calculate SHA-256 checksum of backup file
    private String calculateSha256(Path file) throws IOException {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            try (InputStream input = Files.newInputStream(file)) {

                byte[] buffer = new byte[8192];

                int bytesRead;

                while ((bytesRead = input.read(buffer)) != -1) {

                    digest.update(buffer, 0, bytesRead);
                }
            }

            return HexFormat.of().formatHex(digest.digest());

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable!",
                    e
            );
        }
    }

    // List available SQL backups
    public List<String> getAvailableBackups() throws IOException {

        Path directory = Path.of(backupDirectory)
                .toAbsolutePath()
                .normalize();

        if (!Files.isDirectory(directory)) {
            return List.of();
        }

        try (var paths = Files.list(directory)) {

            return paths
                    .filter(path -> Files.isRegularFile(path))
                    .filter(path -> {
                        String name = path.getFileName().toString();

                        return name.startsWith("us_computers_pos_backup_")
                                && name.endsWith(".sql");
                    })
                    .sorted(
                            Comparator.comparing(
                                    (Path path) ->
                                            path.getFileName().toString()
                            ).reversed()
                    )
                    .map(path -> path.getFileName().toString())
                    .toList();
        }
    }

    // Verify backup checksum before restoration
    private void verifyBackup(Path backupFile) throws IOException {

        Path checksumFile = backupFile.resolveSibling(
                backupFile.getFileName() + ".sha256"
        );

        if (!Files.isRegularFile(checksumFile)) {
            throw new IOException(
                    "Backup checksum file is missing!"
            );
        }

        String checksumContent = Files.readString(
                checksumFile,
                StandardCharsets.UTF_8
        ).trim();

        if (checksumContent.isBlank()) {
            throw new IOException("Backup checksum is empty!");
        }

        String expectedChecksum = checksumContent.split("\\s+")[0];

        String actualChecksum = calculateSha256(backupFile);

        if (!actualChecksum.equalsIgnoreCase(expectedChecksum)) {
            throw new IOException(
                    "Backup integrity verification failed!"
            );
        }
    }

    // Restore a verified database backup
    public String restoreBackup(String fileName)
            throws IOException, InterruptedException {

        if (fileName == null
                || fileName.isBlank()
                || !Path.of(fileName).getFileName().toString().equals(fileName)
                || !fileName.startsWith("us_computers_pos_backup_")
                || !fileName.endsWith(".sql")) {

            throw new IllegalArgumentException(
                    "Invalid backup filename!"
            );
        }

        Path directory = Path.of(backupDirectory)
                .toAbsolutePath()
                .normalize();

        Path backupFile = directory.resolve(fileName).normalize();

        if (!backupFile.getParent().equals(directory)
                || !Files.isRegularFile(backupFile)
                || Files.size(backupFile) == 0) {

            throw new IOException(
                    "Selected backup file does not exist or is empty!"
            );
        }

        // Verify integrity before doing anything to the database
        verifyBackup(backupFile);

        // Create a safety backup of the current database
        String safetyBackup = createBackup();

        // Restore using mysql.exe
        List<String> command = List.of(
                mysqlPath,
                "--host=localhost",
                "--port=3306",
                "--user=" + dbUsername,
                "--default-character-set=utf8mb4"
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);

        processBuilder.redirectInput(backupFile.toFile());
        processBuilder.redirectErrorStream(true);

        // Pass password through environment, not command arguments
        processBuilder.environment().put(
                "MYSQL_PWD",
                dbPassword == null ? "" : dbPassword
        );

        Process process = processBuilder.start();

        String output;

        try (var inputStream = process.getInputStream()) {

            output = new String(
                    inputStream.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }

        int exitCode = process.waitFor();

        if (exitCode != 0) {

            throw new IOException(
                    "Database restoration failed. Exit code: "
                            + exitCode
                            + ". Check the MySQL output and safety backup."
            );
        }

        return safetyBackup;
    }

}
