package com.lld.elevator;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ElevatorControllerTest {
  @Test void dispatchesRequestToIdleElevator() {
    ElevatorController controller = new ElevatorController(1, 10, 4);
    assertNotNull(controller.dispatch(5, true));
    assertEquals(ElevatorController.State.MOVING, controller.getElevators().get(0).state);
  }
}
