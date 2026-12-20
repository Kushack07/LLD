package com.lld.splitwise;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SplitwiseTest {
  @Test void equalSplitRoundingPreservesTotal() {
    var service = new Splitwise();
    service.addMember(new Splitwise.Member("a", "A"));
    service.addMember(new Splitwise.Member("b", "B"));
    service.addMember(new Splitwise.Member("c", "C"));
    var expense = service.addExpense("a", 100, List.of("a", "b", "c"),
      Splitwise.SplitType.EQUAL, List.of());
    assertEquals(100, expense.shares.stream().mapToLong(Long::longValue).sum());
  }
}
