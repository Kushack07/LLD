package com.lld.cache;
import java.time.Clock;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class Cache<K,V> {
  public interface EvictionPolicy<K> { void onAccess(K key); void onPut(K key); void onRemove(K key); K evict(); }
  public static class LruPolicy<K> implements EvictionPolicy<K> {
    private final LinkedHashSet<K> keys = new LinkedHashSet<>();
    public synchronized void onAccess(K k){keys.remove(k); keys.add(k);}
    public synchronized void onPut(K k){onAccess(k);}
    public synchronized void onRemove(K k){keys.remove(k);}
    public synchronized K evict(){if(keys.isEmpty())return null;var i=keys.iterator();var k=i.next();i.remove();return k;}
  }
  public static class LfuPolicy<K> implements EvictionPolicy<K> {
    private final Map<K,Integer> counts=new LinkedHashMap<>();
    public synchronized void onAccess(K k){counts.put(k,counts.getOrDefault(k,0)+1);}
    public synchronized void onPut(K k){counts.putIfAbsent(k,1);}
    public synchronized void onRemove(K k){counts.remove(k);}
    public synchronized K evict(){if(counts.isEmpty())return null;return counts.entrySet().stream().min(Comparator.comparingInt(Map.Entry::getValue)).map(Map.Entry::getKey).orElse(null);}
  }
  private static class Entry<V>{V value; long expiresAt; Entry(V v,long e){value=v;expiresAt=e;}}
  private final Map<K,Entry<V>> map=new LinkedHashMap<>(); private final EvictionPolicy<K> policy;
  private final int capacity; private final Clock clock; private long hits,misses,evictions;
  private final ReentrantLock lock=new ReentrantLock();
  public Cache(int capacity,EvictionPolicy<K> policy){this(capacity,policy,Clock.systemUTC());}
  public Cache(int capacity,EvictionPolicy<K> policy,Clock clock){if(capacity<=0)throw new IllegalArgumentException("capacity");this.capacity=capacity;this.policy=policy;this.clock=clock;}
  public V get(K key){lock.lock();try{Entry<V> e=map.get(key);if(e==null||expired(e)){if(e!=null)removeLocked(key);misses++;return null;}policy.onAccess(key);hits++;return e.value;}finally{lock.unlock();}}
  public void put(K key,V value){put(key,value,0);}
  public void put(K key,V value,long ttlMillis){lock.lock();try{if(map.containsKey(key))removeLocked(key);while(map.size()>=capacity){K k=policy.evict();if(k==null)break;removeLocked(k);evictions++;}long exp=ttlMillis>0?clock.millis()+ttlMillis:Long.MAX_VALUE;map.put(key,new Entry<>(value,exp));policy.onPut(key);}finally{lock.unlock();}}
  public boolean delete(K key){lock.lock();try{return removeLocked(key);}finally{lock.unlock();}}
  private boolean removeLocked(K k){if(map.remove(k)==null)return false;policy.onRemove(k);return true;}
  private boolean expired(Entry<V> e){return e.expiresAt<=clock.millis();}
  public Map<String,Long> stats(){lock.lock();try{return Map.of("hits",hits,"misses",misses,"evictions",evictions,"size",(long)map.size());}finally{lock.unlock();}}
}
