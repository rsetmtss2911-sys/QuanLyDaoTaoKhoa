package com.qldtkhoa.qldtkhoa_app.web;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationExecutionEngine;
import com.qldtkhoa.qldtkhoa_app.config.SecurityConfig;
import com.qldtkhoa.qldtkhoa_app.controller.giangvien.GiangVienCoVanController;
import com.qldtkhoa.qldtkhoa_app.controller.giangvien.GiangVienDashboardController;
import com.qldtkhoa.qldtkhoa_app.controller.giangvien.GiangVienLichDayController;
import com.qldtkhoa.qldtkhoa_app.controller.giangvien.GiangVienLopHocPhanController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienBangDiemController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienDangKyController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienDashboardController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienQuyetDinhController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienThoiKhoaBieuController;
import com.qldtkhoa.qldtkhoa_app.controller.sinhvien.SinhVienTienDoController;
import com.qldtkhoa.qldtkhoa_app.dto.BangDiemSinhVienResponse;
import com.qldtkhoa.qldtkhoa_app.dto.CTDTRow;
import com.qldtkhoa.qldtkhoa_app.dto.CoVanClassRosterView;
import com.qldtkhoa.qldtkhoa_app.dto.CoVanStudentRow;
import com.qldtkhoa.qldtkhoa_app.dto.DangKyDaChonRow;
import com.qldtkhoa.qldtkhoa_app.dto.DangKyItemRow;
import com.qldtkhoa.qldtkhoa_app.dto.DiemRow;
import com.qldtkhoa.qldtkhoa_app.dto.GiangVienDashboardView;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.KhoiProgressRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHanhChinhDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.LopHanhChinhRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanRow;
import com.qldtkhoa.qldtkhoa_app.dto.QuyetDinhRow;
import com.qldtkhoa.qldtkhoa_app.dto.RegisteredCourseTimetableRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDangKyRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDashboardView;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.TermTranscriptSummary;
import com.qldtkhoa.qldtkhoa_app.dto.TienDoHocTapView;
import com.qldtkhoa.qldtkhoa_app.dto.TimetableSlot;
import com.qldtkhoa.qldtkhoa_app.dto.UnscheduledCourseRow;
import com.qldtkhoa.qldtkhoa_app.entity.HocKyNamHoc;
import com.qldtkhoa.qldtkhoa_app.entity.enums.GioiTinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.KhoiKienThuc;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiHocPhan;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiQuyetDinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.security.AppUserPrincipal;
import com.qldtkhoa.qldtkhoa_app.service.ChuongTrinhDaoTaoService;
import com.qldtkhoa.qldtkhoa_app.service.DangKyHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.DashboardService;
import com.qldtkhoa.qldtkhoa_app.service.DiemService;
import com.qldtkhoa.qldtkhoa_app.service.HocKyService;
import com.qldtkhoa.qldtkhoa_app.service.HocLucService;
import com.qldtkhoa.qldtkhoa_app.service.LichGiangDayService;
import com.qldtkhoa.qldtkhoa_app.service.LopHanhChinhService;
import com.qldtkhoa.qldtkhoa_app.service.LopHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhHocVuService;
import com.qldtkhoa.qldtkhoa_app.service.RegistrationRoutingService;
import com.qldtkhoa.qldtkhoa_app.service.SinhVienService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {
        GiangVienDashboardController.class,
        GiangVienLopHocPhanController.class,
        GiangVienLichDayController.class,
        GiangVienCoVanController.class,
        SinhVienDashboardController.class,
        SinhVienDangKyController.class,
        SinhVienThoiKhoaBieuController.class,
        SinhVienBangDiemController.class,
        SinhVienTienDoController.class,
        SinhVienQuyetDinhController.class
})
@Import(SecurityConfig.class)
@EnableConfigurationProperties(AcademicPolicy.class)
class LecturerAndStudentViewsWebMvcTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @MockitoBean
    private DashboardService dashboardService;
    @MockitoBean
    private LopHocPhanService lopHocPhanService;
    @MockitoBean
    private DiemService diemService;
    @MockitoBean
    private HocKyService hocKyService;
    @MockitoBean
    private LichGiangDayService lichGiangDayService;
    @MockitoBean
    private LopHanhChinhService lopHanhChinhService;
    @MockitoBean
    private SinhVienService sinhVienService;
    @MockitoBean
    private HocLucService hocLucService;
    @MockitoBean
    private ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;
    @MockitoBean
    private QuyetDinhHocVuService quyetDinhHocVuService;
    @MockitoBean
    private DangKyHocPhanService dangKyHocPhanService;
    @MockitoBean
    private RegistrationRoutingService registrationRoutingService;

    private AppUserPrincipal lecturerPrincipal() {
        return new AppUserPrincipal("gv01@qldt.edu.vn", "x", "GIANG_VIEN", true, "TS. Nguyễn Văn A", "GV01", null, true);
    }

    private AppUserPrincipal studentPrincipal() {
        return new AppUserPrincipal("sv01@qldt.edu.vn", "x", "SINH_VIEN", true, "Trần Thị Mai", null, "SV01", false);
    }

    private List<TimetableSlot> sampleSlots() {
        return List.of(
                new TimetableSlot(2, 1, 3, "Lập trình OOP", "INT2204_1", "301-G2", "TS. Nguyễn Văn A"),
                new TimetableSlot(4, 6, 8, "Cơ sở dữ liệu", "INT2211_1", "202-G2", "TS. Trần Văn B"),
                new TimetableSlot(6, 11, 13, "Mạng máy tính", "INT2213_1", "105-G2", "ThS. Lê Thị C")
        );
    }

    private List<HocKyOptionRow> sampleHocKyOptions() {
        return List.of(new HocKyOptionRow("HK1_2025", "Học kỳ 1", 2025));
    }

    private HocKyNamHoc sampleHocKyEntity() {
        return new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15));
    }

    private SinhVienDetailView sampleStudentDetail() {
        return new SinhVienDetailView(
                "SV01", "Trần Thị Mai", GioiTinh.NU, LocalDate.of(2005, 8, 15),
                TrangThaiSinhVien.DANG_HOC, "CNTT2023A", "Công nghệ thông tin", "K68", 2023,
                "GV01", "TS. Nguyễn Văn A", "sv01@qldt.edu.vn", true);
    }

    private BangDiemSinhVienResponse sampleTranscriptResponse() {
        BangDiemSinhVienView graded = mock(BangDiemSinhVienView.class);
        when(graded.getMaMon()).thenReturn("INT2204");
        when(graded.getTenMon()).thenReturn("Lập trình OOP");
        when(graded.getSoTinChi()).thenReturn(3);
        when(graded.getDiemQuaTrinh()).thenReturn(8.5);
        when(graded.getDiemGiuaKy()).thenReturn(8.0);
        when(graded.getDiemCuoiKy()).thenReturn(9.0);
        when(graded.getDiemTong()).thenReturn(8.6);
        when(graded.getDiemHe4()).thenReturn(4.0);
        when(graded.getDiemChu()).thenReturn("A");
        when(graded.getKetQuaHocPhan()).thenReturn("Đạt");
        when(graded.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(graded.getTinhVaoGPA()).thenReturn(true);

        BangDiemSinhVienView camThi = mock(BangDiemSinhVienView.class);
        when(camThi.getMaMon()).thenReturn("INT2211");
        when(camThi.getTenMon()).thenReturn("Cơ sở dữ liệu");
        when(camThi.getSoTinChi()).thenReturn(3);
        when(camThi.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.CAM_THI);
        when(camThi.getLyDoCamThi()).thenReturn("Vắng quá 20% số tiết");
        when(camThi.getTinhVaoGPA()).thenReturn(false);

        Map<String, List<BangDiemSinhVienView>> byTerm = new LinkedHashMap<>();
        byTerm.put("Học kỳ 1 - 2025", List.of(graded, camThi));

        Map<String, TermTranscriptSummary> summaries = Map.of(
                "Học kỳ 1 - 2025", new TermTranscriptSummary("Học kỳ 1 - 2025", 6, 3, 2.00)
        );
        return new BangDiemSinhVienResponse(
                byTerm, 45, 3.25, "Giỏi", summaries, true, List.of("Cảnh báo lần 1: có học phần bị cấm thi"));
    }

    private TienDoHocTapView sampleTienDo(Map<String, String> courseStatuses) {
        List<CTDTRow> curriculum = List.of(
                new CTDTRow("CNTT", "Công nghệ thông tin", "K68", "INT2204", "Lập trình OOP", 3, KhoiKienThuc.CO_SO_NGANH, LoaiHocPhan.BAT_BUOC, 3),
                new CTDTRow("CNTT", "Công nghệ thông tin", "K68", "INT2211", "Cơ sở dữ liệu", 3, KhoiKienThuc.CHUYEN_NGANH, LoaiHocPhan.TU_CHON, 4)
        );
        List<KhoiProgressRow> progress = List.of(
                new KhoiProgressRow(KhoiKienThuc.CO_SO_NGANH, 30, 15, 6, 3, 36, 18, 50)
        );
        return new TienDoHocTapView(
                "SV01", "Trần Thị Mai", "Công nghệ thông tin", "K68",
                135, 45, 33, curriculum, Set.of("INT2204"), progress, courseStatuses);
    }

    private String assertCleanHtml(MvcResult result) throws Exception {
        String html = result.getResponse().getContentAsString();
        assertThat(html).doesNotContain("??");
        assertThat(html).doesNotContain("${");
        return html;
    }

    @Test
    @DisplayName("GIANG_VIEN: Render đầy đủ 7 màn hình + alias với dữ liệu không rỗng")
    void lecturerViews_allRenderCleanlyWithPopulatedData() throws Exception {
        AppUserPrincipal gv = lecturerPrincipal();

        List<LopHocPhanRow> sections = List.of(
                new LopHocPhanRow("INT2204_1", "INT2204", "Lập trình OOP", 3, "GV01", "TS. Nguyễn Văn A", "HK1_2025", 50, 40, TrangThaiLop.DA_CHOT_DANH_SACH)
        );
        List<LopHanhChinhRow> classes = List.of(
                new LopHanhChinhRow("CNTT2023A", "K68 CNTT A", "K68", 2023, "CNTT", "Công nghệ thông tin", "GV01", "TS. Nguyễn Văn A", 45)
        );

        when(dashboardService.getGiangVienDashboard("GV01", null)).thenReturn(new GiangVienDashboardView(
                "GV01", "TS. Nguyễn Văn A", "Tiến sĩ", "Khoa học máy tính",
                "HK1_2025", "Học kỳ 1 (2025)", List.of(sampleHocKyEntity()),
                2L, 80L, 6L, 1L, sections, sampleSlots(), classes));

        assertCleanHtml(mockMvc.perform(get("/giang-vien/dashboard").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/dashboard"))
                .andReturn());

        when(hocKyService.findRecentTimetableTermOptionsForStudent(2023)).thenReturn(sampleHocKyOptions());
        when(hocKyService.findRegistrationTermOptionsForStudent(2023)).thenReturn(sampleHocKyOptions());
        when(hocKyService.getCurrentTermOption()).thenReturn(sampleHocKyOptions().get(0));
        when(lopHocPhanService.findByLecturerAndTerm("GV01", "HK1_2025")).thenReturn(sections);

        assertCleanHtml(mockMvc.perform(get("/giang-vien/lop-hoc-phan").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/lop-hoc-phan/list"))
                .andReturn());

        when(lopHocPhanService.getAssignedDetailView("INT2204_1", "GV01")).thenReturn(new LopHocPhanDetailView(
                "INT2204_1", "INT2204", "Lập trình OOP", 3, 2, 1,
                0.2, 0.3, 0.5, "HK1_2025", "Học kỳ 1", 2025,
                "GV01", "TS. Nguyễn Văn A", 50, TrangThaiLop.DA_CHOT_DANH_SACH));
        when(diemService.getGradeSheet("INT2204_1")).thenReturn(List.of(
                new DiemRow("SV01", "Trần Thị Mai", "CNTT2023A", TrangThaiDangKy.HOP_LE, 8.5, 8.0, 9.0, 8.6, 4.0, "A", false, null),
                new DiemRow("SV02", "Lê Văn Bình", "CNTT2023A", TrangThaiDangKy.CAM_THI, 5.0, null, null, null, null, null, true, "Nghỉ quá buổi")
        ));

        assertCleanHtml(mockMvc.perform(get("/giang-vien/lop-hoc-phan/INT2204_1/diem").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/lop-hoc-phan/diem"))
                .andReturn());

        when(hocKyService.findRecentTimetableTermOptions(false)).thenReturn(sampleHocKyOptions());
        when(lichGiangDayService.getLecturerTimetable("GV01", "HK1_2025")).thenReturn(sampleSlots());
        for (String path : List.of("/giang-vien/lich-giang-day", "/giang-vien/thoi-khoa-bieu")) {
            String tkbHtml = assertCleanHtml(mockMvc.perform(get(path).with(user(gv)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("giangvien/thoi-khoa-bieu"))
                    .andReturn());
            assertThat(tkbHtml).contains("Lập trình OOP");
            assertThat(tkbHtml).contains("301-G2");
        }

        when(lopHanhChinhService.findByCoVan("GV01")).thenReturn(classes);
        assertCleanHtml(mockMvc.perform(get("/giang-vien/co-van/lop-hanh-chinh").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/co-van/list"))
                .andReturn());

        CoVanStudentRow normalSv = new CoVanStudentRow(
                "SV01", "Trần Thị Mai", GioiTinh.NU, LocalDate.of(2005, 8, 15),
                "sv01@qldt.edu.vn", TrangThaiSinhVien.DANG_HOC, 3.45, "Giỏi", 45, 0, false, false, List.of());
        CoVanStudentRow riskSv = new CoVanStudentRow(
                "SV02", "Lê Văn Bình", GioiTinh.NAM, LocalDate.of(2005, 2, 10),
                "sv02@qldt.edu.vn", TrangThaiSinhVien.DANG_HOC, null, "Chưa xếp loại", 10, 2, true, true, List.of("Điểm GPA dưới ngưỡng"));
        when(lopHanhChinhService.getAdvisedClassRoster("CNTT2023A", "GV01", false)).thenReturn(new CoVanClassRosterView(
                new LopHanhChinhDetailView("CNTT2023A", "K68 CNTT A", "K68", "Công nghệ thông tin", "GV01", "TS. Nguyễn Văn A"),
                List.of(), List.of(normalSv, riskSv), 1L, 2));

        assertCleanHtml(mockMvc.perform(get("/giang-vien/co-van/lop-hanh-chinh/CNTT2023A").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/co-van/detail"))
                .andReturn());

        BangDiemSinhVienResponse transcript = sampleTranscriptResponse();
        TienDoHocTapView tienDo = sampleTienDo(Map.of("INT2204", "DA_TICH_LUY"));
        when(sinhVienService.getAdvisedStudentDetail("SV01", "GV01")).thenReturn(sampleStudentDetail());
        when(hocLucService.evaluateStudent("SV01")).thenReturn(transcript);
        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV01")).thenReturn(tienDo);
        when(quyetDinhHocVuService.findBySinhVien("SV01")).thenReturn(List.of(
                new QuyetDinhRow("QD_2025_01", "SV01", "Trần Thị Mai", "CNTT2023A", LoaiQuyetDinh.BAO_LUU, LocalDate.of(2025, 9, 1), "Lý do gia đình")
        ));
        when(dangKyHocPhanService.findBySinhVien("SV01")).thenReturn(List.of(
                new SinhVienDangKyRow("INT2204_1", "Lập trình OOP", 3, "HK1_2025", LocalDateTime.of(2025, 8, 25, 9, 0), TrangThaiDangKy.HOP_LE)
        ));

        assertCleanHtml(mockMvc.perform(get("/giang-vien/co-van/sinh-vien/SV01").with(user(gv)))
                .andExpect(status().isOk())
                .andExpect(view().name("giangvien/co-van/sinh-vien-detail"))
                .andReturn());
    }

    @Test
    @DisplayName("SINH_VIEN: Render đầy đủ 6 màn hình + alias với dữ liệu không rỗng (bao gồm timetable-grid và tiến độ CTĐT)")
    void studentViews_allRenderCleanlyWithPopulatedData() throws Exception {
        AppUserPrincipal sv = studentPrincipal();

        List<DangKyDaChonRow> selectedCourses = List.of(
                new DangKyDaChonRow("INT2204_1", "INT2204", "Lập trình OOP", 3, "TS. Nguyễn Văn A", "T2 (1-3) 301-G2", LocalDateTime.of(2025, 8, 25, 9, 30), TrangThaiDangKy.HOP_LE, TrangThaiLop.CHO_MO),
                new DangKyDaChonRow("INT2211_1", "INT2211", "Cơ sở dữ liệu", 3, "TS. Trần Văn B", "T4 (6-8) 202-G2", LocalDateTime.of(2025, 8, 26, 10, 0), TrangThaiDangKy.HOP_LE, TrangThaiLop.DA_CHOT_DANH_SACH)
        );
        List<QuyetDinhRow> decisions = List.of(
                new QuyetDinhRow("QD_2025_01", "SV01", "Trần Thị Mai", "CNTT2023A", LoaiQuyetDinh.TRO_LAI_HOC, LocalDate.of(2025, 9, 1), "Tiếp tục học tập")
        );

        when(dashboardService.getSinhVienDashboard("SV01", null)).thenReturn(new SinhVienDashboardView(
                "SV01", "Trần Thị Mai", "sv01@qldt.edu.vn", "CNTT2023A", "K68 CNTT A",
                "Công nghệ thông tin", "K68", TrangThaiSinhVien.DANG_HOC, "TS. Nguyễn Văn A", "gv01@qldt.edu.vn",
                "HK1_2025", "Học kỳ 1 (2025)", List.of(sampleHocKyEntity()),
                6, 14, 25, 45, 3.25, "Giỏi", selectedCourses, sampleSlots(), decisions));

        assertCleanHtml(mockMvc.perform(get("/sinh-vien/dashboard").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/dashboard"))
                .andReturn());

        when(hocKyService.findRecentTimetableTermOptionsForStudent(2023)).thenReturn(sampleHocKyOptions());
        when(hocKyService.findRegistrationTermOptionsForStudent(2023)).thenReturn(sampleHocKyOptions());
        when(hocKyService.getCurrentTermOption()).thenReturn(sampleHocKyOptions().get(0));
        when(sinhVienService.getDetailView("SV01")).thenReturn(sampleStudentDetail());
        when(dangKyHocPhanService.getAvailableSections("SV01", "HK1_2025")).thenReturn(List.of(
                new DangKyItemRow("INT2204_1", "INT2204", "Lập trình OOP", 3, "TS. Nguyễn Văn A", 40, 50, "T2 (1-3) 301-G2", TrangThaiLop.CHO_MO, true, false, false, null, null),
                new DangKyItemRow("INT2213_1", "INT2213", "Mạng máy tính", 3, "ThS. Lê Thị C", 25, 50, "T6 (11-13) 105-G2", TrangThaiLop.CHO_MO, false, false, true, null, "Học phần có tiên quyết đã đạt"),
                new DangKyItemRow("INT3306_1", "INT3306", "Phát triển Web", 3, "ThS. Phạm Văn D", 50, 50, "T5 (1-3) 401-G2", TrangThaiLop.CHO_MO, false, false, false, "Lớp đã đủ sĩ số tối đa", null)
        ));
        when(dangKyHocPhanService.getSelectedCourses("SV01", "HK1_2025")).thenReturn(selectedCourses);
        when(chuongTrinhDaoTaoService.computeEffectiveMinCredits(eq("SV01"), eq("HK1_2025"), any())).thenReturn(16);

        assertCleanHtml(mockMvc.perform(get("/sinh-vien/dang-ky-hoc-phan").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/dang-ky-hoc-phan"))
                .andReturn());

        when(lichGiangDayService.getStudentTimetable("SV01", "HK1_2025")).thenReturn(sampleSlots());
        when(lichGiangDayService.getUnscheduledRegisteredCourses("SV01", "HK1_2025")).thenReturn(List.of(
                new UnscheduledCourseRow("INT2299_1", "INT2299", "Thực tập cơ sở", 2, "TS. Nguyễn Văn A", "Chờ mở")
        ));
        when(lichGiangDayService.getRegisteredCoursesSummary("SV01", "HK1_2025")).thenReturn(List.of(
                new RegisteredCourseTimetableRow("INT2204_1", "INT2204", "Lập trình OOP", 3, "TS. Nguyễn Văn A", "Thứ 2 (1-3)", "Chờ mở")
        ));

        String svTkbHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/thoi-khoa-bieu").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/thoi-khoa-bieu"))
                .andReturn());
        assertThat(svTkbHtml).contains("timetable-table");
        assertThat(svTkbHtml).contains("Lập trình OOP");
        assertThat(svTkbHtml).contains("301-G2");

        when(lichGiangDayService.getStudentTimetable("SV01", "HK1_2025")).thenReturn(List.of());
        String unscheduledOnlyTkbHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/thoi-khoa-bieu").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/thoi-khoa-bieu"))
                .andReturn());
        assertThat(unscheduledOnlyTkbHtml).contains("timetable-table");

        BangDiemSinhVienResponse svTranscript = sampleTranscriptResponse();
        when(diemService.getTranscriptView("SV01")).thenReturn(svTranscript);
        assertCleanHtml(mockMvc.perform(get("/sinh-vien/bang-diem").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/bang-diem"))
                .andReturn());

        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV01")).thenReturn(sampleTienDo(Map.of()));
        String emptyMapTienDoHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/tien-do-ctdt").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/tien-do-ctdt"))
                .andReturn());
        assertThat(emptyMapTienDoHtml).contains("Đã tích lũy");
        assertThat(emptyMapTienDoHtml).contains("Chưa học");

        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV01")).thenReturn(
                sampleTienDo(Map.of("INT2204", "DA_TICH_LUY", "INT2211", "DANG_HOC")));
        String inProgressTienDoHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/tien-do-ctdt").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/tien-do-ctdt"))
                .andReturn());
        assertThat(inProgressTienDoHtml).contains("qd-status qd-status--info");
        assertThat(inProgressTienDoHtml).contains("Đang học");
        assertThat(inProgressTienDoHtml).doesNotContain("bg-info text-dark");

        when(quyetDinhHocVuService.findBySinhVien("SV01")).thenReturn(decisions);
        for (String path : List.of("/sinh-vien/quyet-dinh", "/sinh-vien/quyet-dinh-hoc-vu")) {
            assertCleanHtml(mockMvc.perform(get(path).with(user(sv)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("sinhvien/quyet-dinh"))
                    .andReturn());
        }
    }

    @Test
    @DisplayName("SINH_VIEN: Màn hình đăng ký kỳ cuối (HK8 - 12 TC) miễn cảnh báo 16 TC khi đủ 12/12 TC và cảnh báo khi 10/12 TC")
    void studentRegistration_finalTermExemption_rendersGreenAt12AndWarningAt10() throws Exception {
        AppUserPrincipal sv = studentPrincipal();
        when(hocKyService.findRegistrationTermOptionsForStudent(2023))
                .thenReturn(List.of(new HocKyOptionRow("HK2_2026", "Học kỳ 2", 2026)));
        when(hocKyService.findAll()).thenReturn(List.of(
                new HocKyNamHoc("HK2_2026", "Học kỳ 2", 2026, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 20))
        ));
        when(sinhVienService.getDetailView("SV01")).thenReturn(sampleStudentDetail());
        when(dangKyHocPhanService.getAvailableSections("SV01", "HK2_2026")).thenReturn(List.of());
        when(chuongTrinhDaoTaoService.computeEffectiveMinCredits("SV01", "HK2_2026", LocalDate.of(2027, 2, 1)))
                .thenReturn(12);

        List<DangKyDaChonRow> fullFinalTerm = List.of(
                new DangKyDaChonRow("LHP_262_DATN_01", "DATN", "Đồ án tốt nghiệp", 10, "PGS. Dung", "T6 (4-8) HT_A1", LocalDateTime.now(), TrangThaiDangKy.HOP_LE, TrangThaiLop.CHO_MO),
                new DangKyDaChonRow("LHP_262_TTTN_01", "TTTN", "Thực tập tốt nghiệp", 2, "ThS. Khánh", "T7 (1-3) B_106", LocalDateTime.now(), TrangThaiDangKy.HOP_LE, TrangThaiLop.CHO_MO)
        );
        when(dangKyHocPhanService.getSelectedCourses("SV01", "HK2_2026")).thenReturn(fullFinalTerm);

        String okHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/dang-ky-hoc-phan").param("maHK", "HK2_2026").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/dang-ky-hoc-phan"))
                .andReturn());
        assertThat(okHtml).contains("12 TC");
        assertThat(okHtml).contains("(Tối thiểu kỳ cuối: 12 TC, Tối đa: 25 TC)");
        assertThat(okHtml).contains("Đủ điều kiện số tín chỉ (miễn định mức 16 TC cho kỳ cuối)");

        when(dangKyHocPhanService.getSelectedCourses("SV01", "HK2_2026")).thenReturn(List.of(fullFinalTerm.get(0)));
        String warnHtml = assertCleanHtml(mockMvc.perform(get("/sinh-vien/dang-ky-hoc-phan").param("maHK", "HK2_2026").with(user(sv)))
                .andExpect(status().isOk())
                .andExpect(view().name("sinhvien/dang-ky-hoc-phan"))
                .andReturn());
        assertThat(warnHtml).contains("10 TC");
        assertThat(warnHtml).contains("Chưa đủ số tín chỉ tối thiểu");
    }

    @Test
    @DisplayName("POST /sinh-vien/dang-ky-hoc-phan/register: Điều phối qua RegistrationRoutingService và giữ PRG flash message")
    void studentRegistration_postRegister_delegatesToRoutingService() throws Exception {
        AppUserPrincipal sv = studentPrincipal();
        when(registrationRoutingService.register("SV01", "LHP_01"))
                .thenReturn(RegistrationExecutionEngine.JAVA);

        mockMvc.perform(post("/sinh-vien/dang-ky-hoc-phan/register")
                        .with(user(sv))
                        .with(csrf())
                        .param("maLHP", "LHP_01")
                        .param("maHK", "HK1_2025"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sinh-vien/dang-ky-hoc-phan?maHK=HK1_2025"))
                .andExpect(flash().attributeExists("flash"));
        verify(registrationRoutingService).register("SV01", "LHP_01");

        when(registrationRoutingService.register("SV01", "LHP_BLOCK"))
                .thenThrow(new BusinessRuleException("reg.error.futureCurriculumTerm"));

        mockMvc.perform(post("/sinh-vien/dang-ky-hoc-phan/register")
                        .with(user(sv))
                        .with(csrf())
                        .param("maLHP", "LHP_BLOCK")
                        .param("maHK", "HK1_2025"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/sinh-vien/dang-ky-hoc-phan?maHK=HK1_2025"))
                .andExpect(flash().attributeExists("flash"));
    }
}
