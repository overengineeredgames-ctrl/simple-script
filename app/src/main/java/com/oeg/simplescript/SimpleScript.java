package com.oeg.simplescript;

import java.util.*;
import java.util.regex.*;

public class SimpleScript {
 public static class ButtonDef { public final String label; final List<String> body; ButtonDef(String l,List<String>b){label=l;body=b;} }
 public static class Result { public final boolean ok; public final String text; public final List<ButtonDef> buttons; Result(boolean a,String b,List<ButtonDef> c){ok=a;text=b;buttons=c;} }
 static class Problem extends RuntimeException { int line; Problem(int l,String m){super(m);line=l;} }
 private Map<String,Object> vars=new HashMap<>();
 private StringBuilder out=new StringBuilder();
 private String[] lines;
 private final List<ButtonDef> buttons=new ArrayList<>();

 public Result run(String src) {
  vars.clear();out.setLength(0);buttons.clear();lines=src.replace("\r","").split("\n",-1);
  try { block(0,lines.length,0); return result(true); }
  catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\n"+p.getMessage(),new ArrayList<>(buttons));}
  catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons));}
 }
 public Result press(int index) {
  out.setLength(0);
  try { if(index<0||index>=buttons.size())throw new Problem(1,"Unknown button."); execute(buttons.get(index).body,0); return result(true); }
  catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\n"+p.getMessage(),new ArrayList<>(buttons));}
  catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons));}
 }
 private Result result(boolean ok){String s=out.length()==0?"(No output)":out.toString().trim();return new Result(ok,s,new ArrayList<>(buttons));}
 private void err(int l,String m){throw new Problem(l,m);}
 private Object val(String raw,int l){
  String s=raw.trim();
  if(s.length()>1&&((s.startsWith("\"")&&s.endsWith("\""))||(s.startsWith("'")&&s.endsWith("'"))))return s.substring(1,s.length()-1).replace("\\n","\n");
  if(s.matches("-?\\d+(\\.\\d+)?"))return s.contains(".")?Double.parseDouble(s):Long.parseLong(s);
  if(s.equalsIgnoreCase("true"))return true;if(s.equalsIgnoreCase("false"))return false;
  String k=s.toLowerCase(Locale.ROOT);if(vars.containsKey(k))return vars.get(k);
  err(l,"Unknown value '"+s+"'. Define it first or put text in quotes.");return null;
 }
 private int findEnd(int from,int limit,int line){
  int nested=0;
  for(int j=from;j<limit;j++){String s=lines[j].trim();
   if(s.matches("(?i)^(when\\s+.+|repeat\\s+\\d+\\s+times|button\\s+.+\\s+do)$"))nested++;
   else if(s.equalsIgnoreCase("end")){if(nested==0)return j;nested--;}
  }
  err(line,"Missing END for this block.");return -1;
 }
 private void block(int start,int limit,int depth){execute(Arrays.asList(Arrays.copyOfRange(lines,start,limit)),start,depth);}
 private void execute(List<String> code,int offset){execute(code,offset,0);}
 private void execute(List<String> code,int offset,int depth){
  if(depth>12)err(offset+1,"Blocks nested too deeply (maximum 12).");
  int i=0;
  while(i<code.size()){
   String s=code.get(i).trim();int l=offset+i+1;i++;
   if(s.isEmpty()||s.startsWith("#"))continue;
   if(s.equalsIgnoreCase("end"))err(l,"END without an opening block.");
   Matcher btn=Pattern.compile("(?i)^button\\s+([\"'])(.*?)\\1\\s+do$").matcher(s);
   if(btn.matches()){int end=findEndLocal(code,i,l);buttons.add(new ButtonDef(btn.group(2),new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher rep=Pattern.compile("(?i)^repeat\\s+(\\d+)\\s+times$").matcher(s);
   if(rep.matches()){int count=Integer.parseInt(rep.group(1));if(count>1000)err(l,"Repeat limit is 1,000.");int end=findEndLocal(code,i,l);List<String> body=code.subList(i,end);for(int n=0;n<count;n++)execute(body,offset+i,depth+1);i=end+1;continue;}
   Matcher wh=Pattern.compile("(?i)^when\\s+(.+?)\\s+(equals|not equals|greater than|less than|at least|at most)\\s+(.+)$").matcher(s);
   if(wh.matches()){Object a=val(wh.group(1),l),b=val(wh.group(3),l);String op=wh.group(2).toLowerCase(Locale.ROOT);int cmp=(a instanceof Number&&b instanceof Number)?Double.compare(((Number)a).doubleValue(),((Number)b).doubleValue()):(a instanceof String&&b instanceof String)?((String)a).compareTo((String)b):Objects.equals(a,b)?0:Integer.MIN_VALUE;boolean yes=op.equals("equals")?Objects.equals(a,b):op.equals("not equals")?!Objects.equals(a,b):op.equals("greater than")?cmp>0:op.equals("less than")?cmp<0:op.equals("at least")?cmp>=0:cmp<=0;int end=findEndLocal(code,i,l);if(yes)execute(code.subList(i,end),offset+i,depth+1);i=end+1;continue;}
   Matcher change=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+(increase|decrease)\\s+(.+)$").matcher(s);
   if(change.matches()){String k=change.group(1).toLowerCase(Locale.ROOT);if(!vars.containsKey(k))err(l,"Variable '"+k+"' has not been created.");Object a=vars.get(k),b=val(change.group(3),l);if(!(a instanceof Number)||!(b instanceof Number))err(l,"Increase/decrease require numbers.");double v=((Number)a).doubleValue()+("increase".equalsIgnoreCase(change.group(2))?1:-1)*((Number)b).doubleValue();vars.put(k,v==(long)v?(Object)(long)v:v);continue;}
   Matcher as=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s*=\\s*(.+)$").matcher(s);
   if(as.matches()){Object v=val(as.group(2),l);if(as.group(1).equalsIgnoreCase("say"))out.append(v).append('\n');else vars.put(as.group(1).toLowerCase(Locale.ROOT),v);continue;}
   err(l,"Instruction not recognised.");
  }
 }
 private int findEndLocal(List<String> code,int from,int line){
  int nested=0;
  for(int j=from;j<code.size();j++){String s=code.get(j).trim();
   if(s.matches("(?i)^(when\\s+.+|repeat\\s+\\d+\\s+times|button\\s+.+\\s+do)$"))nested++;
   else if(s.equalsIgnoreCase("end")){if(nested==0)return j;nested--;}
  }
  err(line,"Missing END for this block.");return -1;
 }
}