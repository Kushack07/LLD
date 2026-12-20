package com.lld.notification;
import java.time.LocalTime; import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class NotificationService {
  public enum Channel { EMAIL, SMS, PUSH }
  public enum State { ACCEPTED, ATTEMPTED, PROVIDER_ACCEPTED, DELIVERED, FAILED }
  public interface Provider { boolean send(String recipient,String body,Map<String,Object> context);}
  public record Request(String id,String recipient,Channel channel,String body,Map<String,Object> context){}
  public record Delivery(String id,State state,int attempts){}
  private final Map<Channel,Provider> providers=new EnumMap<>(Channel.class); private final Map<String,Set<Channel>> optOuts=new ConcurrentHashMap<>(); private final Map<String,Delivery> deliveries=new ConcurrentHashMap<>(); private final Map<String,LocalTime[]> quiet=new ConcurrentHashMap<>(); private final int maxAttempts;
  public NotificationService(int maxAttempts){if(maxAttempts<1)throw new IllegalArgumentException();this.maxAttempts=maxAttempts;}
  public void register(Channel c,Provider p){providers.put(c,p);}
  public void optOut(String recipient,Channel c){optOuts.computeIfAbsent(recipient,x->EnumSet.noneOf(Channel.class)).add(c);}
  public void setQuietHours(String recipient,LocalTime start,LocalTime end){quiet.put(recipient,new LocalTime[]{start,end});}
  public Delivery send(Request r){Delivery existing=deliveries.get(r.id());if(existing!=null)return existing;deliveries.put(r.id(),new Delivery(r.id,State.ACCEPTED,0));if(optOuts.getOrDefault(r.recipient(),Set.of()).contains(r.channel))return update(r.id(),State.FAILED,0);LocalTime[] q=quiet.get(r.recipient());LocalTime now=LocalTime.now();if(q!=null&&(!q[0].isAfter(q[1])?(!now.isBefore(q[0])&&!now.isAfter(q[1])):(now.isAfter(q[0])||now.isBefore(q[1]))))return update(r.id(),State.FAILED,0);Provider p=providers.get(r.channel);if(p==null)return update(r.id(),State.FAILED,0);for(int i=1;i<=maxAttempts;i++){update(r.id(),State.ATTEMPTED,i);try{if(p.send(r.recipient(),r.body(),r.context()))return update(r.id(),State.PROVIDER_ACCEPTED,i);}catch(RuntimeException ignored){}}return update(r.id(),State.FAILED,maxAttempts);}
  private Delivery update(String id,State state,int attempts){Delivery d=new Delivery(id,state,attempts);deliveries.put(id,d);return d;}
  public Delivery markDelivered(String id){return update(id,State.DELIVERED,deliveries.get(id).attempts());}
  public Delivery get(String id){return deliveries.get(id);}
}
