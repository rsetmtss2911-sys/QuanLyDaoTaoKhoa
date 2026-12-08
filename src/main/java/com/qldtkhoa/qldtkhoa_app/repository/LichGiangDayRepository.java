package com.qldtkhoa.qldtkhoa_app.repository;

import com.qldtkhoa.qldtkhoa_app.entity.LichGiangDay;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiDangKy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.TrangThaiLop;
import com.qldtkhoa.qldtkhoa_app.entity.id.LichGiangDayId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface LichGiangDayRepository extends JpaRepository<LichGiangDay, LichGiangDayId> {

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc", "lopHocPhan.giangVien",
                     "lopHocPhan.giangVien.nhanSu" })
       @Query("select lgd from LichGiangDay lgd where lgd.lopHocPhan.maLHP = :maLHP order by lgd.id.thuTrongTuan asc, lgd.id.tietBatDau asc")
       List<LichGiangDay> findByLopHocPhan_MaLHPOrderByThuTrongTuanAscTietBatDauAsc(@Param("maLHP") String maLHP);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc" })
       List<LichGiangDay> findByLopHocPhan_HocKy_MaHKAndPhongHoc(String maHK, String phongHoc);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc" })
       List<LichGiangDay> findByLopHocPhan_HocKy_MaHKAndLopHocPhan_GiangVien_MaNS(String maHK, String maNS);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc", "lopHocPhan.giangVien",
                     "lopHocPhan.giangVien.nhanSu" })
       @Query("""
                     select lgd from LichGiangDay lgd
                     join lgd.lopHocPhan lhp
                     join DangKyHocPhan dk on dk.id.maLHP = lhp.maLHP
                     where dk.id.maSV = :maSV
                       and dk.trangThaiDangKy in :statuses
                       and lhp.hocKy.maHK = :maHK
                       and lhp.trangThaiLop <> :cancelledStatus
                     order by lgd.id.thuTrongTuan asc, lgd.id.tietBatDau asc
                     """)
       List<LichGiangDay> findStudentWeeklyTimetable(@Param("maSV") String maSV,
                                                     @Param("maHK") String maHK,
                                                     @Param("statuses") Collection<TrangThaiDangKy> statuses,
                                                     @Param("cancelledStatus") TrangThaiLop cancelledStatus);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc", "lopHocPhan.giangVien",
                     "lopHocPhan.giangVien.nhanSu" })
       @Query("""
                     select lgd from LichGiangDay lgd
                     join lgd.lopHocPhan lhp
                     where lhp.maLHP in :maLHPs
                     order by lgd.id.thuTrongTuan asc, lgd.id.tietBatDau asc
                     """)
       List<LichGiangDay> findByMaLHPIn(@Param("maLHPs") List<String> maLHPs);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc", "lopHocPhan.giangVien",
                     "lopHocPhan.giangVien.nhanSu" })
       @Query("""
                     select lgd from LichGiangDay lgd
                     join lgd.lopHocPhan lhp
                     where lhp.giangVien.maNS = :maNS
                       and lhp.hocKy.maHK = :maHK
                       and lhp.trangThaiLop <> :cancelledStatus
                     order by lgd.id.thuTrongTuan asc, lgd.id.tietBatDau asc
                     """)
       List<LichGiangDay> findLecturerWeeklyTimetable(@Param("maNS") String maNS,
                                                      @Param("maHK") String maHK,
                                                      @Param("cancelledStatus") TrangThaiLop cancelledStatus);

       @EntityGraph(attributePaths = { "lopHocPhan", "lopHocPhan.monHoc", "lopHocPhan.giangVien",
                     "lopHocPhan.giangVien.nhanSu" })
       @Query("""
                     select lgd from LichGiangDay lgd
                     join lgd.lopHocPhan lhp
                     where lgd.phongHoc = :phongHoc
                       and lhp.hocKy.maHK = :maHK
                       and lhp.trangThaiLop <> :cancelledStatus
                     order by lgd.id.thuTrongTuan asc, lgd.id.tietBatDau asc
                     """)
       List<LichGiangDay> findRoomWeeklyTimetable(@Param("phongHoc") String phongHoc,
                                                  @Param("maHK") String maHK,
                                                  @Param("cancelledStatus") TrangThaiLop cancelledStatus);

       @Query("""
                     select distinct lgd.phongHoc from LichGiangDay lgd
                     join lgd.lopHocPhan lhp
                     where lhp.hocKy.maHK = :maHK
                     order by lgd.phongHoc asc
                     """)
       List<String> findDistinctPhongHocByHocKy(@Param("maHK") String maHK);

       long countByLopHocPhan_HocKy_MaHKIn(Collection<String> maHKs);

       @Modifying
       @Query("delete from LichGiangDay lgd where lgd.lopHocPhan.hocKy.maHK in :maHKs")
       int deleteByHocKyIds(@Param("maHKs") Collection<String> maHKs);
}
