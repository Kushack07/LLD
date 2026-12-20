package com.lld.splitwise;
import java.util.*;

public class Splitwise {
  public enum SplitType { EQUAL, EXACT, PERCENTAGE, SHARES }
  public record Member(String id,String name){}
  public static class Expense {
    public final String id,payer; public final long amountCents; public final List<String> participants; public final List<Long> shares;
    public Expense(String id,String payer,long amountCents,List<String> participants,List<Long> shares){this.id=id;this.payer=payer;this.amountCents=amountCents;this.participants=List.copyOf(participants);this.shares=List.copyOf(shares);}
  }
  private final Map<String,Member> members=new LinkedHashMap<>(); private final List<Expense> expenses=new ArrayList<>();
  public void addMember(Member m){members.put(m.id(),m);}
  public Expense addExpense(String payer,long amount,List<String> participants,SplitType type,List<Long> values){if(amount<=0||participants.isEmpty())throw new IllegalArgumentException();List<Long> cents;
    if(type==SplitType.EQUAL){long base=amount/participants.size(),rem=amount%participants.size();cents=new ArrayList<>();for(int i=0;i<participants.size();i++)cents.add(base+(i<(rem)?1:0));}
    else if(type==SplitType.EXACT){cents=new ArrayList<>(values);if(cents.stream().mapToLong(x->x).sum()!=amount)throw new IllegalArgumentException("sum mismatch");}
    else if(type==SplitType.PERCENTAGE){cents=new ArrayList<>();long used=0;for(int i=0;i<participants.size();i++){long v=i==participants.size()-1?amount-used:amount*values.get(i)/10000;used+=v;cents.add(v);} }
    else {long total=values.stream().mapToLong(x->x).sum();if(total<=0)throw new IllegalArgumentException();cents=new ArrayList<>();long used=0;for(int i=0;i<participants.size();i++){long v=i==participants.size()-1?amount-used:amount*values.get(i)/total;used+=v;cents.add(v);}}
    Expense e=new Expense(UUID.randomUUID().toString(),payer,amount,participants,cents);expenses.add(e);return e;
  }
  public Map<String,Long> balances(List<String> participants){Map<String,Long> b=new LinkedHashMap<>();for(String id:members.keySet())b.put(id,0L);for(Expense e:expenses){b.put(e.payer,b.getOrDefault(e.payer,0L)+e.amountCents);for(int i=0;i<e.participants.size();i++){String p=e.participants.get(i);b.put(p,b.getOrDefault(p,0L)-e.shares.get(i));}}return b;}
  public List<String> settlements(){Map<String,Long> b=balances(List.of());List<String> out=new ArrayList<>();var debtors=new PriorityQueue<Map.Entry<String,Long>>((a,z)->a.getValue().compareTo(z.getValue()));var creditors=new PriorityQueue<Map.Entry<String,Long>>((a,z)->z.getValue().compareTo(a.getValue()));for(var e:b.entrySet())if(e.getValue()<0)debtors.add(e);else if(e.getValue()>0)creditors.add(e);while(!debtors.isEmpty()&&!creditors.isEmpty()){var d=debtors.poll();var c=creditors.poll();long pay=Math.min(-d.getValue(),c.getValue());out.add(d.getKey()+" pays "+c.getKey()+" "+pay);d=new AbstractMap.SimpleEntry<>(d.getKey(),d.getValue()+pay);c=new AbstractMap.SimpleEntry<>(c.getKey(),c.getValue()-pay);if(d.getValue()<0)debtors.add(d);if(c.getValue()>0)creditors.add(c);}return out;}
  public boolean removeExpense(String id){return expenses.removeIf(e->e.id.equals(id));}
}
