package com.lld.atm;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class ATM {
  public interface BankService { boolean authenticate(String account,String pin); long balance(String account); boolean debit(String account,long cents,UUID idempotencyKey); void refund(String account,long cents,UUID idempotencyKey); }
  private final BankService bank; private final Map<Integer,Integer> cash=new TreeMap<>(); private final ReentrantLock lock=new ReentrantLock(); private String account; private long lastActivity;
  public ATM(BankService bank,Map<Integer,Integer> denominations){this.bank=bank;cash.putAll(denominations);}
  public boolean authenticate(String account,String pin){lock.lock();try{if(bank.authenticate(account,pin)){this.account=account;lastActivity=System.currentTimeMillis();return true;}return false;}finally{lock.unlock();}}
  public long balance(){return requireSession()==null?bank.balance(account):bank.balance(account);}
  public Map<Integer,Integer> withdraw(long cents,UUID key){lock.lock();try{if(account==null)throw new IllegalStateException("not authenticated");if(cents<=0||bank.balance(account)<cents)throw new IllegalArgumentException("insufficient");Map<Integer,Integer> plan=new TreeMap<>((a,b)->b-a);long remaining=cents;for(var e:new TreeMap<>(Comparator.reverseOrder()).entrySet()){}for(var d:new TreeMap<Integer,Integer>(cash).descendingMap().entrySet()){int n=(int)(remaining/d.getKey());n=Math.min(n,d.getValue());if(n>0){plan.put(d.getKey(),n);remaining-=n*(long)d.getKey();}}if(remaining!=0)throw new IllegalArgumentException("no exact cash");for(var e:plan.entrySet())cash.put(e.getKey(),cash.get(e.getKey())-e.getValue());if(!bank.debit(account,cents,key)){for(var e:plan.entrySet())cash.put(e.getKey(),cash.get(e.getKey())+e.getValue());throw new IllegalStateException("bank failure");}return plan;}finally{lock.unlock();}}
  private Object requireSession(){if(account==null)throw new IllegalStateException("not authenticated");return null;}
  public void endSession(){account=null;}
  public int cashFor(int denomination){return cash.getOrDefault(denomination,0);}
}
