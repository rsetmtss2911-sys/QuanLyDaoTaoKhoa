package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.dto.HocKyForm;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyRow;
import com.qldtkhoa.qldtkhoa_app.entity.HocKyNamHoc;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.exception.DuplicateResourceException;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import com.qldtkhoa.qldtkhoa_app.repository.HocKyNamHocRepository;
import com.qldtkhoa.qldtkhoa_app.repository.LopHocPhanRepository;
import com.qldtkhoa.qldtkhoa_app.util.LikeUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HocKyService {

    private final HocKyNamHocRepository hocKyNamHocRepository;
    private final LopHocPhanRepository lopHocPhanRepository;
    private final Clock clock;

    public Page<HocKyRow> search(String q, Pageable pageable) {
        Page<HocKyNamHoc> page = hocKyNamHocRepository.search(LikeUtils.escape(q), pageable);
        return page.map(hk -> new HocKyRow(
                hk.getMaHK(),
                hk.getTenHK(),
                hk.getNamHoc(),
                hk.getNgayBatDau(),
                hk.getNgayKetThuc()
        ));
    }

    public List<HocKyNamHoc> findAll() {
        return hocKyNamHocRepository.findAllByOrderByNamHocDescMaHKAsc();
    }

    public List<HocKyOptionRow> findAllOptions() {
        return findAll().stream().map(this::toOptionRow).toList();
    }

    /**
     * Trả về danh sách học kỳ dành cho Sinh viên từ năm bắt đầu khóa học ({@code KhoaNhapHoc.namBatDau})
     * cho tới hết học kỳ hiện tại (sắp xếp kỳ mới nhất lên đầu).
     */
    public List<HocKyNamHoc> findTermsForStudentUpToCurrent(Integer namBatDau) {
        List<HocKyNamHoc> allAsc = findAllSortedChronologicalAsc();
        if (allAsc.isEmpty()) {
            return List.of();
        }
        int currentIdx = resolveCurrentIndex(allAsc);
        List<HocKyNamHoc> result = new ArrayList<>();
        for (int i = currentIdx; i >= 0; i--) {
            HocKyNamHoc hk = allAsc.get(i);
            if (namBatDau == null || (hk.getNamHoc() != null && hk.getNamHoc() >= namBatDau)) {
                result.add(hk);
            }
        }
        if (result.isEmpty()) {
            return List.of(allAsc.get(currentIdx));
        }
        return result;
    }

    /**
     * Cửa sổ học kỳ TKB (tối đa 2 kỳ gần nhất) đã lọc bỏ các học kỳ trước năm nhập học của sinh viên.
     */
    public List<HocKyOptionRow> findRecentTimetableTermOptionsForStudent(Integer namBatDau) {
        List<HocKyOptionRow> recent = findRecentTimetableTermOptions(false);
        if (namBatDau == null || recent.isEmpty()) {
            return recent;
        }
        List<HocKyOptionRow> filtered = recent.stream()
                .filter(hk -> hk.namHoc() != null && hk.namHoc() >= namBatDau)
                .toList();
        return filtered.isEmpty() ? List.of(recent.get(0)) : filtered;
    }

    /**
     * Danh sách học kỳ cho màn hình Đăng ký học phần của Sinh viên (bao gồm kỳ sắp mở, bỏ kỳ trước khóa học).
     */
    public List<HocKyOptionRow> findRegistrationTermOptionsForStudent(Integer namBatDau) {
        List<HocKyOptionRow> all = findAllOptions();
        if (namBatDau == null || all.isEmpty()) {
            return all;
        }
        List<HocKyOptionRow> filtered = all.stream()
                .filter(hk -> hk.namHoc() != null && hk.namHoc() >= namBatDau)
                .toList();
        return filtered.isEmpty() ? all : filtered;
    }

    /**
     * Cửa sổ học kỳ cho màn hình Thời khóa biểu / Xếp lịch:
     * luôn giữ tối đa 2 kỳ gần nhất (kỳ hiện tại + kỳ liền trước);
     * khi {@code includeUpcoming = true} (dành cho Admin/PĐT) bao gồm thêm các kỳ sắp mở sau kỳ hiện tại.
     */
    public List<HocKyOptionRow> findRecentTimetableTermOptions(boolean includeUpcoming) {
        List<HocKyNamHoc> allAsc = findAllSortedChronologicalAsc();
        if (allAsc.isEmpty()) {
            return List.of();
        }
        int currentIdx = resolveCurrentIndex(allAsc);
        int startIdx = Math.max(0, currentIdx - 1);
        int endExclusive = includeUpcoming ? allAsc.size() : Math.min(allAsc.size(), currentIdx + 1);

        List<HocKyOptionRow> result = new ArrayList<>();
        for (int i = endExclusive - 1; i >= startIdx; i--) {
            result.add(toOptionRow(allAsc.get(i)));
        }
        return result;
    }

    /**
     * Danh sách {@code maHK} của các học kỳ quá khứ nằm ngoài cửa sổ 2 kỳ gần nhất (cách kỳ hiện tại &gt; 2 kỳ).
     */
    public List<String> findExpiredScheduleTermIds() {
        List<HocKyNamHoc> allAsc = findAllSortedChronologicalAsc();
        if (allAsc.size() <= 2) {
            return List.of();
        }
        int currentIdx = resolveCurrentIndex(allAsc);
        int cutoffExclusive = Math.max(0, currentIdx - 1);
        if (cutoffExclusive == 0) {
            return List.of();
        }
        LocalDate today = currentDate();
        return allAsc.subList(0, cutoffExclusive).stream()
                .filter(hk -> hk.getNgayKetThuc() == null || hk.getNgayKetThuc().isBefore(today))
                .map(hk -> hk.getMaHK())
                .toList();
    }

    public boolean isPastEndedTerm(HocKyNamHoc hk) {
        return hk != null && hk.getNgayKetThuc() != null && hk.getNgayKetThuc().isBefore(currentDate());
    }

    private LocalDate currentDate() {
        return clock != null ? LocalDate.now(clock) : LocalDate.now();
    }

    private List<HocKyNamHoc> findAllSortedChronologicalAsc() {
        List<HocKyNamHoc> list = new ArrayList<>(findAll());
        list.sort(Comparator
                .comparing((HocKyNamHoc hk) -> hk.getNgayBatDau(), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing((HocKyNamHoc hk) -> hk.getNamHoc(), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing((HocKyNamHoc hk) -> hk.getMaHK(), Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    private int resolveCurrentIndex(List<HocKyNamHoc> allAsc) {
        HocKyNamHoc current = getCurrentTerm();
        if (current != null && current.getMaHK() != null) {
            for (int i = 0; i < allAsc.size(); i++) {
                if (current.getMaHK().equals(allAsc.get(i).getMaHK())) {
                    return i;
                }
            }
        }
        return allAsc.size() - 1;
    }

    public HocKyNamHoc getCurrentTerm() {
        LocalDate today = clock != null ? LocalDate.now(clock) : LocalDate.now();
        List<HocKyNamHoc> covering = hocKyNamHocRepository.findCoveringTerms(today);
        if (!covering.isEmpty()) {
            return covering.get(0);
        }
        List<HocKyNamHoc> started = hocKyNamHocRepository.findStartedBeforeOrOn(today);
        if (!started.isEmpty()) {
            return started.get(0);
        }
        return hocKyNamHocRepository.findTopByOrderByNamHocDescMaHKDesc().orElse(null);
    }

    public HocKyOptionRow getCurrentTermOption() {
        HocKyNamHoc current = getCurrentTerm();
        return current != null ? toOptionRow(current) : null;
    }

    private HocKyOptionRow toOptionRow(HocKyNamHoc hk) {
        return new HocKyOptionRow(hk.getMaHK(), hk.getTenHK(), hk.getNamHoc());
    }

    public HocKyNamHoc getOrThrow(String maHK) {
        return hocKyNamHocRepository.findById(maHK)
                .orElseThrow(() -> new ResourceNotFoundException("hocky.notFound", maHK));
    }

    public HocKyForm getForm(String maHK) {
        HocKyNamHoc hk = getOrThrow(maHK);
        HocKyForm form = new HocKyForm();
        form.setMaHK(hk.getMaHK());
        form.setTenHK(hk.getTenHK());
        form.setNamHoc(hk.getNamHoc());
        form.setNgayBatDau(hk.getNgayBatDau());
        form.setNgayKetThuc(hk.getNgayKetThuc());
        form.setNgayMoDangKy(hk.getNgayMoDangKy());
        form.setNgayDongDangKy(hk.getNgayDongDangKy());
        form.setHanRutHocPhan(hk.getHanRutHocPhan());
        form.setHanKhoaDiem(hk.getHanKhoaDiem());
        return form;
    }

    @Transactional
    public void create(HocKyForm form) {
        String ma = form.getMaHK().trim();
        if (hocKyNamHocRepository.existsById(ma)) {
            throw new DuplicateResourceException("hocky.maHK.duplicate", ma);
        }
        validateDates(null, form);
        HocKyNamHoc hk = new HocKyNamHoc(
                ma, form.getTenHK().trim(), form.getNamHoc(), form.getNgayBatDau(), form.getNgayKetThuc()
        );
        applyMilestones(hk, form);
        hocKyNamHocRepository.save(hk);
    }

    @Transactional
    public void update(String maHK, HocKyForm form) {
        HocKyNamHoc hk = getOrThrow(maHK);
        validateDates(maHK, form);
        hk.setTenHK(form.getTenHK().trim());
        hk.setNamHoc(form.getNamHoc());
        hk.setNgayBatDau(form.getNgayBatDau());
        hk.setNgayKetThuc(form.getNgayKetThuc());
        applyMilestones(hk, form);
    }

    @Transactional
    public void delete(String maHK) {
        HocKyNamHoc hk = getOrThrow(maHK);
        if (lopHocPhanRepository.existsByHocKy_MaHK(maHK)) {
            throw new BusinessRuleException("hocky.delete.inUse", hk.getTenHK());
        }
        hocKyNamHocRepository.delete(hk);
    }

    private void applyMilestones(HocKyNamHoc hk, HocKyForm form) {
        hk.setNgayMoDangKy(form.getNgayMoDangKy());
        hk.setNgayDongDangKy(form.getNgayDongDangKy());
        hk.setHanRutHocPhan(form.getHanRutHocPhan());
        hk.setHanKhoaDiem(form.getHanKhoaDiem());
    }

    private void validateDates(String excludeMaHK, HocKyForm form) {
        LocalDate start = form.getNgayBatDau();
        LocalDate end = form.getNgayKetThuc();
        if (start == null || end == null) {
            throw new BusinessRuleException("hocky.dateRequired");
        }
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("hocky.dateOrder");
        }
        if (hocKyNamHocRepository.existsOverlappingTerm(excludeMaHK, start, end)) {
            List<HocKyNamHoc> overlaps = hocKyNamHocRepository.findOverlappingTerms(excludeMaHK, start, end);
            String conflictTerm = (overlaps != null && !overlaps.isEmpty())
                    ? overlaps.get(0).getTenHK() + " (" + overlaps.get(0).getMaHK() + ")"
                    : "khác trong hệ thống";
            throw new BusinessRuleException("hocky.dateOverlap", conflictTerm);
        }
        LocalDate regOpen = form.getNgayMoDangKy();
        LocalDate regClose = form.getNgayDongDangKy();
        LocalDate withdrawDeadline = form.getHanRutHocPhan();
        LocalDate gradeLock = form.getHanKhoaDiem();

        if (regOpen != null && regClose != null && regClose.isBefore(regOpen)) {
            throw new BusinessRuleException("hocky.milestoneOrder");
        }
        if (regOpen != null && withdrawDeadline != null && withdrawDeadline.isBefore(regOpen)) {
            throw new BusinessRuleException("hocky.milestoneOrder");
        }
        if (regClose != null && withdrawDeadline != null && withdrawDeadline.isBefore(regClose)) {
            throw new BusinessRuleException("hocky.milestoneOrder");
        }
        if (gradeLock != null && gradeLock.isBefore(start)) {
            throw new BusinessRuleException("hocky.gradeLockBeforeStart");
        }
    }
}
