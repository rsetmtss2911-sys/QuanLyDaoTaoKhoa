package com.qldtkhoa.qldtkhoa_app.controller.admin;

import com.qldtkhoa.qldtkhoa_app.dto.GraduationBatchForm;
import com.qldtkhoa.qldtkhoa_app.dto.QuyetDinhForm;
import com.qldtkhoa.qldtkhoa_app.dto.SinhVienPreviewDto;
import com.qldtkhoa.qldtkhoa_app.entity.enums.LoaiQuyetDinh;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.exception.DuplicateResourceException;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import com.qldtkhoa.qldtkhoa_app.service.GraduationEligibilityService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhHocVuService;
import com.qldtkhoa.qldtkhoa_app.service.QuyetDinhSyncService;
import com.qldtkhoa.qldtkhoa_app.util.FlashMessage;
import com.qldtkhoa.qldtkhoa_app.util.SortWhitelist;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/admin/quyet-dinh")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','PHONG_DAO_TAO')")
public class QuyetDinhHocVuAdminController {

    private final QuyetDinhHocVuService quyetDinhHocVuService;
    private final QuyetDinhSyncService quyetDinhSyncService;
    private final GraduationEligibilityService graduationEligibilityService;
    private final Clock clock;

    @InitBinder("form")
    public void initFormBinder(WebDataBinder binder) {
        binder.setAllowedFields("maQuyetDinh", "maSV", "loaiQuyetDinh", "ngayHieuLuc", "lyDo");
    }

    @InitBinder("batchForm")
    public void initBatchFormBinder(WebDataBinder binder) {
        binder.setAllowedFields("soQuyetDinhPrefix", "ngayHieuLuc", "lyDo", "maSVs");
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) String maSV,
                       @PageableDefault(size = 20, sort = "ngayHieuLuc") Pageable pageable,
                       Model model) {
        model.addAttribute("page", quyetDinhHocVuService.search(q, maSV, SortWhitelist.of(pageable, "maQuyetDinh", "ngayHieuLuc")));
        model.addAttribute("q", q);
        model.addAttribute("maSV", maSV);
        model.addAttribute("eligibleGraduationCount", graduationEligibilityService.countEligibleStudents());
        return "admin/quyet-dinh/list";
    }

    @GetMapping("/new")
    public String newForm(@RequestParam(required = false) String maSV, Model model) {
        QuyetDinhForm form = new QuyetDinhForm();
        form.setNgayHieuLuc(clock != null ? LocalDate.now(clock) : LocalDate.now());
        if (maSV != null && !maSV.isBlank()) {
            form.setMaSV(maSV);
        }
        model.addAttribute("form", form);
        model.addAttribute("loaiQuyetDinhs", LoaiQuyetDinh.values());
        return "admin/quyet-dinh/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") QuyetDinhForm form,
                         BindingResult result,
                         Model model,
                         RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                boolean scheduled = quyetDinhHocVuService.create(form);
                if (scheduled) {
                    String effectiveDate = form.getNgayHieuLuc() != null
                            ? form.getNgayHieuLuc().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                            : "";
                    redirect.addFlashAttribute("flash", FlashMessage.success(
                            "decision.scheduled", form.getMaQuyetDinh(), form.getMaSV(), effectiveDate));
                } else {
                    redirect.addFlashAttribute("flash", FlashMessage.success("decision.issued", form.getMaQuyetDinh()));
                }
                return "redirect:/admin/quyet-dinh";
            } catch (DuplicateResourceException ex) {
                result.rejectValue("maQuyetDinh", ex.getMessageKey(), ex.getArgs(), null);
            } catch (ResourceNotFoundException ex) {
                result.rejectValue("maSV", "error.notFound", ex.getArgs(), "Không tìm thấy sinh viên");
            } catch (BusinessRuleException ex) {
                result.reject(ex.getMessageKey(), ex.getArgs(), ex.getMessageKey());
            }
        }
        model.addAttribute("loaiQuyetDinhs", LoaiQuyetDinh.values());
        return "admin/quyet-dinh/form";
    }

    @PostMapping("/sync-due")
    public String syncDueDecisions(RedirectAttributes redirect) {
        int count = quyetDinhSyncService.syncDueDecisions();
        redirect.addFlashAttribute("flash", FlashMessage.success("decision.sync.success", count));
        return "redirect:/admin/quyet-dinh";
    }

    @GetMapping("/xet-tot-nghiep")
    public String graduationQueue(Model model) {
        LocalDate today = clock != null ? LocalDate.now(clock) : LocalDate.now();
        GraduationBatchForm batchForm = new GraduationBatchForm();
        batchForm.setSoQuyetDinhPrefix("QD_TN_" + today.getYear());
        batchForm.setNgayHieuLuc(today);
        batchForm.setLyDo("Công nhận tốt nghiệp đại học hệ chính quy");

        model.addAttribute("candidates", graduationEligibilityService.findEligibleStudents());
        model.addAttribute("batchForm", batchForm);
        return "admin/quyet-dinh/xet-tot-nghiep";
    }

    @PostMapping("/xet-tot-nghiep")
    public String issueBatchGraduation(@Valid @ModelAttribute("batchForm") GraduationBatchForm batchForm,
                                       BindingResult result,
                                       RedirectAttributes redirect) {
        if (result.hasErrors()) {
            redirect.addFlashAttribute("flash", FlashMessage.danger("decision.graduation.emptySelection"));
            return "redirect:/admin/quyet-dinh/xet-tot-nghiep";
        }
        try {
            int count = quyetDinhHocVuService.issueBatchGraduation(batchForm);
            redirect.addFlashAttribute("flash", FlashMessage.success("decision.graduation.batchIssued", count));
            return "redirect:/admin/quyet-dinh";
        } catch (BusinessRuleException | DuplicateResourceException ex) {
            redirect.addFlashAttribute("flash", FlashMessage.danger(ex.getMessageKey(), ex.getArgs()));
            return "redirect:/admin/quyet-dinh/xet-tot-nghiep";
        }
    }

    @GetMapping("/preview-student")
    @ResponseBody
    public SinhVienPreviewDto previewStudent(@RequestParam(defaultValue = "") String maSV) {
        return quyetDinhHocVuService.previewStudent(maSV);
    }
}
