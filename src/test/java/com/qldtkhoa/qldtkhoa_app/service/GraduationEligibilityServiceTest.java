package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.dto.BangDiemSinhVienResponse;
import com.qldtkhoa.qldtkhoa_app.dto.GraduationEligibilityView;
import com.qldtkhoa.qldtkhoa_app.dto.KhoiProgressRow;
import com.qldtkhoa.qldtkhoa_app.dto.TienDoHocTapView;
import com.qldtkhoa.qldtkhoa_app.entity.KhoaNhapHoc;
import com.qldtkhoa.qldtkhoa_app.entity.LopHanhChinh;
import com.qldtkhoa.qldtkhoa_app.entity.NganhHoc;
import com.qldtkhoa.qldtkhoa_app.entity.QuyetDinhHocVu;
import com.qldtkhoa.qldtkhoa_app.entity.SinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.enums.KhoiKienThuc;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiQuyetDinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;
import com.qldtkhoa.qldtkhoa_app.repository.QuyetDinhHocVuRepository;
import com.qldtkhoa.qldtkhoa_app.repository.SinhVienRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GraduationEligibilityServiceTest {

    @Mock
    private SinhVienRepository sinhVienRepository;
    @Mock
    private ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;
    @Mock
    private HocLucService hocLucService;
    @Mock
    private QuyetDinhHocVuRepository quyetDinhHocVuRepository;

    private AcademicPolicy academicPolicy;
    private GraduationEligibilityService service;

    @BeforeEach
    void setUp() {
        academicPolicy = new AcademicPolicy(4.0, 14, 25, 14, 28,
                com.qldtkhoa.qldtkhoa_app.entity.enums.GpaRepeatPolicy.HIGHEST,
                5, "0 5 0 * * *", "Asia/Ho_Chi_Minh", 2.0, "DATN");
        service = new GraduationEligibilityService(
                sinhVienRepository, chuongTrinhDaoTaoService, hocLucService, quyetDinhHocVuRepository, academicPolicy);
    }

    private SinhVien mockStudent(String maSV, String name, TrangThaiSinhVien status) {
        KhoaNhapHoc khoa = mock(KhoaNhapHoc.class);
        when(khoa.getMaKhoaHoc()).thenReturn("K63");
        NganhHoc nganh = mock(NganhHoc.class);
        when(nganh.getTenNganh()).thenReturn("Công nghệ thông tin");
        LopHanhChinh lhc = mock(LopHanhChinh.class);
        when(lhc.getMaLopHC()).thenReturn("K63_CNTT");
        when(lhc.getKhoaNhapHoc()).thenReturn(khoa);
        when(lhc.getNganhHoc()).thenReturn(nganh);
        SinhVien sv = mock(SinhVien.class);
        when(sv.getMaSV()).thenReturn(maSV);
        when(sv.getHoTen()).thenReturn(name);
        when(sv.getLopHanhChinh()).thenReturn(lhc);
        when(sv.getTrangThaiHienTai()).thenReturn(status);
        return sv;
    }

    private TienDoHocTapView fullProgress(int earnedMandatory, int earnedElective, Set<String> passed) {
        return new TienDoHocTapView(
                "SV", "Test", "CNTT", "K63",
                150, earnedMandatory + earnedElective, 0,
                List.of(),
                passed,
                List.of(new KhoiProgressRow(
                        KhoiKienThuc.CHUYEN_NGANH, 116, earnedMandatory, 34, earnedElective,
                        150, earnedMandatory + earnedElective, 100)),
                Map.of()
        );
    }

    private BangDiemSinhVienResponse transcriptWith(Double cpa4, Double datnScore) {
        BangDiemSinhVienView datn = mock(BangDiemSinhVienView.class);
        when(datn.getMaMon()).thenReturn("DATN");
        when(datn.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(datn.getDiemTong()).thenReturn(datnScore);
        return new BangDiemSinhVienResponse(
                Map.of("HK2_2025", List.of(datn)),
                datnScore != null ? 150 : 140,
                cpa4,
                "Xuất sắc"
        );
    }

    @Test
    @DisplayName("evaluate: Đạt cả 4 tiêu chí -> eligible=true, không có lý do từ chối")
    void evaluate_allFourCriteriaMet_returnsEligible() {
        SinhVien sv = mockStudent("SV63_01", "Trần Thị Thủ Khoa", TrangThaiSinhVien.DANG_HOC);
        TienDoHocTapView progress = fullProgress(116, 34, Set.of("DATN"));
        BangDiemSinhVienResponse transcript = transcriptWith(3.85, 9.5);
        when(sinhVienRepository.findByIdWithDetails("SV63_01")).thenReturn(Optional.of(sv));
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV63_01")).thenReturn(List.of());
        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV63_01")).thenReturn(progress);
        when(hocLucService.evaluateStudent("SV63_01")).thenReturn(transcript);

        GraduationEligibilityView view = service.evaluate("SV63_01");

        assertThat(view.eligible()).isTrue();
        assertThat(view.mandatoryComplete()).isTrue();
        assertThat(view.electiveQuotaComplete()).isTrue();
        assertThat(view.capstonePassed()).isTrue();
        assertThat(view.capstoneScore()).isEqualTo(9.5);
        assertThat(view.cpa4()).isEqualTo(3.85);
        assertThat(view.failedReasons()).isEmpty();
    }

    @Test
    @DisplayName("evaluate: Thiếu tín chỉ bắt buộc/tự chọn, chưa qua DATN, CPA < 2.0 hoặc sai trạng thái -> trả đủ lý do")
    void evaluate_missingCriteria_reportsAllFailedReasons() {
        SinhVien sv = mockStudent("SV63_06", "Hoàng Văn Giang", TrangThaiSinhVien.BAO_LUU);
        QuyetDinhHocVu priorGrad = mock(QuyetDinhHocVu.class);
        when(priorGrad.getLoaiQuyetDinh()).thenReturn(LoaiQuyetDinh.TOT_NGHIEP);
        TienDoHocTapView progress = fullProgress(60, 10, Set.of());
        BangDiemSinhVienResponse transcript = transcriptWith(1.75, 3.0);

        when(sinhVienRepository.findByIdWithDetails("SV63_06")).thenReturn(Optional.of(sv));
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV63_06")).thenReturn(List.of(priorGrad));
        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV63_06")).thenReturn(progress);
        when(hocLucService.evaluateStudent("SV63_06")).thenReturn(transcript);

        GraduationEligibilityView view = service.evaluate("SV63_06");

        assertThat(view.eligible()).isFalse();
        assertThat(view.activeStatusOk()).isFalse();
        assertThat(view.mandatoryComplete()).isFalse();
        assertThat(view.electiveQuotaComplete()).isFalse();
        assertThat(view.capstonePassed()).isFalse();
        assertThat(view.failedReasons()).hasSize(5);
    }

    @Test
    @DisplayName("findEligibleStudents: Chỉ trả về sinh viên đang học đủ toàn bộ 4 tiêu chí")
    void findEligibleStudents_filtersOnlyEligibleCandidates() {
        SinhVien svOk = mockStudent("SV63_01", "Trần Thị Thủ Khoa", TrangThaiSinhVien.DANG_HOC);
        SinhVien svLow = mockStudent("SV63_06", "Hoàng Văn Giang", TrangThaiSinhVien.DANG_HOC);
        TienDoHocTapView progOk = fullProgress(116, 34, Set.of("DATN"));
        BangDiemSinhVienResponse transOk = transcriptWith(3.85, 9.5);
        TienDoHocTapView progLow = fullProgress(80, 10, Set.of());
        BangDiemSinhVienResponse transLow = transcriptWith(1.80, null);

        when(sinhVienRepository.findByTrangThaiHienTai(TrangThaiSinhVien.DANG_HOC)).thenReturn(List.of(svLow, svOk));
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV63_01")).thenReturn(List.of());
        when(quyetDinhHocVuRepository.findBySinhVien_MaSVOrderByNgayHieuLucDesc("SV63_06")).thenReturn(List.of());

        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV63_01")).thenReturn(progOk);
        when(hocLucService.evaluateStudent("SV63_01")).thenReturn(transOk);

        when(chuongTrinhDaoTaoService.getTienDoCTDT("SV63_06")).thenReturn(progLow);
        when(hocLucService.evaluateStudent("SV63_06")).thenReturn(transLow);

        List<GraduationEligibilityView> candidates = service.findEligibleStudents();

        assertThat(candidates).hasSize(1);
        assertThat(candidates.get(0).maSV()).isEqualTo("SV63_01");
    }
}
