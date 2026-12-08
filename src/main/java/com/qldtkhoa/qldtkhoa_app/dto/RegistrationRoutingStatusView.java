package com.qldtkhoa.qldtkhoa_app.dto;

import com.qldtkhoa.qldtkhoa_app.config.RegistrationExecutionEngine;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingMode;

import java.time.LocalDateTime;

/**
 * Trạng thái và số liệu điều phối thời gian thực của luồng đăng ký học phần.
 */
public record RegistrationRoutingStatusView(
        RegistrationRoutingMode configuredMode,
        RegistrationExecutionEngine activeEngine,
        int currentInFlight,
        double currentRps,
        long javaExecutions,
        long spExecutions,
        long autoSwitchCount,
        LocalDateTime lastSwitchedAt,
        String lastSwitchReason,
        int highInFlightThreshold,
        int lowInFlightThreshold,
        int highRpsThreshold,
        int lowRpsThreshold,
        int rpsWindowSeconds,
        int spCooldownSeconds
) {
}
