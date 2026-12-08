package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.dto.BangDiemSinhVienResponse;
import com.qldtkhoa.qldtkhoa_app.dto.GraduationEligibilityView;
import com.qldtkhoa.qldtkhoa_app.dto.TienDoHocTapView;
import com.qldtkhoa.qldtkhoa_app.entity.SinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiQuyetDinh;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import com.qldtkhoa.qldtkhoa_app.repository.QuyetDinhHocVuRepository;
import com.qldtkhoa.qldtkhoa_app.repository.SinhVienRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Dịch vụ đánh giá 4 tiêu chí xét đủ điều kiện Tốt nghiệp theo Thông tư 08/2021/TT-BGDĐT:
 * 1) Sinh viên đang ở trạng thái Đang học (chưa có quyết định tốt nghiệp trước đó).
 * 2) Hoàn thành 100% học phần bắt buộc & đủ định mức tín chỉ tự chọn theo CTĐT.
 * 3) Đạt học phần Đồ án tốt nghiệp (DATN >= passScore).
 * 4) CPA tích lũy (thang 4) >= minGraduationCpa (mặc định 2.00).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GraduationEligibilityService {

    private final SinhVienRepository sinhVienRepository;
    private final ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;
    private final HocLucService hocLucService;
    private final QuyetDinhHocVuRepository quyetDinhHocVuRepository;
    private final AcademicPolicy academicPolicy;

    public GraduationEligibilityView evaluate(String maSV) {
        SinhVien sv = sinhVienRepository.findByIdWithDetails(maSV)
                .or(() -> sinhVienRepository.findById(maSV))
                .orElseThrow(() -> new ResourceNotFoundException("sinhvien.notFound", maSV));

        return evaluateStudent(sv);
    }

    public List<GraduationEligibilityView> findEligibleStudents() {
        List<SinhVien> activeStudents = sinhVienRepository.findByTrangThaiHienTai(TrangThaiSinhVien.DANG_HOC);
        if (activeStudents == null || activeStudents.isEmpty()) {
            return List.of();
        }
        return activeStudents.stream()
                .map(this::evaluateStudent)
                .filter(v -> v.eligible())
                .sorted(Comparator
                        .comparing((GraduationEligibilityView v) -> v.maKhoaHoc(), Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing((GraduationEligibilityView v) -> v.maSV(), Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public long countEligibleStudents() {
        return findEligibleStudents().size();
    }

    private GraduationEligibilityView evaluateStudent(SinhVien sv) {
        String maSV = sv.getMaSV();
        String maLopHC = sv.getLopHanhChinh() != null ? sv.getLopHanhChinh().getMaLopHC() : "—";
        String maKhoaHoc = (sv.getLopHanhChinh() != null && sv.getLopHanhChinh().getKhoaNhapHoc() != null)
                ? sv.getLopHanhChinh().getKhoaNhapHoc().getMaKhoaHoc()
                : "—";
        String tenNganh = (sv.getLopHanhChinh() != null && sv.getLopHanhChinh().getNganhHoc() != null)
                ? sv.getLopHanhChinh().getNganhHoc().getTenNganh()
                : "—";

        List<String> failedReasons = new ArrayList<>();

        // Tiêu chí 1: Trạng thái Đang học & chưa có QĐ tốt nghiệp trước đó
        boolean hasPriorGradDecision = quyetDinhHocVuRepository
                .findBySinhVien_MaSVOrderByNgayHieuLucDesc(maSV).stream()
                .anyMatch(qd -> qd.getLoaiQuyetDinh() == LoaiQuyetDinh.TOT_NGHIEP);
        boolean activeStatusOk = sv.getTrangThaiHienTai() == TrangThaiSinhVien.DANG_HOC && !hasPriorGradDecision;
        if (sv.getTrangThaiHienTai() != TrangThaiSinhVien.DANG_HOC) {
            String statusLabel = sv.getTrangThaiHienTai() != null ? sv.getTrangThaiHienTai().getLabel() : "Không xác định";
            failedReasons.add("Trạng thái hiện tại là '" + statusLabel + "' (yêu cầu Đang học)");
        } else if (hasPriorGradDecision) {
            failedReasons.add("Sinh viên đã có quyết định Tốt nghiệp trước đó");
        }

        // Tiêu chí 2: Hoàn thành 100% môn bắt buộc & đủ định mức tự chọn trong CTĐT
        TienDoHocTapView tienDo = chuongTrinhDaoTaoService.getTienDoCTDT(maSV);
        int requiredCredits = tienDo.totalCurriculumCredits();
        int completedCredits = tienDo.completedCredits();
        boolean hasCurriculum = requiredCredits > 0 && tienDo.blockProgress() != null && !tienDo.blockProgress().isEmpty();
        boolean mandatoryComplete = hasCurriculum && tienDo.blockProgress().stream()
                .allMatch(b -> b.earnedMandatoryCredits() >= b.requiredMandatoryCredits());
        boolean electiveQuotaComplete = hasCurriculum && tienDo.blockProgress().stream()
                .allMatch(b -> b.earnedElectiveCredits() >= b.minElectiveCredits());

        if (!hasCurriculum) {
            failedReasons.add("Chưa có khung Chương trình đào tạo cho ngành/khóa của sinh viên");
        } else {
            if (!mandatoryComplete) {
                failedReasons.add("Chưa hoàn thành 100% học phần bắt buộc theo CTĐT");
            }
            if (!electiveQuotaComplete) {
                failedReasons.add("Chưa tích lũy đủ định mức tín chỉ tự chọn theo khối kiến thức");
            }
        }

        // Tiêu chí 3: Đạt học phần Đồ án tốt nghiệp (mặc định DATN)
        String capstoneCode = academicPolicy.capstoneCourseCode();
        BangDiemSinhVienResponse transcript = hocLucService.evaluateStudent(maSV);
        Double capstoneScore = extractBestPassingScore(transcript, capstoneCode, academicPolicy.passScore());
        boolean capstonePassed = (tienDo.passedSubjects() != null && tienDo.passedSubjects().contains(capstoneCode))
                || capstoneScore != null;
        if (!capstonePassed) {
            failedReasons.add("Chưa đạt học phần Đồ án tốt nghiệp (" + capstoneCode + ")");
        }

        // Tiêu chí 4: CPA tích lũy >= minGraduationCpa (mặc định 2.00)
        Double cpa4 = transcript.cpa4();
        double minCpa = academicPolicy.minGraduationCpa();
        boolean cpaOk = cpa4 != null && cpa4 >= minCpa;
        if (!cpaOk) {
            String cpaText = cpa4 != null ? String.format(Locale.US, "%.2f", cpa4) : "chưa có";
            failedReasons.add(String.format(Locale.US, "CPA tích lũy (%s) chưa đạt ngưỡng %.2f", cpaText, minCpa));
        }

        boolean eligible = activeStatusOk && hasCurriculum && mandatoryComplete && electiveQuotaComplete
                && capstonePassed && cpaOk && failedReasons.isEmpty();

        return new GraduationEligibilityView(
                maSV,
                sv.getHoTen(),
                maLopHC,
                maKhoaHoc,
                tenNganh,
                eligible,
                completedCredits,
                requiredCredits,
                mandatoryComplete,
                electiveQuotaComplete,
                capstonePassed,
                capstoneScore,
                cpa4,
                minCpa,
                activeStatusOk,
                List.copyOf(failedReasons)
        );
    }

    private Double extractBestPassingScore(BangDiemSinhVienResponse transcript, String courseCode, double passScore) {
        if (transcript == null || transcript.byTerm() == null || courseCode == null) {
            return null;
        }
        Double best = null;
        for (List<BangDiemSinhVienView> termRows : transcript.byTerm().values()) {
            for (BangDiemSinhVienView row : termRows) {
                if (courseCode.equalsIgnoreCase(row.getMaMon())
                        && row.getTrangThaiDangKy() != TrangThaiDangKy.CAM_THI
                        && row.getDiemTong() != null
                        && row.getDiemTong() >= passScore) {
                    if (best == null || row.getDiemTong() > best) {
                        best = row.getDiemTong();
                    }
                }
            }
        }
        return best;
    }
}
