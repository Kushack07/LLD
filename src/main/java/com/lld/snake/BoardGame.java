package com.lld.snake;
import java.util.*;
import java.util.function.IntSupplier;

public class BoardGame {
  public enum Status { IN_PROGRESS, FINISHED }
  public static record Result(int position,int dice){ }
  private final int size; private final Map<Integer,Integer> jumps; private final IntSupplier dice; private final boolean exactFinish;
  private final List<Integer> positions=new ArrayList<>(); private int turn; private Status status=Status.IN_PROGRESS;
  public BoardGame(int size,Map<Integer,Integer> jumps,IntSupplier dice,boolean exactFinish){if(size<2)throw new IllegalArgumentException();this.size=size;this.jumps=Map.copyOf(jumps);this.dice=dice;this.exactFinish=exactFinish;}
  public void addPlayer(){if(status==Status.FINISHED)throw new IllegalStateException();positions.add(0);}
  public synchronized Result playTurn(){if(status==Status.FINISHED)throw new IllegalStateException();int roll=1+Math.abs(dice.getAsInt()%6);int pos=positions.get(turn);int next=pos+roll;if(next>size&&exactFinish)next=pos;else if(next>size)next=size;while(jumps.containsKey(next))next=jumps.get(next);positions.set(turn,next);if(next==size)status=Status.FINISHED;turn=(turn+1)%positions.size();return new Result(next,roll);}
  public int getPosition(int player){return positions.get(player);} public Status getStatus(){return status;} public int getTurn(){return turn;} public int size(){return size;}
}
