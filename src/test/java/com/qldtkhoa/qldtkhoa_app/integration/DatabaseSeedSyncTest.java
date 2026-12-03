package com.qldtkhoa.qldtkhoa_app.integration;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test đối soát toàn bộ 21 bảng từ SQL Server ({@code App_QLDTKhoa})
 * với file dữ liệu mẫu {@code sql/INSERT_DATA_App_QLDTKhoa_v3.sql}, xuất báo cáo
 * và sao lưu vào {@code sql/db-sync/}, đồng thời tự động cập nhật file mẫu.
 *
 * <p>Cách chạy (PowerShell tại thư mục gốc dự án):
 * <pre>
 * # Đồng bộ trọn gói (SELECT DB -> diff-report.md -> backup -> cập nhật sql/INSERT_DATA_App_QLDTKhoa_v3.sql)
 * .\mvnw.cmd test "-Dtest=DatabaseSeedSyncTest" "-Ddb.sync=true"
 *
 * # Chỉ kiểm tra & xuất báo cáo, chưa ghi đè file SQL mẫu
 * .\mvnw.cmd test "-Dtest=DatabaseSeedSyncTest" "-Ddb.sync=true" "-Ddb.sync.dryRun=true"
 * </pre>
 */
@Slf4j
@Tag("db-sync")
@EnabledIfSystemProperty(named = "db.sync", matches = "true")
@SpringBootTest
class DatabaseSeedSyncTest {

    private static final Path SEED_SQL_PATH = Path.of("sql", "INSERT_DATA_App_QLDTKhoa_v3.sql");
    private static final Path SYNC_DIR = Path.of("sql", "db-sync");
    private static final Path DIFF_REPORT_PATH = SYNC_DIR.resolve("diff-report.md");
    private static final Path BACKUP_SQL_PATH = SYNC_DIR.resolve("INSERT_DATA_App_QLDTKhoa_v3_backup.sql");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Select 21 bảng từ SQL Server, xuất báo cáo và đồng bộ các bảng cấu hình vào INSERT_DATA_App_QLDTKhoa_v3.sql")
    void syncDatabaseToSeedSql() throws Exception {
        assertThat(SEED_SQL_PATH)
                .as("Không tìm thấy file seed SQL tại %s", SEED_SQL_PATH.toAbsolutePath())
                .exists();

        boolean dryRun = Boolean.parseBoolean(System.getProperty("db.sync.dryRun", "false"));
        Files.createDirectories(SYNC_DIR);

        String originalSql = Files.readString(SEED_SQL_PATH, StandardCharsets.UTF_8);
        Map<String, List<Map<String, String>>> dbData = SeedSqlSyncSupport.readAllTables(jdbcTemplate);
        Map<String, List<Map<String, String>>> sqlData = SeedSqlSyncSupport.parseSeedSql(originalSql);

        List<SeedSqlSyncSupport.TableDiff> diffs = SeedSqlSyncSupport.computeDiffs(dbData, sqlData);
        boolean hasSyncableDiffs = diffs.stream().anyMatch(d -> d.spec().syncable() && d.hasDiff());

        boolean fileUpdated = false;
        if (!dryRun && hasSyncableDiffs) {
            Files.copy(SEED_SQL_PATH, BACKUP_SQL_PATH, StandardCopyOption.REPLACE_EXISTING);
            String updatedSql = SeedSqlSyncSupport.applyUpdatesToSeedSql(originalSql, diffs, dbData);
            Files.writeString(SEED_SQL_PATH, updatedSql, StandardCharsets.UTF_8);
            fileUpdated = true;

            Map<String, List<Map<String, String>>> reparsedSql = SeedSqlSyncSupport.parseSeedSql(updatedSql);
            List<SeedSqlSyncSupport.TableDiff> remainingSyncDiffs = SeedSqlSyncSupport.computeDiffs(dbData, reparsedSql)
                    .stream()
                    .filter(d -> d.spec().syncable() && d.hasDiff())
                    .toList();
            assertThat(remainingSyncDiffs)
                    .as("Sau khi đồng bộ vẫn còn sai khác ở các bảng syncable")
                    .isEmpty();
        }

        String reportMarkdown = SeedSqlSyncSupport.renderDiffReportMarkdown(
                diffs,
                dryRun,
                fileUpdated,
                SEED_SQL_PATH.toString().replace('\\', '/'),
                BACKUP_SQL_PATH.toString().replace('\\', '/')
        );
        Files.writeString(DIFF_REPORT_PATH, reportMarkdown, StandardCharsets.UTF_8);

        long totalChangedTables = 0;
        long syncedTables = 0;
        for (SeedSqlSyncSupport.TableDiff d : diffs) {
            if (d.hasDiff()) {
                totalChangedTables++;
                if (d.spec().syncable()) {
                    syncedTables++;
                }
            }
        }
        log.info("Hoàn tất đối soát 21 bảng: {} bảng lệch ({} bảng thuộc phạm vi đồng bộ). fileUpdated={}, report={}",
                totalChangedTables, syncedTables, fileUpdated, DIFF_REPORT_PATH.toAbsolutePath());
    }
}
