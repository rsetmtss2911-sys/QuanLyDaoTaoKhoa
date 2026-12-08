package com.qldtkhoa.qldtkhoa_app.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO xem trước thông tin sinh viên và các loại quyết định hợp lệ trên form QĐHV.
 */
public record SinhVienPreviewDto(
        boolean found,
        String maSV,
        String hoTen,
        String maLopHC,
        String trangThai,
        String trangThaiLabel,
        LocalDate latestDecisionDate,
        List<OptionDto> allowedTypes,
        Boolean graduationEligible,
        List<String> graduationReasons
) {
    public SinhVienPreviewDto(
            boolean found,
            String maSV,
            String hoTen,
            String maLopHC,
            String trangThai,
            String trangThaiLabel,
            LocalDate latestDecisionDate,
            List<OptionDto> allowedTypes
    ) {
        this(found, maSV, hoTen, maLopHC, trangThai, trangThaiLabel, latestDecisionDate, allowedTypes, null, List.of());
    }

    public static SinhVienPreviewDto notFound(String maSV) {
        return new SinhVienPreviewDto(false, maSV, null, null, null, null, null, List.of(), null, List.of());
    }

    public record OptionDto(String code, String label) {
    }
}
