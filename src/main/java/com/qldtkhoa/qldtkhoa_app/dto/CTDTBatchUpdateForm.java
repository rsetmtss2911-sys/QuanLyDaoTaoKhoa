package com.qldtkhoa.qldtkhoa_app.dto;

import com.qldtkhoa.qldtkhoa_app.entity.enums.KhoiKienThuc;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiHocPhan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class CTDTBatchUpdateForm {

    @NotBlank(message = "{ctdt.maNganh.required}")
    private String maNganh;

    @NotBlank(message = "{ctdt.maKhoaHoc.required}")
    private String maKhoaHoc;

    @Valid
    private List<CTDTBatchItem> items = new ArrayList<>();

    @Getter
    @Setter
    public static class CTDTBatchItem {

        @NotBlank
        private String maMon;

        @NotNull
        @Min(1)
        @Max(10)
        private Integer hocKyChuan;

        @NotNull
        private LoaiHocPhan loaiHocPhan;

        @NotNull
        private KhoiKienThuc khoiKienThuc;
    }
}
