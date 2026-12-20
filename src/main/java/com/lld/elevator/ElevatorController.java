package com.lld.elevator;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;

public class ElevatorController {
  public enum State { IDLE,MOVING,DOORS_OPEN,OUT_OF_SERVICE }
  public static class Elevator {
    public int id,currentFloor,capacity,load; public State state=State.IDLE; public final Set<Integer> stops=new TreeSet<>();
    public Elevator(int id,int floor,int capacity){this.id=id;this.currentFloor=floor;this.capacity=capacity;}
  }
  private final List<Elevator> elevators=new ArrayList<>(); private final ReentrantLock lock=new ReentrantLock();
  public ElevatorController(int count,int floors,int capacity){if(count<=0||floors<=1||capacity<=0)throw new IllegalArgumentException();for(int i=1;i<=count;i++)elevators.add(new Elevator(i,0,capacity));}
  public Elevator dispatch(int floor,boolean up){lock.lock();try{for(var e:elevators){if(e.state==State.OUT_OF_SERVICE||e.load>=e.capacity)continue;if(e.stops.isEmpty()&&e.state==State.IDLE)return reserve(e,floor);}Elevator best=null;int distance=Integer.MAX_VALUE;for(var e:elevators){if(e.state!=State.OUT_OF_SERVICE&&e.load<e.capacity){int d=Math.abs(e.currentFloor-floor);if(d<distance){distance=d;best=e;}}}return best==null?null:reserve(best,floor);}finally{lock.unlock();}}
  private Elevator reserve(Elevator e,int floor){e.stops.add(floor);e.state=e.currentFloor==floor?State.DOORS_OPEN:State.MOVING;return e;}
  public void addInternalRequest(int elevatorId,int floor){lock.lock();try{Elevator e=elevators.stream().filter(x->x.id==elevatorId).findFirst().orElseThrow();if(e.state!=State.OUT_OF_SERVICE&&floor>=0&&e.load<e.capacity)e.stops.add(floor);}finally{lock.unlock();}}
  public void moveNext(int elevatorId){lock.lock();try{Elevator e=elevators.stream().filter(x->x.id==elevatorId).findFirst().orElseThrow();if(e.state==State.OUT_OF_SERVICE||e.stops.isEmpty())return;if(e.stops.contains(e.currentFloor)){e.stops.remove(e.currentFloor);e.state=e.stops.isEmpty()?State.IDLE:State.MOVING;}else{int target=e.stops.stream().min(Comparator.comparingInt(f->Math.abs(f-e.currentFloor))).orElse(e.currentFloor);e.currentFloor+=Integer.compare(target,e.currentFloor);e.state=State.MOVING;if(e.currentFloor==target)e.state=State.DOORS_OPEN;} }finally{lock.unlock();}}
  public List<Elevator> getElevators(){return Collections.unmodifiableList(elevators);}
}
