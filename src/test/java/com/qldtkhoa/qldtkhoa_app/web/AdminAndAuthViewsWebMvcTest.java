package com.qldtkhoa.qldtkhoa_app.web;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationExecutionEngine;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingMode;
import com.qldtkhoa.qldtkhoa_app.config.SecurityConfig;
import com.qldtkhoa.qldtkhoa_app.controller.AuthController;
import com.qldtkhoa.qldtkhoa_app.controller.ErrorViewController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.AdminDashboardController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.AdminXepLichController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.BoMonController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.ChuongTrinhDaoTaoController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.HocKyController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.KhoaController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.KhoaNhapHocController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.LopHanhChinhController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.LopHocPhanAdminController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.MonHocController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.NganhHocController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.NhanSuController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.QuyetDinhHocVuAdminController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.SinhVienAdminController;
import com.qldtkhoa.qldtkhoa_app.dto.AdminDashboardView;
import com.qldtkhoa.qldtkhoa_app.dto.BangDiemSinhVienResponse;
import com.qldtkhoa.qldtkhoa_app.dto.BoMonRow;
import com.qldtkhoa.qldtkhoa_app.dto.CTDTRow;
import com.qldtkhoa.qldtkhoa_app.dto.DiemRow;
import com.qldtkhoa.qldtkhoa_app.dto.GiangVienOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyRow;
import com.qldtkhoa.qldtkhoa_app.dto.KhoaNhapHocRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHanhChinhDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.LopHanhChinhRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanRow;
import com.qldtkhoa.qldtkhoa_app.dto.MonHocDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.MonHocRow;
import com.qldtkhoa.qldtkhoa_app.dto.MonTienQuyetRow;
import com.qldtkhoa.qldtkhoa_app.dto.NganhHocRow;
import com.qldtkhoa.qldtkhoa_app.dto.NhanSuRow;
import com.qldtkhoa.qldtkhoa_app.dto.QuyetDinhRow;
import com.qldtkhoa.qldtkhoa_app.dto.RegistrationRoutingStatusView;
import com.qldtkhoa.qldtkhoa_app.dto.ScheduleItemView;
import com.qldtkhoa.qldtkhoa_app.dto.SectionRegistrationRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDangKyRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDetailView;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienRow;
import com.qldtkhoa.qldtkhoa_app.dto.TermTranscriptSummary;
import com.qldtkhoa.qldtkhoa_app.dto.TimetableSlot;
import com.qldtkhoa.qldtkhoa_app.dto.VaiTroRow;
import com.qldtkhoa.qldtkhoa_app.entity.BoMon;
import com.qldtkhoa.qldtkhoa_app.entity.GiangVien;
import com.qldtkhoa.qldtkhoa_app.entity.HocKyNamHoc;
import com.qldtkhoa.qldtkhoa_app.entity.Khoa;
import com.qldtkhoa.qldtkhoa_app.entity.KhoaNhapHoc;
import com.qldtkhoa.qldtkhoa_app.entity.MonHoc;
import com.qldtkhoa.qldtkhoa_app.entity.NganhHoc;
import com.qldtkhoa.qldtkhoa_app.entity.NhanSu;
import com.qldtkhoa.qldtkhoa_app.entity.TaiKhoan;
import com.qldtkhoa.qldtkhoa_app.entity.VaiTro;
import com.qldtkhoa.qldtkhoa_app.entity.enums.GioiTinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.KhoiKienThuc;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiHocPhan;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiQuyetDinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;
import com.qldtkhoa.qldtkhoa_app.entity.view.ThongKeLopHocPhanView;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.exception.DuplicateResourceException;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import com.qldtkhoa.qldtkhoa_app.service.BoMonService;
import com.qldtkhoa.qldtkhoa_app.service.ChuongTrinhDaoTaoService;
import com.qldtkhoa.qldtkhoa_app.service.DangKyHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.DashboardService;
import com.qldtkhoa.qldtkhoa_app.service.DiemService;
import com.qldtkhoa.qldtkhoa_app.service.GraduationEligibilityService;
import com.qldtkhoa.qldtkhoa_app.service.HocKyService;
import com.qldtkhoa.qldtkhoa_app.service.KhoaNhapHocService;
import com.qldtkhoa.qldtkhoa_app.service.KhoaService;
import com.qldtkhoa.qldtkhoa_app.service.LichGiangDayService;
import com.qldtkhoa.qldtkhoa_app.service.LopHanhChinhService;
import com.qldtkhoa.qldtkhoa_app.service.LopHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.MonHocService;
import com.qldtkhoa.qldtkhoa_app.service.NganhHocService;
import com.qldtkhoa.qldtkhoa_app.service.NhanSuService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhHocVuService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhSyncService;
import com.qldtkhoa.qldtkhoa_app.service.RegistrationRoutingService;
import com.qldtkhoa.qldtkhoa_app.service.SinhVienService;
import com.qldtkhoa.qldtkhoa_app.service.TaiKhoanService;
import com.qldtkhoa.qldtkhoa_app.service.VaiTroService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
        AdminDashboardController.class,
        AdminXepLichController.class,
        BoMonController.class,
        ChuongTrinhDaoTaoController.class,
        HocKyController.class,
        KhoaController.class,
        KhoaNhapHocController.class,
        LopHanhChinhController.class,
        LopHocPhanAdminController.class,
        MonHocController.class,
        NganhHocController.class,
        NhanSuController.class,
        QuyetDinhHocVuAdminController.class,
        SinhVienAdminController.class,
        AuthController.class,
        ErrorViewController.class
})
@Import(SecurityConfig.class)
@EnableConfigurationProperties(AcademicPolicy.class)
class AdminAndAuthViewsWebMvcTest {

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
    private KhoaService khoaService;
    @MockitoBean
    private BoMonService boMonService;
    @MockitoBean
    private NganhHocService nganhHocService;
    @MockitoBean
    private KhoaNhapHocService khoaNhapHocService;
    @MockitoBean
    private HocKyService hocKyService;
    @MockitoBean
    private MonHocService monHocService;
    @MockitoBean
    private ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;
    @MockitoBean
    private NhanSuService nhanSuService;
    @MockitoBean
    private VaiTroService vaiTroService;
    @MockitoBean
    private TaiKhoanService taiKhoanService;
    @MockitoBean
    private LopHanhChinhService lopHanhChinhService;
    @MockitoBean
    private SinhVienService sinhVienService;
    @MockitoBean
    private LopHocPhanService lopHocPhanService;
    @MockitoBean
    private DiemService diemService;
    @MockitoBean
    private LichGiangDayService lichGiangDayService;
    @MockitoBean
    private DangKyHocPhanService dangKyHocPhanService;
    @MockitoBean
    private QuyetDinhHocVuService quyetDinhHocVuService;
    @MockitoBean
    private QuyetDinhSyncService quyetDinhSyncService;
    @MockitoBean
    private GraduationEligibilityService graduationEligibilityService;
    @MockitoBean
    private RegistrationRoutingService registrationRoutingService;
    @MockitoBean
    private Clock clock;

    private <T> Page<T> multiPage(T row) {
        return new PageImpl<>(List.of(row), PageRequest.of(1, 20), 50);
    }

    private String assertCleanHtml(MvcResult result) throws Exception {
        String html = result.getResponse().getContentAsString();
        assertThat(html).doesNotContain("??");
        assertThat(html).doesNotContain("${");
        return html;
    }

    private Khoa sampleKhoa() {
        return new Khoa("CNTT", "Công nghệ thông tin", 2005);
    }

    private BoMon sampleBoMon() {
        return new BoMon("KHMT", "Khoa học máy tính", sampleKhoa());
    }

    private GiangVien sampleGiangVien() {
        VaiTro role = new VaiTro("GIANG_VIEN", "Giảng viên");
        TaiKhoan tk = new TaiKhoan("gv01@qldt.edu.vn", "hash", role, true);
        NhanSu ns = new NhanSu("GV01", "TS. Nguyễn Văn A", tk);
        return new GiangVien(ns, "Phó giáo sư", "Tiến sĩ", sampleBoMon());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/sinh-vien/{maSV}: Render chi tiết sinh viên với taiKhoanKichHoat = true, false, null")
    void sinhVienDetail_rendersAllAccountStatesCleanly() throws Exception {
        BangDiemSinhVienView graded = mock(BangDiemSinhVienView.class);
        when(graded.getMaMon()).thenReturn("INT2204");
        when(graded.getTenMon()).thenReturn("Lập trình OOP");
        when(graded.getSoTinChi()).thenReturn(3);
        when(graded.getDiemQuaTrinh()).thenReturn(8.0);
        when(graded.getDiemGiuaKy()).thenReturn(8.5);
        when(graded.getDiemCuoiKy()).thenReturn(9.0);
        when(graded.getDiemTong()).thenReturn(8.6);
        when(graded.getDiemHe4()).thenReturn(4.0);
        when(graded.getDiemChu()).thenReturn("A");
        when(graded.getKetQuaHocPhan()).thenReturn("Đạt");
        when(graded.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);

        Map<String, List<BangDiemSinhVienView>> byTerm = new LinkedHashMap<>();
        byTerm.put("Học kỳ 1 - 2025", List.of(graded));
        BangDiemSinhVienResponse transcript = new BangDiemSinhVienResponse(
                byTerm, 45, 3.45, "Giỏi",
                Map.of("Học kỳ 1 - 2025", new TermTranscriptSummary("Học kỳ 1 - 2025", 3, 3, 4.0)),
                false, List.of());

        when(quyetDinhHocVuService.findBySinhVien("SV01")).thenReturn(List.of(
                new QuyetDinhRow("QD_01", "SV01", "Trần Thị Mai", "CNTT2023A", LoaiQuyetDinh.BAO_LUU, LocalDate.of(2025, 9, 1), "Bảo lưu")
        ));
        when(dangKyHocPhanService.findBySinhVien("SV01")).thenReturn(List.of(
                new SinhVienDangKyRow("INT2204_1", "Lập trình OOP", 3, "HK1_2025", LocalDateTime.of(2025, 8, 25, 9, 0), TrangThaiDangKy.HOP_LE)
        ));
        when(diemService.getTranscriptView("SV01")).thenReturn(transcript);

        when(sinhVienService.getDetailView("SV01")).thenReturn(new SinhVienDetailView(
                "SV01", "Trần Thị Mai", GioiTinh.NU, LocalDate.of(2005, 8, 15),
                TrangThaiSinhVien.DANG_HOC, "CNTT2023A", "Công nghệ thông tin", "K68", 2023,
                "GV01", "TS. Nguyễn Văn A", "mai@student.edu.vn", true));
        String activeHtml = assertCleanHtml(mockMvc.perform(get("/admin/sinh-vien/SV01"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/sinh-vien/detail"))
                .andReturn());
        assertThat(activeHtml).contains("Kích hoạt");

        when(sinhVienService.getDetailView("SV01")).thenReturn(new SinhVienDetailView(
                "SV01", "Trần Thị Mai", GioiTinh.NU, LocalDate.of(2005, 8, 15),
                TrangThaiSinhVien.DANG_HOC, "CNTT2023A", "Công nghệ thông tin", "K68", 2023,
                "GV01", "TS. Nguyễn Văn A", "mai@student.edu.vn", false));
        String lockedHtml = assertCleanHtml(mockMvc.perform(get("/admin/sinh-vien/SV01"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/sinh-vien/detail"))
                .andReturn());
        assertThat(lockedHtml).contains("Đã khóa");

        when(sinhVienService.getDetailView("SV01")).thenReturn(new SinhVienDetailView(
                "SV01", "Trần Thị Mai", GioiTinh.NU, LocalDate.of(2005, 8, 15),
                TrangThaiSinhVien.DANG_HOC, "CNTT2023A", "Công nghệ thông tin", "K68", 2023,
                "GV01", "TS. Nguyễn Văn A", "mai@student.edu.vn", null));
        assertCleanHtml(mockMvc.perform(get("/admin/sinh-vien/SV01"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/sinh-vien/detail"))
                .andReturn());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/lop-hoc-phan/{id}/diem (ADMIN) & /admin/xep-lich & /admin/nhan-su & /admin/dashboard: Render thành công")
    void highRiskAdminViews_renderCleanlyAsAdmin() throws Exception {
        LopHocPhanDetailView lockedGradesLop = new LopHocPhanDetailView(
                "INT2204_1", "INT2204", "Lập trình OOP", 3, 2, 1,
                0.2, 0.3, 0.5, "HK1_2025", "Học kỳ 1", 2025,
                "GV01", "TS. Nguyễn Văn A", 50, TrangThaiLop.DA_KHOA_DIEM);
        when(lopHocPhanService.getDetailView("INT2204_1")).thenReturn(lockedGradesLop);
        when(diemService.getGradeSheet("INT2204_1")).thenReturn(List.of(
                new DiemRow("SV01", "Trần Thị Mai", "CNTT2023A", TrangThaiDangKy.HOP_LE, 8.5, 8.0, 9.0, 8.6, 4.0, "A", false, null)
        ));
        assertCleanHtml(mockMvc.perform(get("/admin/lop-hoc-phan/INT2204_1/diem"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/lop-hoc-phan/diem"))
                .andReturn());

        when(hocKyService.findRecentTimetableTermOptions(true)).thenReturn(List.of(new HocKyOptionRow("HK1_2025", "Học kỳ 1", 2025)));
        when(hocKyService.findAllOptions()).thenReturn(List.of(new HocKyOptionRow("HK1_2025", "Học kỳ 1", 2025)));
        when(hocKyService.getCurrentTermOption()).thenReturn(new HocKyOptionRow("HK1_2025", "Học kỳ 1", 2025));
        when(lichGiangDayService.getDistinctRooms("HK1_2025")).thenReturn(List.of("301-G2"));
        when(nhanSuService.findAllGiangVienOptions()).thenReturn(List.of(new GiangVienOptionRow("GV01", "TS. Nguyễn Văn A", "KHMT")));
        when(lichGiangDayService.getRoomTimetable("301-G2", "HK1_2025")).thenReturn(List.of(
                new TimetableSlot(2, 1, 3, "Lập trình OOP", "INT2204_1", "301-G2", "TS. Nguyễn Văn A")
        ));
        when(lichGiangDayService.getActiveSectionOptions("HK1_2025")).thenReturn(List.of(
                new LopHocPhanOptionRow("INT2204_1", "INT2204", "Lập trình OOP", 3)
        ));
        when(lichGiangDayService.getUnscheduledSectionOptions("HK1_2025")).thenReturn(List.of());

        String xepLichHtml = assertCleanHtml(mockMvc.perform(get("/admin/xep-lich"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/xep-lich/index"))
                .andReturn());
        assertThat(xepLichHtml).contains("Lập trình OOP");

        when(nhanSuService.search(anyString(), any(), any())).thenReturn(multiPage(
                new NhanSuRow("GV01", "TS. Nguyễn Văn A", "gv01@qldt.edu.vn", "GIANG_VIEN", "Giảng viên", true, true, "PGS", "TS", "KHMT")
        ));
        when(vaiTroService.findAll()).thenReturn(List.of(new VaiTroRow("GIANG_VIEN", "Giảng viên")));
        assertCleanHtml(mockMvc.perform(get("/admin/nhan-su").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/nhan-su/list"))
                .andReturn());

        ThongKeLopHocPhanView crowded = mock(ThongKeLopHocPhanView.class);
        when(crowded.getMaLHP()).thenReturn("INT2204_1");
        when(crowded.getTenMon()).thenReturn("Lập trình OOP");
        when(crowded.getSiSoHienTai()).thenReturn(49);
        when(crowded.getSiSoToiDa()).thenReturn(50);
        when(crowded.getSoChoConTrong()).thenReturn(1);
        when(crowded.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);

        AdminDashboardView adminDash = new AdminDashboardView(
                100L, 120L, 15L, 30L, 10L, 45L, 5L,
                "HK1_2025", "Học kỳ 1 (2025)",
                List.of(new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15))),
                List.of(new LopHocPhanRow("INT2204_1", "INT2204", "Lập trình OOP", 3, "GV01", "TS. Nguyễn Văn A", "HK1_2025", 50, 3, TrangThaiLop.CHO_MO)),
                List.of(new QuyetDinhRow("QD_01", "SV01", "Trần Thị Mai", "CNTT2023A", LoaiQuyetDinh.BAO_LUU, LocalDate.of(2025, 9, 1), "Bảo lưu")),
                List.of(crowded));
        when(dashboardService.getAdminDashboard(null)).thenReturn(adminDash);
        RegistrationRoutingStatusView routingView = new RegistrationRoutingStatusView(
                RegistrationRoutingMode.AUTO, RegistrationExecutionEngine.JAVA, 0, 0.0, 12L, 3L, 1L,
                LocalDateTime.of(2026, 9, 1, 8, 0), "Khởi tạo mặc định", 10, 3, 20, 5, 10, 60);
        when(registrationRoutingService.getStatus()).thenReturn(routingView);

        String adminDashHtml = assertCleanHtml(mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andReturn());
        assertThat(adminDashHtml).contains("Điều phối Đăng ký Học phần");
        assertThat(adminDashHtml).contains("Java + Trigger");
    }

    @Test
    @WithMockUser(roles = "PHONG_DAO_TAO")
    @DisplayName("PHONG_DAO_TAO: Render /admin/dashboard & /admin/lop-hoc-phan/{id}/diem với #authorization.expression")
    void phongDaoTaoViews_renderCleanly() throws Exception {
        AdminDashboardView adminDash = new AdminDashboardView(
                50L, 60L, 10L, 20L, 5L, 30L, 4L,
                "HK1_2025", "Học kỳ 1 (2025)", List.of(), List.of(), List.of(), List.of());
        when(dashboardService.getAdminDashboard(null)).thenReturn(adminDash);
        RegistrationRoutingStatusView routingView = new RegistrationRoutingStatusView(
                RegistrationRoutingMode.AUTO, RegistrationExecutionEngine.JAVA, 0, 0.0, 0L, 0L, 0L,
                LocalDateTime.of(2026, 9, 1, 8, 0), "Khởi tạo mặc định", 10, 3, 20, 5, 10, 60);
        when(registrationRoutingService.getStatus()).thenReturn(routingView);
        String pdtDashHtml = assertCleanHtml(mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andReturn());
        assertThat(pdtDashHtml).doesNotContain("Điều phối Đăng ký Học phần");

        for (TrangThaiLop status : List.of(TrangThaiLop.CHO_MO, TrangThaiLop.DA_CHOT_DANH_SACH, TrangThaiLop.DA_KHOA_DIEM)) {
            when(lopHocPhanService.getDetailView("INT2204_1")).thenReturn(new LopHocPhanDetailView(
                    "INT2204_1", "INT2204", "Lập trình OOP", 3, 2, 1,
                    0.2, 0.3, 0.5, "HK1_2025", "Học kỳ 1", 2025,
                    "GV01", "TS. Nguyễn Văn A", 50, status));
            when(diemService.getGradeSheet("INT2204_1")).thenReturn(List.of(
                    new DiemRow("SV01", "Trần Thị Mai", "CNTT2023A", TrangThaiDangKy.HOP_LE, 8.0, 8.0, 8.0, 8.0, 3.5, "B+", false, null)
            ));
            assertCleanHtml(mockMvc.perform(get("/admin/lop-hoc-phan/INT2204_1/diem"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/lop-hoc-phan/diem"))
                    .andReturn());
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN: Render toàn bộ các trang list, detail, form còn lại")
    void remainingAdminViews_allRenderCleanly() throws Exception {
        Khoa khoa = sampleKhoa();
        BoMon boMon = sampleBoMon();
        GiangVien gv = sampleGiangVien();
        NganhHoc nganh = new NganhHoc("CNTT", "Công nghệ thông tin", khoa);
        KhoaNhapHoc knh = new KhoaNhapHoc("K68", 2023);
        MonHoc mon = new MonHoc("INT2204", "Lập trình OOP", 3, 2, 1, 0.2, 0.3, 0.5, true, boMon);

        when(khoaService.findAll()).thenReturn(List.of(khoa));
        when(boMonService.findAll()).thenReturn(List.of(boMon));
        when(nganhHocService.findAll()).thenReturn(List.of(nganh));
        when(khoaNhapHocService.findAll()).thenReturn(List.of(knh));
        when(monHocService.findAll()).thenReturn(List.of(mon));
        when(nhanSuService.findAllGiangVien()).thenReturn(List.of(gv));
        when(hocKyService.findAll()).thenReturn(List.of(new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15))));
        when(vaiTroService.findAll()).thenReturn(List.of(new VaiTroRow("GIANG_VIEN", "Giảng viên")));
        when(lopHanhChinhService.findAll()).thenReturn(List.of());

        when(khoaService.getOrThrow("CNTT")).thenReturn(khoa);
        when(boMonService.findByKhoa("CNTT")).thenReturn(List.of(boMon));
        when(nganhHocService.findByKhoa("CNTT")).thenReturn(List.of(nganh));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/CNTT")).andExpect(status().isOk()).andExpect(view().name("admin/khoa/detail")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/new")).andExpect(status().isOk()).andExpect(view().name("admin/khoa/form")).andReturn());

        when(boMonService.search(anyString(), any(), any())).thenReturn(multiPage(new BoMonRow("KHMT", "Khoa học máy tính", "CNTT", "Công nghệ thông tin")));
        assertCleanHtml(mockMvc.perform(get("/admin/bo-mon").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/bo-mon/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/bo-mon/new")).andExpect(status().isOk()).andExpect(view().name("admin/bo-mon/form")).andReturn());

        when(nganhHocService.search(anyString(), any(), any())).thenReturn(multiPage(new NganhHocRow("CNTT", "Công nghệ thông tin", "CNTT", "Công nghệ thông tin")));
        assertCleanHtml(mockMvc.perform(get("/admin/nganh-hoc").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/nganh-hoc/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/nganh-hoc/new")).andExpect(status().isOk()).andExpect(view().name("admin/nganh-hoc/form")).andReturn());

        when(khoaNhapHocService.search(anyString(), any())).thenReturn(multiPage(new KhoaNhapHocRow("K68", 2023)));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa-nhap-hoc").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/khoa-nhap-hoc/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/khoa-nhap-hoc/new")).andExpect(status().isOk()).andExpect(view().name("admin/khoa-nhap-hoc/form")).andReturn());

        when(hocKyService.search(anyString(), any())).thenReturn(multiPage(new HocKyRow("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15))));
        assertCleanHtml(mockMvc.perform(get("/admin/hoc-ky").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/hoc-ky/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/hoc-ky/new")).andExpect(status().isOk()).andExpect(view().name("admin/hoc-ky/form")).andReturn());

        when(monHocService.search(anyString(), any(), any())).thenReturn(multiPage(new MonHocRow("INT2204", "Lập trình OOP", 3, 2, 1, 0.2, 0.3, 0.5, "KHMT", "Khoa học máy tính", 1)));
        assertCleanHtml(mockMvc.perform(get("/admin/mon-hoc").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/mon-hoc/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/mon-hoc/new")).andExpect(status().isOk()).andExpect(view().name("admin/mon-hoc/form")).andReturn());

        when(monHocService.getDetailView("INT2204")).thenReturn(new MonHocDetailView("INT2204", "Lập trình OOP", 3, 2, 1, 0.2, 0.3, 0.5, true, "KHMT", "Công nghệ thông tin"));
        when(monHocService.findPrerequisiteRows("INT2204")).thenReturn(List.of(new MonTienQuyetRow("INT1008", "Nhập môn lập trình", 3)));
        assertCleanHtml(mockMvc.perform(get("/admin/mon-hoc/INT2204")).andExpect(status().isOk()).andExpect(view().name("admin/mon-hoc/detail")).andReturn());

        when(chuongTrinhDaoTaoService.findByNganhAndKhoa("CNTT", "K68")).thenReturn(List.of(
                new CTDTRow("CNTT", "Công nghệ thông tin", "K68", "INT2204", "Lập trình OOP", 3, KhoiKienThuc.CO_SO_NGANH, LoaiHocPhan.BAT_BUOC, 3)
        ));
        when(chuongTrinhDaoTaoService.getQuotas("CNTT", "K68")).thenReturn(Map.of(KhoiKienThuc.DAI_CUONG, 10));
        assertCleanHtml(mockMvc.perform(get("/admin/ctdt")).andExpect(status().isOk()).andExpect(view().name("admin/ctdt/index")).andReturn());

        assertCleanHtml(mockMvc.perform(get("/admin/nhan-su/new")).andExpect(status().isOk()).andExpect(view().name("admin/nhan-su/form")).andReturn());

        when(lopHanhChinhService.search(anyString(), any(), any(), any())).thenReturn(multiPage(
                new LopHanhChinhRow("CNTT2023A", "K68 CNTT A", "K68", 2023, "CNTT", "Công nghệ thông tin", "GV01", "TS. Nguyễn Văn A", 45)
        ));
        assertCleanHtml(mockMvc.perform(get("/admin/lop-hanh-chinh").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/lop-hanh-chinh/list")).andReturn());
        assertCleanHtml(mockMvc.perform(get("/admin/lop-hanh-chinh/new")).andExpect(status().isOk()).andExpect(view().name("admin/lop-hanh-chinh/form")).andReturn());

        when(lopHanhChinhService.getDetailView("CNTT2023A")).thenReturn(new LopHanhChinhDetailView("CNTT2023A", "K68 CNTT A", "K68", "Công nghệ thông tin", "GV01", "TS. Nguyễn Văn A"));
        when(sinhVienService.findByLopHanhChinh("CNTT2023A")).thenReturn(List.of(
                new SinhVienRow("SV01", "Trần Thị Mai", "mai@student.edu.vn", GioiTinh.NU, LocalDate.of(2005, 8, 15), "CNTT2023A", "K68 CNTT A", TrangThaiSinhVien.DANG_HOC)
        ));
        assertCleanHtml(mockMvc.perform(get("/admin/lop-hanh-chinh/CNTT2023A")).andExpect(status().isOk()).andExpect(view().name("admin/lop-hanh-chinh/detail")).andReturn());

        assertCleanHtml(mockMvc.perform(get("/admin/lop-hoc-phan/new")).andExpect(status().isOk()).andExpect(view().name("admin/lop-hoc-phan/form")).andReturn());
        when(lopHocPhanService.getDetailView("INT2204_1")).thenReturn(new LopHocPhanDetailView(
                "INT2204_1", "INT2204", "Lập trình OOP", 3, 2, 1, 0.2, 0.3, 0.5, "HK1_2025", "Học kỳ 1", 2025, "GV01", "TS. Nguyễn Văn A", 50, TrangThaiLop.CHO_MO));
        when(lopHocPhanService.findScheduleViews("INT2204_1")).thenReturn(List.of(new ScheduleItemView(2, 1, 3, "301-G2")));
        when(lopHocPhanService.findRegistrationRows("INT2204_1")).thenReturn(List.of(
                new SectionRegistrationRow("SV01", "Trần Thị Mai", "CNTT2023A", LocalDateTime.of(2025, 8, 25, 9, 0), TrangThaiDangKy.HOP_LE)
        ));
        when(lopHocPhanService.countActiveRegistrations("INT2204_1")).thenReturn(1L);
        assertCleanHtml(mockMvc.perform(get("/admin/lop-hoc-phan/INT2204_1")).andExpect(status().isOk()).andExpect(view().name("admin/lop-hoc-phan/detail")).andReturn());

        when(quyetDinhHocVuService.search(anyString(), any(), any())).thenReturn(multiPage(
                new QuyetDinhRow("QD_01", "SV01", "Trần Thị Mai", "CNTT2023A", LoaiQuyetDinh.BAO_LUU, LocalDate.of(2025, 9, 1), "Bảo lưu")
        ));
        assertCleanHtml(mockMvc.perform(get("/admin/quyet-dinh").param("page", "1")).andExpect(status().isOk()).andExpect(view().name("admin/quyet-dinh/list")).andReturn());

        when(clock.instant()).thenReturn(Instant.parse("2025-09-01T00:00:00Z"));
        when(clock.getZone()).thenReturn(ZoneId.of("Asia/Ho_Chi_Minh"));
        assertCleanHtml(mockMvc.perform(get("/admin/quyet-dinh/new")).andExpect(status().isOk()).andExpect(view().name("admin/quyet-dinh/form")).andReturn());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("AUTH & ERROR: Render /login, /doi-mat-khau và các trang lỗi 400, 403, 404, 409, 500")
    void authAndErrorViews_allRenderCleanly() throws Exception {
        assertCleanHtml(mockMvc.perform(get("/doi-mat-khau"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/change-password"))
                .andReturn());

        assertCleanHtml(mockMvc.perform(get("/error/403"))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error/403"))
                .andReturn());

        when(khoaService.getOrThrow("BAD_REQ")).thenThrow(new BusinessRuleException("common.invalidInput"));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/BAD_REQ"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/400"))
                .andReturn());

        when(khoaService.getOrThrow("MISSING")).thenThrow(new ResourceNotFoundException("error.notFound", "MISSING"));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/MISSING"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andReturn());

        when(khoaService.getOrThrow("DUP")).thenThrow(new DuplicateResourceException("error.duplicate", "DUP"));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/DUP"))
                .andExpect(status().isConflict())
                .andExpect(view().name("error/409"))
                .andReturn());

        when(khoaService.getOrThrow("BOOM")).thenThrow(new RuntimeException("Simulated server failure"));
        assertCleanHtml(mockMvc.perform(get("/admin/khoa/BOOM"))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error/500"))
                .andReturn());
    }

    @Test
    @DisplayName("GET /login: Render trang đăng nhập cho người dùng chưa xác thực")
    void loginView_anonymous_rendersCleanly() throws Exception {
        assertCleanHtml(mockMvc.perform(get("/login").param("error", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andReturn());

        assertCleanHtml(mockMvc.perform(get("/login").param("logout", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/login"))
                .andReturn());
    }

    @Test
    @DisplayName("POST /admin/dashboard/registration-routing: Chỉ ADMIN được chuyển nóng chế độ, PHONG_DAO_TAO bị 403")
    void adminRegistrationRouting_adminAllowedAndPhongDaoTaoForbidden() throws Exception {
        mockMvc.perform(post("/admin/dashboard/registration-routing")
                        .with(user("admin@qldt.edu.vn").roles("ADMIN"))
                        .with(csrf())
                        .param("mode", "FORCE_SP")
                        .param("maHK", "HK1_2025"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard?maHK=HK1_2025"))
                .andExpect(flash().attributeExists("flash"));
        verify(registrationRoutingService).setMode(eq(RegistrationRoutingMode.FORCE_SP), eq("admin@qldt.edu.vn"));

        mockMvc.perform(post("/admin/dashboard/registration-routing")
                        .with(user("pdt@qldt.edu.vn").roles("PHONG_DAO_TAO"))
                        .with(csrf())
                        .param("mode", "FORCE_SP"))
                .andExpect(status().isForbidden());
    }
}
