package com.lld.notification;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class NotificationServiceTest {
  @Test void routesThroughRegisteredProvider() {
    var service = new NotificationService(2);
    service.register(NotificationService.Channel.EMAIL, (to, body, context) -> true);
    var result = service.send(new NotificationService.Request("n1", "a@b.test",
      NotificationService.Channel.EMAIL, "hello", Map.of()));
    assertEquals(NotificationService.State.PROVIDER_ACCEPTED, result.state());
  }
}
