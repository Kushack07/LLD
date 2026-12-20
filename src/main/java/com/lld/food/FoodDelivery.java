package com.lld.food;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class FoodDelivery {
  public enum Status { CREATED, ACCEPTED, PREPARING, READY, COURIER_ASSIGNED, PICKED_UP, DELIVERED, CANCELLED, REJECTED }
  public record Item(String id,String name,long priceCents,int quantity){}
  public static class Order { public final String id; public final List<Item> items; public volatile Status status=Status.CREATED; public Order(String id,List<Item> items){this.id=id;this.items=List.copyOf(items);}}
  private final Map<String,Order> orders=new LinkedHashMap<>(); private final Map<Status,Set<Status>> allowed=new HashMap<>(); private final ReentrantLock lock=new ReentrantLock();
  public FoodDelivery(){allowed.put(Status.CREATED,Set.of(Status.ACCEPTED,Status.REJECTED,Status.CANCELLED));allowed.put(Status.ACCEPTED,Set.of(Status.PREPARING,Status.CANCELLED));allowed.put(Status.PREPARING,Set.of(Status.READY,Status.CANCELLED));allowed.put(Status.READY,Set.of(Status.COURIER_ASSIGNED,Status.CANCELLED));allowed.put(Status.COURIER_ASSIGNED,Set.of(Status.PICKED_UP,Status.COURIER_ASSIGNED,Status.CANCELLED));allowed.put(Status.PICKED_UP,Set.of(Status.DELIVERED,Status.CANCELLED));}
  public Order create(String id,List<Item> items){if(items==null||items.isEmpty())throw new IllegalArgumentException();for(Item i:items)if(i.quantity()<1||i.priceCents()<0)throw new IllegalArgumentException();orders.put(id,new Order(id,items));return orders.get(id);}
  public synchronized boolean transition(String id,Status next){Order o=orders.get(id);if(o==null||o.status==Status.DELIVERED||o.status==Status.CANCELLED||o.status==Status.REJECTED)return false;if(!allowed.getOrDefault(o.status,Set.of()).contains(next))return false;o.status=next;return true;}
  public long total(String id){return orders.get(id).items.stream().mapToLong(i->i.priceCents()*i.quantity()).sum();}
  public Order get(String id){return orders.get(id);}
}
