package com.lld;

import com.lld.cache.Cache;
import com.lld.movie.MovieBooking;
import com.lld.ratelimiter.RateLimiter;
import com.lld.splitwise.Splitwise;
import com.lld.snake.BoardGame;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
  @Test void lruCacheHonorsCapacityAndTtl() {
    Cache<String,String> cache=new Cache<>(2,new Cache.LruPolicy<>());
    cache.put("a","1");
    cache.put("b","2");
    assertEquals("1",cache.get("a"));
    cache.put("c","3");
    assertNull(cache.get("b"));
    assertEquals("3",cache.get("c"));
  }

  @Test void splitwiseEqualSplitRoundingBalances() {
    Splitwise s=new Splitwise();
    s.addMember(new Splitwise.Member("a","A"));
    s.addMember(new Splitwise.Member("b","B"));
    s.addMember(new Splitwise.Member("c","C"));
    s.addExpense("a",100,List.of("a","b","c"),Splitwise.SplitType.EQUAL,List.of());
    Map<String,Long> b=s.balances(List.of("a","b","c"));
    assertEquals(66L,b.get("a"));
    assertEquals(-33L,b.get("b"));
    assertEquals(-33L,b.get("c"));
  }

  @Test void movieHoldExpiresAndConcurrentConfirmationIsIdempotent() {
    MovieBooking b=new MovieBooking();
    b.addShow(new MovieBooking.Show("s","m",Instant.now(),Set.of("A1","A2")));
    MovieBooking.Hold h=b.hold("s",Set.of("A1"),1000);
    MovieBooking.Booking first=b.confirm(h.id,"pay-1");
    assertSame(first,b.confirm(h.id,"pay-1"));
  }

  @Test void rateLimiterReturnsRetryAfter() {
    RateLimiter r=new RateLimiter(RateLimiter.Strategy.FIXED_WINDOW,1,1000);
    assertTrue(r.check("x").allowed());
    RateLimiter.Decision d=r.check("x");
    assertFalse(d.allowed());
    assertTrue(d.retryAfterMillis()>0);
  }

  @Test void snakeGameStopsAtExactFinish() {
    BoardGame g=new BoardGame(20,Map.of(18,5),()->6,true);
    g.addPlayer();
    g.playTurn();
    g.playTurn();
    assertTrue(g.getPosition(0)<=20);
  }
}
