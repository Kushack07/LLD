package com.lld.ratelimiter;
import java.time.Clock;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class RateLimiter {
  public enum Strategy { TOKEN_BUCKET, FIXED_WINDOW, SLIDING_WINDOW }
  public record Decision(boolean allowed,long retryAfterMillis){}
  private static class State { ReentrantLock lock=new ReentrantLock(); double tokens; long windowStart; Deque<Long> timestamps=new ArrayDeque<>(); }
  private final Map<String,State> states=new ConcurrentHashMap<>();
  private final Clock clock; private final Strategy strategy; private final int limit; private final long periodMillis;
  public RateLimiter(Strategy strategy,int limit,long periodMillis){this(strategy,limit,periodMillis,Clock.systemUTC());}
  public RateLimiter(Strategy strategy,int limit,long periodMillis,Clock clock){if(limit<=0||periodMillis<=0)throw new IllegalArgumentException();this.strategy=strategy;this.limit=limit;this.periodMillis=periodMillis;this.clock=clock;}
  public Decision check(String key){State s=states.computeIfAbsent(key,k->{State x=new State();x.tokens=limit;x.windowStart=clock.millis();return x;});s.lock.lock();try{long now=clock.millis();if(strategy==Strategy.TOKEN_BUCKET){long elapsed=now-s.windowStart;s.tokens=Math.min(limit,s.tokens+(elapsed*(double)limit)/periodMillis);s.windowStart=now;if(s.tokens>=1){s.tokens-=1;return new Decision(true,0);}return new Decision(false,(long)Math.max(1,Math.ceil((1-s.tokens)*periodMillis/limit)));}if(strategy==Strategy.FIXED_WINDOW){if(now-s.windowStart>=periodMillis){s.windowStart=now;s.timestamps.clear();}if(s.timestamps.size()<limit){s.timestamps.add(now);return new Decision(true,0);}return new Decision(false,s.windowStart+periodMillis-now);}while(!s.timestamps.isEmpty()&&now-s.timestamps.peekFirst()>=periodMillis)s.timestamps.removeFirst();if(s.timestamps.size()<limit){s.timestamps.add(now);return new Decision(true,0);}return new Decision(false,s.timestamps.peekFirst()+periodMillis-now);}finally{s.lock.unlock();}}
  public void reset(String key){states.remove(key);}
}
