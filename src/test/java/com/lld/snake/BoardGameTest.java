package com.lld.snake;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BoardGameTest {
  @Test void followsConfiguredBoardJump() {
    var game = new BoardGame(20, Map.of(3, 10), () -> 2, true);
    game.addPlayer();
    assertEquals(10, game.playTurn().position());
  }
}
