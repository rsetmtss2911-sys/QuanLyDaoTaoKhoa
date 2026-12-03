package com.qldtkhoa.qldtkhoa_app.integration;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SeedSqlSyncSupportTest {

    private static final Path SEED_SQL_PATH = Path.of("sql", "INSERT_DATA_App_QLDTKhoa_v3.sql");

    @Test
    void parseSeedSql_realSeedFile_parsesAll21TablesAndSyncMarkers() throws Exception {
        String sql = Files.readString(SEED_SQL_PATH, StandardCharsets.UTF_8);

        for (SeedSqlSyncSupport.TableSpec spec : SeedSqlSyncSupport.TABLES) {
            if (spec.syncable()) {
                assertThat(sql).contains("-- <SYNC:" + spec.name() + ":START>");
                assertThat(sql).contains("-- <SYNC:" + spec.name() + ":END>");
            }
        }

        Map<String, List<Map<String, String>>> parsed = SeedSqlSyncSupport.parseSeedSql(sql);

        assertThat(parsed.keySet()).hasSize(21);
        assertThat(parsed.get("VaiTro")).hasSize(4);
        assertThat(parsed.get("Khoa")).isNotEmpty();
        assertThat(parsed.get("KhoaNhapHoc")).isNotEmpty();
        assertThat(parsed.get("HocKyNamHoc")).isNotEmpty();
        assertThat(parsed.get("BoMon")).isNotEmpty();
        assertThat(parsed.get("NganhHoc")).isNotEmpty();
        assertThat(parsed.get("TaiKhoan")).hasSize(37);
        assertThat(parsed.get("NhanSu")).isNotEmpty();
        assertThat(parsed.get("GiangVien")).isNotEmpty();
        assertThat(parsed.get("MonHoc")).isNotEmpty();
        assertThat(parsed.get("DieuKienMonHoc")).isNotEmpty();
        assertThat(parsed.get("ChuongTrinhDaoTao")).isNotEmpty();
        assertThat(parsed.get("DinhMucCTDT")).isNotEmpty();
        assertThat(parsed.get("LopHanhChinh")).isNotEmpty();
        assertThat(parsed.get("SinhVien")).hasSize(28);
        assertThat(parsed.get("LopHocPhan")).isNotEmpty();
        assertThat(parsed.get("LichGiangDay")).isNotEmpty();
        assertThat(parsed.get("QuyetDinhHocVu")).hasSize(7);
        assertThat(parsed.get("NhatKyHeThong")).hasSize(4);

        List<SeedSqlSyncSupport.TableDiff> selfDiff = SeedSqlSyncSupport.computeDiffs(parsed, parsed);
        assertThat(selfDiff).noneMatch(d -> d.hasDiff());
    }

    @Test
    void computeDiffs_detectsAddedModifiedAndRemovedRows() throws Exception {
        String sql = Files.readString(SEED_SQL_PATH, StandardCharsets.UTF_8);
        Map<String, List<Map<String, String>>> sqlData = SeedSqlSyncSupport.parseSeedSql(sql);
        Map<String, List<Map<String, String>>> dbData = deepCopy(sqlData);

        // 1. Add row in DieuKienMonHoc
        Map<String, String> newEdge = new LinkedHashMap<>();
        newEdge.put("MaMon", "LTW");
        newEdge.put("MaMonTienQuyet", "LTHDT");
        dbData.get("DieuKienMonHoc").add(newEdge);

        // 2. Modify MonHoc
        dbData.get("MonHoc").stream()
                .filter(r -> "GT1".equals(r.get("MaMon")))
                .findFirst()
                .orElseThrow()
                .put("TenMon", "Giải tích 1 (Cập nhật)");

        // 3. Remove BoMon row
        dbData.get("BoMon").removeIf(r -> "BM_KTPM".equals(r.get("MaBoMon")));

        List<SeedSqlSyncSupport.TableDiff> diffs = SeedSqlSyncSupport.computeDiffs(dbData, sqlData);

        SeedSqlSyncSupport.TableDiff dkDiff = findDiff(diffs, "DieuKienMonHoc");
        assertThat(dkDiff.addedRows()).hasSize(1);
        assertThat(dkDiff.modifiedRows()).isEmpty();
        assertThat(dkDiff.removedRows()).isEmpty();

        SeedSqlSyncSupport.TableDiff mhDiff = findDiff(diffs, "MonHoc");
        assertThat(mhDiff.modifiedRows()).hasSize(1);
        assertThat(mhDiff.modifiedRows().get(0).changedCols()).containsExactly("TenMon");

        SeedSqlSyncSupport.TableDiff bmDiff = findDiff(diffs, "BoMon");
        assertThat(bmDiff.removedRows()).hasSize(1);
    }

    @Test
    void applyUpdatesToSeedSql_roundTripSync_producesZeroSyncableDiffsAndPreservesStaticSections() throws Exception {
        String originalSql = Files.readString(SEED_SQL_PATH, StandardCharsets.UTF_8);
        Map<String, List<Map<String, String>>> sqlData = SeedSqlSyncSupport.parseSeedSql(originalSql);
        Map<String, List<Map<String, String>>> dbData = deepCopy(sqlData);

        // Sửa 1 môn học + 1 dòng CTĐT riêng cho khóa đầu tiên để test cả nhánh tách khỏi CROSS JOIN
        Map<String, String> firstMon = dbData.get("MonHoc").get(0);
        int currentTc = Integer.parseInt(firstMon.get("SoTinChi"));
        firstMon.put("SoTinChi", String.valueOf(currentTc == 10 ? 9 : currentTc + 1));

        String targetCohort = dbData.get("KhoaNhapHoc").get(0).get("MaKhoaHoc");
        Map<String, String> ctdtRow = dbData.get("ChuongTrinhDaoTao").stream()
                .filter(r -> targetCohort.equals(r.get("MaKhoaHoc")))
                .findFirst()
                .orElseThrow();
        String toggledLoai = "Bắt buộc".equals(ctdtRow.get("LoaiHocPhan")) ? "Tự chọn" : "Bắt buộc";
        ctdtRow.put("LoaiHocPhan", toggledLoai);

        List<SeedSqlSyncSupport.TableDiff> diffs = SeedSqlSyncSupport.computeDiffs(dbData, sqlData);
        String updatedSql = SeedSqlSyncSupport.applyUpdatesToSeedSql(originalSql, diffs, dbData);

        assertThat(updatedSql).contains("DECLARE @DefaultPasswordHash");
        assertThat(updatedSql).contains("INSERT INTO dbo.QuyetDinhHocVu");
        assertThat(updatedSql).contains("FROM dbo.vw_BangDiemSinhVien");
        assertThat(updatedSql).contains("INSERT INTO dbo.ChuongTrinhDaoTao (MaNganh, MaKhoaHoc, MaMon, KhoiKienThuc, LoaiHocPhan, HocKyChuan) VALUES");

        Map<String, List<Map<String, String>>> reparsed = SeedSqlSyncSupport.parseSeedSql(updatedSql);
        List<SeedSqlSyncSupport.TableDiff> remaining = SeedSqlSyncSupport.computeDiffs(dbData, reparsed)
                .stream()
                .filter(d -> d.spec().syncable() && d.hasDiff())
                .toList();
        assertThat(remaining).isEmpty();
    }

    @Test
    void renderInsertBlock_chuongTrinhDaoTao_usesCrossJoinWhenUniform() {
        List<Map<String, String>> khoaHocRows = List.of(
                Map.of("MaKhoaHoc", "K65", "NamBatDau", "2024"),
                Map.of("MaKhoaHoc", "K66", "NamBatDau", "2025")
        );
        List<Map<String, String>> ctdtRows = List.of(
                Map.of("MaNganh", "IT", "MaKhoaHoc", "K65", "MaMon", "GT1", "KhoiKienThuc", "Đại cương", "LoaiHocPhan", "Bắt buộc", "HocKyChuan", "1"),
                Map.of("MaNganh", "IT", "MaKhoaHoc", "K66", "MaMon", "GT1", "KhoiKienThuc", "Đại cương", "LoaiHocPhan", "Bắt buộc", "HocKyChuan", "1")
        );

        String rendered = SeedSqlSyncSupport.renderInsertBlock(
                SeedSqlSyncSupport.specFor("ChuongTrinhDaoTao"),
                ctdtRows,
                khoaHocRows,
                "\n"
        );
        assertThat(rendered).contains("FROM dbo.KhoaNhapHoc K\nCROSS JOIN");
    }

    private static SeedSqlSyncSupport.TableDiff findDiff(List<SeedSqlSyncSupport.TableDiff> diffs, String table) {
        return diffs.stream()
                .filter(d -> d.spec().name().equals(table))
                .findFirst()
                .orElseThrow();
    }

    private static Map<String, List<Map<String, String>>> deepCopy(Map<String, List<Map<String, String>>> src) {
        Map<String, List<Map<String, String>>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<Map<String, String>>> e : src.entrySet()) {
            List<Map<String, String>> rows = new ArrayList<>();
            for (Map<String, String> r : e.getValue()) {
                rows.add(new LinkedHashMap<>(r));
            }
            copy.put(e.getKey(), rows);
        }
        return copy;
    }
}
