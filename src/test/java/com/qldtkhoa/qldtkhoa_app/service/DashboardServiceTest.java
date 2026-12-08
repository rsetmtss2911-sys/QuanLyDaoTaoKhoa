package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDashboardView;
import com.qldtkhoa.qldtkhoa_app.entity.HocKyNamHoc;
import com.qldtkhoa.qldtkhoa_app.entity.KhoaNhapHoc;
import com.qldtkhoa.qldtkhoa_app.entity.LopHanhChinh;
import com.qldtkhoa.qldtkhoa_app.entity.SinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;
import com.qldtkhoa.qldtkhoa_app.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private SinhVienRepository sinhVienRepository;

    @Mock
    private GiangVienRepository giangVienRepository;

    @Mock
    private LopHocPhanRepository lopHocPhanRepository;

    @Mock
    private LopHocPhanService lopHocPhanService;

    @Mock
    private MonHocRepository monHocRepository;

    @Mock
    private LopHanhChinhRepository lopHanhChinhRepository;

    @Mock
    private LopHanhChinhService lopHanhChinhService;

    @Mock
    private HocKyService hocKyService;

    @Mock
    private DangKyHocPhanService dangKyHocPhanService;

    @Mock
    private LichGiangDayRepository lichGiangDayRepository;

    @Mock
    private QuyetDinhHocVuRepository quyetDinhHocVuRepository;

    @Mock
    private ThongKeLopHocPhanViewRepository thongKeLopHocPhanViewRepository;

    @Mock
    private BangDiemSinhVienViewRepository bangDiemViewRepository;

    @Mock
    private AcademicPolicy academicPolicy;

    @Mock
    private ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;

    private DashboardService dashboardService;

    @BeforeEach
    void setUp() {
        HocLucService hocLucService = new HocLucService(bangDiemViewRepository, academicPolicy);
        dashboardService = new DashboardService(
                sinhVienRepository, giangVienRepository, lopHocPhanRepository, lopHocPhanService,
                monHocRepository, lopHanhChinhRepository, lopHanhChinhService, quyetDinhHocVuRepository,
                thongKeLopHocPhanViewRepository, hocKyService, dangKyHocPhanService,
                lichGiangDayRepository, bangDiemViewRepository, academicPolicy, hocLucService,
                chuongTrinhDaoTaoService
        );
    }

    @Test
    @DisplayName("getSinhVienDashboard: Sử dụng passScore từ AcademicPolicy để tính tín chỉ tích lũy và GPA")
    void getSinhVienDashboard_usesPassScoreFromPolicy() {
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(chuongTrinhDaoTaoService.computeEffectiveMinCredits("SV001", "20241", null)).thenReturn(16);

        SinhVien sv = mock(SinhVien.class);
        when(sv.getMaSV()).thenReturn("SV001");
        when(sv.getHoTen()).thenReturn("Nguyễn Văn A");
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);

        when(sinhVienRepository.findByIdWithDetails("SV001")).thenReturn(Optional.of(sv));

        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("20241");
        when(hk.getTenHK()).thenReturn("Học kỳ 1");
        when(hk.getNamHoc()).thenReturn(2024);

        when(hocKyService.findTermsForStudentUpToCurrent(null)).thenReturn(List.of(hk));

        when(dangKyHocPhanService.getSelectedCourses("SV001", "20241")).thenReturn(Collections.emptyList());
        when(lichGiangDayRepository.findStudentWeeklyTimetable(
                eq("SV001"), eq("20241"), anyCollection(), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(Collections.emptyList());
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV001")).thenReturn(Collections.emptyList());

        BangDiemSinhVienView v1 = mock(BangDiemSinhVienView.class);
        when(v1.getMaMon()).thenReturn("INT1001");
        when(v1.getTenHK()).thenReturn("Học kỳ 1");
        when(v1.getNamHoc()).thenReturn(2024);
        when(v1.getDiemTong()).thenReturn(8.0);
        when(v1.getDiemHe4()).thenReturn(3.5);
        when(v1.getSoTinChi()).thenReturn(3);
        when(v1.getTinhVaoGPA()).thenReturn(true);

        BangDiemSinhVienView v2 = mock(BangDiemSinhVienView.class);
        when(v2.getMaMon()).thenReturn("INT1002");
        when(v2.getTenHK()).thenReturn("Học kỳ 1");
        when(v2.getNamHoc()).thenReturn(2024);
        when(v2.getDiemTong()).thenReturn(3.0); // Fail (< 4.0)
        when(v2.getTinhVaoGPA()).thenReturn(true);

        when(bangDiemViewRepository.findById_MaSVOrderByNamHocDescMaHKAscTenMonAsc("SV001"))
                .thenReturn(List.of(v1, v2));

        SinhVienDashboardView view = dashboardService.getSinhVienDashboard("SV001", "20241");

        assertThat(view.maSV()).isEqualTo("SV001");
        assertThat(view.totalCumulativeCredits()).isEqualTo(3);
        assertThat(view.cumulativeGpa4()).isEqualTo(3.5);
        assertThat(view.academicStanding()).isEqualTo("Giỏi");
        assertThat(view.minCreditsTerm()).isEqualTo(16);
        assertThat(view.maxCreditsTerm()).isEqualTo(25);

        verify(academicPolicy, atLeastOnce()).passScore();
    }

    @Test
    @DisplayName("getSinhVienDashboard: Lọc dropdown học kỳ theo khóa nhập học và ép maHK ngoài phạm vi về kỳ hiện tại")
    void getSinhVienDashboard_filtersTermsByCohortAndClampsOutOfRangeTerm() {
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(chuongTrinhDaoTaoService.computeEffectiveMinCredits(eq("SV66_02"), eq("HK1_2026"), any())).thenReturn(16);

        KhoaNhapHoc k66 = mock(KhoaNhapHoc.class);
        when(k66.getMaKhoaHoc()).thenReturn("K66");
        when(k66.getNamBatDau()).thenReturn(2025);

        LopHanhChinh lhc = mock(LopHanhChinh.class);
        when(lhc.getMaLopHC()).thenReturn("K66_CNTT");
        when(lhc.getTenLopHC()).thenReturn("K66 CNTT");
        when(lhc.getKhoaNhapHoc()).thenReturn(k66);

        SinhVien sv = mock(SinhVien.class);
        when(sv.getMaSV()).thenReturn("SV66_02");
        when(sv.getHoTen()).thenReturn("Lê Tường Vy");
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sv.getLopHanhChinh()).thenReturn(lhc);

        when(sinhVienRepository.findByIdWithDetails("SV66_02")).thenReturn(Optional.of(sv));

        HocKyNamHoc hk126 = mock(HocKyNamHoc.class);
        when(hk126.getMaHK()).thenReturn("HK1_2026");
        when(hk126.getTenHK()).thenReturn("Học kỳ 1");
        when(hk126.getNamHoc()).thenReturn(2026);
        HocKyNamHoc hk225 = mock(HocKyNamHoc.class);
        when(hk225.getMaHK()).thenReturn("HK2_2025");

        when(hocKyService.findTermsForStudentUpToCurrent(2025)).thenReturn(List.of(hk126, hk225));
        when(hocKyService.getCurrentTerm()).thenReturn(hk126);

        when(dangKyHocPhanService.getSelectedCourses("SV66_02", "HK1_2026")).thenReturn(Collections.emptyList());
        when(lichGiangDayRepository.findStudentWeeklyTimetable(
                "SV66_02", "HK1_2026", List.of(TrangThaiDangKy.HOP_LE, TrangThaiDangKy.CAM_THI), TrangThaiLop.DA_HUY))
                .thenReturn(Collections.emptyList());
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV66_02")).thenReturn(Collections.emptyList());
        when(bangDiemViewRepository.findById_MaSVOrderByNamHocDescMaHKAscTenMonAsc("SV66_02")).thenReturn(Collections.emptyList());

        // Truyền maHK trước năm nhập học (HK1_2022) hoặc tương lai (HK2_2026) đều phải fallback về HK1_2026
        SinhVienDashboardView viewPreAdmission = dashboardService.getSinhVienDashboard("SV66_02", "HK1_2022");
        assertThat(viewPreAdmission.hocKys()).containsExactly(hk126, hk225);
        assertThat(viewPreAdmission.currentHk()).isEqualTo("HK1_2026");

        SinhVienDashboardView viewFuture = dashboardService.getSinhVienDashboard("SV66_02", "HK2_2026");
        assertThat(viewFuture.currentHk()).isEqualTo("HK1_2026");
    }
}
