package com.lld.food;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class FoodDeliveryTest {
  @Test void guardsOrderTransitions() {
    var service = new FoodDelivery();
    service.create("o1", List.of(new FoodDelivery.Item("i1", "Meal", 1200, 1)));
    assertFalse(service.transition("o1", FoodDelivery.Status.DELIVERED));
    assertTrue(service.transition("o1", FoodDelivery.Status.ACCEPTED));
  }
}
