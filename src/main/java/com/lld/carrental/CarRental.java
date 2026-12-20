package com.lld.carrental;
import java.time.*; import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class CarRental {
  public enum Category { ECONOMY, SUV, LUXURY }
  public record Vehicle(String id,Category category,String branch,long rateCentsPerDay){}
  public record Quote(long cents,long days,Map<String,Long> addons){}
  public static class Reservation { public final String id,vehicleId; public final Instant start,end; public final Quote quote; public String status="CONFIRMED"; public Reservation(String id,String v,Instant s,Instant e,Quote q){this.id=id;vehicleId=v;start=s;end=e;quote=q;} }
  private final Map<String,Vehicle> vehicles=new LinkedHashMap<>(); private final List<Reservation> reservations=new ArrayList<>(); private final ReentrantLock lock=new ReentrantLock();
  public void addVehicle(Vehicle v){vehicles.put(v.id(),v);}
  public List<Vehicle> search(Category category,String branch,Instant start,Instant end){List<Vehicle> out=new ArrayList<>();for(Vehicle v:vehicles.values())if(v.category()==category&&v.branch().equals(branch)&&!overlaps(v.id(),start,end))out.add(v);return out;}
  public Reservation reserve(String vehicleId,Instant start,Instant end,Map<String,Long> addons){lock.lock();try{Vehicle v=vehicles.get(vehicleId);if(v==null||end.isBefore(start)||!start.isBefore(end)||overlaps(vehicleId,start,end))throw new IllegalArgumentException("unavailable");long days=Math.max(1,Duration.between(start,end).toDays());long add=addons.values().stream().mapToLong(x->x).sum();Quote q=new Quote(v.rateCentsPerDay()*days+add,days,Map.copyOf(addons));Reservation r=new Reservation(UUID.randomUUID().toString(),vehicleId,start,end,q);reservations.add(r);return r;}finally{lock.unlock();}}
  private boolean overlaps(String id,Instant s,Instant e){for(Reservation r:reservations)if(r.vehicleId.equals(id)&&r.status.equals("CONFIRMED")&&s.isBefore(r.end)&&r.start.isBefore(e))return true;return false;}
  public boolean cancel(String id){lock.lock();try{for(Reservation r:reservations)if(r.id.equals(id)&&r.status.equals("CONFIRMED")){r.status="CANCELLED";return true;}return false;}finally{lock.unlock();}}
  public Reservation getReservation(String id){return reservations.stream().filter(r->r.id.equals(id)).findFirst().orElse(null);}
}
