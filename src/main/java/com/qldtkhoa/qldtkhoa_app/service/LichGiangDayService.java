package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.dto.LopHocPhanOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.RegisteredCourseTimetableRow;
import com.qldtkhoa.qldtkhoa_app.dto.TimetableSlot;
import com.qldtkhoa.qldtkhoa_app.dto.UnscheduledCourseRow;
import com.qldtkhoa.qldtkhoa_app.entity.DangKyHocPhan;
import com.qldtkhoa.qldtkhoa_app.entity.LichGiangDay;
import com.qldtkhoa.qldtkhoa_app.entity.LopHocPhan;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.repository.DangKyHocPhanRepository;
import com.qldtkhoa.qldtkhoa_app.repository.LichGiangDayRepository;
import com.qldtkhoa.qldtkhoa_app.repository.LopHocPhanRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class LichGiangDayService {

    private static final List<TrangThaiDangKy> ACTIVE_REG_STATUSES =
            List.of(TrangThaiDangKy.HOP_LE, TrangThaiDangKy.CAM_THI);

    private final LichGiangDayRepository lichGiangDayRepository;
    private final DangKyHocPhanRepository dangKyHocPhanRepository;
    private final LopHocPhanRepository lopHocPhanRepository;
    private final HocKyService hocKyService;
    private final AuditService auditService;

    public LichGiangDayService(LichGiangDayRepository lichGiangDayRepository,
                               DangKyHocPhanRepository dangKyHocPhanRepository,
                               LopHocPhanRepository lopHocPhanRepository) {
        this(lichGiangDayRepository, dangKyHocPhanRepository, lopHocPhanRepository, null, null);
    }

    @Autowired
    public LichGiangDayService(LichGiangDayRepository lichGiangDayRepository,
                               DangKyHocPhanRepository dangKyHocPhanRepository,
                               LopHocPhanRepository lopHocPhanRepository,
                               HocKyService hocKyService,
                               AuditService auditService) {
        this.lichGiangDayRepository = lichGiangDayRepository;
        this.dangKyHocPhanRepository = dangKyHocPhanRepository;
        this.lopHocPhanRepository = lopHocPhanRepository;
        this.hocKyService = hocKyService;
        this.auditService = auditService;
    }

    public long countPurgeableOldSchedules() {
        if (hocKyService == null) {
            return 0L;
        }
        List<String> expiredTermIds = hocKyService.findExpiredScheduleTermIds();
        if (expiredTermIds.isEmpty()) {
            return 0L;
        }
        return lichGiangDayRepository.countByLopHocPhan_HocKy_MaHKIn(expiredTermIds);
    }

    @Transactional
    public int purgeOldSchedules(String actor) {
        if (hocKyService == null) {
            return 0;
        }
        List<String> expiredTermIds = hocKyService.findExpiredScheduleTermIds();
        if (expiredTermIds.isEmpty()) {
            return 0;
        }
        int deleted = lichGiangDayRepository.deleteByHocKyIds(expiredTermIds);
        if (deleted > 0 && auditService != null) {
            auditService.logAs(
                    actor,
                    "PURGE_OLD_SCHEDULES",
                    "LichGiangDay",
                    String.join(",", expiredTermIds),
                    deleted + " ca học",
                    "0 ca học",
                    "Dọn lịch giảng dạy quá khứ (> 2 kỳ), giữ nguyên Lớp HP và Điểm"
            );
        }
        return deleted;
    }

    public List<TimetableSlot> getLecturerTimetable(String maNS, String maHK) {
        List<LichGiangDay> schedules = lichGiangDayRepository.findLecturerWeeklyTimetable(
                maNS, maHK, TrangThaiLop.DA_HUY);
        return schedules.stream().map(this::toSlot).toList();
    }

    public List<TimetableSlot> getStudentTimetable(String maSV, String maHK) {
        List<LichGiangDay> schedules = lichGiangDayRepository.findStudentWeeklyTimetable(
                maSV, maHK, ACTIVE_REG_STATUSES, TrangThaiLop.DA_HUY);
        if (schedules == null) {
            schedules = List.of();
        }
        return schedules.stream().map(this::toSlot).toList();
    }

    public List<RegisteredCourseTimetableRow> getRegisteredCoursesSummary(String maSV, String maHK) {
        List<DangKyHocPhan> activeRegs = dangKyHocPhanRepository
                .findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK(maSV, maHK).stream()
                .filter(this::isActiveRegistration)
                .toList();
        if (activeRegs.isEmpty()) {
            return List.of();
        }
        List<String> lhpIds = activeRegs.stream().map(dk -> dk.getLopHocPhan().getMaLHP()).distinct().toList();
        Map<String, List<LichGiangDay>> scheduleMap = lichGiangDayRepository.findByMaLHPIn(lhpIds).stream()
                .collect(Collectors.groupingBy(lgd -> lgd.getLopHocPhan().getMaLHP()));

        List<RegisteredCourseTimetableRow> result = new ArrayList<>();
        for (DangKyHocPhan dk : activeRegs) {
            LopHocPhan lhp = dk.getLopHocPhan();
            List<LichGiangDay> schedules = scheduleMap.getOrDefault(lhp.getMaLHP(), List.of());
            String scheduleText = schedules.isEmpty()
                    ? "Chờ xếp lịch"
                    : schedules.stream()
                        .map(s -> (s.getThuTrongTuan() == 8 ? "Chủ nhật" : "Thứ " + s.getThuTrongTuan())
                                + " (Tiết " + s.getTietBatDau() + "-" + s.getTietKetThuc() + ", P." + s.getPhongHoc() + ")")
                        .collect(Collectors.joining(" • "));
            String tenGV = (lhp.getGiangVien() != null && lhp.getGiangVien().getNhanSu() != null)
                    ? lhp.getGiangVien().getNhanSu().getHoTen()
                    : "Chưa phân công";
            result.add(new RegisteredCourseTimetableRow(
                    lhp.getMaLHP(),
                    lhp.getMonHoc().getMaMon(),
                    lhp.getMonHoc().getTenMon(),
                    lhp.getMonHoc().getSoTinChi(),
                    tenGV,
                    scheduleText,
                    lhp.getTrangThaiLop().getLabel()
            ));
        }
        return result;
    }

    public List<TimetableSlot> getRoomTimetable(String phongHoc, String maHK) {
        List<LichGiangDay> schedules = lichGiangDayRepository.findRoomWeeklyTimetable(
                phongHoc, maHK, TrangThaiLop.DA_HUY);
        return schedules.stream().map(this::toSlot).toList();
    }

    public List<String> getDistinctRooms(String maHK) {
        return lichGiangDayRepository.findDistinctPhongHocByHocKy(maHK);
    }

    public List<UnscheduledCourseRow> getUnscheduledRegisteredCourses(String maSV, String maHK) {
        List<DangKyHocPhan> activeRegs = dangKyHocPhanRepository
                .findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK(maSV, maHK).stream()
                .filter(this::isActiveRegistration)
                .toList();
        if (activeRegs.isEmpty()) {
            return List.of();
        }
        List<String> lhpIds = activeRegs.stream().map(dk -> dk.getLopHocPhan().getMaLHP()).distinct().toList();
        Map<String, List<LichGiangDay>> scheduleMap = lichGiangDayRepository.findByMaLHPIn(lhpIds).stream()
                .collect(Collectors.groupingBy(lgd -> lgd.getLopHocPhan().getMaLHP()));

        List<UnscheduledCourseRow> result = new ArrayList<>();
        for (DangKyHocPhan dk : activeRegs) {
            LopHocPhan lhp = dk.getLopHocPhan();
            if (scheduleMap.getOrDefault(lhp.getMaLHP(), List.of()).isEmpty()) {
                String tenGV = (lhp.getGiangVien() != null && lhp.getGiangVien().getNhanSu() != null)
                        ? lhp.getGiangVien().getNhanSu().getHoTen()
                        : "Chưa phân công";
                result.add(new UnscheduledCourseRow(
                        lhp.getMaLHP(),
                        lhp.getMonHoc().getMaMon(),
                        lhp.getMonHoc().getTenMon(),
                        lhp.getMonHoc().getSoTinChi(),
                        tenGV,
                        lhp.getTrangThaiLop().getLabel()
                ));
            }
        }
        return result;
    }

    public List<LopHocPhan> getUnscheduledSections(String maHK) {
        return lopHocPhanRepository.findUnscheduledSections(maHK, TrangThaiLop.DA_HUY);
    }

    public List<LopHocPhanOptionRow> getUnscheduledSectionOptions(String maHK) {
        return getUnscheduledSections(maHK).stream().map(this::toOptionRow).toList();
    }

    public List<LopHocPhan> getActiveSections(String maHK) {
        return lopHocPhanRepository.findActiveSectionsByHocKy(maHK, TrangThaiLop.DA_HUY);
    }

    public List<LopHocPhanOptionRow> getActiveSectionOptions(String maHK) {
        return getActiveSections(maHK).stream().map(this::toOptionRow).toList();
    }

    private LopHocPhanOptionRow toOptionRow(LopHocPhan lhp) {
        return new LopHocPhanOptionRow(
                lhp.getMaLHP(),
                lhp.getMonHoc() != null ? lhp.getMonHoc().getMaMon() : "",
                lhp.getMonHoc() != null ? lhp.getMonHoc().getTenMon() : "",
                lhp.getMonHoc() != null ? lhp.getMonHoc().getSoTinChi() : null
        );
    }

    private boolean isActiveRegistration(DangKyHocPhan dk) {
        return (dk.getTrangThaiDangKy() == TrangThaiDangKy.HOP_LE || dk.getTrangThaiDangKy() == TrangThaiDangKy.CAM_THI)
                && dk.getLopHocPhan() != null
                && dk.getLopHocPhan().getTrangThaiLop() != TrangThaiLop.DA_HUY;
    }

    private TimetableSlot toSlot(LichGiangDay s) {
        return new TimetableSlot(
                s.getThuTrongTuan(),
                s.getTietBatDau(),
                s.getTietKetThuc(),
                s.getLopHocPhan().getMonHoc().getTenMon(),
                s.getLopHocPhan().getMaLHP(),
                s.getPhongHoc(),
                (s.getLopHocPhan().getGiangVien() != null && s.getLopHocPhan().getGiangVien().getNhanSu() != null)
                        ? s.getLopHocPhan().getGiangVien().getNhanSu().getHoTen()
                        : "Chưa phân công"
        );
    }
}
