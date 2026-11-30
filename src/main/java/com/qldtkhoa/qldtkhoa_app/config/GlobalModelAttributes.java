package com.qldtkhoa.qldtkhoa_app.config;

import com.qldtkhoa.qldtkhoa_app.security.AppUserPrincipal;
import com.qldtkhoa.qldtkhoa_app.util.PaginationUrlHelper;
import com.qldtkhoa.qldtkhoa_app.util.StatusBadge;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAttributes {

    private final AcademicPolicy academicPolicy;
    private final PaginationUrlHelper paginationUrlHelper;
    private final StatusBadge statusBadge;

    public GlobalModelAttributes(
            AcademicPolicy academicPolicy,
            ObjectProvider<PaginationUrlHelper> paginationUrlHelperProvider,
            ObjectProvider<StatusBadge> statusBadgeProvider) {
        this.academicPolicy = academicPolicy;
        this.paginationUrlHelper = paginationUrlHelperProvider.getIfAvailable(PaginationUrlHelper::new);
        this.statusBadge = statusBadgeProvider.getIfAvailable(StatusBadge::new);
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("academicPolicy")
    public AcademicPolicy academicPolicy() {
        return academicPolicy;
    }

    @ModelAttribute("pagerUrl")
    public PaginationUrlHelper pagerUrl() {
        return paginationUrlHelper;
    }

    @ModelAttribute("statusBadge")
    public StatusBadge statusBadge() {
        return statusBadge;
    }

    @ModelAttribute("currentUserDisplayName")
    public String currentUserDisplayName(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        if (authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal.getDisplayName();
        }
        return authentication.getName();
    }

    @ModelAttribute("currentUserEmail")
    public String currentUserEmail(Authentication authentication) {
        if (authentication == null) {
            return null;
        }
        if (authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal.getUsername();
        }
        return authentication.getName();
    }

    @ModelAttribute("currentUserRole")
    public String currentUserRole(Authentication authentication) {
        if (authentication == null) {
            return "Vai trò";
        }
        if (authentication.getPrincipal() instanceof AppUserPrincipal principal) {
            return principal.getRole();
        }
        return "Vai trò";
    }
}
