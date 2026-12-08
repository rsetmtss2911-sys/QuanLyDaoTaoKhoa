package com.qldtkhoa.qldtkhoa_app.config;

/**
 * Cơ chế thực thi thực tế được bộ định tuyến chọn cho thao tác đăng ký học phần.
 */
public enum RegistrationExecutionEngine {
    JAVA("Java + Trigger"),
    SP("Stored Procedure");

    private final String label;

    RegistrationExecutionEngine(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
