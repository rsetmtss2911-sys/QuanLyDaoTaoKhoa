package com.qldtkhoa.qldtkhoa_app.repository;

import com.qldtkhoa.qldtkhoa_app.entity.id.DangKyHocPhanId;
import com.qldtkhoa.qldtkhoa_app.entity.view.BangDiemSinhVienView;

import java.util.Collection;
import java.util.List;

public interface BangDiemSinhVienViewRepository extends ReadOnlyRepository<BangDiemSinhVienView, DangKyHocPhanId> {

    List<BangDiemSinhVienView> findById_MaSVOrderByNamHocAscMaHKAscTenMonAsc(String maSV);

    List<BangDiemSinhVienView> findById_MaSVOrderByNamHocDescMaHKAscTenMonAsc(String maSV);

    List<BangDiemSinhVienView> findById_MaSVInOrderByNamHocDescMaHKAscTenMonAsc(Collection<String> maSVs);

    List<BangDiemSinhVienView> findById_MaSVAndMaHKOrderByTenMonAsc(String maSV, String maHK);

    List<BangDiemSinhVienView> findById_MaLHPOrderByHoTenAsc(String maLHP);
}
