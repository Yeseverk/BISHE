package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.BackupSnapshot;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DataBackupService {
    private final ObjectMapper mapper = new ObjectMapper();
    private final Path dataDir;
    private final PlatformStore store;
    private final AuditService auditService;

    public DataBackupService(AppProperties properties, PlatformStore store, AuditService auditService) {
        this.dataDir = Path.of(properties.getDataDir());
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized List<BackupSnapshot> snapshots() {
        List<BackupSnapshot> snapshots = store.readBackupSnapshots();
        snapshots.sort(Comparator.comparing(BackupSnapshot::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        return snapshots;
    }

    public synchronized BackupSnapshot create(String createdBy, String note) {
        try {
            Files.createDirectories(dataDir);
            String id = IdGenerator.next("BACKUP");
            Path backupRoot = dataDir.resolve("backups");
            Path snapshotDir = backupRoot.resolve(id);
            Files.createDirectories(snapshotDir);

            List<String> copied = new ArrayList<>();
            List<Map<String, Object>> manifestFiles = new ArrayList<>();
            long totalBytes = 0L;
            try (var stream = Files.list(dataDir)) {
                for (Path source : stream
                        .filter(path -> path.getFileName().toString().endsWith(".json"))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                        .toList()) {
                    String fileName = source.getFileName().toString();
                    Path target = snapshotDir.resolve(fileName);
                    Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
                    long fileBytes = Files.size(target);
                    String fileChecksum = sha256(target);
                    copied.add(fileName);
                    totalBytes += fileBytes;

                    Map<String, Object> fileItem = new LinkedHashMap<>();
                    fileItem.put("file", fileName);
                    fileItem.put("bytes", fileBytes);
                    fileItem.put("sha256", fileChecksum);
                    manifestFiles.add(fileItem);
                }
            }
            String checksum = manifestChecksum(manifestFiles);
            Path manifestPath = snapshotDir.resolve("manifest.json");
            Map<String, Object> manifest = new LinkedHashMap<>();
            manifest.put("id", id);
            manifest.put("createdAt", LocalDateTime.now().toString());
            manifest.put("files", manifestFiles);
            manifest.put("totalBytes", totalBytes);
            manifest.put("checksum", checksum);
            mapper.writerWithDefaultPrettyPrinter().writeValue(manifestPath.toFile(), manifest);

            BackupSnapshot snapshot = new BackupSnapshot();
            snapshot.setId(id);
            snapshot.setSnapshotPath(snapshotDir.toAbsolutePath().toString());
            snapshot.setFiles(copied);
            snapshot.setTotalBytes(totalBytes);
            snapshot.setManifestPath(manifestPath.toAbsolutePath().toString());
            snapshot.setChecksum(checksum);
            snapshot.setVerificationStatus("VERIFIED");
            snapshot.setVerifiedAt(LocalDateTime.now());
            snapshot.setCreatedBy(defaultText(createdBy, "管理员"));
            snapshot.setNote(defaultText(note, "手动运营快照"));
            snapshot.setCreatedAt(LocalDateTime.now());

            List<BackupSnapshot> snapshots = store.readBackupSnapshots();
            snapshots.add(0, snapshot);
            store.writeBackupSnapshots(snapshots);
            auditService.log(snapshot.getCreatedBy(), "CREATE_BACKUP_SNAPSHOT", "backup", snapshot.getId(), copied.size() + " files / " + totalBytes + " bytes");
            auditService.notify("admin", "BACKUP_CREATED", "数据备份快照已创建", snapshot.getId(), "INFO");
            return snapshot;
        } catch (IOException exception) {
            throw new IllegalStateException("创建数据备份失败", exception);
        }
    }

    public synchronized Map<String, Object> verify(String backupId) {
        String cleanId = defaultText(backupId, "").trim();
        List<BackupSnapshot> snapshots = store.readBackupSnapshots();
        BackupSnapshot target = snapshots.stream()
                .filter(snapshot -> cleanId.equals(snapshot.getId()))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("备份快照不存在"));

        List<String> errors = new ArrayList<>();
        Path snapshotDir = Path.of(target.getSnapshotPath());
        Path manifestPath = target.getManifestPath() == null || target.getManifestPath().isBlank()
                ? snapshotDir.resolve("manifest.json")
                : Path.of(target.getManifestPath());

        try {
            if (!Files.exists(snapshotDir) || !Files.isDirectory(snapshotDir)) {
                errors.add("备份目录不存在");
            }
            if (!Files.exists(manifestPath)) {
                errors.add("manifest 文件不存在");
            }

            long totalBytes = 0L;
            List<Map<String, Object>> manifestFiles = new ArrayList<>();
            String manifestChecksum = "";
            if (errors.isEmpty()) {
                Map<String, Object> manifest = mapper.readValue(manifestPath.toFile(), new TypeReference<>() {});
                manifestFiles = readManifestFiles(manifest);
                manifestChecksum = defaultText(String.valueOf(manifest.get("checksum")), "");
                for (Map<String, Object> fileItem : manifestFiles) {
                    String fileName = defaultText(String.valueOf(fileItem.get("file")), "");
                    long expectedBytes = numberValue(fileItem.get("bytes"));
                    String expectedChecksum = defaultText(String.valueOf(fileItem.get("sha256")), "");
                    Path file = snapshotDir.resolve(fileName);
                    if (!Files.exists(file)) {
                        errors.add("备份文件缺失：" + fileName);
                        continue;
                    }
                    long actualBytes = Files.size(file);
                    String actualChecksum = sha256(file);
                    totalBytes += actualBytes;
                    if (actualBytes != expectedBytes) {
                        errors.add("备份文件大小不一致：" + fileName);
                    }
                    if (!actualChecksum.equals(expectedChecksum)) {
                        errors.add("备份文件校验不一致：" + fileName);
                    }
                }
                String calculatedManifestChecksum = manifestChecksum(manifestFiles);
                if (!calculatedManifestChecksum.equals(manifestChecksum)) {
                    errors.add("manifest checksum 不一致");
                }
                if (target.getChecksum() != null && !target.getChecksum().isBlank() && !target.getChecksum().equals(manifestChecksum)) {
                    errors.add("快照记录 checksum 与 manifest 不一致");
                }
                if (target.getTotalBytes() != totalBytes) {
                    errors.add("快照记录总字节数与文件合计不一致");
                }
            }

            target.setVerificationStatus(errors.isEmpty() ? "VERIFIED" : "FAILED");
            target.setVerifiedAt(LocalDateTime.now());
            store.writeBackupSnapshots(snapshots);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", target.getId());
            result.put("status", target.getVerificationStatus());
            result.put("verifiedAt", target.getVerifiedAt());
            result.put("files", manifestFiles.size());
            result.put("totalBytes", totalBytes);
            result.put("checksum", manifestChecksum);
            result.put("errors", errors);
            return result;
        } catch (IOException exception) {
            throw new IllegalStateException("校验数据备份失败", exception);
        }
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> readManifestFiles(Map<String, Object> manifest) {
        Object files = manifest.get("files");
        if (files instanceof List<?> list) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    result.add((Map<String, Object>) map);
                }
            }
            return result;
        }
        return List.of();
    }

    private String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(Files.readAllBytes(file));
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private String manifestChecksum(List<Map<String, Object>> files) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (Map<String, Object> file : files) {
                String row = defaultText(String.valueOf(file.get("file")), "")
                        + ":" + numberValue(file.get("bytes"))
                        + ":" + defaultText(String.valueOf(file.get("sha256")), "")
                        + "\n";
                digest.update(row.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 不可用", exception);
        }
    }

    private long numberValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }
}
