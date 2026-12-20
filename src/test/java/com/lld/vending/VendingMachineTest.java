package com.lld.vending;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VendingMachineTest {
  @Test void returnsChangeAndDecrementsStockOnPurchase() {
    var machine = new VendingMachine();
    machine.restock(new VendingMachine.Product("soda", "Soda", 125), 1);
    assertTrue(machine.select("soda"));
    machine.insert(200);
    var result = machine.purchase();
    assertEquals(75L, result.get("change"));
    assertEquals(0, machine.stock("soda"));
  }
}
