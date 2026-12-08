package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.entity.enums.GpaRepeatPolicy;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoredProcedureRegistrationExecutorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private Connection connection;

    @Mock
    private CallableStatement callableStatement;

    private AcademicPolicy policy;
    private Clock clock;
    private StoredProcedureRegistrationExecutor executor;

    @BeforeEach
    void setUp() {
        policy = new AcademicPolicy(4.0, 16, 25, 14, 21,
                GpaRepeatPolicy.HIGHEST, 5, "0 5 0 * * *", "Asia/Ho_Chi_Minh", 2.0, "DATN", 7.0);
        clock = Clock.fixed(Instant.parse("2026-09-10T02:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));
        executor = new StoredProcedureRegistrationExecutor(jdbcTemplate, policy, clock);
    }

    @Test
    @DisplayName("registerViaStoredProcedure: Truyền đủ 7 tham số AcademicPolicy & Clock xuống dbo.sp_DangKyHocPhan")
    void registerViaStoredProcedure_bindsAllSevenParameters() throws Exception {
        when(connection.prepareCall("{call dbo.sp_DangKyHocPhan(?, ?, ?, ?, ?, ?, ?)}")).thenReturn(callableStatement);
        when(jdbcTemplate.execute(anyConnectionCallback())).thenAnswer(inv -> {
            ConnectionCallback<Void> cb = inv.getArgument(0);
            return cb.doInConnection(connection);
        });

        executor.registerViaStoredProcedure("SV66_01", "LHP_261_CSDL_01");

        verify(callableStatement).setString(1, "SV66_01");
        verify(callableStatement).setString(2, "LHP_261_CSDL_01");
        verify(callableStatement).setDate(3, Date.valueOf(LocalDate.of(2026, 9, 10)));
        verify(callableStatement).setDouble(4, 4.0);
        verify(callableStatement).setDouble(5, 7.0);
        verify(callableStatement).setInt(6, 25);
        verify(callableStatement).setInt(7, 14);
        verify(callableStatement).execute();
    }

    @Test
    @DisplayName("registerViaStoredProcedure: Ánh xạ mã lỗi SQL 50065..50070, 50031, 1205 -> BusinessRuleException & 50064/50060 -> ResourceNotFoundException")
    void registerViaStoredProcedure_translatesSqlErrorCodes() {
        assertBusinessError(50065, "reg.error.windowClosed");
        assertBusinessError(50066, "reg.error.futureCurriculumTerm");
        assertBusinessError(50067, "reg.error.improvementScoreTooHigh");
        assertBusinessError(50068, "reg.error.improvementTermMismatch");
        assertBusinessError(50069, "reg.error.prerequisiteMissing");
        assertBusinessError(50070, "reg.error.maxCreditsExceeded");
        assertBusinessError(50031, "reg.error.capacityFull");
        assertBusinessError(1205, "data.error.concurrency");

        doThrow(new UncategorizedSQLException("sp", "{call}", new SQLException("Missing SV", "S0001", 50064)))
                .when(jdbcTemplate).execute(anyConnectionCallback());
        assertThatThrownBy(() -> executor.registerViaStoredProcedure("SV_MISSING", "LHP_1"))
                .isInstanceOf(ResourceNotFoundException.class);

        doThrow(new UncategorizedSQLException("sp", "{call}", new SQLException("Missing LHP", "S0001", 50060)))
                .when(jdbcTemplate).execute(anyConnectionCallback());
        assertThatThrownBy(() -> executor.registerViaStoredProcedure("SV_1", "LHP_MISSING"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private void assertBusinessError(int sqlCode, String expectedMessageKey) {
        doThrow(new UncategorizedSQLException("sp", "{call}", new SQLException("Err " + sqlCode, "S0001", sqlCode)))
                .when(jdbcTemplate).execute(anyConnectionCallback());

        assertThatThrownBy(() -> executor.registerViaStoredProcedure("SV_1", "LHP_1"))
                .isInstanceOf(BusinessRuleException.class)
                .satisfies(ex -> org.assertj.core.api.Assertions.assertThat(((BusinessRuleException) ex).getMessageKey())
                        .isEqualTo(expectedMessageKey));
    }

    private static ConnectionCallback<Void> anyConnectionCallback() {
        return any();
    }
}
