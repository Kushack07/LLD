package com.lld.logging;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class LoggerTest {
  @Test void filtersMessagesBelowConfiguredLevel() {
    var writes = new AtomicInteger();
    var logger = new Logger("test");
    logger.setLevel(Logger.Level.WARN);
    logger.addSink(new Logger.Sink() {
      public void write(Logger.LogRecord record) { writes.incrementAndGet(); }
      public void flush() {}
      public void close() {}
    });
    logger.log(Logger.Level.INFO, "filtered", Map.of());
    logger.log(Logger.Level.ERROR, "written", Map.of());
    assertEquals(1, writes.get());
  }
}
