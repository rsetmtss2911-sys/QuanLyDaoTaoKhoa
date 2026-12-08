package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.RegistrationExecutionEngine;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingMode;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingProperties;
import com.qldtkhoa.qldtkhoa_app.dto.RegistrationRoutingStatusView;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

/**
 * Bộ điều phối thích ứng cho thao tác ghi đăng ký học phần:
 * mặc định dùng {@code Java + Trigger} khi tải bình thường và tự động chuyển sang
 * {@code Stored Procedure dbo.sp_DangKyHocPhan} khi lưu lượng tăng đột biến (có Hysteresis + Cooldown),
 * đồng thời cho phép Quản trị viên ép chuyển nóng trực tiếp.
 * <p>
 * Không đặt {@code @Transactional} ở lớp này để từng chiến lược tự quản lý biên transaction riêng.
 * </p>
 */
@Service
@Slf4j
public class RegistrationRoutingService {

    private final DangKyHocPhanService dangKyHocPhanService;
    private final StoredProcedureRegistrationExecutor spExecutor;
    private final RegistrationRoutingProperties properties;
    private final AuditService auditService;
    private final Clock clock;

    private final AtomicReference<RegistrationRoutingMode> configuredMode;
    private final Object stateLock = new Object();
    private final Deque<Long> recentRequestMillis = new ArrayDeque<>();
    private RegistrationExecutionEngine autoEngine = RegistrationExecutionEngine.JAVA;
    private long spCooldownUntilMillis = 0L;
    private LocalDateTime lastSwitchedAt;
    private String lastSwitchReason = "Khởi tạo mặc định (tải bình thường)";

    private final AtomicInteger inFlight = new AtomicInteger(0);
    private final LongAdder javaExecutions = new LongAdder();
    private final LongAdder spExecutions = new LongAdder();
    private final AtomicLong autoSwitchCount = new AtomicLong(0);

    public RegistrationRoutingService(
            DangKyHocPhanService dangKyHocPhanService,
            StoredProcedureRegistrationExecutor spExecutor,
            RegistrationRoutingProperties properties,
            AuditService auditService,
            Clock clock) {
        this.dangKyHocPhanService = dangKyHocPhanService;
        this.spExecutor = spExecutor;
        this.properties = properties != null ? properties : RegistrationRoutingProperties.defaults();
        this.auditService = auditService;
        this.clock = clock != null ? clock : Clock.systemDefaultZone();
        this.configuredMode = new AtomicReference<>(this.properties.mode());
        this.lastSwitchedAt = LocalDateTime.now(this.clock);
    }

    public RegistrationExecutionEngine register(String maSV, String maLHP) {
        int currentInFlight = inFlight.incrementAndGet();
        try {
            RegistrationExecutionEngine engine = selectEngineForRequest(currentInFlight);
            if (engine == RegistrationExecutionEngine.SP) {
                spExecutions.increment();
                spExecutor.registerViaStoredProcedure(maSV, maLHP);
            } else {
                javaExecutions.increment();
                dangKyHocPhanService.register(maSV, maLHP);
            }
            return engine;
        } finally {
            inFlight.decrementAndGet();
        }
    }

    public void setMode(RegistrationRoutingMode newMode, String actor) {
        Objects.requireNonNull(newMode, "newMode must not be null");
        RegistrationRoutingMode oldMode = configuredMode.getAndSet(newMode);
        synchronized (stateLock) {
            this.lastSwitchedAt = LocalDateTime.now(clock);
            this.lastSwitchReason = "Quản trị viên chuyển thủ công (" + oldMode.getLabel() + " -> " + newMode.getLabel() + ")";
        }
        log.info("Admin {} chuyen che do dieu phoi dang ky hoc phan: {} -> {}", actor, oldMode, newMode);
        if (auditService != null) {
            auditService.logAs(
                    actor,
                    "SWITCH_REGISTRATION_MODE",
                    "SystemConfig",
                    "REGISTRATION_ROUTING",
                    oldMode.name(),
                    newMode.name(),
                    "Chuyển sang " + newMode.getLabel()
            );
        }
    }

    public RegistrationRoutingStatusView getStatus() {
        long nowMillis = clock.millis();
        RegistrationRoutingMode mode = configuredMode.get();
        RegistrationExecutionEngine effectiveEngine;
        double rps;
        LocalDateTime switchedAt;
        String switchReason;

        synchronized (stateLock) {
            pruneWindowLocked(nowMillis);
            rps = recentRequestMillis.size() / (double) properties.rpsWindowSeconds();
            effectiveEngine = switch (mode) {
                case FORCE_JAVA -> RegistrationExecutionEngine.JAVA;
                case FORCE_SP -> RegistrationExecutionEngine.SP;
                case AUTO -> autoEngine;
            };
            switchedAt = lastSwitchedAt;
            switchReason = lastSwitchReason;
        }

        return new RegistrationRoutingStatusView(
                mode,
                effectiveEngine,
                inFlight.get(),
                Math.round(rps * 100.0) / 100.0,
                javaExecutions.sum(),
                spExecutions.sum(),
                autoSwitchCount.get(),
                switchedAt,
                switchReason,
                properties.highInFlightThreshold(),
                properties.lowInFlightThreshold(),
                properties.highRpsThreshold(),
                properties.lowRpsThreshold(),
                properties.rpsWindowSeconds(),
                properties.spCooldownSeconds()
        );
    }

    private RegistrationExecutionEngine selectEngineForRequest(int currentInFlight) {
        long nowMillis = clock.millis();
        RegistrationRoutingMode mode = configuredMode.get();

        synchronized (stateLock) {
            pruneWindowLocked(nowMillis);
            recentRequestMillis.addLast(nowMillis);
            double rps = recentRequestMillis.size() / (double) properties.rpsWindowSeconds();

            if (mode == RegistrationRoutingMode.FORCE_JAVA) {
                return RegistrationExecutionEngine.JAVA;
            }
            if (mode == RegistrationRoutingMode.FORCE_SP) {
                return RegistrationExecutionEngine.SP;
            }

            if (autoEngine == RegistrationExecutionEngine.JAVA
                    && (currentInFlight >= properties.highInFlightThreshold()
                    || rps >= properties.highRpsThreshold())) {
                autoEngine = RegistrationExecutionEngine.SP;
                spCooldownUntilMillis = nowMillis + properties.spCooldownSeconds() * 1000L;
                autoSwitchCount.incrementAndGet();
                lastSwitchedAt = LocalDateTime.now(clock);
                lastSwitchReason = String.format("Tải cao tự chuyển sang SP (inFlight=%d, rps=%.1f)", currentInFlight, rps);
                log.warn("Tang tai dot bien dang ky hoc phan (inFlight={}, rps={}) -> tu chuyen sang Stored Procedure trong it nhat {}s",
                        currentInFlight, String.format("%.2f", rps), properties.spCooldownSeconds());
            } else if (autoEngine == RegistrationExecutionEngine.SP
                    && nowMillis >= spCooldownUntilMillis
                    && currentInFlight <= properties.lowInFlightThreshold()
                    && rps <= properties.lowRpsThreshold()) {
                autoEngine = RegistrationExecutionEngine.JAVA;
                autoSwitchCount.incrementAndGet();
                lastSwitchedAt = LocalDateTime.now(clock);
                lastSwitchReason = String.format("Tải hạ nhiệt tự quay lại Java (inFlight=%d, rps=%.1f)", currentInFlight, rps);
                log.info("Tai dang ky hoc phan on dinh tro lai (inFlight={}, rps={}) -> quay lai Java + Trigger",
                        currentInFlight, String.format("%.2f", rps));
            }
            return autoEngine;
        }
    }

    private void pruneWindowLocked(long nowMillis) {
        long cutoffMillis = nowMillis - properties.rpsWindowSeconds() * 1000L;
        while (!recentRequestMillis.isEmpty() && recentRequestMillis.peekFirst() < cutoffMillis) {
            recentRequestMillis.removeFirst();
        }
    }
}
