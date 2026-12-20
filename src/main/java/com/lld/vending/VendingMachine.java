package com.lld.vending;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class VendingMachine {
  public enum State { IDLE, SELECTED, HAS_MONEY, DISPENSING }
  public record Product(String code,String name,long priceCents){}
  private final Map<String,Integer> inventory=new LinkedHashMap<>(); private final Map<String,Product> products=new LinkedHashMap<>(); private final ReentrantLock lock=new ReentrantLock();
  private State state=State.IDLE; private long inserted; private String selection;
  public void restock(Product p,int quantity){if(quantity<0)throw new IllegalArgumentException();lock.lock();try{products.put(p.code(),p);inventory.put(p.code(),inventory.getOrDefault(p.code(),0)+quantity);}finally{lock.unlock();}}
  public synchronized boolean select(String code){lock.lock();try{if(!products.containsKey(code)||inventory.getOrDefault(code,0)<=0)return false;selection=code;state=State.SELECTED;return true;}finally{lock.unlock();}}
  public synchronized void insert(long cents){if(cents<=0)throw new IllegalArgumentException();lock.lock();try{inserted+=cents;if(selection!=null)state=State.HAS_MONEY;}finally{lock.unlock();}}
  public synchronized Map<String,Object> purchase(){lock.lock();try{if(selection==null)return Map.of("ok",false,"reason","no selection");Product p=products.get(selection);if(inserted<p.priceCents)return Map.of("ok",false,"reason","insufficient", "refund",inserted);if(inventory.get(selection)<=0)return Map.of("ok",false,"reason","unavailable","refund",inserted);inventory.put(selection,inventory.get(selection)-1);state=State.DISPENSING;long change=inserted-p.priceCents;reset();return Map.of("ok",true,"product",p,"change",change);}finally{lock.unlock();}}
  public synchronized long cancel(){lock.lock();try{long refund=inserted;reset();return refund;}finally{lock.unlock();}}
  private void reset(){inserted=0;selection=null;state=State.IDLE;}
  public State state(){return state;} public int stock(String code){return inventory.getOrDefault(code,0);}
}
