package com.lld.movie;
import java.time.Clock; import java.time.Instant; import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class MovieBooking {
  public enum SeatStatus { AVAILABLE, HELD, BOOKED }
  public record Seat(String row,int number,SeatStatus status){}
  public record Show(String id,String movieId,Instant startsAt,Set<String> seats){}
  public static class Hold { public final String id; public final String showId; public final Set<String> seats; public final Instant expiresAt; public Hold(String id,String showId,Set<String> s,Instant e){this.id=id;this.showId=showId;seats=s;expiresAt=e;} }
  public static class Booking { public final String id; public final String showId; public final Set<String> seats; public final String status; public Booking(String id,String s,Set<String> seats,String status){this.id=id;showId=s;this.seats=seats;this.status=status;} }
  private final Map<String,Show> shows=new LinkedHashMap<>(); private final Map<String,Map<String,SeatStatus>> availability=new LinkedHashMap<>(); private final Map<String,Hold> holds=new LinkedHashMap<>(); private final Map<String,Booking> bookings=new LinkedHashMap<>(); private final Clock clock; private final ReentrantLock lock=new ReentrantLock();
  public MovieBooking(){this(Clock.systemUTC());} public MovieBooking(Clock c){clock=c;}
  public void addShow(Show s){shows.put(s.id(),s);Map<String,SeatStatus> m=new LinkedHashMap<>();for(String seat:s.seats())m.put(seat,SeatStatus.AVAILABLE);availability.put(s.id(),m);}
  public Hold hold(String showId,Set<String> seats,long ttlMillis){lock.lock();try{expire();Map<String,SeatStatus> m=availability.get(showId);if(m==null)throw new NoSuchElementException();for(String s:seats)if(!m.containsKey(s)||m.get(s)!=SeatStatus.AVAILABLE)throw new IllegalStateException("seat unavailable");for(String s:seats)m.put(s,SeatStatus.HELD);Hold h=new Hold(UUID.randomUUID().toString(),showId,Set.copyOf(seats),Instant.ofEpochMilli(clock.millis()+ttlMillis));holds.put(h.id,h);return h;}finally{lock.unlock();}}
  public Booking confirm(String holdId,String paymentId){lock.lock();try{expire();Booking existing=bookings.get(paymentId);if(existing!=null)return existing;Hold h=holds.get(holdId);if(h==null)throw new IllegalStateException("hold expired");Map<String,SeatStatus> m=availability.get(h.showId);if(m==null)throw new IllegalStateException("unknown show");for(String s:h.seats)if(m.get(s)!=SeatStatus.HELD)throw new IllegalStateException("seat not held");for(String s:h.seats)m.put(s,SeatStatus.BOOKED);holds.remove(holdId);Booking b=new Booking(paymentId,h.showId,Set.copyOf(h.seats),"CONFIRMED");bookings.put(paymentId,b);return b;}finally{lock.unlock();}}
  public void expire(){
    for(Iterator<Hold> i=holds.values().iterator();i.hasNext();){
      Hold h=i.next();
      if(h.expiresAt.toEpochMilli()<=clock.millis()){
        i.remove();
        for(var m:availability.values()){
          for(String s:h.seats){
            if(m.get(s)==SeatStatus.HELD)m.put(s,SeatStatus.AVAILABLE);
          }
        }
      }
    }
  }
  public boolean cancel(String bookingId){lock.lock();try{Booking b=bookings.remove(bookingId);if(b==null)return false;Map<String,SeatStatus> m=availability.get(b.showId);if(m!=null)for(String s:b.seats)m.put(s,SeatStatus.AVAILABLE);return true;}finally{lock.unlock();}}
  public SeatStatus status(String showId,String seat){expire();return availability.get(showId).get(seat);}
}
