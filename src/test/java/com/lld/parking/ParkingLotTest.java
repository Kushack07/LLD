package com.lld.parking;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ParkingLotTest {
  @Test void releasesSpotAfterExit() {
    var spot = new ParkingLot.Spot(0, 1, ParkingLot.VehicleType.CAR);
    var lot = new ParkingLot(List.of(spot), ParkingLot.hourly(500));
    assertNotNull(lot.park("ABC", ParkingLot.VehicleType.CAR));
    assertTrue(lot.isFull());
    lot.exit("ABC");
    assertFalse(lot.isFull());
  }
}
