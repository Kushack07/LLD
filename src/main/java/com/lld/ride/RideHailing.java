package com.lld.ride;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

public class RideHailing {
  public enum DriverStatus { AVAILABLE, ON_TRIP }
  public enum TripStatus { OFFERED, ACCEPTED, STARTED, COMPLETED, CANCELLED }
  public record Location(double lat,double lon){public double distance(Location o){double x=lat-o.lat,y=lon-o.lon;return Math.sqrt(x*x+y*y);}}
  public static class Driver { public final String id; public volatile Location location; public volatile DriverStatus status=DriverStatus.AVAILABLE; public Driver(String id,Location l){this.id=id;location=l;} }
  public static class Trip { public final String id,riderId,driverId; public volatile TripStatus status; public Trip(String id,String r,String d){this.id=id;riderId=r;driverId=d;status=TripStatus.OFFERED;} }
  private final Map<String,Driver> drivers=new ConcurrentHashMap<>(); private final Map<String,Trip> trips=new ConcurrentHashMap<>(); private final ReentrantLock lock=new ReentrantLock();
  public void addDriver(Driver d){drivers.put(d.id,d);}
  public Trip dispatch(String riderId,Location location,double radius){lock.lock();try{Driver d=drivers.values().stream().filter(x->x.status==DriverStatus.AVAILABLE&&x.location.distance(location)<=radius).min(Comparator.comparingDouble(x->x.location.distance(location))).orElse(null);if(d==null)return null;d.status=DriverStatus.ON_TRIP;Trip t=new Trip(UUID.randomUUID().toString(),riderId,d.id);trips.put(t.id,t);return t;}finally{lock.unlock();}}
  public synchronized boolean accept(String tripId){Trip t=trips.get(tripId);if(t==null||t.status!=TripStatus.OFFERED)return false;t.status=TripStatus.ACCEPTED;return true;}
  public synchronized boolean start(String tripId){Trip t=trips.get(tripId);if(t==null||t.status!=TripStatus.ACCEPTED)return false;t.status=TripStatus.STARTED;return true;}
  public synchronized boolean complete(String tripId){Trip t=trips.get(tripId);if(t==null||t.status!=TripStatus.STARTED)return false;t.status=TripStatus.COMPLETED;drivers.get(t.driverId).status=DriverStatus.AVAILABLE;return true;}
  public synchronized boolean cancel(String tripId){Trip t=trips.get(tripId);if(t==null||t.status==TripStatus.COMPLETED||t.status==TripStatus.CANCELLED)return false;t.status=TripStatus.CANCELLED;drivers.get(t.driverId).status=DriverStatus.AVAILABLE;return true;}
  public Trip getTrip(String id){return trips.get(id);}
}
