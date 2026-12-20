package com.lld.chess;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChessGameTest {
  @Test void acceptsLegalOpeningPawnMove() {
    var game = new ChessGame();
    assertTrue(game.move(new ChessGame.Square(6, 4), new ChessGame.Square(4, 4)));
    assertEquals(ChessGame.Color.BLACK, game.turn());
  }
}
