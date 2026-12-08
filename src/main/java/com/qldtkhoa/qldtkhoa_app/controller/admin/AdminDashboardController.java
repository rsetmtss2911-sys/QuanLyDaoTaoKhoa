package com.qldtkhoa.qldtkhoa_app.controller.admin;

import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingMode;
import com.qldtkhoa.qldtkhoa_app.dto.AdminDashboardView;
import com.qldtkhoa.qldtkhoa_app.service.DashboardService;
import com.qldtkhoa.qldtkhoa_app.service.GraduationEligibilityService;
import com.qldtkhoa.qldtkhoa_app.service.RegistrationRoutingService;
import com.qldtkhoa.qldtkhoa_app.util.FlashMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Locale;

@Controller
@RequestMapping("/admin/dashboard")
@PreAuthorize("hasAnyRole('ADMIN', 'PHONG_DAO_TAO')")
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final GraduationEligibilityService graduationEligibilityService;
    private final RegistrationRoutingService registrationRoutingService;

    public AdminDashboardController(DashboardService dashboardService) {
        this(dashboardService, null, null);
    }

    public AdminDashboardController(DashboardService dashboardService,
                                    GraduationEligibilityService graduationEligibilityService) {
        this(dashboardService, graduationEligibilityService, null);
    }

    @Autowired
    public AdminDashboardController(DashboardService dashboardService,
                                    GraduationEligibilityService graduationEligibilityService,
                                    RegistrationRoutingService registrationRoutingService) {
        this.dashboardService = dashboardService;
        this.graduationEligibilityService = graduationEligibilityService;
        this.registrationRoutingService = registrationRoutingService;
    }

    @GetMapping
    public String dashboard(@RequestParam(required = false) String maHK, Model model) {
        AdminDashboardView dashboard = dashboardService.getAdminDashboard(maHK);
        long eligibleGradCount = graduationEligibilityService != null
                ? graduationEligibilityService.countEligibleStudents()
                : 0L;
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("eligibleGraduationCount", eligibleGradCount);
        if (registrationRoutingService != null) {
            model.addAttribute("registrationRouting", registrationRoutingService.getStatus());
            model.addAttribute("routingModes", RegistrationRoutingMode.values());
        }
        model.addAttribute("currentPath", "/admin/dashboard");
        return "admin/dashboard";
    }

    @PostMapping("/registration-routing")
    @PreAuthorize("hasRole('ADMIN')")
    public String updateRegistrationRouting(@RequestParam String mode,
                                            @RequestParam(required = false) String maHK,
                                            Authentication authentication,
                                            RedirectAttributes redirect) {
        if (registrationRoutingService != null) {
            try {
                RegistrationRoutingMode parsedMode = RegistrationRoutingMode.valueOf(
                        mode.trim().toUpperCase(Locale.ROOT));
                String actor = (authentication != null && authentication.getName() != null)
                        ? authentication.getName()
                        : "ADMIN";
                registrationRoutingService.setMode(parsedMode, actor);
                redirect.addFlashAttribute("flash", FlashMessage.success("admin.routing.updated", parsedMode.getLabel()));
            } catch (IllegalArgumentException ex) {
                redirect.addFlashAttribute("flash", FlashMessage.danger("admin.routing.invalidMode"));
            }
        }
        if (maHK != null && !maHK.isBlank()) {
            redirect.addAttribute("maHK", maHK);
        }
        return "redirect:/admin/dashboard";
    }
}
