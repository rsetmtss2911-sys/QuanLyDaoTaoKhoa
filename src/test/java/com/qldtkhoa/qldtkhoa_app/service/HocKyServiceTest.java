package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.dto.HocKyForm;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyOptionRow;
import com.qldtkhoa.qldtkhoa_app.entity.HocKyNamHoc;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.repository.HocKyNamHocRepository;
import com.qldtkhoa.qldtkhoa_app.repository.LopHocPhanRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HocKyServiceTest {

    @Mock
    private HocKyNamHocRepository hocKyNamHocRepository;

    @Mock
    private LopHocPhanRepository lopHocPhanRepository;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2025-10-15T00:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));

    @InjectMocks
    private HocKyService hocKyService;

    @Test
    @DisplayName("getCurrentTerm: Ưu tiên học kỳ đang diễn ra tại Clock.now(), fallback sang kỳ đã bắt đầu gần nhất")
    void getCurrentTerm_coveringOrFallback_returnsExpectedTerm() {
        HocKyNamHoc current = mock(HocKyNamHoc.class);
        when(hocKyNamHocRepository.findCoveringTerms(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of(current));

        assertThat(hocKyService.getCurrentTerm()).isSameAs(current);

        HocKyNamHoc latestStarted = mock(HocKyNamHoc.class);
        when(hocKyNamHocRepository.findCoveringTerms(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of());
        when(hocKyNamHocRepository.findStartedBeforeOrOn(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of(latestStarted));

        assertThat(hocKyService.getCurrentTerm()).isSameAs(latestStarted);

        HocKyNamHoc newest = mock(HocKyNamHoc.class);
        when(hocKyNamHocRepository.findStartedBeforeOrOn(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of());
        when(hocKyNamHocRepository.findTopByOrderByNamHocDescMaHKDesc())
                .thenReturn(Optional.of(newest));

        assertThat(hocKyService.getCurrentTerm()).isSameAs(newest);
    }

    @Test
    @DisplayName("create: Chặn tạo học kỳ có khoảng thời gian chồng lấn với học kỳ khác")
    void create_overlappingDates_throwsBusinessRuleException() {
        HocKyForm form = validForm();
        when(hocKyNamHocRepository.existsById("20251")).thenReturn(false);
        when(hocKyNamHocRepository.existsOverlappingTerm(null, form.getNgayBatDau(), form.getNgayKetThuc()))
                .thenReturn(true);

        assertThatThrownBy(() -> hocKyService.create(form))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("hocky.dateOverlap");
    }

    @Test
    @DisplayName("create: Kiểm tra thứ tự các mốc đăng ký / rút / khóa điểm khớp CHK_HocKy_MocDangKy")
    void create_invalidMilestoneOrder_throwsBusinessRuleException() {
        HocKyForm form = validForm();
        form.setNgayMoDangKy(LocalDate.of(2025, 8, 20));
        form.setNgayDongDangKy(LocalDate.of(2025, 8, 10)); // Đóng trước mở

        when(hocKyNamHocRepository.existsById("20251")).thenReturn(false);
        when(hocKyNamHocRepository.existsOverlappingTerm(null, form.getNgayBatDau(), form.getNgayKetThuc()))
                .thenReturn(false);

        assertThatThrownBy(() -> hocKyService.create(form))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("hocky.milestoneOrder");
    }

    private HocKyForm validForm() {
        HocKyForm form = new HocKyForm();
        form.setMaHK("20251");
        form.setTenHK("Học kỳ 1");
        form.setNamHoc(2025);
        form.setNgayBatDau(LocalDate.of(2025, 9, 1));
        form.setNgayKetThuc(LocalDate.of(2025, 12, 31));
        form.setNgayMoDangKy(LocalDate.of(2025, 8, 15));
        form.setNgayDongDangKy(LocalDate.of(2025, 9, 14));
        form.setHanRutHocPhan(LocalDate.of(2025, 9, 28));
        form.setHanKhoaDiem(LocalDate.of(2026, 1, 10));
        return form;
    }

    @Test
    @DisplayName("findRecentTimetableTermOptions & findExpiredScheduleTermIds: Chỉ giữ 2 kỳ gần nhất cho SV/GV, kèm kỳ sắp tới cho Admin")
    void findRecentTimetableTermOptionsAndExpired_respectWindowAndRoleFlag() {
        HocKyNamHoc hk124 = new HocKyNamHoc("HK1_2024", "Học kỳ 1", 2024, LocalDate.of(2024, 9, 1), LocalDate.of(2025, 1, 15));
        HocKyNamHoc hk224 = new HocKyNamHoc("HK2_2024", "Học kỳ 2", 2024, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 6, 20));
        HocKyNamHoc hk125 = new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15));
        HocKyNamHoc hk225 = new HocKyNamHoc("HK2_2025", "Học kỳ 2", 2025, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 6, 20));

        when(hocKyNamHocRepository.findAllByOrderByNamHocDescMaHKAsc())
                .thenReturn(List.of(hk225, hk125, hk224, hk124));
        when(hocKyNamHocRepository.findCoveringTerms(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of(hk125));

        List<HocKyOptionRow> studentOrLecturer = hocKyService.findRecentTimetableTermOptions(false);
        assertThat(studentOrLecturer).extracting(r -> r.maHK())
                .containsExactly("HK1_2025", "HK2_2024");

        List<HocKyOptionRow> adminWindow = hocKyService.findRecentTimetableTermOptions(true);
        assertThat(adminWindow).extracting(r -> r.maHK())
                .containsExactly("HK2_2025", "HK1_2025", "HK2_2024");

        List<String> expired = hocKyService.findExpiredScheduleTermIds();
        assertThat(expired).containsExactly("HK1_2024");
    }

    @Test
    @DisplayName("findTermsForStudentUpToCurrent & student term filters: Chỉ giữ học kỳ từ khóa nhập học tới kỳ hiện tại")
    void findTermsForStudentUpToCurrent_andStudentOptions_filterByCohortAndCurrentTerm() {
        HocKyNamHoc hk124 = new HocKyNamHoc("HK1_2024", "Học kỳ 1", 2024, LocalDate.of(2024, 9, 1), LocalDate.of(2025, 1, 15));
        HocKyNamHoc hk224 = new HocKyNamHoc("HK2_2024", "Học kỳ 2", 2024, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 6, 20));
        HocKyNamHoc hk125 = new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025, LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15));
        HocKyNamHoc hk225 = new HocKyNamHoc("HK2_2025", "Học kỳ 2", 2025, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 6, 20));

        // Clock đang cố định tại 2025-10-15 -> kỳ hiện tại là HK1_2025
        when(hocKyNamHocRepository.findAllByOrderByNamHocDescMaHKAsc())
                .thenReturn(List.of(hk225, hk125, hk224, hk124));
        when(hocKyNamHocRepository.findCoveringTerms(LocalDate.of(2025, 10, 15)))
                .thenReturn(List.of(hk125));

        // Khóa 2025 chỉ thấy HK1_2025 (không thấy HK2_2024, HK1_2024 trước nhập học và không thấy HK2_2025 tương lai)
        assertThat(hocKyService.findTermsForStudentUpToCurrent(2025))
                .extracting(hk -> hk.getMaHK())
                .containsExactly("HK1_2025");

        // Khóa 2024 thấy HK1_2025, HK2_2024, HK1_2024 (mới nhất lên đầu, bỏ HK2_2025 tương lai)
        assertThat(hocKyService.findTermsForStudentUpToCurrent(2024))
                .extracting(hk -> hk.getMaHK())
                .containsExactly("HK1_2025", "HK2_2024", "HK1_2024");

        // Khóa mới có namBatDau > kỳ hiện tại vẫn fallback an toàn về kỳ hiện tại
        assertThat(hocKyService.findTermsForStudentUpToCurrent(2027))
                .extracting(hk -> hk.getMaHK())
                .containsExactly("HK1_2025");

        // namBatDau == null thấy tất cả các kỳ từ quá khứ tới kỳ hiện tại
        assertThat(hocKyService.findTermsForStudentUpToCurrent(null))
                .extracting(hk -> hk.getMaHK())
                .containsExactly("HK1_2025", "HK2_2024", "HK1_2024");

        // TKB sinh viên: khóa 2025 chỉ thấy HK1_2025 (loại HK2_2024 trước nhập học)
        assertThat(hocKyService.findRecentTimetableTermOptionsForStudent(2025))
                .extracting(r -> r.maHK())
                .containsExactly("HK1_2025");

        // ĐKHP sinh viên: khóa 2025 vẫn thấy kỳ sắp mở HK2_2025 và kỳ hiện tại HK1_2025, bỏ 2024
        assertThat(hocKyService.findRegistrationTermOptionsForStudent(2025))
                .extracting(r -> r.maHK())
                .containsExactly("HK2_2025", "HK1_2025");
    }
}
