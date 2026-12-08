package com.qldtkhoa.qldtkhoa_app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * Ngưỡng điều phối thích ứng giữa nhánh Java + Trigger và nhánh Stored Procedure dbo.sp_DangKyHocPhan.
 */
@ConfigurationProperties(prefix = "app.registration.routing")
public record RegistrationRoutingProperties(
        RegistrationRoutingMode mode,
        int highInFlightThreshold,
        int lowInFlightThreshold,
        int highRpsThreshold,
        int lowRpsThreshold,
        int rpsWindowSeconds,
        int spCooldownSeconds
) {
    @ConstructorBinding
    public RegistrationRoutingProperties {
        if (mode == null) {
            mode = RegistrationRoutingMode.AUTO;
        }
        if (highInFlightThreshold <= 0) {
            highInFlightThreshold = 10;
        }
        if (lowInFlightThreshold < 0) {
            lowInFlightThreshold = 3;
        }
        if (lowInFlightThreshold >= highInFlightThreshold) {
            lowInFlightThreshold = Math.max(0, highInFlightThreshold - 1);
        }
        if (highRpsThreshold <= 0) {
            highRpsThreshold = 20;
        }
        if (lowRpsThreshold < 0) {
            lowRpsThreshold = 5;
        }
        if (lowRpsThreshold >= highRpsThreshold) {
            lowRpsThreshold = Math.max(0, highRpsThreshold - 1);
        }
        if (rpsWindowSeconds <= 0) {
            rpsWindowSeconds = 10;
        }
        if (spCooldownSeconds <= 0) {
            spCooldownSeconds = 60;
        }
    }

    public static RegistrationRoutingProperties defaults() {
        return new RegistrationRoutingProperties(RegistrationRoutingMode.AUTO, 10, 3, 20, 5, 10, 60);
    }
}
