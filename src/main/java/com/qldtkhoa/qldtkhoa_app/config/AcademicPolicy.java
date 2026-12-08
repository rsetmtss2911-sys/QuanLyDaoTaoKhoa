package com.qldtkhoa.qldtkhoa_app.config;

import com.qldtkhoa.qldtkhoa_app.entity.enums.GpaRepeatPolicy;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * Tham số quy chế học vụ đọc từ tiền tố {@code app.academic} trong {@code application.properties}.
 */
@ConfigurationProperties(prefix = "app.academic")
public record AcademicPolicy(
        double passScore,
        int minCreditsPerTerm,
        int maxCreditsPerTerm,
        int registrationWindowDays,
        int withdrawDeadlineDays,
        GpaRepeatPolicy gpaRepeatPolicy,
        int minSectionStudents,
        String decisionSyncCron,
        String timezone,
        double minGraduationCpa,
        String capstoneCourseCode,
        double maxImprovementScore
) {
    @ConstructorBinding
    public AcademicPolicy {
        if (gpaRepeatPolicy == null) {
            gpaRepeatPolicy = GpaRepeatPolicy.HIGHEST;
        }
        if (minSectionStudents <= 0) {
            minSectionStudents = 5;
        }
        if (decisionSyncCron == null || decisionSyncCron.isBlank()) {
            decisionSyncCron = "0 5 0 * * *";
        }
        if (timezone == null || timezone.isBlank()) {
            timezone = "Asia/Ho_Chi_Minh";
        }
        if (minGraduationCpa <= 0) {
            minGraduationCpa = 2.0;
        }
        if (capstoneCourseCode == null || capstoneCourseCode.isBlank()) {
            capstoneCourseCode = "DATN";
        }
        if (maxImprovementScore <= 0) {
            maxImprovementScore = 7.0;
        }
    }

    public AcademicPolicy(
            double passScore,
            int minCreditsPerTerm,
            int maxCreditsPerTerm,
            int registrationWindowDays,
            int withdrawDeadlineDays,
            GpaRepeatPolicy gpaRepeatPolicy,
            int minSectionStudents,
            String decisionSyncCron,
            String timezone,
            double minGraduationCpa,
            String capstoneCourseCode
    ) {
        this(passScore, minCreditsPerTerm, maxCreditsPerTerm, registrationWindowDays, withdrawDeadlineDays,
                gpaRepeatPolicy, minSectionStudents, decisionSyncCron, timezone, minGraduationCpa,
                capstoneCourseCode, 7.0);
    }

    public AcademicPolicy(
            double passScore,
            int minCreditsPerTerm,
            int maxCreditsPerTerm,
            int registrationWindowDays,
            int withdrawDeadlineDays,
            GpaRepeatPolicy gpaRepeatPolicy,
            int minSectionStudents,
            String decisionSyncCron,
            String timezone
    ) {
        this(passScore, minCreditsPerTerm, maxCreditsPerTerm, registrationWindowDays, withdrawDeadlineDays,
                gpaRepeatPolicy, minSectionStudents, decisionSyncCron, timezone, 2.0, "DATN", 7.0);
    }

    public AcademicPolicy(
            double passScore,
            int minCreditsPerTerm,
            int maxCreditsPerTerm,
            int registrationWindowDays,
            int withdrawDeadlineDays
    ) {
        this(passScore, minCreditsPerTerm, maxCreditsPerTerm, registrationWindowDays, withdrawDeadlineDays,
                GpaRepeatPolicy.HIGHEST, 5, "0 5 0 * * *", "Asia/Ho_Chi_Minh", 2.0, "DATN", 7.0);
    }
}
