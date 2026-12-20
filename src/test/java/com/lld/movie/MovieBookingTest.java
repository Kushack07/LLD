package com.lld.movie;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class MovieBookingTest {
  @Test void holdsAndConfirmsSeatsWithIdempotentPaymentKey() {
    var service = new MovieBooking();
    service.addShow(new MovieBooking.Show("s1", "m1", Instant.now(), Set.of("A1")));
    var hold = service.hold("s1", Set.of("A1"), 60_000);
    var first = service.confirm(hold.id, "payment-1");
    assertSame(first, service.confirm(hold.id, "payment-1"));
    assertEquals(MovieBooking.SeatStatus.BOOKED, service.status("s1", "A1"));
  }
}
