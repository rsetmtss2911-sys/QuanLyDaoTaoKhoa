package com.qldtkhoa.qldtkhoa_app.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class QuyetDinhSchedulerConditionTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(QuyetDinhSyncService.class, () -> mock(QuyetDinhSyncService.class))
            .withUserConfiguration(QuyetDinhScheduler.class);

    @Test
    @DisplayName("QuyetDinhScheduler không được tạo khi app.scheduling.enabled=false")
    void quyetDinhScheduler_whenSchedulingDisabled_beanIsNotRegistered() {
        contextRunner
                .withPropertyValues("app.scheduling.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(QuyetDinhScheduler.class));
    }

    @Test
    @DisplayName("QuyetDinhScheduler được tạo mặc định khi app.scheduling.enabled không tắt")
    void quyetDinhScheduler_whenSchedulingEnabledByDefault_beanIsRegistered() {
        contextRunner
                .run(context -> assertThat(context).hasSingleBean(QuyetDinhScheduler.class));
    }
}
