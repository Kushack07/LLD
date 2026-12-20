package com.lld.atm;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ATMTest {
  @Test void dispensesExactCashAfterBankDebit() {
    ATM atm = new ATM(new ATM.BankService() {
      public boolean authenticate(String account, String pin) { return true; }
      public long balance(String account) { return 1000; }
      public boolean debit(String account, long amount, UUID key) { return true; }
      public void refund(String account, long amount, UUID key) {}
    }, Map.of(100, 2, 50, 2));
    assertTrue(atm.authenticate("a", "1234"));
    assertEquals(2, atm.withdraw(150, UUID.randomUUID()).values().stream().mapToInt(Integer::intValue).sum());
  }
}
