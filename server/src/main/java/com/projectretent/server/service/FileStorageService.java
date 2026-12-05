package com.projectretent.server.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class FileStorageService {

    @Value("${projectretent.upload.dir:./uploads}")
    private String uploadDir;

    private static final Set<String> IGNORED_DIRS = Set.of(
            "node_modules", ".git", "target", "build", "dist", ".idea", ".vscode", ".mvn", "__pycache__"
    );

    private static final Set<String> SENSITIVE_PATTERNS = Set.of(
            ".env", "id_rsa", "secrets.json", "credentials.json", ".pem", ".key"
    );

    public Path storeAndExtractZip(MultipartFile file, Long projectId) throws IOException {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase().endsWith(".zip")) {
            throw new IllegalArgumentException("Only .zip project archives are supported for analysis");
        }

        Path targetDir = Paths.get(uploadDir, "project_" + projectId + "_" + System.currentTimeMillis()).toAbsolutePath().normalize();
        Files.createDirectories(targetDir);

        // Extract zip while protecting against Zip Slip vulnerabilities
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                String entryName = entry.getName().replace('\\', '/');

                // Filter out ignored folders
                boolean shouldIgnore = false;
                for (String ignored : IGNORED_DIRS) {
                    if (entryName.contains("/" + ignored + "/") || entryName.startsWith(ignored + "/")) {
                        shouldIgnore = true;
                        break;
                    }
                }
                if (shouldIgnore) {
                    zis.closeEntry();
                    continue;
                }

                // Security check: Ignore secrets / credentials
                boolean isSensitive = false;
                for (String sensitive : SENSITIVE_PATTERNS) {
                    if (entryName.toLowerCase().endsWith(sensitive) || entryName.toLowerCase().contains("/" + sensitive)) {
                        isSensitive = true;
                        break;
                    }
                }
                if (isSensitive) {
                    zis.closeEntry();
                    continue;
                }

                Path resolvedPath = targetDir.resolve(entryName).normalize();
                if (!resolvedPath.startsWith(targetDir)) {
                    throw new SecurityException("Zip Slip detected in entry: " + entryName);
                }

                try {
                    if (entry.isDirectory() || entryName.endsWith("/")) {
                        Files.createDirectories(resolvedPath);
                    } else {
                        if (resolvedPath.getParent() != null) {
                            Files.createDirectories(resolvedPath.getParent());
                        }
                        if (!Files.isDirectory(resolvedPath)) {
                            Files.copy(zis, resolvedPath, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                } catch (Exception ignored) {
                    // Ignore transient directory conflict on Windows
                }
                zis.closeEntry();
            }
        }

        return targetDir;
    }

    public List<Path> listAnalyzableFiles(Path projectRoot) throws IOException {
        List<Path> files = new ArrayList<>();
        if (!Files.exists(projectRoot)) return files;

        try (var stream = Files.walk(projectRoot)) {
            stream.filter(Files::isRegularFile)
                  .filter(p -> {
                      String name = p.getFileName().toString().toLowerCase();
                      return name.endsWith(".java") || name.endsWith(".ts") || name.endsWith(".js")
                              || name.endsWith(".py") || name.endsWith(".json") || name.endsWith(".xml")
                              || name.endsWith(".html") || name.endsWith(".sql");
                  })
                  .forEach(files::add);
        }
        return files;
    }
}
