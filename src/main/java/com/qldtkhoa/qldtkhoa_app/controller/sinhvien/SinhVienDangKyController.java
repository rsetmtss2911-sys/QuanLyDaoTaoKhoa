package com.qldtkhoa.qldtkhoa_app.controller.sinhvien;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.dto.DangKyDaChonRow;
import com.qldtkhoa.qldtkhoa_app.dto.DangKyItemRow;
import com.qldtkhoa.qldtkhoa_app.dto.HocKyOptionRow;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienDetailView;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.security.AppUserPrincipal;
import com.qldtkhoa.qldtkhoa_app.service.ChuongTrinhDaoTaoService;
import com.qldtkhoa.qldtkhoa_app.service.DangKyHocPhanService;
import com.qldtkhoa.qldtkhoa_app.service.HocKyService;
import com.qldtkhoa.qldtkhoa_app.service.RegistrationRoutingService;
import com.qldtkhoa.qldtkhoa_app.service.SinhVienService;
import com.qldtkhoa.qldtkhoa_app.util.FlashMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/sinh-vien/dang-ky-hoc-phan")
@PreAuthorize("hasRole('SINH_VIEN')")
public class SinhVienDangKyController {

    private final DangKyHocPhanService dangKyHocPhanService;
    private final HocKyService hocKyService;
    private final AcademicPolicy academicPolicy;
    private final SinhVienService sinhVienService;
    private final ChuongTrinhDaoTaoService chuongTrinhDaoTaoService;
    private final RegistrationRoutingService registrationRoutingService;

    public SinhVienDangKyController(
            DangKyHocPhanService dangKyHocPhanService,
            HocKyService hocKyService,
            AcademicPolicy academicPolicy,
            SinhVienService sinhVienService,
            ChuongTrinhDaoTaoService chuongTrinhDaoTaoService) {
        this(dangKyHocPhanService, hocKyService, academicPolicy, sinhVienService, chuongTrinhDaoTaoService, null);
    }

    @Autowired
    public SinhVienDangKyController(
            DangKyHocPhanService dangKyHocPhanService,
            HocKyService hocKyService,
            AcademicPolicy academicPolicy,
            SinhVienService sinhVienService,
            ChuongTrinhDaoTaoService chuongTrinhDaoTaoService,
            RegistrationRoutingService registrationRoutingService) {
        this.dangKyHocPhanService = dangKyHocPhanService;
        this.hocKyService = hocKyService;
        this.academicPolicy = academicPolicy;
        this.sinhVienService = sinhVienService;
        this.chuongTrinhDaoTaoService = chuongTrinhDaoTaoService;
        this.registrationRoutingService = registrationRoutingService;
    }

    @GetMapping
    public String index(@RequestParam(required = false) String maHK,
            @AuthenticationPrincipal AppUserPrincipal principal,
            Model model) {
        String maSV = principal.getMaSV();
        SinhVienDetailView sv = sinhVienService.getDetailView(maSV);
        Integer namBatDau = sv != null ? sv.namBatDau() : null;
        List<HocKyOptionRow> hocKys = hocKyService.findRegistrationTermOptionsForStudent(namBatDau);
        final String requestedHk = maHK;
        boolean termAllowed = requestedHk != null && !requestedHk.isBlank()
                && hocKys.stream().anyMatch(h -> h.maHK().equals(requestedHk));
        if (!termAllowed && !hocKys.isEmpty()) {
            HocKyOptionRow current = hocKyService.getCurrentTermOption();
            maHK = (current != null && hocKys.stream().anyMatch(h -> h.maHK().equals(current.maHK())))
                    ? current.maHK()
                    : hocKys.get(0).maHK();
        }

        List<DangKyItemRow> availableSections = dangKyHocPhanService.getAvailableSections(maSV, maHK);
        List<DangKyDaChonRow> selectedCourses = dangKyHocPhanService.getSelectedCourses(maSV, maHK);

        int totalCredits = selectedCourses.stream()
                .mapToInt(r -> r.soTinChi() != null ? r.soTinChi() : 0)
                .sum();

        String resolvedMaHK = maHK;
        LocalDate targetTermStart = resolvedMaHK != null && !resolvedMaHK.isBlank()
                ? hocKyService.findAll().stream()
                        .filter(hk -> resolvedMaHK.equals(hk.getMaHK()))
                        .map(hk -> hk.getNgayBatDau())
                        .findFirst()
                        .orElse(null)
                : null;
        int effectiveMinCredits = chuongTrinhDaoTaoService.computeEffectiveMinCredits(maSV, maHK, targetTermStart);
        boolean finalTermExempt = effectiveMinCredits < academicPolicy.minCreditsPerTerm();

        model.addAttribute("sinhVien", sv);
        model.addAttribute("hocKys", hocKys);
        model.addAttribute("currentHk", maHK);
        model.addAttribute("availableSections", availableSections);
        model.addAttribute("selectedCourses", selectedCourses);
        model.addAttribute("totalCredits", totalCredits);
        model.addAttribute("effectiveMinCredits", effectiveMinCredits);
        model.addAttribute("finalTermExempt", finalTermExempt);
        model.addAttribute("policy", academicPolicy);

        return "sinhvien/dang-ky-hoc-phan";
    }

    @PostMapping("/register")
    public String register(@RequestParam String maLHP,
            @RequestParam String maHK,
            @AuthenticationPrincipal AppUserPrincipal principal,
            RedirectAttributes redirect) {
        try {
            if (registrationRoutingService != null) {
                registrationRoutingService.register(principal.getMaSV(), maLHP);
            } else {
                dangKyHocPhanService.register(principal.getMaSV(), maLHP);
            }
            redirect.addFlashAttribute("flash", FlashMessage.success("reg.success", maLHP));
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("flash", FlashMessage.danger(ex.getMessageKey(), ex.getArgs()));
        }
        redirect.addAttribute("maHK", maHK);
        return "redirect:/sinh-vien/dang-ky-hoc-phan";
    }

    @PostMapping("/withdraw")
    public String withdraw(@RequestParam String maLHP,
            @RequestParam String maHK,
            @AuthenticationPrincipal AppUserPrincipal principal,
            RedirectAttributes redirect) {
        try {
            dangKyHocPhanService.withdraw(principal.getMaSV(), maLHP);
            redirect.addFlashAttribute("flash", FlashMessage.success("reg.withdrawn", maLHP));
        } catch (BusinessRuleException ex) {
            redirect.addFlashAttribute("flash", FlashMessage.danger(ex.getMessageKey(), ex.getArgs()));
        }
        redirect.addAttribute("maHK", maHK);
        return "redirect:/sinh-vien/dang-ky-hoc-phan";
    }
}
