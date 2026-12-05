package com.loschicharros.api.common.monitoring;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa las tareas {@code @Scheduled} (por ahora, solo {@link MemoryLog}). */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class SchedulingConfig {}
