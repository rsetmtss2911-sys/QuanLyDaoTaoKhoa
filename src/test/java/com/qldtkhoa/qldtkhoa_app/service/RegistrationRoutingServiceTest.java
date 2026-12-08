package com.qldtkhoa.qldtkhoa_app.service;

import com.qldtkhoa.qldtkhoa_app.config.RegistrationExecutionEngine;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingMode;
import com.qldtkhoa.qldtkhoa_app.config.RegistrationRoutingProperties;
import com.qldtkhoa.qldtkhoa_app.dto.RegistrationRoutingStatusView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RegistrationRoutingServiceTest {

    @Mock
    private DangKyHocPhanService dangKyHocPhanService;

    @Mock
    private StoredProcedureRegistrationExecutor spExecutor;

    @Mock
    private AuditService auditService;

    private static final class MutableClock extends Clock {
        private final AtomicReference<Instant> current;
        private final ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");

        private MutableClock(Instant initial) {
            this.current = new AtomicReference<>(initial);
        }

        void advanceSeconds(long seconds) {
            current.updateAndGet(t -> t.plusSeconds(seconds));
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current.get();
        }
    }

    @Test
    @DisplayName("AUTO tải bình thường: luôn đi nhánh Java + Trigger và không gọi SP")
    void autoMode_normalLoad_routesToJava() {
        MutableClock clock = new MutableClock(Instant.parse("2026-09-01T08:00:00Z"));
        RegistrationRoutingProperties props = new RegistrationRoutingProperties(
                RegistrationRoutingMode.AUTO, 5, 2, 20, 5, 10, 60);
        RegistrationRoutingService service = new RegistrationRoutingService(
                dangKyHocPhanService, spExecutor, props, auditService, clock);

        RegistrationExecutionEngine engine = service.register("SV66_01", "LHP_261_CSDL_01");

        assertThat(engine).isEqualTo(RegistrationExecutionEngine.JAVA);
        verify(dangKyHocPhanService).register("SV66_01", "LHP_261_CSDL_01");
        verifyNoInteractions(spExecutor);

        RegistrationRoutingStatusView status = service.getStatus();
        assertThat(status.configuredMode()).isEqualTo(RegistrationRoutingMode.AUTO);
        assertThat(status.activeEngine()).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(status.javaExecutions()).isEqualTo(1L);
        assertThat(status.spExecutions()).isZero();
    }

    @Test
    @DisplayName("AUTO inFlight đạt ngưỡng: tự bật SP và giữ nguyên trong thời gian cooldown")
    void autoMode_highInFlight_switchesToSpAndRespectsCooldown() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-09-01T08:00:00Z"));
        RegistrationRoutingProperties props = new RegistrationRoutingProperties(
                RegistrationRoutingMode.AUTO, 2, 1, 50, 5, 10, 60);
        RegistrationRoutingService service = new RegistrationRoutingService(
                dangKyHocPhanService, spExecutor, props, auditService, clock);

        CountDownLatch enteredFirst = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        doAnswer(inv -> {
            enteredFirst.countDown();
            releaseFirst.await(5, TimeUnit.SECONDS);
            return null;
        }).when(dangKyHocPhanService).register("SV_1", "LHP_1");

        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            Future<RegistrationExecutionEngine> firstFuture = pool.submit(() -> service.register("SV_1", "LHP_1"));
            assertThat(enteredFirst.await(5, TimeUnit.SECONDS)).isTrue();

            // Request thứ 2 khi request 1 đang chạy -> inFlight == 2 (>= highInFlightThreshold=2) -> bật SP
            RegistrationExecutionEngine secondEngine = service.register("SV_2", "LHP_2");
            assertThat(secondEngine).isEqualTo(RegistrationExecutionEngine.SP);
            verify(spExecutor).registerViaStoredProcedure("SV_2", "LHP_2");

            releaseFirst.countDown();
            assertThat(firstFuture.get(5, TimeUnit.SECONDS)).isEqualTo(RegistrationExecutionEngine.JAVA);
        }

        // Sau khi tải giảm nhưng chưa hết cooldown (60s), request kế vẫn giữ SP (chống flapping)
        clock.advanceSeconds(15);
        RegistrationExecutionEngine duringCooldown = service.register("SV_3", "LHP_3");
        assertThat(duringCooldown).isEqualTo(RegistrationExecutionEngine.SP);
        verify(spExecutor).registerViaStoredProcedure("SV_3", "LHP_3");
        assertThat(service.getStatus().autoSwitchCount()).isEqualTo(1L);
    }

    @Test
    @DisplayName("AUTO RPS đạt ngưỡng -> bật SP -> hạ nhiệt hết cooldown sẽ tự quay lại Java")
    void autoMode_highRps_switchesToSpThenRecoversAfterCooldown() {
        MutableClock clock = new MutableClock(Instant.parse("2026-09-01T08:00:00Z"));
        RegistrationRoutingProperties props = new RegistrationRoutingProperties(
                RegistrationRoutingMode.AUTO, 50, 10, 2, 1, 2, 30);
        RegistrationRoutingService service = new RegistrationRoutingService(
                dangKyHocPhanService, spExecutor, props, auditService, clock);

        // Window 2s, highRpsThreshold=2 -> tới request thứ 4 trong cùng giây: rps = 4 / 2 = 2.0 >= 2 -> bật SP
        assertThat(service.register("SV1", "LHP1")).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(service.register("SV2", "LHP1")).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(service.register("SV3", "LHP1")).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(service.register("SV4", "LHP1")).isEqualTo(RegistrationExecutionEngine.SP);

        // Tiến thời gian vượt cả cooldown (30s) lẫn window (2s): rps thấp -> tự quay lại JAVA
        clock.advanceSeconds(35);
        assertThat(service.register("SV5", "LHP1")).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(service.getStatus().activeEngine()).isEqualTo(RegistrationExecutionEngine.JAVA);
        assertThat(service.getStatus().autoSwitchCount()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Admin chuyển nóng FORCE_SP / FORCE_JAVA: ép đúng engine và ghi Audit log")
    void setMode_forceModes_routesDeterministicallyAndAudits() {
        MutableClock clock = new MutableClock(Instant.parse("2026-09-01T08:00:00Z"));
        RegistrationRoutingProperties props = RegistrationRoutingProperties.defaults();
        RegistrationRoutingService service = new RegistrationRoutingService(
                dangKyHocPhanService, spExecutor, props, auditService, clock);

        service.setMode(RegistrationRoutingMode.FORCE_SP, "admin@qldt.edu.vn");
        assertThat(service.register("SV_A", "LHP_A")).isEqualTo(RegistrationExecutionEngine.SP);
        verify(spExecutor).registerViaStoredProcedure("SV_A", "LHP_A");
        verify(auditService).logAs(eq("admin@qldt.edu.vn"), eq("SWITCH_REGISTRATION_MODE"),
                eq("SystemConfig"), eq("REGISTRATION_ROUTING"), eq("AUTO"), eq("FORCE_SP"), anyString());

        service.setMode(RegistrationRoutingMode.FORCE_JAVA, "admin@qldt.edu.vn");
        assertThat(service.register("SV_B", "LHP_B")).isEqualTo(RegistrationExecutionEngine.JAVA);
        verify(dangKyHocPhanService, times(1)).register("SV_B", "LHP_B");
    }
}
