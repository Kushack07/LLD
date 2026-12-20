package com.lld.library;
import java.time.Clock; import java.time.Duration; import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class Library {
  public enum CopyStatus { AVAILABLE, LOANED, LOST, RESERVED }
  public record Copy(String id,String titleId,CopyStatus status){}
  public record Loan(String memberId,String copyId,long dueMillis,boolean renewed){}
  private final Map<String,Copy> copies=new LinkedHashMap<>(); private final Map<String,Deque<String>> holds=new LinkedHashMap<>();
  private final Map<String,Loan> loans=new LinkedHashMap<>(); private final Clock clock; private final Duration loanPeriod; private final ReentrantLock lock=new ReentrantLock();
  public Library(Duration loanPeriod){this(loanPeriod,Clock.systemUTC());}
  public Library(Duration loanPeriod,Clock clock){this.loanPeriod=loanPeriod;this.clock=clock;}
  public void addCopy(String id,String titleId){copies.put(id,new Copy(id,titleId,CopyStatus.AVAILABLE));}
  public Loan checkout(String memberId,String copyId){lock.lock();try{Copy c=copies.get(copyId);if(c==null||c.status()!=CopyStatus.AVAILABLE)throw new IllegalStateException("copy unavailable");copies.put(copyId,new Copy(copyId,c.titleId(),CopyStatus.LOANED));Loan l=new Loan(memberId,copyId,clock.millis()+loanPeriod.toMillis(),false);loans.put(copyId,l);return l;}finally{lock.unlock();}}
  public void placeHold(String memberId,String titleId){copies.values().stream().filter(c->c.titleId().equals(titleId)).findFirst().orElseThrow();holds.computeIfAbsent(titleId,x->new ArrayDeque<>()).add(memberId);}
  public Loan renew(String copyId,int maxRenewals){lock.lock();try{Loan l=loans.get(copyId);if(l==null)throw new NoSuchElementException();if(l.renewed())throw new IllegalStateException("renewal limit");Loan n=new Loan(l.memberId(),copyId,l.dueMillis()+loanPeriod.toMillis(),true);loans.put(copyId,n);return n;}finally{lock.unlock();}}
  public void returnCopy(String copyId){lock.lock();try{Copy c=copies.get(copyId);if(c==null||loans.remove(copyId)==null)throw new NoSuchElementException();String next=holds.getOrDefault(c.titleId(),new ArrayDeque<>()).poll();copies.put(copyId,new Copy(copyId,c.titleId(),next==null?CopyStatus.AVAILABLE:CopyStatus.RESERVED));}finally{lock.unlock();}}
  public void markLost(String copyId){lock.lock();try{Loan l=loans.remove(copyId);Copy c=copies.get(copyId);if(c==null)throw new NoSuchElementException();copies.put(copyId,new Copy(copyId,c.titleId(),CopyStatus.LOST));}finally{lock.unlock();}}
  public Loan getLoan(String copyId){return loans.get(copyId);} public Copy getCopy(String id){return copies.get(id);}
}
