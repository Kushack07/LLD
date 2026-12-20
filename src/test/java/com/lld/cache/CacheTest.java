package com.lld.cache;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CacheTest {
  @Test void evictsLeastRecentlyUsedValueAtCapacity() {
    var cache = new Cache<>(2, new Cache.LruPolicy<String>());
    cache.put("a", "1");
    cache.put("b", "2");
    cache.get("a");
    cache.put("c", "3");
    assertNull(cache.get("b"));
    assertEquals("1", cache.get("a"));
  }
}
