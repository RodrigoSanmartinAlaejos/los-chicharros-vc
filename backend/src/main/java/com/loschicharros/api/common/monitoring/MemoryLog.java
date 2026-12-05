package com.loschicharros.api.common.monitoring;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalLong;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Escribe en el log la memoria que usa la API, al arrancar y cada 10 minutos mientras está
 * despierta (#97). El panel de Render no enseña la gráfica de memoria en el plan gratuito, y el
 * límite es de 512 MB (RNF-05: menos del 80 %, unos 410 MB). El dato que cuenta es el RSS (la
 * memoria real del proceso, de {@code /proc/self/status}); el heap solo es una parte.
 */
@Component
class MemoryLog {

  private static final Logger log = LoggerFactory.getLogger(MemoryLog.class);
  private static final Path PROC_STATUS = Path.of("/proc/self/status");
  private static final long MB = 1024 * 1024;

  @EventListener(ApplicationReadyEvent.class)
  void atStartup() {
    logUsage();
  }

  // La API se duerme a los 15 minutos sin peticiones: cada 10 deja al menos una línea por visita
  @Scheduled(fixedRate = 10, initialDelay = 10, timeUnit = TimeUnit.MINUTES)
  void periodically() {
    logUsage();
  }

  void logUsage() {
    MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
    long heapUsed = memory.getHeapMemoryUsage().getUsed() / MB;
    long heapMax = memory.getHeapMemoryUsage().getMax() / MB;
    long nonHeap = memory.getNonHeapMemoryUsage().getUsed() / MB;
    OptionalLong rss = readRssMegabytes();
    log.info(
        "Memoria: RSS {} MB; heap {} de {} MB; fuera del heap {} MB",
        rss.isPresent() ? rss.getAsLong() : "no disponible",
        heapUsed,
        heapMax,
        nonHeap);
  }

  private static OptionalLong readRssMegabytes() {
    if (!Files.isReadable(PROC_STATUS)) {
      return OptionalLong.empty(); // fuera de Linux (por ejemplo, en Windows en local)
    }
    try {
      return rssMegabytes(Files.readAllLines(PROC_STATUS));
    } catch (IOException e) {
      return OptionalLong.empty();
    }
  }

  /** El RSS en MB a partir de las líneas de {@code /proc/self/status} («VmRSS: 123456 kB»). */
  static OptionalLong rssMegabytes(List<String> statusLines) {
    return statusLines.stream()
        .filter(line -> line.startsWith("VmRSS:"))
        .map(line -> line.replaceAll("\\D", ""))
        .filter(digits -> !digits.isEmpty())
        .mapToLong(kilobytes -> Long.parseLong(kilobytes) / 1024)
        .findFirst();
  }
}
