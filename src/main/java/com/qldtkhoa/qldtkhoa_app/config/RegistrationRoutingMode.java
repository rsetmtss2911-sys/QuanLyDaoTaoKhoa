package com.qldtkhoa.qldtkhoa_app.config;

/**
 * Chế độ điều phối luồng ghi đăng ký học phần (Java + Trigger vs Stored Procedure).
 */
public enum RegistrationRoutingMode {
    AUTO("Tự động (Adaptive)"),
    FORCE_JAVA("Ép Java + Trigger"),
    FORCE_SP("Ép Stored Procedure");

    private final String label;

    RegistrationRoutingMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
