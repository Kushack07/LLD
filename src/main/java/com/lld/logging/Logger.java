package com.lld.logging;
import java.util.*;

public class Logger {
  public enum Level { TRACE,DEBUG,INFO,WARN,ERROR }
  public interface Sink { void write(LogRecord record) throws Exception; void flush() throws Exception; void close() throws Exception; }
  public interface Formatter { String format(LogRecord record);}
  public record LogRecord(Level level,String name,String message,Map<String,Object> context,long timestamp){}
  private volatile Level level=Level.INFO; private final String name; private final List<Sink> sinks=new ArrayList<>(); private final List<Formatter> formatters=new ArrayList<>();
  public Logger(String name){this.name=name;}
  public void setLevel(Level level){this.level=level;}
  public void addSink(Sink sink){sinks.add(sink);} public void addFormatter(Formatter f){formatters.add(f);}
  public void log(Level level,String message,Map<String,Object> context){if(level.ordinal()<this.level.ordinal())return;LogRecord r=new LogRecord(level,name,message,new HashMap<>(context==null?Map.of():context),System.currentTimeMillis());for(Sink s:sinks){try{s.write(r);}catch(Exception ignored){}}}
  public void flush(){for(Sink s:sinks){try{s.flush();}catch(Exception ignored){}}}
  public void shutdown(){flush();for(Sink s:sinks){try{s.close();}catch(Exception ignored){}}sinks.clear();}
  public void info(String message){log(Level.INFO,message,Map.of());}
}
