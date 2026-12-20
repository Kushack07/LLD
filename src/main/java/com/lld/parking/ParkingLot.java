package com.lld.parking;
import java.time.Clock; import java.time.Duration; import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class ParkingLot {
  public enum VehicleType { MOTORCYCLE, CAR, BUS }
  public static record Spot(int floor,int number,VehicleType type){}
  public static record Ticket(String id,String plate,Spot spot,long entryMillis){}
  public interface PricingStrategy { long calculate(long millis);}
  private final Map<Spot,Boolean> occupied=new ConcurrentHashMap<>(); private final Map<String,Ticket> active=new ConcurrentHashMap<>(); private final PricingStrategy pricing; private final Clock clock; private final ReentrantLock lock=new ReentrantLock();
  public ParkingLot(List<Spot> spots,PricingStrategy pricing){this(spots,pricing,Clock.systemUTC());}
  public ParkingLot(List<Spot> spots,PricingStrategy pricing,Clock clock){this.pricing=pricing;this.clock=clock;for(Spot s:spots)occupied.put(s,false);}
  public Ticket park(String plate,VehicleType type){lock.lock();try{Ticket existing=active.get(plate);if(existing!=null)return existing;Spot spot=occupied.entrySet().stream().filter(e->!e.getValue()&&fits(e.getKey().type(),type)).map(Map.Entry::getKey).findFirst().orElse(null);if(spot==null)return null;occupied.put(spot,true);Ticket t=new Ticket(UUID.randomUUID().toString(),plate,spot,clock.millis());active.put(plate,t);return t;}finally{lock.unlock();}}
  private boolean fits(VehicleType spot,VehicleType vehicle){return spot==vehicle||(spot==VehicleType.BUS&&vehicle==VehicleType.CAR)||(spot==VehicleType.CAR&&vehicle==VehicleType.MOTORCYCLE);}
  public long exit(String plate){lock.lock();try{Ticket t=active.remove(plate);if(t==null)throw new NoSuchElementException("ticket");occupied.put(t.spot(),false);return pricing.calculate(Math.max(0,clock.millis()-t.entryMillis()));}finally{lock.unlock();}}
  public static PricingStrategy hourly(long cents){return millis->{long hours=Math.max(1,(millis+3599999)/3600000);return hours*cents;};}
  public boolean isFull(){return occupied.entrySet().stream().allMatch(Map.Entry::getValue);}
}
