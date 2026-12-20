package com.lld.carrental;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CarRentalTest {
  @Test void rejectsOverlappingReservation() {
    var rental = new CarRental();
    rental.addVehicle(new CarRental.Vehicle("v1", CarRental.Category.ECONOMY, "north", 1000));
    var start = Instant.parse("2026-01-01T10:00:00Z");
    var end = Instant.parse("2026-01-03T10:00:00Z");
    rental.reserve("v1", start, end, Map.of());
    assertThrows(IllegalArgumentException.class,
      () -> rental.reserve("v1", start.plusSeconds(60), end.plusSeconds(60), Map.of()));
  }
}
