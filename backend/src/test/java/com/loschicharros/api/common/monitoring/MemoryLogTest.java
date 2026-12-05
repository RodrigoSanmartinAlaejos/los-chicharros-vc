package com.loschicharros.api.common.monitoring;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MemoryLogTest {

  @Test
  void readsRssFromProcStatus() {
    var lines =
        List.of("Name:\tjava", "VmPeak:\t 3000000 kB", "VmRSS:\t  287744 kB", "Threads:\t42");

    assertThat(MemoryLog.rssMegabytes(lines)).hasValue(281);
  }

  @Test
  void withoutVmRssThereIsNoValue() {
    assertThat(MemoryLog.rssMegabytes(List.of("Name:\tjava"))).isEmpty();
  }

  @Test
  void logsWithoutFailingOnAnySystem() {
    new MemoryLog().logUsage();
  }
}
