package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.dto.DangKyItemRow;
import com.qldtkhoa.qldtkhoa_app.entity.*;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiSinhVien;
import com.qldtkhoa.qldtkhoa_app.entity.id.DangKyHocPhanId;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DangKyHocPhanServiceTest {

    @Mock
    private DangKyHocPhanRepository dangKyHocPhanRepository;

    @Mock
    private LopHocPhanRepository lopHocPhanRepository;

    @Mock
    private SinhVienRepository sinhVienRepository;

    @Mock
    private DieuKienMonHocRepository dieuKienMonHocRepository;

    @Mock
    private KetQuaHocTapRepository ketQuaHocTapRepository;

    @Mock
    private LichGiangDayRepository lichGiangDayRepository;

    @Mock
    private ThongKeLopHocPhanViewRepository thongKeLopHocPhanViewRepository;

    @Mock
    private ChuongTrinhDaoTaoRepository chuongTrinhDaoTaoRepository;

    @Mock
    private HocKyNamHocRepository hocKyNamHocRepository;

    @Mock
    private AcademicPolicy academicPolicy;

    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2024-09-05T00:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));

    @InjectMocks
    private DangKyHocPhanService dangKyHocPhanService;

    @Test
    @DisplayName("register: Chưa đạt môn tiên quyết sẽ bị từ chối đăng ký")
    void register_prerequisiteNotMet_throwsBusinessRuleException() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("23020001")).thenReturn(Optional.of(sv));

        MonHoc mh = mock(MonHoc.class);
        when(mh.getMaMon()).thenReturn("INT2204");

        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("HK1_2024");

        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhp.getMonHoc()).thenReturn(mh);
        when(lhp.getHocKy()).thenReturn(hk);

        when(lopHocPhanRepository.findByIdForUpdate("INT2204_1")).thenReturn(Optional.of(lhp));
        when(dangKyHocPhanRepository.findById(any())).thenReturn(Optional.empty());
        when(dangKyHocPhanRepository.existsActiveCourseInTerm(
                eq("23020001"), eq("INT2204"), eq("HK1_2024"), anyCollection(), eq(TrangThaiLop.DA_HUY)
        )).thenReturn(false);

        MonHoc mhPrereq = mock(MonHoc.class);
        when(mhPrereq.getMaMon()).thenReturn("INT1001");
        when(mhPrereq.getTenMon()).thenReturn("Tin học đại cương");

        DieuKienMonHoc dk = mock(DieuKienMonHoc.class);
        when(dk.getMonTienQuyet()).thenReturn(mhPrereq);

        when(dieuKienMonHocRepository.findByMonHoc_MaMon("INT2204")).thenReturn(List.of(dk));
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(ketQuaHocTapRepository.hasPassedSubjectBeforeTerm(
                eq("23020001"), eq("INT1001"), eq(4.0), any(), eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)
        )).thenReturn(false);

        assertThatThrownBy(() -> dangKyHocPhanService.register("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.prerequisiteMissing");
    }

    @Test
    @DisplayName("register: Sinh viên đang bị Cấm thi ở lớp này không được tự đăng ký lại để gỡ Cấm thi")
    void register_examBannedStudent_throwsBusinessRuleException() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("23020001")).thenReturn(Optional.of(sv));

        MonHoc mh = mock(MonHoc.class);
        when(mh.getMaMon()).thenReturn("INT2204");
        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("HK1_2024");
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhp.getMonHoc()).thenReturn(mh);
        when(lhp.getHocKy()).thenReturn(hk);
        when(lopHocPhanRepository.findByIdForUpdate("INT2204_1")).thenReturn(Optional.of(lhp));

        DangKyHocPhan banned = mock(DangKyHocPhan.class);
        when(banned.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.CAM_THI);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("23020001", "INT2204_1")))
                .thenReturn(Optional.of(banned));

        assertThatThrownBy(() -> dangKyHocPhanService.register("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.error.examBannedReRegister");
    }

    @Test
    @DisplayName("register: Vượt quá giới hạn tín chỉ tối đa trong kỳ sẽ ném BusinessRuleException")
    void register_exceedMaxCredits_throwsBusinessRuleException() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("23020001")).thenReturn(Optional.of(sv));

        MonHoc mh = mock(MonHoc.class);
        when(mh.getMaMon()).thenReturn("INT2204");
        when(mh.getSoTinChi()).thenReturn(3);

        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("HK1_2024");

        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhp.getMonHoc()).thenReturn(mh);
        when(lhp.getHocKy()).thenReturn(hk);

        when(lopHocPhanRepository.findByIdForUpdate("INT2204_1")).thenReturn(Optional.of(lhp));
        when(dangKyHocPhanRepository.findById(any(DangKyHocPhanId.class))).thenReturn(Optional.empty());
        when(dieuKienMonHocRepository.findByMonHoc_MaMon("INT2204")).thenReturn(List.of());

        MonHoc mhOld = mock(MonHoc.class);
        when(mhOld.getSoTinChi()).thenReturn(24);
        LopHocPhan lhpOld = mock(LopHocPhan.class);
        when(lhpOld.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhpOld.getMonHoc()).thenReturn(mhOld);
        DangKyHocPhan curDk = mock(DangKyHocPhan.class);
        when(curDk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(curDk.getLopHocPhan()).thenReturn(lhpOld);

        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("23020001", "HK1_2024"))
                .thenReturn(List.of(curDk));
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);

        assertThatThrownBy(() -> dangKyHocPhanService.register("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.maxCreditsExceeded");
    }

    @Test
    @DisplayName("register: Khóa SinhVien trước LopHocPhan theo thứ tự nhất quán và lưu bằng saveAndFlush")
    void register_validRequest_locksStudentThenSectionAndFlushes() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getMaSV()).thenReturn("23020001");
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("23020001")).thenReturn(Optional.of(sv));

        MonHoc mh = mock(MonHoc.class);
        when(mh.getMaMon()).thenReturn("INT2204");
        when(mh.getSoTinChi()).thenReturn(3);
        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("HK1_2024");
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getMaLHP()).thenReturn("INT2204_1");
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhp.getSiSoToiDa()).thenReturn(40);
        when(lhp.getMonHoc()).thenReturn(mh);
        when(lhp.getHocKy()).thenReturn(hk);

        when(lopHocPhanRepository.findByIdForUpdate("INT2204_1")).thenReturn(Optional.of(lhp));
        when(dangKyHocPhanRepository.findById(any(DangKyHocPhanId.class))).thenReturn(Optional.empty());
        when(dangKyHocPhanRepository.existsActiveCourseInTerm(any(), any(), any(), anyCollection(), any())).thenReturn(false);
        when(dieuKienMonHocRepository.findByMonHoc_MaMon("INT2204")).thenReturn(List.of());
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("23020001", "HK1_2024")).thenReturn(List.of());
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of());
        when(dangKyHocPhanRepository.countByLopHocPhan_MaLHPAndTrangThaiDangKyIn(eq("INT2204_1"), anyCollection())).thenReturn(10L);

        dangKyHocPhanService.register("23020001", "INT2204_1");

        InOrder inOrder = inOrder(sinhVienRepository, lopHocPhanRepository, dangKyHocPhanRepository);
        inOrder.verify(sinhVienRepository).findByIdForUpdate("23020001");
        inOrder.verify(lopHocPhanRepository).findByIdForUpdate("INT2204_1");
        inOrder.verify(dangKyHocPhanRepository).saveAndFlush(any(DangKyHocPhan.class));
    }

    @Test
    @DisplayName("withdraw: Lớp học phần đã chốt danh sách sẽ không được phép rút lớp")
    void withdraw_sectionLocked_throwsBusinessRuleException() {
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getMaLHP()).thenReturn("INT2204_1");
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.DA_CHOT_DANH_SACH);

        DangKyHocPhan dk = mock(DangKyHocPhan.class);
        when(dk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dk.getLopHocPhan()).thenReturn(lhp);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("23020001", "INT2204_1"))).thenReturn(Optional.of(dk));

        assertThatThrownBy(() -> dangKyHocPhanService.withdraw("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.withdraw.locked");
    }

    @Test
    @DisplayName("withdraw: Lớp học phần đã bị hủy sẽ không được phép rút lớp")
    void withdraw_sectionCancelled_throwsBusinessRuleException() {
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getMaLHP()).thenReturn("INT2204_1");
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.DA_HUY);

        DangKyHocPhan dk = mock(DangKyHocPhan.class);
        when(dk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dk.getLopHocPhan()).thenReturn(lhp);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("23020001", "INT2204_1"))).thenReturn(Optional.of(dk));

        assertThatThrownBy(() -> dangKyHocPhanService.withdraw("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.withdraw.cancelled");
    }

    @Test
    @DisplayName("withdraw: Môn học đã có điểm quá trình hoặc điểm tổng sẽ không được phép rút lớp")
    void withdraw_alreadyHasProcessGrade_throwsBusinessRuleException() {
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);

        DangKyHocPhan dk = mock(DangKyHocPhan.class);
        when(dk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dk.getLopHocPhan()).thenReturn(lhp);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("23020001", "INT2204_1"))).thenReturn(Optional.of(dk));

        KetQuaHocTap kq = mock(KetQuaHocTap.class);
        when(kq.getDiemQuaTrinh()).thenReturn(7.5);
        when(ketQuaHocTapRepository.findById_MaSVAndId_MaLHP("23020001", "INT2204_1")).thenReturn(Optional.of(kq));

        assertThatThrownBy(() -> dangKyHocPhanService.withdraw("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.withdrawGraded");
    }

    @Test
    @DisplayName("withdraw: Môn học đã có điểm cuối kỳ (chưa có điểm tổng) cũng không được phép rút lớp")
    void withdraw_hasFinalExamScore_throwsBusinessRuleException() {
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);

        DangKyHocPhan dk = mock(DangKyHocPhan.class);
        when(dk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dk.getLopHocPhan()).thenReturn(lhp);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("23020001", "INT2204_1"))).thenReturn(Optional.of(dk));

        KetQuaHocTap kq = mock(KetQuaHocTap.class);
        when(kq.getDiemQuaTrinh()).thenReturn(null);
        when(kq.getDiemGiuaKy()).thenReturn(null);
        when(kq.getDiemCuoiKy()).thenReturn(7.5);
        when(ketQuaHocTapRepository.findById_MaSVAndId_MaLHP("23020001", "INT2204_1")).thenReturn(Optional.of(kq));

        assertThatThrownBy(() -> dangKyHocPhanService.withdraw("23020001", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.withdrawGraded");
    }

    @Test
    @DisplayName("register: Sinh viên Bảo lưu, lớp Đã chốt, hoặc ngoài cửa sổ đăng ký đều bị từ chối")
    void register_statusSectionAndWindowGuards() {
        SinhVien paused = mock(SinhVien.class);
        when(paused.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.BAO_LUU);
        when(sinhVienRepository.findByIdForUpdate("SV01")).thenReturn(Optional.of(paused));

        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "LHP01"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.statusNotAllowed");

        SinhVien active = mock(SinhVien.class);
        when(active.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("SV01")).thenReturn(Optional.of(active));

        LopHocPhan locked = mock(LopHocPhan.class);
        when(locked.getTrangThaiLop()).thenReturn(TrangThaiLop.DA_CHOT_DANH_SACH);
        when(lopHocPhanRepository.findByIdForUpdate("LHP01")).thenReturn(Optional.of(locked));

        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "LHP01"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.sectionNotOpen");

        HocKyNamHoc closedTerm = mock(HocKyNamHoc.class);
        when(closedTerm.getMaHK()).thenReturn("HK_CLOSED");
        when(closedTerm.getNgayMoDangKy()).thenReturn(LocalDate.of(2024, 8, 1));
        when(closedTerm.getNgayDongDangKy()).thenReturn(LocalDate.of(2024, 8, 31));
        LopHocPhan openLhp = mock(LopHocPhan.class);
        when(openLhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(openLhp.getHocKy()).thenReturn(closedTerm);
        when(lopHocPhanRepository.findByIdForUpdate("LHP01")).thenReturn(Optional.of(openLhp));

        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "LHP01"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey")
                .isEqualTo("reg.windowClosed");
    }

    @Test
    @DisplayName("register: Trùng lớp, trùng môn trong kỳ, trùng lịch và lớp hết chỗ đều ném BusinessRuleException")
    void register_duplicateSubjectConflictAndCapacityFull() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("SV01")).thenReturn(Optional.of(sv));

        MonHoc mh = mock(MonHoc.class);
        when(mh.getMaMon()).thenReturn("INT2204");
        when(mh.getTenMon()).thenReturn("OOP");
        when(mh.getSoTinChi()).thenReturn(3);
        HocKyNamHoc hk = mock(HocKyNamHoc.class);
        when(hk.getMaHK()).thenReturn("HK1");
        LopHocPhan lhp = mock(LopHocPhan.class);
        when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhp.getMonHoc()).thenReturn(mh);
        when(lhp.getHocKy()).thenReturn(hk);
        when(lhp.getSiSoToiDa()).thenReturn(40);
        when(lopHocPhanRepository.findByIdForUpdate("INT2204_1")).thenReturn(Optional.of(lhp));

        DangKyHocPhan dupSec = mock(DangKyHocPhan.class);
        when(dupSec.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("SV01", "INT2204_1")))
                .thenReturn(Optional.of(dupSec));
        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.duplicateSection");

        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("SV01", "INT2204_1")))
                .thenReturn(Optional.empty());
        when(dangKyHocPhanRepository.existsActiveCourseInTerm(
                eq("SV01"), eq("INT2204"), eq("HK1"), anyCollection(), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(true);
        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.duplicateSubject");

        when(dangKyHocPhanRepository.existsActiveCourseInTerm(
                eq("SV01"), eq("INT2204"), eq("HK1"), anyCollection(), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(false);
        when(dieuKienMonHocRepository.findByMonHoc_MaMon("INT2204")).thenReturn(List.of());
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);

        MonHoc mhCur = mock(MonHoc.class);
        when(mhCur.getSoTinChi()).thenReturn(3);
        when(mhCur.getTenMon()).thenReturn("Cơ sở dữ liệu");
        LopHocPhan lhpCur = mock(LopHocPhan.class);
        when(lhpCur.getMaLHP()).thenReturn("CSDL_1");
        when(lhpCur.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhpCur.getMonHoc()).thenReturn(mhCur);
        DangKyHocPhan curDk = mock(DangKyHocPhan.class);
        when(curDk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(curDk.getLopHocPhan()).thenReturn(lhpCur);
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV01", "HK1"))
                .thenReturn(List.of(curDk));

        LichGiangDay sNew = mock(LichGiangDay.class);
        when(sNew.getLopHocPhan()).thenReturn(lhp);
        when(lhp.getMaLHP()).thenReturn("INT2204_1");
        when(sNew.getThuTrongTuan()).thenReturn(2);
        when(sNew.getTietBatDau()).thenReturn(2);
        when(sNew.getTietKetThuc()).thenReturn(4);
        LichGiangDay sCur = mock(LichGiangDay.class);
        when(sCur.getLopHocPhan()).thenReturn(lhpCur);
        when(sCur.getThuTrongTuan()).thenReturn(2);
        when(sCur.getTietBatDau()).thenReturn(1);
        when(sCur.getTietKetThuc()).thenReturn(3);
        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of(sNew, sCur));

        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.scheduleConflict");

        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of());
        when(dangKyHocPhanRepository.countByLopHocPhan_MaLHPAndTrangThaiDangKyIn(eq("INT2204_1"), anyCollection()))
                .thenReturn(40L);
        assertThatThrownBy(() -> dangKyHocPhanService.register("SV01", "INT2204_1"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.sectionFull");
    }

    @Test
    @DisplayName("withdraw & evaluateSectionEligibility: Rút lớp thành công, quá hạn bị chặn và kiểm tra ngoài CTĐT")
    void withdrawAndEligibility_coverHappyAndBlockPaths() {
        HocKyNamHoc expiredHk = mock(HocKyNamHoc.class);
        when(expiredHk.getHanRutHocPhan()).thenReturn(LocalDate.of(2024, 9, 1));
        LopHocPhan lhpExpired = mock(LopHocPhan.class);
        when(lhpExpired.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhpExpired.getHocKy()).thenReturn(expiredHk);
        DangKyHocPhan dkExpired = mock(DangKyHocPhan.class);
        when(dkExpired.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dkExpired.getLopHocPhan()).thenReturn(lhpExpired);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("SV01", "LHP_EXP")))
                .thenReturn(Optional.of(dkExpired));

        assertThatThrownBy(() -> dangKyHocPhanService.withdraw("SV01", "LHP_EXP"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.withdraw.deadlinePassed");

        HocKyNamHoc validHk = mock(HocKyNamHoc.class);
        when(validHk.getHanRutHocPhan()).thenReturn(LocalDate.of(2024, 9, 20));
        LopHocPhan lhpOk = mock(LopHocPhan.class);
        when(lhpOk.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        when(lhpOk.getHocKy()).thenReturn(validHk);
        DangKyHocPhan dkOk = mock(DangKyHocPhan.class);
        when(dkOk.getTrangThaiDangKy()).thenReturn(TrangThaiDangKy.HOP_LE);
        when(dkOk.getLopHocPhan()).thenReturn(lhpOk);
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("SV01", "LHP_OK")))
                .thenReturn(Optional.of(dkOk));
        when(ketQuaHocTapRepository.findById_MaSVAndId_MaLHP("SV01", "LHP_OK")).thenReturn(Optional.empty());

        dangKyHocPhanService.withdraw("SV01", "LHP_OK");
        verify(dkOk).setTrangThaiDangKy(TrangThaiDangKy.DA_RUT_LOP);
        verify(dangKyHocPhanRepository).saveAndFlush(dkOk);

        // evaluateSectionEligibility: đánh dấu cảnh báo ngoài CTĐT
        NganhHoc nganh = mock(NganhHoc.class);
        when(nganh.getMaNganh()).thenReturn("CNTT");
        KhoaNhapHoc khoa = mock(KhoaNhapHoc.class);
        when(khoa.getMaKhoaHoc()).thenReturn("K65");
        LopHanhChinh lhc = mock(LopHanhChinh.class);
        when(lhc.getNganhHoc()).thenReturn(nganh);
        when(lhc.getKhoaNhapHoc()).thenReturn(khoa);
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sv.getLopHanhChinh()).thenReturn(lhc);

        MonHoc mhOpen = mock(MonHoc.class);
        when(mhOpen.getMaMon()).thenReturn("OPT01");
        when(mhOpen.getTenMon()).thenReturn("Tự chọn mở");
        when(mhOpen.getSoTinChi()).thenReturn(2);
        LopHocPhan openSec = mock(LopHocPhan.class);
        when(openSec.getMaLHP()).thenReturn("OPT01_1");
        when(openSec.getMonHoc()).thenReturn(mhOpen);
        when(openSec.getSiSoToiDa()).thenReturn(50);

        when(lopHocPhanRepository.findByHocKy_MaHKAndTrangThaiLop("HK1", TrangThaiLop.CHO_MO))
                .thenReturn(List.of(openSec));
        when(sinhVienRepository.findByIdWithDetails("SV01")).thenReturn(Optional.of(sv));
        when(hocKyNamHocRepository.findById("HK1")).thenReturn(Optional.of(validHk));
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV01", "HK1"))
                .thenReturn(List.of());
        when(lichGiangDayRepository.findByMaLHPIn(List.of("OPT01_1"))).thenReturn(List.of());
        when(thongKeLopHocPhanViewRepository.findByMaHKOrderByTenMonAsc("HK1")).thenReturn(List.of());
        when(dangKyHocPhanRepository.countActiveByMaLHPIn(eq(List.of("OPT01_1")), anyCollection()))
                .thenReturn(List.of());
        when(dieuKienMonHocRepository.findByMonHoc_MaMonIn(List.of("OPT01"))).thenReturn(List.of());
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(ketQuaHocTapRepository.findPassedMaMonBeforeTerm(any(), anyDouble(), any(), any(), any()))
                .thenReturn(List.of());
        MonHoc ctdtMon = mock(MonHoc.class);
        when(ctdtMon.getMaMon()).thenReturn("INT2204");
        ChuongTrinhDaoTao ctdt = mock(ChuongTrinhDaoTao.class);
        when(ctdt.getMonHoc()).thenReturn(ctdtMon);
        when(chuongTrinhDaoTaoRepository.findByNganhHoc_MaNganhAndKhoaNhapHoc_MaKhoaHocOrderByHocKyChuanAscMonHoc_TenMonAsc("CNTT", "K65"))
                .thenReturn(List.of(ctdt));

        List<DangKyItemRow> items = dangKyHocPhanService.evaluateSectionEligibility("SV01", "HK1");
        assertThat(items).hasSize(1);
        assertThat(items.get(0).blockReason()).isNull();
        assertThat(items.get(0).warningNote()).contains("ngoài khung CTĐT");
    }

    @Test
    @DisplayName("evaluateSectionEligibility: Chỉ hiện môn học cải thiện có điểm trong [4.0, 7.0), cùng loại HK1/HK2 và ở năm học sau")
    void evaluateSectionEligibility_improvementRules_filtersScoreAndTermParity() {
        KhoaNhapHoc k65 = new KhoaNhapHoc("K65", 2024);
        NganhHoc nganh = mock(NganhHoc.class);
        when(nganh.getMaNganh()).thenReturn("IT");
        LopHanhChinh lhc = mock(LopHanhChinh.class);
        when(lhc.getNganhHoc()).thenReturn(nganh);
        when(lhc.getKhoaNhapHoc()).thenReturn(k65);
        SinhVien sv = mock(SinhVien.class);
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sv.getLopHanhChinh()).thenReturn(lhc);

        HocKyNamHoc hk125 = new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025,
                LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15));
        HocKyNamHoc hk225 = new HocKyNamHoc("HK2_2025", "Học kỳ 2", 2025,
                LocalDate.of(2026, 2, 2), LocalDate.of(2026, 6, 20));
        hk225.setNgayMoDangKy(LocalDate.of(2024, 9, 1));
        hk225.setNgayDongDangKy(LocalDate.of(2024, 9, 10));
        HocKyNamHoc hk126 = new HocKyNamHoc("HK1_2026", "Học kỳ 1", 2026,
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 15));
        hk126.setNgayMoDangKy(LocalDate.of(2024, 9, 1));
        hk126.setNgayDongDangKy(LocalDate.of(2024, 9, 10));

        MonHoc mHigh = mockMon("M_HIGH", "Môn điểm cao 7.0", 3);
        MonHoc mElig = mockMon("M_ELIG", "Môn cải thiện 6.9", 3);
        MonHoc mParity = mockMon("M_PARITY", "Môn khác loại HK", 3);
        MonHoc mLow = mockMon("M_LOW", "Môn cải thiện 4.0", 2);

        LopHocPhan lhpHigh = mockSection("LHP_HIGH", mHigh, hk126);
        LopHocPhan lhpElig = mockSection("LHP_ELIG", mElig, hk126);
        LopHocPhan lhpParity = mockSection("LHP_PARITY", mParity, hk126);
        LopHocPhan lhpLow = mockSection("LHP_LOW", mLow, hk126);

        when(lopHocPhanRepository.findByHocKy_MaHKAndTrangThaiLop("HK1_2026", TrangThaiLop.CHO_MO))
                .thenReturn(List.of(lhpHigh, lhpElig, lhpParity, lhpLow));
        when(sinhVienRepository.findByIdWithDetails("SV65")).thenReturn(Optional.of(sv));
        when(hocKyNamHocRepository.findById("HK1_2026")).thenReturn(Optional.of(hk126));
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV65", "HK1_2026"))
                .thenReturn(List.of());
        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of());
        when(thongKeLopHocPhanViewRepository.findByMaHKOrderByTenMonAsc(any())).thenReturn(List.of());
        when(dangKyHocPhanRepository.countActiveByMaLHPIn(anyList(), anyCollection())).thenReturn(List.of());
        when(dieuKienMonHocRepository.findByMonHoc_MaMonIn(anyList())).thenReturn(List.of());
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxImprovementScore()).thenReturn(7.0);
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(ketQuaHocTapRepository.findPassedMaMonBeforeTerm(
                eq("SV65"), eq(4.0), any(), eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(List.of("M_HIGH", "M_ELIG", "M_PARITY", "M_LOW"));

        List<KetQuaHocTap> passedHk126 = List.of(
                mockPassedResult(mHigh, hk125, 7.0),
                mockPassedResult(mElig, hk125, 6.9),
                mockPassedResult(mParity, hk225, 5.5),
                mockPassedResult(mLow, hk125, 4.0)
        );
        when(ketQuaHocTapRepository.findPassedResultsBeforeTerm(
                eq("SV65"), eq(4.0), eq(LocalDate.of(2026, 9, 1)), eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(passedHk126);
        List<ChuongTrinhDaoTao> ctdtK65 = List.of(
                mockCtdt(mHigh, 1), mockCtdt(mElig, 1), mockCtdt(mParity, 2), mockCtdt(mLow, 1));
        when(chuongTrinhDaoTaoRepository.findByNganhHoc_MaNganhAndKhoaNhapHoc_MaKhoaHocOrderByHocKyChuanAscMonHoc_TenMonAsc("IT", "K65"))
                .thenReturn(ctdtK65);

        List<DangKyItemRow> hk126Items = dangKyHocPhanService.evaluateSectionEligibility("SV65", "HK1_2026");
        assertThat(hk126Items).extracting(DangKyItemRow::maMon)
                .containsExactly("M_ELIG", "M_LOW");
        assertThat(hk126Items.get(0).warningNote()).contains("Đăng ký học cải thiện điểm").contains("6.9");
        assertThat(hk126Items.get(1).warningNote()).contains("Đăng ký học cải thiện điểm").contains("4.0");

        // Kiểm tra thêm ở HK2_2025: môn đạt 5.5 ở HK1_2025 cùng năm học phải bị ẩn (chưa sang năm sau & khác HK1/HK2)
        LopHocPhan lhpEligInHk225 = mockSection("LHP_ELIG_252", mElig, hk225);
        when(lopHocPhanRepository.findByHocKy_MaHKAndTrangThaiLop("HK2_2025", TrangThaiLop.CHO_MO))
                .thenReturn(List.of(lhpEligInHk225));
        when(hocKyNamHocRepository.findById("HK2_2025")).thenReturn(Optional.of(hk225));
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV65", "HK2_2025"))
                .thenReturn(List.of());
        List<KetQuaHocTap> passedHk225 = List.of(mockPassedResult(mElig, hk125, 5.5));
        when(ketQuaHocTapRepository.findPassedResultsBeforeTerm(
                eq("SV65"), eq(4.0), eq(LocalDate.of(2026, 2, 2)), eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(passedHk225);

        List<DangKyItemRow> hk225Items = dangKyHocPhanService.evaluateSectionEligibility("SV65", "HK2_2025");
        assertThat(hk225Items).isEmpty();
    }

    @Test
    @DisplayName("register: Chặn cải thiện khi điểm >= 7.0 hoặc sai HK1/HK2/năm học; cho phép khi 4.0..6.9 cùng loại HK năm sau")
    void register_improvementGuards_blocksHighScoreAndMismatchedTermAllowsValid() {
        SinhVien sv = mock(SinhVien.class);
        when(sv.getMaSV()).thenReturn("SV65");
        when(sv.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(sinhVienRepository.findByIdForUpdate("SV65")).thenReturn(Optional.of(sv));

        HocKyNamHoc hk125 = new HocKyNamHoc("HK1_2025", "Học kỳ 1", 2025,
                LocalDate.of(2025, 9, 1), LocalDate.of(2026, 1, 15));
        HocKyNamHoc hk225 = new HocKyNamHoc("HK2_2025", "Học kỳ 2", 2025,
                LocalDate.of(2026, 2, 2), LocalDate.of(2026, 6, 20));
        HocKyNamHoc hk126 = new HocKyNamHoc("HK1_2026", "Học kỳ 1", 2026,
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 15));
        hk126.setNgayMoDangKy(LocalDate.of(2024, 9, 1));
        hk126.setNgayDongDangKy(LocalDate.of(2024, 9, 10));

        MonHoc mh = mockMon("THDC", "Tin học đại cương", 3);
        LopHocPhan lhp = mockSection("LHP_THDC_261", mh, hk126);
        when(lhp.getSiSoToiDa()).thenReturn(40);
        when(lopHocPhanRepository.findByIdForUpdate("LHP_THDC_261")).thenReturn(Optional.of(lhp));
        when(dangKyHocPhanRepository.findById(any(DangKyHocPhanId.class))).thenReturn(Optional.empty());
        when(dangKyHocPhanRepository.existsActiveCourseInTerm(any(), any(), any(), anyCollection(), any())).thenReturn(false);
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxImprovementScore()).thenReturn(7.0);

        // 1. Điểm 7.0 -> chặn scoreTooHigh
        List<KetQuaHocTap> highScoreResult = List.of(mockPassedResult(mh, hk125, 7.0));
        when(ketQuaHocTapRepository.findPassedResultsForSubjectBeforeTerm(
                eq("SV65"), eq("THDC"), eq(4.0), eq(LocalDate.of(2026, 9, 1)),
                eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(highScoreResult);
        assertThatThrownBy(() -> dangKyHocPhanService.register("SV65", "LHP_THDC_261"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.improvement.scoreTooHigh");

        // 2. Điểm 5.5 ở HK2_2025 nhưng đăng ký ở HK1_2026 -> chặn termMismatch
        List<KetQuaHocTap> parityMismatchResult = List.of(mockPassedResult(mh, hk225, 5.5));
        when(ketQuaHocTapRepository.findPassedResultsForSubjectBeforeTerm(
                eq("SV65"), eq("THDC"), eq(4.0), eq(LocalDate.of(2026, 9, 1)),
                eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(parityMismatchResult);
        assertThatThrownBy(() -> dangKyHocPhanService.register("SV65", "LHP_THDC_261"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.improvement.termMismatch");

        // 3. Điểm 5.5 ở HK1_2025 đăng ký ở HK1_2026 -> hợp lệ
        List<KetQuaHocTap> validImproveResult = List.of(mockPassedResult(mh, hk125, 5.5));
        when(ketQuaHocTapRepository.findPassedResultsForSubjectBeforeTerm(
                eq("SV65"), eq("THDC"), eq(4.0), eq(LocalDate.of(2026, 9, 1)),
                eq(TrangThaiDangKy.HOP_LE), eq(TrangThaiLop.DA_HUY)))
                .thenReturn(validImproveResult);
        when(dieuKienMonHocRepository.findByMonHoc_MaMon("THDC")).thenReturn(List.of());
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV65", "HK1_2026"))
                .thenReturn(List.of());
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of());
        when(dangKyHocPhanRepository.countByLopHocPhan_MaLHPAndTrangThaiDangKyIn(eq("LHP_THDC_261"), anyCollection()))
                .thenReturn(5L);

        dangKyHocPhanService.register("SV65", "LHP_THDC_261");
        verify(dangKyHocPhanRepository).saveAndFlush(any(DangKyHocPhan.class));
    }

    @Test
    @DisplayName("evaluate & register: Ẩn và chặn 5 chuyên đề tự chọn HK7 khi SV đang ở HK3; SV HK7 vẫn thấy và đăng ký được")
    void evaluateAndRegister_futureCurriculumTerm_hidesAndBlocksHk7ElectivesForHk3Student() {
        KhoaNhapHoc k66 = new KhoaNhapHoc("K66", 2025);
        NganhHoc nganh = mock(NganhHoc.class);
        when(nganh.getMaNganh()).thenReturn("IT");
        LopHanhChinh lhcK66 = mock(LopHanhChinh.class);
        when(lhcK66.getNganhHoc()).thenReturn(nganh);
        when(lhcK66.getKhoaNhapHoc()).thenReturn(k66);
        SinhVien svHk3 = mock(SinhVien.class);
        when(svHk3.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(svHk3.getLopHanhChinh()).thenReturn(lhcK66);

        HocKyNamHoc hk126 = new HocKyNamHoc("HK1_2026", "Học kỳ 1", 2026,
                LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 15));
        hk126.setNgayMoDangKy(LocalDate.of(2024, 9, 1));
        hk126.setNgayDongDangKy(LocalDate.of(2024, 9, 10));

        MonHoc ctdl = mockMon("CTDLVGT", "Cấu trúc dữ liệu và giải thuật", 3);
        MonHoc cd1 = mockMon("CDCNPM", "Chuyên đề Công nghệ phần mềm", 3);
        MonHoc cd2 = mockMon("CDCNTT", "Chuyên đề Công nghệ thông tin", 3);
        MonHoc cd3 = mockMon("CDHTTT", "Chuyên đề Hệ thống thông tin", 3);
        MonHoc cd4 = mockMon("CDKHMT", "Chuyên đề Khoa học máy tính", 3);
        MonHoc cd5 = mockMon("CDMMT", "Chuyên đề Mạng máy tính", 3);

        LopHocPhan lhpCtdl = mockSection("LHP_261_CTDLVGT_01", ctdl, hk126);
        LopHocPhan lhpCd1 = mockSection("LHP_261_CDCNPM_01", cd1, hk126);
        LopHocPhan lhpCd2 = mockSection("LHP_261_CDCNTT_01", cd2, hk126);
        LopHocPhan lhpCd3 = mockSection("LHP_261_CDHTTT_01", cd3, hk126);
        LopHocPhan lhpCd4 = mockSection("LHP_261_CDKHMT_01", cd4, hk126);
        LopHocPhan lhpCd5 = mockSection("LHP_261_CDMMT_01", cd5, hk126);
        List<LopHocPhan> openSections = List.of(lhpCtdl, lhpCd1, lhpCd2, lhpCd3, lhpCd4, lhpCd5);

        List<ChuongTrinhDaoTao> curriculum = List.of(
                mockCtdt(ctdl, 3),
                mockCtdt(cd1, 7), mockCtdt(cd2, 7), mockCtdt(cd3, 7), mockCtdt(cd4, 7), mockCtdt(cd5, 7));

        when(lopHocPhanRepository.findByHocKy_MaHKAndTrangThaiLop("HK1_2026", TrangThaiLop.CHO_MO))
                .thenReturn(openSections);
        when(sinhVienRepository.findByIdWithDetails("SV66_02")).thenReturn(Optional.of(svHk3));
        when(hocKyNamHocRepository.findById("HK1_2026")).thenReturn(Optional.of(hk126));
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV66_02", "HK1_2026"))
                .thenReturn(List.of());
        when(lichGiangDayRepository.findByMaLHPIn(anyList())).thenReturn(List.of());
        when(thongKeLopHocPhanViewRepository.findByMaHKOrderByTenMonAsc("HK1_2026")).thenReturn(List.of());
        when(dangKyHocPhanRepository.countActiveByMaLHPIn(anyList(), anyCollection())).thenReturn(List.of());
        when(dieuKienMonHocRepository.findByMonHoc_MaMonIn(anyList())).thenReturn(List.of());
        when(academicPolicy.passScore()).thenReturn(4.0);
        when(academicPolicy.maxCreditsPerTerm()).thenReturn(25);
        when(ketQuaHocTapRepository.findPassedMaMonBeforeTerm(any(), anyDouble(), any(), any(), any()))
                .thenReturn(List.of());
        when(ketQuaHocTapRepository.findPassedResultsBeforeTerm(any(), anyDouble(), any(), any(), any()))
                .thenReturn(List.of());
        when(chuongTrinhDaoTaoRepository.findByNganhHoc_MaNganhAndKhoaNhapHoc_MaKhoaHocOrderByHocKyChuanAscMonHoc_TenMonAsc("IT", "K66"))
                .thenReturn(curriculum);

        // SV K66 tại HK1_2026 là HK3 -> 5 môn chuyên đề HK7 bị ẩn hết, chỉ còn CTDLVGT (HK3)
        List<DangKyItemRow> svHk3Items = dangKyHocPhanService.evaluateSectionEligibility("SV66_02", "HK1_2026");
        assertThat(svHk3Items).extracting(DangKyItemRow::maMon).containsExactly("CTDLVGT");

        // Bấm thẳng POST register vào CDCNPM của HK7 cũng bị chặn server-side
        when(sinhVienRepository.findByIdForUpdate("SV66_02")).thenReturn(Optional.of(svHk3));
        when(lopHocPhanRepository.findByIdForUpdate("LHP_261_CDCNPM_01")).thenReturn(Optional.of(lhpCd1));
        when(dangKyHocPhanRepository.findById(new DangKyHocPhanId("SV66_02", "LHP_261_CDCNPM_01")))
                .thenReturn(Optional.empty());
        when(dangKyHocPhanRepository.existsActiveCourseInTerm(any(), any(), any(), anyCollection(), any()))
                .thenReturn(false);

        assertThatThrownBy(() -> dangKyHocPhanService.register("SV66_02", "LHP_261_CDCNPM_01"))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("messageKey").isEqualTo("reg.futureCurriculumTerm");

        // SV K64 (namBatDau = 2023) tại HK1_2026 là HK7 -> thấy đủ 5 môn chuyên đề tự chọn và đăng ký bình thường
        KhoaNhapHoc k64 = new KhoaNhapHoc("K64", 2023);
        LopHanhChinh lhcK64 = mock(LopHanhChinh.class);
        when(lhcK64.getNganhHoc()).thenReturn(nganh);
        when(lhcK64.getKhoaNhapHoc()).thenReturn(k64);
        SinhVien svHk7 = mock(SinhVien.class);
        when(svHk7.getTrangThaiHienTai()).thenReturn(TrangThaiSinhVien.DANG_HOC);
        when(svHk7.getLopHanhChinh()).thenReturn(lhcK64);

        when(sinhVienRepository.findByIdWithDetails("SV64_01")).thenReturn(Optional.of(svHk7));
        when(dangKyHocPhanRepository.findBySinhVien_MaSVAndLopHocPhan_HocKy_MaHK("SV64_01", "HK1_2026"))
                .thenReturn(List.of());
        when(chuongTrinhDaoTaoRepository.findByNganhHoc_MaNganhAndKhoaNhapHoc_MaKhoaHocOrderByHocKyChuanAscMonHoc_TenMonAsc("IT", "K64"))
                .thenReturn(curriculum);

        List<DangKyItemRow> svHk7Items = dangKyHocPhanService.evaluateSectionEligibility("SV64_01", "HK1_2026");
        assertThat(svHk7Items).hasSize(6);
        assertThat(svHk7Items).extracting(DangKyItemRow::maMon)
                .contains("CDCNPM", "CDCNTT", "CDHTTT", "CDKHMT", "CDMMT");
    }

    private MonHoc mockMon(String maMon, String tenMon, int soTinChi) {
        MonHoc mh = mock(MonHoc.class);
        lenient().when(mh.getMaMon()).thenReturn(maMon);
        lenient().when(mh.getTenMon()).thenReturn(tenMon);
        lenient().when(mh.getSoTinChi()).thenReturn(soTinChi);
        return mh;
    }

    private LopHocPhan mockSection(String maLhp, MonHoc monHoc, HocKyNamHoc hk) {
        LopHocPhan lhp = mock(LopHocPhan.class);
        lenient().when(lhp.getMaLHP()).thenReturn(maLhp);
        lenient().when(lhp.getMonHoc()).thenReturn(monHoc);
        lenient().when(lhp.getHocKy()).thenReturn(hk);
        lenient().when(lhp.getSiSoToiDa()).thenReturn(40);
        lenient().when(lhp.getTrangThaiLop()).thenReturn(TrangThaiLop.CHO_MO);
        return lhp;
    }

    private KetQuaHocTap mockPassedResult(MonHoc monHoc, HocKyNamHoc hk, double diemTong) {
        LopHocPhan lhp = mock(LopHocPhan.class);
        lenient().when(lhp.getMonHoc()).thenReturn(monHoc);
        lenient().when(lhp.getHocKy()).thenReturn(hk);
        DangKyHocPhan dk = mock(DangKyHocPhan.class);
        lenient().when(dk.getLopHocPhan()).thenReturn(lhp);
        KetQuaHocTap kq = mock(KetQuaHocTap.class);
        lenient().when(kq.getDangKy()).thenReturn(dk);
        lenient().when(kq.getDiemTong()).thenReturn(diemTong);
        return kq;
    }

    private ChuongTrinhDaoTao mockCtdt(MonHoc monHoc, int hocKyChuan) {
        ChuongTrinhDaoTao ctdt = mock(ChuongTrinhDaoTao.class);
        lenient().when(ctdt.getMonHoc()).thenReturn(monHoc);
        lenient().when(ctdt.getHocKyChuan()).thenReturn(hocKyChuan);
        return ctdt;
    }
}
