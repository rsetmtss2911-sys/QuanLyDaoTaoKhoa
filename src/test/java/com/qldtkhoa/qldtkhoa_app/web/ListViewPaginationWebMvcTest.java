package com.qldtkhoa.qldtkhoa_app.web;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.config.SecurityConfig;
import com.qldtkhoa.qldtkhoa_app.controller.admin.KhoaController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.LopHocPhanAdminController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.NhatKyHeThongController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.SinhVienAdminController;
import com.qldtkhoa.qldtkhoa_app.controller.admin.TaiKhoanAdminController;
import com.qldtkhoa.qldtkhoa_app.dto.KhoaRow;
import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanRow;
import com.qldtkhoa.qldtkhoa_app.dto.NhatKyRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienForm;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienRow;
import com.qldtkhoa.qldtkhoa_app.dto.TaiKhoanRow;
import com.qldtkhoa.qldtkhoa_app.entity.enums.GioiTinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.service.AuditService;
import com.qldtkhoa.qldtkhoa_app.service.BoMonService;
import com.qldtkhoa.qldtkhoa_app.service.DangKyHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.DiemService;
import com.qldtkhoa.qldtkhoa_app.service.HocKyService;
import com.qldtkhoa.qldtkhoa_app.service.KhoaService;
import com.qldtkhoa.qldtkhoa_app.service.LopHanhChinhService;
import com.qldtkhoa.qldtkhoa_app.service.LopHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.MonHocService;
import com.qldtkhoa.qldtkhoa_app.service.NganhHocService;
import com.qldtkhoa.qldtkhoa_app.service.NhanSuService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhHocVuService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {
        SinhVienAdminController.class,
        KhoaController.class,
        TaiKhoanAdminController.class,
        LopHocPhanAdminController.class,
        NhatKyHeThongController.class
})
@Import(SecurityConfig.class)
@EnableConfigurationProperties(AcademicPolicy.class)
class ListViewPaginationWebMvcTest {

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
    private SinhVienService sinhVienService;
    @MockitoBean
    private LopHanhChinhService lopHanhChinhService;
    @MockitoBean
    private QuyetDinhHocVuService quyetDinhHocVuService;
    @MockitoBean
    private DangKyHocPhanService dangKyHocPhanService;
    @MockitoBean
    private DiemService diemService;
    @MockitoBean
    private KhoaService khoaService;
    @MockitoBean
    private BoMonService boMonService;
    @MockitoBean
    private NganhHocService nganhHocService;
    @MockitoBean
    private TaiKhoanService taiKhoanService;
    @MockitoBean
    private VaiTroService vaiTroService;
    @MockitoBean
    private LopHocPhanService lopHocPhanService;
    @MockitoBean
    private MonHocService monHocService;
    @MockitoBean
    private HocKyService hocKyService;
    @MockitoBean
    private NhanSuService nhanSuService;
    @MockitoBean
    private AuditService auditService;

    private <T> Page<T> multiPage(T row, int pageNum) {
        return new PageImpl<>(List.of(row), PageRequest.of(pageNum, 20), 50);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/sinh-vien: Render phân trang nhiều trang ở trang đầu, giữa, cuối và giữ filter tiếng Việt")
    void sinhVienList_multiPage_rendersPaginationLinksWithoutThymeleafError() throws Exception {
        SinhVienRow row = new SinhVienRow(
                "SV23020001", "Nguyễn Văn A", "a.nv@student.edu.vn",
                GioiTinh.NAM, LocalDate.of(2005, 8, 15),
                "CNTT2023A", "K68 CNTT A", TrangThaiSinhVien.DANG_HOC);

        when(lopHanhChinhService.findAll()).thenReturn(List.of());

        for (int pageNum : List.of(0, 1, 2)) {
            when(sinhVienService.search(anyString(), any(), any(), any())).thenReturn(multiPage(row, pageNum));

            MvcResult result = mockMvc.perform(get("/admin/sinh-vien")
                            .param("q", "Nguyễn Văn A")
                            .param("status", "DANG_HOC")
                            .param("page", String.valueOf(pageNum))
                            .param("size", "20"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/sinh-vien/list"))
                    .andReturn();

            String html = result.getResponse().getContentAsString();
            assertThat(html).contains("aria-label=\"Phân trang\"");
            assertThat(html).contains("/admin/sinh-vien?");
            assertThat(html).contains("status=DANG_HOC");
            assertThat(html).contains("q=Nguy%E1%BB%85n%20V%C4%83n%20A");
            assertThat(html).contains("page=1");
            assertThat(html).doesNotContain("http://localhost");
            assertThat(html).doesNotContain("??");
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/khoa, /admin/tai-khoan, /admin/lop-hoc-phan, /admin/nhat-ky: Render thành công khi có nhiều trang và badge")
    void otherAdminLists_multiPage_renderSuccessfully() throws Exception {
        when(khoaService.search(anyString(), any())).thenReturn(
                multiPage(new KhoaRow("CNTT", "Công nghệ thông tin", 2005, 4, 3), 1));
        mockMvc.perform(get("/admin/khoa").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/khoa/list"));

        when(taiKhoanService.searchRows(anyString(), any(), any())).thenReturn(
                multiPage(new TaiKhoanRow("admin@truong.edu.vn", "ADMIN", "Quản trị viên", true), 1));
        when(vaiTroService.findAll()).thenReturn(List.of());
        mockMvc.perform(get("/admin/tai-khoan").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/tai-khoan/list"));

        when(lopHocPhanService.search(anyString(), any(), any(), any(), any(), any())).thenReturn(
                multiPage(new LopHocPhanRow("INT2204_1", "INT2204", "Lập trình OOP", 3,
                        "GV01", "TS. Nguyễn Văn A", "HK1_2025", 50, 30, TrangThaiLop.CHO_MO), 1));
        when(hocKyService.findAll()).thenReturn(List.of());
        when(monHocService.findAll()).thenReturn(List.of());
        when(nhanSuService.findAllGiangVien()).thenReturn(List.of());
        mockMvc.perform(get("/admin/lop-hoc-phan").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/lop-hoc-phan/list"));

        when(auditService.search(anyString(), any(), any(), any())).thenReturn(
                multiPage(new NhatKyRow(1L, LocalDateTime.of(2026, 11, 30, 10, 0),
                        "admin@truong.edu.vn", "UPDATE", "SinhVien", "SV001", "A", "B", "Sửa hồ sơ"), 1));
        when(auditService.findDistinctDoiTuong()).thenReturn(List.of());
        when(auditService.findDistinctHanhDong()).thenReturn(List.of());
        mockMvc.perform(get("/admin/nhat-ky").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/nhat-ky/list"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("GET /admin/sinh-vien/new & /edit: Form render action @{...} chuẩn và có CSRF token")
    void sinhVienForm_rendersLinkExpressionActionAndCsrf() throws Exception {
        when(lopHanhChinhService.findAll()).thenReturn(List.of());

        MvcResult createResult = mockMvc.perform(get("/admin/sinh-vien/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/sinh-vien/form"))
                .andReturn();
        String createHtml = createResult.getResponse().getContentAsString();
        assertThat(createHtml).contains("action=\"/admin/sinh-vien\"");
        assertThat(createHtml).contains("name=\"_csrf\"");

        SinhVienForm editForm = new SinhVienForm();
        editForm.setMaSV("SV001");
        editForm.setHoTen("Trần Thị Mai");
        editForm.setMaLopHC("CNTT2023A");
        editForm.setEmail("mai@student.edu.vn");
        when(sinhVienService.getForm("SV001")).thenReturn(editForm);

        MvcResult editResult = mockMvc.perform(get("/admin/sinh-vien/SV001/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/sinh-vien/form"))
                .andReturn();
        String editHtml = editResult.getResponse().getContentAsString();
        assertThat(editHtml).contains("action=\"/admin/sinh-vien/SV001\"");
        assertThat(editHtml).contains("name=\"_csrf\"");
    }
}
