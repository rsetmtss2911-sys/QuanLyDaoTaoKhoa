package com.qldtkhoa.qldtkhoa_app.integration;

import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Tiện ích đọc dữ liệu từ 21 bảng SQL Server, phân tích file {@code INSERT_DATA_App_QLDTKhoa_v3.sql},
 * tính toán sai khác và cập nhật có chọn lọc các khối được gắn marker {@code -- <SYNC:Table:START/END>}.
 */
final class SeedSqlSyncSupport {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATETIME_SEC_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATETIME_MILLIS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    private static final Pattern DECLARE_VAR_PATTERN = Pattern.compile(
            "(?is)\\bDECLARE\\s+(@[A-Za-z0-9_]+)\\s+[A-Za-z0-9_(),\\s]+?=\\s*'((?:[^']|'')*)'\\s*;");

    private SeedSqlSyncSupport() {
    }

    enum ColType {
        VARCHAR,
        NVARCHAR,
        INT,
        FLOAT,
        BIT,
        DATE,
        DATETIME
    }

    record ColumnSpec(String name, ColType type) {
    }

    record TableSpec(
            String name,
            boolean syncable,
            List<String> pkColumns,
            List<String> orderByColumns,
            List<ColumnSpec> columns
    ) {
        ColumnSpec column(String colName) {
            return columns.stream()
                    .filter(c -> c.name().equalsIgnoreCase(colName))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown column " + colName + " on " + name));
        }

        List<String> columnNames() {
            return columns.stream().map(c -> c.name()).toList();
        }
    }

    record RowDiff(String key, Map<String, String> dbRow, Map<String, String> sqlRow, List<String> changedCols) {
    }

    record TableDiff(
            TableSpec spec,
            int dbCount,
            int sqlCount,
            List<Map<String, String>> addedRows,
            List<Map<String, String>> removedRows,
            List<RowDiff> modifiedRows
    ) {
        boolean hasDiff() {
            return !addedRows.isEmpty() || !removedRows.isEmpty() || !modifiedRows.isEmpty();
        }
    }

    static final List<TableSpec> TABLES = List.of(
            new TableSpec("VaiTro", false, List.of("MaVaiTro"), List.of("MaVaiTro"), List.of(
                    col("MaVaiTro", ColType.VARCHAR),
                    col("TenVaiTro", ColType.NVARCHAR)
            )),
            new TableSpec("Khoa", true, List.of("MaKhoa"), List.of("MaKhoa"), List.of(
                    col("MaKhoa", ColType.VARCHAR),
                    col("TenKhoa", ColType.NVARCHAR),
                    col("NamThanhLap", ColType.INT)
            )),
            new TableSpec("KhoaNhapHoc", true, List.of("MaKhoaHoc"), List.of("MaKhoaHoc"), List.of(
                    col("MaKhoaHoc", ColType.VARCHAR),
                    col("NamBatDau", ColType.INT)
            )),
            new TableSpec("HocKyNamHoc", true, List.of("MaHK"), List.of("NamHoc", "MaHK"), List.of(
                    col("MaHK", ColType.VARCHAR),
                    col("TenHK", ColType.NVARCHAR),
                    col("NamHoc", ColType.INT),
                    col("NgayBatDau", ColType.DATE),
                    col("NgayKetThuc", ColType.DATE),
                    col("NgayMoDangKy", ColType.DATE),
                    col("NgayDongDangKy", ColType.DATE),
                    col("HanRutHocPhan", ColType.DATE),
                    col("HanKhoaDiem", ColType.DATE)
            )),
            new TableSpec("BoMon", true, List.of("MaBoMon"), List.of("MaBoMon"), List.of(
                    col("MaBoMon", ColType.VARCHAR),
                    col("TenBoMon", ColType.NVARCHAR),
                    col("MaKhoa", ColType.VARCHAR)
            )),
            new TableSpec("NganhHoc", true, List.of("MaNganh"), List.of("MaNganh"), List.of(
                    col("MaNganh", ColType.VARCHAR),
                    col("TenNganh", ColType.NVARCHAR),
                    col("MaKhoa", ColType.VARCHAR)
            )),
            new TableSpec("TaiKhoan", false, List.of("Email"), List.of("Email"), List.of(
                    col("Email", ColType.VARCHAR),
                    col("MatKhau", ColType.VARCHAR),
                    col("MaVaiTro", ColType.VARCHAR),
                    col("TrangThaiKichHoat", ColType.BIT)
            )),
            new TableSpec("NhanSu", true, List.of("MaNS"), List.of("MaNS"), List.of(
                    col("MaNS", ColType.VARCHAR),
                    col("HoTen", ColType.NVARCHAR),
                    col("Email", ColType.VARCHAR)
            )),
            new TableSpec("GiangVien", true, List.of("MaNS"), List.of("MaNS"), List.of(
                    col("MaNS", ColType.VARCHAR),
                    col("HocHam", ColType.NVARCHAR),
                    col("HocVi", ColType.NVARCHAR),
                    col("MaBoMon", ColType.VARCHAR)
            )),
            new TableSpec("MonHoc", true, List.of("MaMon"), List.of("MaMon"), List.of(
                    col("MaMon", ColType.VARCHAR),
                    col("TenMon", ColType.NVARCHAR),
                    col("SoTinChi", ColType.INT),
                    col("TinChiLT", ColType.INT),
                    col("TinChiTH", ColType.INT),
                    col("TrongSoQT", ColType.FLOAT),
                    col("TrongSoGK", ColType.FLOAT),
                    col("TrongSoCK", ColType.FLOAT),
                    col("TinhVaoGPA", ColType.BIT),
                    col("MaBoMon", ColType.VARCHAR)
            )),
            new TableSpec("DieuKienMonHoc", true, List.of("MaMon", "MaMonTienQuyet"), List.of("MaMon", "MaMonTienQuyet"), List.of(
                    col("MaMon", ColType.VARCHAR),
                    col("MaMonTienQuyet", ColType.VARCHAR)
            )),
            new TableSpec("ChuongTrinhDaoTao", true, List.of("MaNganh", "MaKhoaHoc", "MaMon"), List.of("MaNganh", "MaKhoaHoc", "HocKyChuan", "MaMon"), List.of(
                    col("MaNganh", ColType.VARCHAR),
                    col("MaKhoaHoc", ColType.VARCHAR),
                    col("MaMon", ColType.VARCHAR),
                    col("KhoiKienThuc", ColType.NVARCHAR),
                    col("LoaiHocPhan", ColType.NVARCHAR),
                    col("HocKyChuan", ColType.INT)
            )),
            new TableSpec("DinhMucCTDT", true, List.of("MaNganh", "MaKhoaHoc", "KhoiKienThuc"), List.of("MaNganh", "MaKhoaHoc", "KhoiKienThuc"), List.of(
                    col("MaNganh", ColType.VARCHAR),
                    col("MaKhoaHoc", ColType.VARCHAR),
                    col("KhoiKienThuc", ColType.NVARCHAR),
                    col("TinChiTuChonToiThieu", ColType.INT)
            )),
            new TableSpec("LopHanhChinh", true, List.of("MaLopHC"), List.of("MaLopHC"), List.of(
                    col("MaLopHC", ColType.VARCHAR),
                    col("TenLopHC", ColType.NVARCHAR),
                    col("MaNganh", ColType.VARCHAR),
                    col("MaKhoaHoc", ColType.VARCHAR),
                    col("MaCovan", ColType.VARCHAR)
            )),
            new TableSpec("SinhVien", false, List.of("MaSV"), List.of("MaSV"), List.of(
                    col("MaSV", ColType.VARCHAR),
                    col("HoTen", ColType.NVARCHAR),
                    col("NgaySinh", ColType.DATE),
                    col("GioiTinh", ColType.NVARCHAR),
                    col("Email", ColType.VARCHAR),
                    col("TrangThaiHienTai", ColType.NVARCHAR),
                    col("MaLopHC", ColType.VARCHAR)
            )),
            new TableSpec("LopHocPhan", true, List.of("MaLHP"), List.of("MaHK", "MaLHP"), List.of(
                    col("MaLHP", ColType.VARCHAR),
                    col("MaMon", ColType.VARCHAR),
                    col("MaGV", ColType.VARCHAR),
                    col("MaHK", ColType.VARCHAR),
                    col("SiSoToiDa", ColType.INT),
                    col("TrangThaiLop", ColType.NVARCHAR)
            )),
            new TableSpec("LichGiangDay", true, List.of("MaLHP", "ThuTrongTuan", "TietBatDau"), List.of("MaLHP", "ThuTrongTuan", "TietBatDau"), List.of(
                    col("MaLHP", ColType.VARCHAR),
                    col("ThuTrongTuan", ColType.INT),
                    col("TietBatDau", ColType.INT),
                    col("TietKetThuc", ColType.INT),
                    col("PhongHoc", ColType.VARCHAR)
            )),
            new TableSpec("DangKyHocPhan", false, List.of("MaSV", "MaLHP"), List.of("MaLHP", "MaSV"), List.of(
                    col("MaSV", ColType.VARCHAR),
                    col("MaLHP", ColType.VARCHAR),
                    col("NgayDangKy", ColType.DATETIME),
                    col("TrangThaiDangKy", ColType.NVARCHAR),
                    col("LyDoCamThi", ColType.NVARCHAR)
            )),
            new TableSpec("KetQuaHocTap", false, List.of("MaSV", "MaLHP"), List.of("MaLHP", "MaSV"), List.of(
                    col("MaSV", ColType.VARCHAR),
                    col("MaLHP", ColType.VARCHAR),
                    col("DiemQuaTrinh", ColType.FLOAT),
                    col("DiemGiuaKy", ColType.FLOAT),
                    col("DiemCuoiKy", ColType.FLOAT)
            )),
            new TableSpec("QuyetDinhHocVu", false, List.of("MaQuyetDinh"), List.of("MaQuyetDinh"), List.of(
                    col("MaQuyetDinh", ColType.VARCHAR),
                    col("MaSV", ColType.VARCHAR),
                    col("LoaiQuyetDinh", ColType.NVARCHAR),
                    col("NgayHieuLuc", ColType.DATE),
                    col("LyDo", ColType.NVARCHAR)
            )),
            new TableSpec("NhatKyHeThong", false,
                    List.of("ThoiGian", "NguoiThucHien", "HanhDong", "DoiTuong", "MaBanGhi"),
                    List.of("MaNhatKy"),
                    List.of(
                            col("ThoiGian", ColType.DATETIME),
                            col("NguoiThucHien", ColType.VARCHAR),
                            col("HanhDong", ColType.VARCHAR),
                            col("DoiTuong", ColType.VARCHAR),
                            col("MaBanGhi", ColType.VARCHAR),
                            col("GiaTriCu", ColType.NVARCHAR),
                            col("GiaTriMoi", ColType.NVARCHAR),
                            col("LyDo", ColType.NVARCHAR)
                    ))
    );

    private static final Map<String, TableSpec> TABLE_BY_NAME = TABLES.stream()
            .collect(Collectors.toMap(t -> t.name().toLowerCase(Locale.ROOT), t -> t, (a, b) -> a, LinkedHashMap::new));

    private static ColumnSpec col(String name, ColType type) {
        return new ColumnSpec(name, type);
    }

    static TableSpec specFor(String tableName) {
        TableSpec spec = TABLE_BY_NAME.get(tableName.toLowerCase(Locale.ROOT));
        if (spec == null) {
            throw new IllegalArgumentException("Bảng không nằm trong danh sách quản lý: " + tableName);
        }
        return spec;
    }

    /**
     * Đọc toàn bộ 21 bảng từ SQL Server theo thứ tự cột và ORDER BY cố định.
     */
    static Map<String, List<Map<String, String>>> readAllTables(JdbcTemplate jdbcTemplate) {
        Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();
        for (TableSpec spec : TABLES) {
            String cols = String.join(", ", spec.columnNames());
            String orderBy = String.join(", ", spec.orderByColumns());
            String sql = "SELECT " + cols + " FROM dbo." + spec.name() + " ORDER BY " + orderBy;
            List<Map<String, String>> rows = jdbcTemplate.query(sql, (rs, rowNum) -> {
                Map<String, String> row = new LinkedHashMap<>();
                for (ColumnSpec colSpec : spec.columns()) {
                    Object raw = rs.getObject(colSpec.name());
                    row.put(colSpec.name(), normalizeJdbcValue(raw, colSpec.type()));
                }
                return row;
            });
            result.put(spec.name(), rows);
        }
        return result;
    }

    /**
     * Phân tích dữ liệu INSERT trong file seed T-SQL cho toàn bộ 21 bảng.
     */
    static Map<String, List<Map<String, String>>> parseSeedSql(String sqlContent) {
        String stripped = stripSqlComments(sqlContent);
        Map<String, String> vars = extractDeclareVariables(stripped);

        Map<String, List<Map<String, String>>> data = new LinkedHashMap<>();
        for (TableSpec spec : TABLES) {
            data.put(spec.name(), new ArrayList<>());
        }

        List<String> statements = splitStatements(stripped);
        // Hai pass để đảm bảo KhoaNhapHoc có dữ liệu trước khi bung CROSS JOIN (dù thứ tự thực tế đã đứng trước)
        List<String> crossJoinStatements = new ArrayList<>();

        for (String stmt : statements) {
            String trimmed = stmt.trim();
            if (!startsWithInsertInto(trimmed)) {
                continue;
            }
            ParsedInsertHeader header = parseInsertHeader(trimmed);
            TableSpec spec = TABLE_BY_NAME.get(header.tableName().toLowerCase(Locale.ROOT));
            if (spec == null) {
                continue;
            }
            String body = trimmed.substring(header.afterColumnsPos()).trim();
            if (startsWithKeyword(body, "VALUES")) {
                String valuesPart = body.substring("VALUES".length()).trim();
                List<List<String>> tuples = parseTuples(valuesPart);
                for (List<String> tuple : tuples) {
                    data.get(spec.name()).add(mapTupleToRow(spec, header.columns(), tuple, vars));
                }
            } else if (startsWithKeyword(body, "SELECT")) {
                crossJoinStatements.add(trimmed);
            }
        }

        List<Map<String, String>> khoaHocRows = data.get("KhoaNhapHoc");
        for (String stmt : crossJoinStatements) {
            ParsedInsertHeader header = parseInsertHeader(stmt);
            TableSpec spec = specFor(header.tableName());
            String selectPart = stmt.substring(header.afterColumnsPos()).trim();
            data.get(spec.name()).addAll(parseCrossJoinInsert(spec, header.columns(), selectPart, khoaHocRows, vars));
        }

        return data;
    }

    static List<TableDiff> computeDiffs(
            Map<String, List<Map<String, String>>> dbData,
            Map<String, List<Map<String, String>>> sqlData
    ) {
        List<TableDiff> diffs = new ArrayList<>();
        for (TableSpec spec : TABLES) {
            List<Map<String, String>> dbRows = dbData.getOrDefault(spec.name(), List.of());
            List<Map<String, String>> sqlRows = sqlData.getOrDefault(spec.name(), List.of());

            Map<String, Map<String, String>> dbByKey = indexByPk(spec, dbRows);
            Map<String, Map<String, String>> sqlByKey = indexByPk(spec, sqlRows);

            List<Map<String, String>> added = new ArrayList<>();
            List<Map<String, String>> removed = new ArrayList<>();
            List<RowDiff> modified = new ArrayList<>();

            for (Map.Entry<String, Map<String, String>> entry : dbByKey.entrySet()) {
                String key = entry.getKey();
                Map<String, String> dbRow = entry.getValue();
                Map<String, String> sqlRow = sqlByKey.get(key);
                if (sqlRow == null) {
                    added.add(dbRow);
                } else {
                    List<String> changedCols = new ArrayList<>();
                    for (ColumnSpec colSpec : spec.columns()) {
                        if (!Objects.equals(dbRow.get(colSpec.name()), sqlRow.get(colSpec.name()))) {
                            changedCols.add(colSpec.name());
                        }
                    }
                    if (!changedCols.isEmpty()) {
                        modified.add(new RowDiff(key, dbRow, sqlRow, changedCols));
                    }
                }
            }

            for (Map.Entry<String, Map<String, String>> entry : sqlByKey.entrySet()) {
                if (!dbByKey.containsKey(entry.getKey())) {
                    removed.add(entry.getValue());
                }
            }

            diffs.add(new TableDiff(spec, dbRows.size(), sqlRows.size(), added, removed, modified));
        }
        return diffs;
    }

    static String renderDiffReportMarkdown(
            List<TableDiff> diffs,
            boolean dryRun,
            boolean fileUpdated,
            String seedFileName,
            String backupFileName
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Báo cáo đối soát Database vs `").append(seedFileName).append("`\n\n");
        sb.append("- **Thời điểm chạy:** ").append(LocalDateTime.now().format(DATETIME_SEC_FMT)).append('\n');
        sb.append("- **Chế độ:** ").append(dryRun ? "Dry-run (chỉ đối soát, không ghi file)" : "Đồng bộ tự động (cập nhật các bảng được phép khi có sai khác)").append('\n');
        if (fileUpdated) {
            sb.append("- **Trạng thái file mẫu:** Đã đồng bộ các bảng lệch (bản gốc sao lưu tại `").append(backupFileName).append("`).\n\n");
        } else {
            sb.append("- **Trạng thái file mẫu:** Không có thay đổi nào được ghi xuống file.\n\n");
        }

        sb.append("## 1. Tổng hợp 21 bảng\n\n");
        sb.append("| Bảng | Quyền đồng bộ | DB (dòng) | SQL mẫu (dòng) | Thêm | Sửa | Xóa | Trạng thái |\n");
        sb.append("| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :--- |\n");

        for (TableDiff d : diffs) {
            String syncLabel = d.spec().syncable() ? "Tự động đồng bộ" : "Chỉ báo cáo";
            String status = d.hasDiff()
                    ? (d.spec().syncable() ? (fileUpdated ? "Đã đồng bộ" : "Lệch") : "Lệch (giữ nguyên SQL)")
                    : "Khớp";
            sb.append("| `").append(d.spec().name()).append("` | ")
                    .append(syncLabel).append(" | ")
                    .append(d.dbCount()).append(" | ")
                    .append(d.sqlCount()).append(" | ")
                    .append(d.addedRows().size()).append(" | ")
                    .append(d.modifiedRows().size()).append(" | ")
                    .append(d.removedRows().size()).append(" | ")
                    .append(status).append(" |\n");
        }

        List<TableDiff> changed = diffs.stream().filter(d -> d.hasDiff()).toList();
        sb.append("\n## 2. Chi tiết sai khác\n\n");
        if (changed.isEmpty()) {
            sb.append("Toàn bộ 21 bảng giữa SQL Server và file SQL mẫu đều khớp nhau.\n");
            return sb.toString();
        }

        for (TableDiff d : changed) {
            sb.append("### `").append(d.spec().name()).append("`");
            if (!d.spec().syncable()) {
                sb.append(" *(Chỉ báo cáo, không tự ghi đè)*");
            }
            sb.append("\n\n");

            if (!d.addedRows().isEmpty()) {
                sb.append("**Dòng mới có trong DB (chưa có trong SQL mẫu):** ").append(d.addedRows().size()).append("\n\n");
                for (Map<String, String> row : d.addedRows()) {
                    sb.append("- `+` `").append(pkSummary(d.spec(), row)).append("`: ").append(rowSummary(d.spec(), row)).append('\n');
                }
                sb.append('\n');
            }
            if (!d.modifiedRows().isEmpty()) {
                sb.append("**Dòng bị sửa đổi so với SQL mẫu:** ").append(d.modifiedRows().size()).append("\n\n");
                for (RowDiff rd : d.modifiedRows()) {
                    String changes = rd.changedCols().stream()
                            .map(c -> "`" + c + "`: `" + displayVal(rd.sqlRow().get(c)) + "` -> `" + displayVal(rd.dbRow().get(c)) + "`")
                            .collect(Collectors.joining("; "));
                    sb.append("- `~` `").append(rd.key()).append("`: ").append(changes).append('\n');
                }
                sb.append('\n');
            }
            if (!d.removedRows().isEmpty()) {
                sb.append("**Dòng có trong SQL mẫu nhưng không còn trong DB:** ").append(d.removedRows().size()).append("\n\n");
                for (Map<String, String> row : d.removedRows()) {
                    sb.append("- `-` `").append(pkSummary(d.spec(), row)).append("`: ").append(rowSummary(d.spec(), row)).append('\n');
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    /**
     * Chỉ thay thế phần nội dung bên trong cặp marker {@code -- <SYNC:Table:START>} ... {@code -- <SYNC:Table:END>}
     * đối với các bảng syncable có sai khác.
     */
    static String applyUpdatesToSeedSql(
            String originalSql,
            List<TableDiff> diffs,
            Map<String, List<Map<String, String>>> dbData
    ) {
        String newline = originalSql.contains("\r\n") ? "\r\n" : "\n";
        String updated = originalSql;
        List<Map<String, String>> khoaHocRows = dbData.getOrDefault("KhoaNhapHoc", List.of());

        for (TableDiff diff : diffs) {
            if (!diff.spec().syncable() || !diff.hasDiff()) {
                continue;
            }
            String table = diff.spec().name();
            String startMarker = "-- <SYNC:" + table + ":START>";
            String endMarker = "-- <SYNC:" + table + ":END>";

            int startIdx = updated.indexOf(startMarker);
            int endIdx = updated.indexOf(endMarker);
            if (startIdx < 0 || endIdx < 0 || endIdx <= startIdx) {
                throw new IllegalStateException("Không tìm thấy cặp marker hợp lệ cho bảng " + table);
            }

            int afterStartLine = startIdx + startMarker.length();
            if (updated.startsWith("\r\n", afterStartLine)) {
                afterStartLine += 2;
            } else if (updated.startsWith("\n", afterStartLine)) {
                afterStartLine += 1;
            }

            String renderedBlock = renderInsertBlock(diff.spec(), dbData.getOrDefault(table, List.of()), khoaHocRows, newline);
            updated = updated.substring(0, afterStartLine) + renderedBlock + newline + updated.substring(endIdx);
        }
        return updated;
    }

    static String renderInsertBlock(
            TableSpec spec,
            List<Map<String, String>> rows,
            List<Map<String, String>> khoaHocRows,
            String newline
    ) {
        if ("ChuongTrinhDaoTao".equals(spec.name())) {
            String crossJoin = tryRenderChuongTrinhCrossJoin(rows, khoaHocRows, newline);
            if (crossJoin != null) {
                return crossJoin;
            }
        } else if ("DinhMucCTDT".equals(spec.name())) {
            String crossJoin = tryRenderDinhMucCrossJoin(rows, khoaHocRows, newline);
            if (crossJoin != null) {
                return crossJoin;
            }
        }

        if (rows.isEmpty()) {
            return "-- (Bảng " + spec.name() + " hiện có 0 dòng trong DB)";
        }

        List<Map<String, String>> sortedRows = new ArrayList<>(rows);
        sortedRows.sort(rowComparator(spec));

        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO dbo.").append(spec.name())
                .append(" (").append(String.join(", ", spec.columnNames())).append(") VALUES")
                .append(newline);

        for (int i = 0; i < sortedRows.size(); i++) {
            Map<String, String> row = sortedRows.get(i);
            sb.append('(');
            for (int c = 0; c < spec.columns().size(); c++) {
                ColumnSpec colSpec = spec.columns().get(c);
                if (c > 0) {
                    sb.append(", ");
                }
                sb.append(formatSqlLiteral(row.get(colSpec.name()), colSpec.type()));
            }
            sb.append(')');
            sb.append(i == sortedRows.size() - 1 ? ";" : ",");
            if (i < sortedRows.size() - 1) {
                sb.append(newline);
            }
        }
        return sb.toString();
    }

    private static String tryRenderChuongTrinhCrossJoin(
            List<Map<String, String>> rows,
            List<Map<String, String>> khoaHocRows,
            String newline
    ) {
        if (rows.isEmpty() || khoaHocRows.isEmpty()) {
            return null;
        }
        Set<String> nganhs = rows.stream().map(r -> r.get("MaNganh")).collect(Collectors.toCollection(LinkedHashSet::new));
        if (nganhs.size() != 1) {
            return null;
        }
        String maNganh = nganhs.iterator().next();
        Set<String> expectedKhoaHoc = khoaHocRows.stream()
                .map(r -> r.get("MaKhoaHoc"))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<String, Set<List<String>>> perCohortSignatures = new HashMap<>();
        Map<String, List<Map<String, String>>> perCohortRows = new HashMap<>();
        for (Map<String, String> r : rows) {
            String kh = r.get("MaKhoaHoc");
            perCohortRows.computeIfAbsent(kh, k -> new ArrayList<>()).add(r);
            perCohortSignatures.computeIfAbsent(kh, k -> new LinkedHashSet<>()).add(List.of(
                    r.get("MaMon"),
                    r.get("KhoiKienThuc"),
                    r.get("LoaiHocPhan"),
                    r.get("HocKyChuan")
            ));
        }

        if (!perCohortSignatures.keySet().equals(expectedKhoaHoc)) {
            return null;
        }
        Set<List<String>> baseline = perCohortSignatures.values().iterator().next();
        for (Set<List<String>> sig : perCohortSignatures.values()) {
            if (!sig.equals(baseline)) {
                return null;
            }
        }

        String firstCohort = expectedKhoaHoc.iterator().next();
        List<Map<String, String>> templateRows = new ArrayList<>(perCohortRows.get(firstCohort));
        templateRows.sort(Comparator
                .comparingInt((Map<String, String> r) -> Integer.parseInt(r.get("HocKyChuan")))
                .thenComparing(r -> r.get("MaMon")));

        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO dbo.ChuongTrinhDaoTao (MaNganh, MaKhoaHoc, MaMon, KhoiKienThuc, LoaiHocPhan, HocKyChuan)").append(newline);
        sb.append("SELECT").append(newline);
        sb.append("    ").append(formatSqlLiteral(maNganh, ColType.VARCHAR)).append(',').append(newline);
        sb.append("    K.MaKhoaHoc,").append(newline);
        sb.append("    M.MaMon,").append(newline);
        sb.append("    M.KhoiKienThuc,").append(newline);
        sb.append("    M.LoaiHocPhan,").append(newline);
        sb.append("    M.HocKyChuan").append(newline);
        sb.append("FROM dbo.KhoaNhapHoc K").append(newline);
        sb.append("CROSS JOIN (").append(newline);
        sb.append("    VALUES").append(newline);

        Integer currentHk = null;
        for (int i = 0; i < templateRows.size(); i++) {
            Map<String, String> r = templateRows.get(i);
            int hk = Integer.parseInt(r.get("HocKyChuan"));
            if (!Objects.equals(currentHk, hk)) {
                currentHk = hk;
                sb.append("    -- HK").append(hk).append(newline);
            }
            sb.append("    (")
                    .append(formatSqlLiteral(r.get("MaMon"), ColType.VARCHAR)).append(", ")
                    .append(formatSqlLiteral(r.get("KhoiKienThuc"), ColType.NVARCHAR)).append(", ")
                    .append(formatSqlLiteral(r.get("LoaiHocPhan"), ColType.NVARCHAR)).append(", ")
                    .append(r.get("HocKyChuan"))
                    .append(')');
            if (i < templateRows.size() - 1) {
                sb.append(',');
            }
            sb.append(newline);
        }
        sb.append(") M(MaMon, KhoiKienThuc, LoaiHocPhan, HocKyChuan);");
        return sb.toString();
    }

    private static String tryRenderDinhMucCrossJoin(
            List<Map<String, String>> rows,
            List<Map<String, String>> khoaHocRows,
            String newline
    ) {
        if (rows.isEmpty() || khoaHocRows.isEmpty()) {
            return null;
        }
        Set<String> nganhs = rows.stream().map(r -> r.get("MaNganh")).collect(Collectors.toCollection(LinkedHashSet::new));
        if (nganhs.size() != 1) {
            return null;
        }
        String maNganh = nganhs.iterator().next();
        Set<String> expectedKhoaHoc = khoaHocRows.stream()
                .map(r -> r.get("MaKhoaHoc"))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<String, Set<List<String>>> perCohortSignatures = new HashMap<>();
        Map<String, List<Map<String, String>>> perCohortRows = new HashMap<>();
        for (Map<String, String> r : rows) {
            String kh = r.get("MaKhoaHoc");
            perCohortRows.computeIfAbsent(kh, k -> new ArrayList<>()).add(r);
            perCohortSignatures.computeIfAbsent(kh, k -> new LinkedHashSet<>()).add(List.of(
                    r.get("KhoiKienThuc"),
                    r.get("TinChiTuChonToiThieu")
            ));
        }

        if (!perCohortSignatures.keySet().equals(expectedKhoaHoc)) {
            return null;
        }
        Set<List<String>> baseline = perCohortSignatures.values().iterator().next();
        for (Set<List<String>> sig : perCohortSignatures.values()) {
            if (!sig.equals(baseline)) {
                return null;
            }
        }

        List<String> khoiOrder = List.of("Đại cương", "Cơ sở ngành", "Chuyên ngành");
        String firstCohort = expectedKhoaHoc.iterator().next();
        List<Map<String, String>> templateRows = new ArrayList<>(perCohortRows.get(firstCohort));
        templateRows.sort(Comparator.comparingInt((Map<String, String> r) -> {
            int idx = khoiOrder.indexOf(r.get("KhoiKienThuc"));
            return idx >= 0 ? idx : 99;
        }).thenComparing(r -> r.get("KhoiKienThuc")));

        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO dbo.DinhMucCTDT (MaNganh, MaKhoaHoc, KhoiKienThuc, TinChiTuChonToiThieu)").append(newline);
        sb.append("SELECT").append(newline);
        sb.append("    ").append(formatSqlLiteral(maNganh, ColType.VARCHAR)).append(',').append(newline);
        sb.append("    K.MaKhoaHoc,").append(newline);
        sb.append("    D.KhoiKienThuc,").append(newline);
        sb.append("    D.TinChiTuChonToiThieu").append(newline);
        sb.append("FROM dbo.KhoaNhapHoc K").append(newline);
        sb.append("CROSS JOIN (").append(newline);
        sb.append("    VALUES").append(newline);
        for (int i = 0; i < templateRows.size(); i++) {
            Map<String, String> r = templateRows.get(i);
            sb.append("    (")
                    .append(formatSqlLiteral(r.get("KhoiKienThuc"), ColType.NVARCHAR)).append(", ")
                    .append(r.get("TinChiTuChonToiThieu"))
                    .append(')');
            if (i < templateRows.size() - 1) {
                sb.append(',');
            }
            sb.append(newline);
        }
        sb.append(") D(KhoiKienThuc, TinChiTuChonToiThieu);");
        return sb.toString();
    }

    private static Comparator<Map<String, String>> rowComparator(TableSpec spec) {
        return (a, b) -> {
            for (String colName : spec.orderByColumns()) {
                ColumnSpec colSpec = spec.column(colName);
                String va = a.get(colName);
                String vb = b.get(colName);
                if (Objects.equals(va, vb)) {
                    continue;
                }
                if (va == null) {
                    return -1;
                }
                if (vb == null) {
                    return 1;
                }
                int cmp;
                if (colSpec.type() == ColType.INT) {
                    cmp = Integer.compare(Integer.parseInt(va), Integer.parseInt(vb));
                } else {
                    cmp = va.compareTo(vb);
                }
                if (cmp != 0) {
                    return cmp;
                }
            }
            return 0;
        };
    }

    private static String formatSqlLiteral(String value, ColType type) {
        if (value == null) {
            return "NULL";
        }
        return switch (type) {
            case INT, BIT, FLOAT -> value;
            case VARCHAR, DATE, DATETIME -> "'" + value.replace("'", "''") + "'";
            case NVARCHAR -> "N'" + value.replace("'", "''") + "'";
        };
    }

    private static Map<String, Map<String, String>> indexByPk(TableSpec spec, List<Map<String, String>> rows) {
        Map<String, Map<String, String>> indexed = new LinkedHashMap<>();
        Map<String, Integer> dupCounts = new HashMap<>();
        for (Map<String, String> row : rows) {
            String baseKey = pkSummary(spec, row);
            Integer prev = dupCounts.get(baseKey);
            int count = (prev != null ? prev : 0) + 1;
            dupCounts.put(baseKey, count);
            String finalKey = count == 1 ? baseKey : baseKey + "#" + count;
            indexed.put(finalKey, row);
        }
        return indexed;
    }

    private static String pkSummary(TableSpec spec, Map<String, String> row) {
        return spec.pkColumns().stream()
                .map(c -> displayVal(row.get(c)))
                .collect(Collectors.joining(" | "));
    }

    private static String rowSummary(TableSpec spec, Map<String, String> row) {
        return spec.columns().stream()
                .map(c -> c.name() + "=" + displayVal(row.get(c.name())))
                .collect(Collectors.joining(", "));
    }

    private static String displayVal(String val) {
        return val == null ? "NULL" : val;
    }

    // -------------------------------------------------------------------------
    // T-SQL comment stripping, statement splitting, variable & tuple parsing
    // -------------------------------------------------------------------------

    static String stripSqlComments(String sql) {
        StringBuilder out = new StringBuilder(sql.length());
        int n = sql.length();
        boolean inString = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = 0; i < n; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < n ? sql.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                    out.append('\n');
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    out.append(' ');
                    i++;
                } else if (c == '\n') {
                    out.append('\n');
                }
                continue;
            }
            if (inString) {
                out.append(c);
                if (c == '\'') {
                    if (next == '\'') {
                        out.append(next);
                        i++;
                    } else {
                        inString = false;
                    }
                }
                continue;
            }
            if (c == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }
            if (c == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }
            if (c == '\'') {
                inString = true;
            }
            out.append(c);
        }
        return out.toString();
    }

    private static Map<String, String> extractDeclareVariables(String sql) {
        Map<String, String> vars = new HashMap<>();
        Matcher m = DECLARE_VAR_PATTERN.matcher(sql);
        while (m.find()) {
            vars.put(m.group(1), m.group(2).replace("''", "'"));
        }
        return vars;
    }

    private static List<String> splitStatements(String sql) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inString = false;
        int n = sql.length();

        for (int i = 0; i < n; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < n ? sql.charAt(i + 1) : '\0';
            if (inString) {
                current.append(c);
                if (c == '\'') {
                    if (next == '\'') {
                        current.append(next);
                        i++;
                    } else {
                        inString = false;
                    }
                }
                continue;
            }
            if (c == '\'') {
                inString = true;
                current.append(c);
                continue;
            }
            if (c == ';') {
                statements.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }
        if (!current.toString().isBlank()) {
            statements.add(current.toString());
        }
        return statements;
    }

    private static boolean startsWithInsertInto(String stmt) {
        return stmt.matches("(?is)^INSERT\\s+INTO\\s+(?:dbo\\.)?[A-Za-z0-9_]+\\s*\\(.*");
    }

    private static boolean startsWithKeyword(String text, String keyword) {
        return text.length() >= keyword.length()
                && text.substring(0, keyword.length()).equalsIgnoreCase(keyword)
                && (text.length() == keyword.length() || !Character.isLetterOrDigit(text.charAt(keyword.length())));
    }

    private record ParsedInsertHeader(String tableName, List<String> columns, int afterColumnsPos) {
    }

    private static ParsedInsertHeader parseInsertHeader(String stmt) {
        Matcher m = Pattern.compile("(?is)^INSERT\\s+INTO\\s+(?:dbo\\.)?([A-Za-z0-9_]+)\\s*\\(").matcher(stmt);
        if (!m.find()) {
            throw new IllegalArgumentException("Không thể phân tích tiêu đề INSERT: " + stmt);
        }
        String tableName = m.group(1);
        int openParen = m.end() - 1;
        int closeParen = findMatchingParen(stmt, openParen);
        String colsRaw = stmt.substring(openParen + 1, closeParen);
        List<String> cols = new ArrayList<>();
        for (String part : colsRaw.split(",")) {
            cols.add(part.trim());
        }
        return new ParsedInsertHeader(tableName, cols, closeParen + 1);
    }

    private static List<Map<String, String>> parseCrossJoinInsert(
            TableSpec spec,
            List<String> insertCols,
            String selectPart,
            List<Map<String, String>> khoaHocRows,
            Map<String, String> vars
    ) {
        Matcher m = Pattern.compile(
                "(?is)^SELECT\\s+(.+?)\\s+FROM\\s+(?:dbo\\.)?KhoaNhapHoc\\s+([A-Za-z0-9_]+)\\s+CROSS\\s+JOIN\\s*\\("
        ).matcher(selectPart);
        if (!m.find()) {
            throw new IllegalArgumentException("Không hỗ trợ dạng SELECT INSERT cho bảng " + spec.name());
        }

        List<String> selectExprs = splitTopLevelCommas(m.group(1));
        String khoaAlias = m.group(2);
        int openCrossParen = m.end() - 1;
        int closeCrossParen = findMatchingParen(selectPart, openCrossParen);
        String innerValues = selectPart.substring(openCrossParen + 1, closeCrossParen).trim();
        if (!startsWithKeyword(innerValues, "VALUES")) {
            throw new IllegalArgumentException("CROSS JOIN không bắt đầu bằng VALUES cho bảng " + spec.name());
        }
        List<List<String>> tuples = parseTuples(innerValues.substring("VALUES".length()).trim());

        String afterCross = selectPart.substring(closeCrossParen + 1).trim();
        Matcher aliasColsMatcher = Pattern.compile("(?is)^([A-Za-z0-9_]+)\\s*\\(([^)]+)\\)").matcher(afterCross);
        if (!aliasColsMatcher.find()) {
            throw new IllegalArgumentException("Thiếu bí danh cột sau CROSS JOIN cho bảng " + spec.name());
        }
        String tupleAlias = aliasColsMatcher.group(1);
        List<String> tupleCols = new ArrayList<>();
        for (String c : aliasColsMatcher.group(2).split(",")) {
            tupleCols.add(c.trim());
        }

        List<Map<String, String>> expanded = new ArrayList<>();
        for (Map<String, String> khRow : khoaHocRows) {
            for (List<String> tuple : tuples) {
                List<String> resolvedTokens = new ArrayList<>();
                for (String expr : selectExprs) {
                    String e = expr.trim();
                    if (e.toLowerCase(Locale.ROOT).startsWith((khoaAlias + ".").toLowerCase(Locale.ROOT))) {
                        String refCol = e.substring(khoaAlias.length() + 1).trim();
                        String val = khRow.get(refCol);
                        resolvedTokens.add(val == null ? "NULL" : "'" + val.replace("'", "''") + "'");
                    } else if (e.toLowerCase(Locale.ROOT).startsWith((tupleAlias + ".").toLowerCase(Locale.ROOT))) {
                        String refCol = e.substring(tupleAlias.length() + 1).trim();
                        int idx = -1;
                        for (int k = 0; k < tupleCols.size(); k++) {
                            if (tupleCols.get(k).equalsIgnoreCase(refCol)) {
                                idx = k;
                                break;
                            }
                        }
                        if (idx < 0) {
                            throw new IllegalArgumentException("Không tìm thấy cột " + refCol + " trong CROSS JOIN " + spec.name());
                        }
                        resolvedTokens.add(tuple.get(idx));
                    } else {
                        resolvedTokens.add(e);
                    }
                }
                expanded.add(mapTupleToRow(spec, insertCols, resolvedTokens, vars));
            }
        }
        return expanded;
    }

    private static List<String> splitTopLevelCommas(String exprList) {
        List<String> parts = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inString = false;
        int depth = 0;
        for (int i = 0; i < exprList.length(); i++) {
            char c = exprList.charAt(i);
            char next = i + 1 < exprList.length() ? exprList.charAt(i + 1) : '\0';
            if (inString) {
                cur.append(c);
                if (c == '\'') {
                    if (next == '\'') {
                        cur.append(next);
                        i++;
                    } else {
                        inString = false;
                    }
                }
                continue;
            }
            if (c == '\'') {
                inString = true;
                cur.append(c);
            } else if (c == '(') {
                depth++;
                cur.append(c);
            } else if (c == ')') {
                depth--;
                cur.append(c);
            } else if (c == ',' && depth == 0) {
                parts.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        if (!cur.isEmpty()) {
            parts.add(cur.toString().trim());
        }
        return parts;
    }

    private static List<List<String>> parseTuples(String valuesPart) {
        List<List<String>> tuples = new ArrayList<>();
        int i = 0;
        int n = valuesPart.length();
        while (i < n) {
            char c = valuesPart.charAt(i);
            if (c == '(') {
                int end = findMatchingParen(valuesPart, i);
                String tupleBody = valuesPart.substring(i + 1, end);
                tuples.add(splitTopLevelCommas(tupleBody));
                i = end + 1;
            } else {
                i++;
            }
        }
        return tuples;
    }

    private static int findMatchingParen(String text, int openIndex) {
        boolean inString = false;
        int depth = 0;
        for (int i = openIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            if (inString) {
                if (c == '\'') {
                    if (next == '\'') {
                        i++;
                    } else {
                        inString = false;
                    }
                }
                continue;
            }
            if (c == '\'') {
                inString = true;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        throw new IllegalArgumentException("Dấu ngoặc '(' không khớp tại vị trí " + openIndex);
    }

    private static Map<String, String> mapTupleToRow(
            TableSpec spec,
            List<String> insertCols,
            List<String> tokens,
            Map<String, String> vars
    ) {
        if (insertCols.size() != tokens.size()) {
            throw new IllegalArgumentException("Số cột (" + insertCols.size() + ") khác số giá trị (" + tokens.size()
                    + ") ở bảng " + spec.name() + ": " + tokens);
        }
        Map<String, String> row = new LinkedHashMap<>();
        for (ColumnSpec colSpec : spec.columns()) {
            row.put(colSpec.name(), null);
        }
        for (int i = 0; i < insertCols.size(); i++) {
            String colName = insertCols.get(i);
            ColumnSpec colSpec = spec.column(colName);
            String token = tokens.get(i).trim();
            row.put(colSpec.name(), parseSqlToken(token, colSpec.type(), vars));
        }
        return row;
    }

    private static String parseSqlToken(String token, ColType type, Map<String, String> vars) {
        if ("NULL".equalsIgnoreCase(token)) {
            return null;
        }
        if (token.startsWith("@")) {
            String varValue = vars.get(token);
            if (varValue == null) {
                throw new IllegalArgumentException("Không tìm thấy biến SQL " + token);
            }
            return normalizeStringValue(varValue, type);
        }
        String unquoted = token;
        if (token.length() >= 3 && (token.charAt(0) == 'N' || token.charAt(0) == 'n') && token.charAt(1) == '\'' && token.endsWith("'")) {
            unquoted = token.substring(2, token.length() - 1).replace("''", "'");
        } else if (token.length() >= 2 && token.startsWith("'") && token.endsWith("'")) {
            unquoted = token.substring(1, token.length() - 1).replace("''", "'");
        }
        return normalizeStringValue(unquoted, type);
    }

    static String normalizeJdbcValue(Object raw, ColType type) {
        if (raw == null) {
            return null;
        }
        return switch (type) {
            case VARCHAR, NVARCHAR -> raw.toString();
            case INT -> String.valueOf(((Number) raw).intValue());
            case FLOAT -> normalizeFloat(((Number) raw).doubleValue());
            case BIT -> {
                if (raw instanceof Boolean b) {
                    yield b ? "1" : "0";
                }
                yield ((Number) raw).intValue() != 0 ? "1" : "0";
            }
            case DATE -> {
                if (raw instanceof Date d) {
                    yield d.toLocalDate().format(DATE_FMT);
                }
                if (raw instanceof LocalDate ld) {
                    yield ld.format(DATE_FMT);
                }
                if (raw instanceof Timestamp ts) {
                    yield ts.toLocalDateTime().toLocalDate().format(DATE_FMT);
                }
                yield LocalDate.parse(raw.toString().substring(0, 10)).format(DATE_FMT);
            }
            case DATETIME -> {
                LocalDateTime ldt;
                if (raw instanceof Timestamp ts) {
                    ldt = ts.toLocalDateTime();
                } else if (raw instanceof LocalDateTime dt) {
                    ldt = dt;
                } else {
                    yield normalizeDatetimeString(raw.toString());
                }
                yield ldt.getNano() == 0 ? ldt.format(DATETIME_SEC_FMT) : ldt.format(DATETIME_MILLIS_FMT);
            }
        };
    }

    private static String normalizeStringValue(String value, ColType type) {
        if (value == null) {
            return null;
        }
        return switch (type) {
            case VARCHAR, NVARCHAR -> value;
            case INT -> String.valueOf(Integer.parseInt(value.trim()));
            case FLOAT -> normalizeFloat(Double.parseDouble(value.trim()));
            case BIT -> {
                String v = value.trim().toLowerCase(Locale.ROOT);
                yield ("1".equals(v) || "true".equals(v)) ? "1" : "0";
            }
            case DATE -> LocalDate.parse(value.trim()).format(DATE_FMT);
            case DATETIME -> normalizeDatetimeString(value.trim());
        };
    }

    private static String normalizeDatetimeString(String raw) {
        String normalized = raw.trim().replace('T', ' ');
        if (normalized.endsWith(".0")) {
            normalized = normalized.substring(0, normalized.length() - 2);
        }
        if (normalized.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d+")) {
            LocalDateTime ldt = LocalDateTime.parse(normalized.replace(' ', 'T'));
            return ldt.getNano() == 0 ? ldt.format(DATETIME_SEC_FMT) : ldt.format(DATETIME_MILLIS_FMT);
        }
        return LocalDateTime.parse(normalized, DATETIME_SEC_FMT).format(DATETIME_SEC_FMT);
    }

    private static String normalizeFloat(double val) {
        BigDecimal bd = BigDecimal.valueOf(val).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
        if (bd.compareTo(BigDecimal.ZERO) == 0) {
            return "0.0";
        }
        if (bd.scale() <= 0) {
            bd = bd.setScale(1, RoundingMode.UNNECESSARY);
        }
        return bd.toPlainString();
    }

    static byte[] utf8Bytes(String content) {
        return content.getBytes(StandardCharsets.UTF_8);
    }
}
