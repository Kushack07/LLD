package com.lld.ride;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RideHailingTest {
  @Test void onlyOneTripCanClaimDriver() {
    var service = new RideHailing();
    service.addDriver(new RideHailing.Driver("d1", new RideHailing.Location(0, 0)));
    assertNotNull(service.dispatch("r1", new RideHailing.Location(0, 0), 1));
    assertNull(service.dispatch("r2", new RideHailing.Location(0, 0), 1));
  }
}
