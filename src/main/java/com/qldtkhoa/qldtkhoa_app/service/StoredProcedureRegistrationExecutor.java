package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.AcademicPolicy;
import com.qldtkhoa.qldtkhoa_app.exception.BusinessRuleException;
import com.qldtkhoa.qldtkhoa_app.exception.ResourceNotFoundException;
import com.qldtkhoa.qldtkhoa_app.util.SqlServerErrors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.CallableStatement;
import java.sql.Date;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Thực thi đăng ký học phần qua 1 RPC duy nhất {@code dbo.sp_DangKyHocPhan}.
 * Chạy ngoài transaction JPA ngoài ({@code NOT_SUPPORTED}) để SP tự quản lý lock và transaction T-SQL.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class StoredProcedureRegistrationExecutor {

    private final JdbcTemplate jdbcTemplate;
    private final AcademicPolicy academicPolicy;
    private final Clock clock;

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void registerViaStoredProcedure(String maSV, String maLHP) {
        LocalDate today = clock != null ? LocalDate.now(clock) : LocalDate.now();
        double maxImprovementScore = academicPolicy.maxImprovementScore() > 0
                ? academicPolicy.maxImprovementScore()
                : 7.0;

        try {
            jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement cs = connection.prepareCall(
                        "{call dbo.sp_DangKyHocPhan(?, ?, ?, ?, ?, ?, ?)}")) {
                    cs.setString(1, maSV);
                    cs.setString(2, maLHP);
                    cs.setDate(3, Date.valueOf(today));
                    cs.setDouble(4, academicPolicy.passScore());
                    cs.setDouble(5, maxImprovementScore);
                    cs.setInt(6, academicPolicy.maxCreditsPerTerm());
                    cs.setInt(7, academicPolicy.registrationWindowDays());
                    cs.execute();
                    return null;
                }
            });
        } catch (DataAccessException ex) {
            int code = SqlServerErrors.extractErrorCode(ex);
            log.debug("sp_DangKyHocPhan tu choi dang ky maSV={}, maLHP={}, sqlCode={}", maSV, maLHP, code);
            if (code == 50064) {
                throw new ResourceNotFoundException("sinhvien.notFound", maSV);
            }
            if (code == 50060) {
                throw new ResourceNotFoundException("lophp.notFound", maLHP);
            }
            if (SqlServerErrors.isRegistrationBusinessError(code)) {
                throw new BusinessRuleException(SqlServerErrors.translateToMessageKey(ex));
            }
            if (code == 1205 || code == 1222) {
                throw new BusinessRuleException("data.error.concurrency");
            }
            throw ex;
        }
    }
}
