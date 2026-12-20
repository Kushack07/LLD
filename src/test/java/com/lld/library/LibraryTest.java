package com.lld.library;

import org.junit.jupiter.api.Test;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class LibraryTest {
  @Test void preventsCheckingOutLoanedCopy() {
    var library = new Library(Duration.ofDays(14));
    library.addCopy("c1", "t1");
    library.checkout("m1", "c1");
    assertThrows(IllegalStateException.class, () -> library.checkout("m2", "c1"));
  }
}
