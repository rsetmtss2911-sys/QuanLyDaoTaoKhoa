package com.qldtkhoa.qldtkhoa_app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class GraduationBatchForm {

    @NotBlank(message = "{quyetdinh.maQuyetDinh.required}")
    @Size(max = 35, message = "{quyetdinh.maQuyetDinh.size}")
    private String soQuyetDinhPrefix;

    @NotNull(message = "{quyetdinh.ngayHieuLuc.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate ngayHieuLuc;

    @NotBlank(message = "{quyetdinh.lyDo.required}")
    @Size(max = 255, message = "{quyetdinh.lyDo.size}")
    private String lyDo;

    private List<String> maSVs = new ArrayList<>();
}
