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

  @Test void rideLifecycleCalculatesFareAndProcessesPayment() {
    var service = new RideHailing();
    service.addRider(new RideHailing.Rider("r1", "Rider"));
    service.addDriver(new RideHailing.Driver("d1", new RideHailing.Location(0, 0)));
    var ride = service.requestRide("r1", new RideHailing.Location(0, 0),
        new RideHailing.Location(3, 4));
    var trip = service.matchRide(ride.id, 5);

    assertNotNull(trip);
    assertTrue(service.accept(trip.id));
    assertTrue(service.start(trip.id));
    assertTrue(service.complete(trip.id));
    assertEquals(RideHailing.TripStatus.COMPLETED, trip.status);
    assertEquals(RideHailing.PaymentStatus.PAID,
        service.getPaymentByTrip(trip.id).orElseThrow().status);
  }

  @Test void noDriverCanBeRetriedAndCancellationIsTerminal() {
    var service = new RideHailing();
    service.addRider(new RideHailing.Rider("r1", "Rider"));
    var pickup = new RideHailing.Location(0, 0);
    var ride = service.requestRide("r1", pickup, new RideHailing.Location(1, 1));

    assertNull(service.matchRide(ride.id, 1));
    assertEquals(RideHailing.TripStatus.NO_DRIVER_FOUND, ride.status);
    service.addDriver(new RideHailing.Driver("d1", pickup));
    var trip = service.matchRide(ride.id, 1);
    assertNotNull(trip);
    assertTrue(service.cancelRide(ride.id));
    assertFalse(service.cancelRide(ride.id));
  }

  @Test void rejectionReleasesDriverAndFareStrategyCanBeReplaced() {
    var service = new RideHailing();
    service.addRider(new RideHailing.Rider("r1", "Rider"));
    var driver = new RideHailing.Driver("d1", new RideHailing.Location(0, 0));
    service.addDriver(driver);
    var ride = service.requestRide("r1", new RideHailing.Location(0, 0),
        new RideHailing.Location(1, 0));
    var rejected = service.matchRide(ride.id, 1);

    assertTrue(service.reject(rejected.id));
    assertEquals(RideHailing.DriverStatus.AVAILABLE, driver.status);
    service.setFareCalculator((requestedRide, requestedTrip) -> 99.0);
    var trip = service.dispatch("r1", new RideHailing.Location(0, 0), 1);
    assertTrue(service.accept(trip.id));
    assertTrue(service.start(trip.id));
    assertTrue(service.complete(trip.id));
    assertEquals(99.0, trip.fare);
  }
}
