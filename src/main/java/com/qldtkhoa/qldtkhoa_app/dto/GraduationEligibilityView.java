package com.qldtkhoa.qldtkhoa_app.dto;

import java.util.List;

/**
 * Kết quả đánh giá 4 tiêu chí xét đủ điều kiện Tốt nghiệp của một sinh viên.
 */
public record GraduationEligibilityView(
        String maSV,
        String hoTen,
        String maLopHC,
        String maKhoaHoc,
        String tenNganh,
        boolean eligible,
        int completedCredits,
        int requiredCredits,
        boolean mandatoryComplete,
        boolean electiveQuotaComplete,
        boolean capstonePassed,
        Double capstoneScore,
        Double cpa4,
        double minRequiredCpa,
        boolean activeStatusOk,
        List<String> failedReasons
) {
}
