package com.oeg.simplescript;

import java.util.*;
import java.util.regex.*;
import android.content.Context;
import android.content.SharedPreferences;

public class SimpleScript {
 public static class ButtonDef { public final String label; final List<String> body; ButtonDef(String l,List<String>b){label=l;body=b;} }
 public static class TapDef { final float x,y,radius; final List<String> body; TapDef(float a,float b,float r,List<String> c){x=a;y=b;radius=r;body=c;} }
 public static class TimerDef { final long intervalMs; final List<String> body; long lastRun; TimerDef(long ms,List<String> b){intervalMs=ms;body=b;} }
 public static class InputDef { final String name; final List<String> body; InputDef(String n,List<String>b){name=n;body=b;} }
 public static class PhysicsBody {
  final String name,color; float x,y,vx,vy,width,height,gravity,bounce; boolean solid;
  PhysicsBody(String n,float px,float py,float w,float h,String c,float g,float b,boolean so){name=n;x=px;y=py;width=w;height=h;color=c;gravity=g;bounce=b;solid=so;}
 }
 public static class Graphic {
  public final String type,color;
  public final float x,y,x2,y2,width,height,radius,lineWidth; public final String text; public final int frames; public final float fps;
  Graphic(String t,String c,float a,float b,float d,float e,float w,float h,float r,float lw){this(t,c,a,b,d,e,w,h,r,lw,"",1,0);}
  Graphic(String t,String c,float a,float b,float d,float e,float w,float h,float r,float lw,String value){this(t,c,a,b,d,e,w,h,r,lw,value,1,0);}
  Graphic(String t,String c,float a,float b,float d,float e,float w,float h,float r,float lw,String value,int frameCount,float frameRate){type=t;color=c;x=a;y=b;x2=d;y2=e;width=w;height=h;radius=r;lineWidth=lw;text=value;frames=frameCount;fps=frameRate;}
 }
 public static class Result {
  public final boolean ok; public final String text; public final List<ButtonDef> buttons; public final List<Graphic> graphics; public final List<TapDef> taps; public final String background;
  Result(boolean a,String b,List<ButtonDef> c,List<Graphic> g,List<TapDef> t,String bg){ok=a;text=b;buttons=c;graphics=g;taps=t;background=bg;}
 }
 static class Problem extends RuntimeException { int line; Problem(int l,String m){super(m);line=l;} }
 private Map<String,Object> vars=new HashMap<>();
 private StringBuilder out=new StringBuilder();
 private String[] lines;
 private final List<ButtonDef> buttons=new ArrayList<>();
 private final List<Graphic> graphics=new ArrayList<>();
 private final List<TapDef> taps=new ArrayList<>();
 private final List<InputDef> keyHandlers=new ArrayList<>(),swipeHandlers=new ArrayList<>();
 private final Map<String,PhysicsBody> physicsBodies=new LinkedHashMap<>();
 private long lastPhysicsTick=0;
 private final Map<String,List<String>> functions=new HashMap<>();
 private final Map<String,List<String>> scenes=new LinkedHashMap<>();
 private String currentScene="";
 private final List<TimerDef> timers=new ArrayList<>();
 private final List<String> soundEvents=new ArrayList<>();
 private Map<String,String> images=new HashMap<>();
 private SharedPreferences saves;
 public SimpleScript(){}
 public SimpleScript(Context context){saves=context.getSharedPreferences("simplescript_games",Context.MODE_PRIVATE);}
 private int consoleMaxLines=100;
 private String background="#ffffff";

 public Result run(String src) {
  vars.clear();out.setLength(0);buttons.clear();graphics.clear();taps.clear();keyHandlers.clear();swipeHandlers.clear();physicsBodies.clear();lastPhysicsTick=0;functions.clear();scenes.clear();currentScene="";timers.clear();soundEvents.clear();consoleMaxLines=100;background="#ffffff";lines=src.replace("\r","").split("\n",-1);
  try { block(0,lines.length,0); return result(true); }
  catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\n"+p.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}
  catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}
 }
 public void setImages(Map<String,String> source){images=new HashMap<>();for(Map.Entry<String,String> e:source.entrySet())images.put(e.getKey().toLowerCase(Locale.ROOT),e.getValue());}
 public boolean hasTimers(){return !timers.isEmpty()||!physicsBodies.isEmpty();}
 public String currentSceneName(){return currentScene;}
 public List<String> drainSoundEvents(){List<String> copy=new ArrayList<>(soundEvents);soundEvents.clear();return copy;}
 public Result tick(long now) { try { stepPhysics(now); for(TimerDef t:new ArrayList<>(timers)){if(t.lastRun==0||now-t.lastRun>=t.intervalMs){t.lastRun=now;execute(t.body,0);}} return result(true); } catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\n"+p.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);} catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);} }
 private void stepPhysics(long now){
  if(lastPhysicsTick==0){lastPhysicsTick=now;return;}
  float dt=Math.min(0.05f,Math.max(0,(now-lastPhysicsTick)/1000f));lastPhysicsTick=now;
  if(dt<=0)return;
  List<PhysicsBody> bodies=new ArrayList<>(physicsBodies.values());
  for(PhysicsBody b:bodies){b.vy+=b.gravity*dt*60f;b.x+=b.vx*dt*60f;b.y+=b.vy*dt*60f;
   if(b.x-b.width/2<0){b.x=b.width/2;b.vx=Math.abs(b.vx)*b.bounce;}
   if(b.x+b.width/2>400){b.x=400-b.width/2;b.vx=-Math.abs(b.vx)*b.bounce;}
   if(b.y-b.height/2<0){b.y=b.height/2;b.vy=Math.abs(b.vy)*b.bounce;}
   if(b.y+b.height/2>300){b.y=300-b.height/2;b.vy=-Math.abs(b.vy)*b.bounce;if(Math.abs(b.vy)<0.7f)b.vy=0;}
  }
  for(int i=0;i<bodies.size();i++)for(int j=i+1;j<bodies.size();j++){
   PhysicsBody x=bodies.get(i),y=bodies.get(j);
   if(!x.solid||!y.solid)continue;
   float dx=y.x-x.x,dy=y.y-x.y,overX=(x.width+y.width)/2-Math.abs(dx),overY=(x.height+y.height)/2-Math.abs(dy);
   if(overX>0&&overY>0){
    if(overX<overY){float push=overX/2f*(dx<0?-1:1);x.x-=push;y.x+=push;float vx=x.vx;x.vx=y.vx*y.bounce;y.vx=vx*x.bounce;}
    else{float push=overY/2f*(dy<0?-1:1);x.y-=push;y.y+=push;if(dy>0&&y.vy<0)y.vy=0;if(dy<0&&x.vy<0)x.vy=0;}
   }
  }
  syncPhysicsGraphics();
 }
 private void syncPhysicsGraphics(){for(Iterator<Graphic> it=graphics.iterator();it.hasNext();)if(it.next().type.equals("physics_body"))it.remove();for(PhysicsBody b:physicsBodies.values())graphics.add(new Graphic("physics_body",b.color,b.x,b.y,0,0,b.width,b.height,0,1));}
 private PhysicsBody body(String name,int line){PhysicsBody b=physicsBodies.get(name.toLowerCase(Locale.ROOT));if(b==null)err(line,"Physics body '"+name+"' does not exist.");return b;}
 public Result press(int index) {
  out.setLength(0);
  try { if(index<0||index>=buttons.size())throw new Problem(1,"Unknown button."); execute(buttons.get(index).body,0); return result(true); }
  catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\n"+p.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}
  catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}
 }
 public Result tap(float x,float y) { out.setLength(0); try { for(TapDef t:new ArrayList<>(taps)){float dx=x-t.x,dy=y-t.y;if(dx*dx+dy*dy<=t.radius*t.radius)execute(t.body,0);} return result(true); } catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\\n"+p.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);} catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);} }
 public Result key(String name){return runInput(keyHandlers,name);}
 public Result swipe(String direction){return runInput(swipeHandlers,direction);}
 private Result runInput(List<InputDef> handlers,String name){out.setLength(0);try{for(InputDef d:new ArrayList<>(handlers))if(d.name.equalsIgnoreCase(name))execute(d.body,0);return result(true);}catch(Problem p){return new Result(false,"SimpleScript error on line "+p.line+":\\n"+p.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}catch(Exception e){return new Result(false,"Runtime error: "+e.getMessage(),new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}}
 private void appendConsoleLine(String value){out.append(value).append('\n');trimConsole();}
 private void trimConsole(){String[] a=out.toString().split("\n",-1);int count=a.length-1;if(count>consoleMaxLines){StringBuilder b=new StringBuilder();for(int i=count-consoleMaxLines;i<count;i++)b.append(a[i]).append('\n');out.setLength(0);out.append(b);}}
 private List<String> consoleLines(){List<String> a=new ArrayList<>(Arrays.asList(out.toString().split("\n",-1)));if(!a.isEmpty()&&a.get(a.size()-1).isEmpty())a.remove(a.size()-1);return a;}
 private void writeConsole(List<String> a){out.setLength(0);for(String v:a)out.append(v).append('\n');}
 private Result result(boolean ok){String s=out.length()==0?"(No output)":out.toString().trim();return new Result(ok,s,new ArrayList<>(buttons),new ArrayList<>(graphics),new ArrayList<>(taps),background);}
 private void err(int l,String m){throw new Problem(l,m);}
 private Object val(String raw,int l){
  String s=raw.trim();
  if(s.length()>1&&((s.startsWith("\"")&&s.endsWith("\""))||(s.startsWith("'")&&s.endsWith("'"))))return s.substring(1,s.length()-1).replace("\\n","\n");
  if(s.matches("-?\\d+(\\.\\d+)?"))return s.contains(".")?Double.parseDouble(s):Long.parseLong(s);
  if(s.equalsIgnoreCase("true"))return true;if(s.equalsIgnoreCase("false"))return false;
  String k=s.toLowerCase(Locale.ROOT);if(vars.containsKey(k))return vars.get(k);
  err(l,"Unknown value '"+s+"'. Define it first or put text in quotes.");return null;
 }
 private Object evaluate(String raw,int line){
  String s=raw.trim();
  if(s.startsWith("\"")||s.startsWith("'")||s.equalsIgnoreCase("true")||s.equalsIgnoreCase("false"))return val(s,line);
  if(!s.matches("[A-Za-z0-9_+*/().\\-\\s]+"))return val(s,line);
  if(s.matches("[A-Za-z_][A-Za-z0-9_]*")||s.matches("-?\\d+(\\.\\d+)?"))return val(s,line);
  try {
   NumberParser p=new NumberParser(s,line);
   double n=p.expression();p.space();
   if(!p.done())err(line,"Unexpected character '"+p.current()+"' in calculation.");
   return n==Math.rint(n)&&n<=Long.MAX_VALUE&&n>=Long.MIN_VALUE?(Object)(long)n:n;
  } catch(Problem p){throw p;} catch(Exception e){err(line,"Invalid calculation: "+s);return null;}
 }
 private class NumberParser {
  final String s;final int line;int pos=0;
  NumberParser(String s,int l){s=s.trim();this.s=s;line=l;}
  void space(){while(pos<s.length()&&Character.isWhitespace(s.charAt(pos)))pos++;}
  boolean done(){return pos>=s.length();}
  char current(){return done()?'\0':s.charAt(pos);}
  boolean eat(char c){space();if(current()==c){pos++;return true;}return false;}
  double expression(){double x=term();while(true){if(eat('+'))x+=term();else if(eat('-'))x-=term();else return x;}}
  double term(){double x=factor();while(true){if(eat('*'))x*=factor();else if(eat('/')){double d=factor();if(d==0)err(line,"Cannot divide by zero.");x/=d;}else return x;}}
  double factor(){
   space();if(eat('+'))return factor();if(eat('-'))return -factor();
   if(eat('(')){double x=expression();if(!eat(')'))err(line,"Missing closing parenthesis.");return x;}
   space();int start=pos;
   while(!done()&&(Character.isDigit(current())||current()=='.'))pos++;
   if(pos>start){try{return Double.parseDouble(s.substring(start,pos));}catch(Exception e){err(line,"Invalid number.");}}
   if(!done()&&(Character.isLetter(current())||current()=='_')){
    while(!done()&&(Character.isLetterOrDigit(current())||current()=='_'))pos++;
    String key=s.substring(start,pos).toLowerCase(Locale.ROOT);Object v=vars.get(key);
    if(!(v instanceof Number))err(line,"'"+key+"' must contain a number to use it in a calculation.");
    return ((Number)v).doubleValue();
   }
   err(line,"Expected a number, variable, or parenthesis in calculation.");return 0;
  }
 }
 private float number(String raw,int line){Object v=evaluate(raw,line);if(!(v instanceof Number))err(line,"A drawing coordinate or size must be a number.");return ((Number)v).floatValue();}
 private String colorValue(String raw,int line){
  Object v=evaluate(raw,line);if(!(v instanceof String))err(line,"A color must be text, like \"brown\" or \"#884422\".");
  String c=((String)v).trim().toLowerCase(Locale.ROOT);
  if(!c.matches("#[0-9a-f]{6}|#[0-9a-f]{8}|[a-z]+"))err(line,"Use a color name or a hex color such as #884422.");
  return c;
 }
 private String[] pair(String raw,int line){String[] p=raw.split(",",-1);if(p.length!=2)err(line,"Use two coordinates separated by a comma, like 200, 150.");return p;}
 private void addShape(String type,String coords,List<String> body,int offset,int line){
  String[] p=pair(coords,line);float x=number(p[0],line),y=number(p[1],line);
  float w=80,h=60,r=30,lw=3,x2=0,y2=0;String c="#222222";
  for(int j=0;j<body.size();j++){
   String s=body.get(j).trim();if(s.isEmpty()||s.startsWith("#"))continue;
   Matcher m=Pattern.compile("(?i)^(radius|width|height|color)\\s*=\\s*(.+)$").matcher(s);
   if(!m.matches())err(offset+j+1,"Unknown drawing property. Use radius, width, height, or color.");
   String key=m.group(1).toLowerCase(Locale.ROOT),v=m.group(2);
   if(key.equals("color"))c=colorValue(v,offset+j+1);
   else if(key.equals("radius"))r=number(v,offset+j+1);
   else if(key.equals("width"))w=number(v,offset+j+1);
   else h=number(v,offset+j+1);
  }
  if(type.equals("circle")){if(r<=0)err(line,"Circle radius must be greater than zero.");}
  else if(w<=0||h<=0)err(line,"Shape width and height must be greater than zero.");
  graphics.add(new Graphic(type,c,x,y,x2,y2,w,h,r,lw));
 }
 private void addImage(String name,String coords,List<String> body,int offset,int line){String[] p=pair(coords,line);float x=number(p[0],line),y=number(p[1],line),w=80,h=80;String uri=images.get(name.toLowerCase(Locale.ROOT));if(uri==null)err(line,"Image '"+name+"' has not been imported. Use IMPORT IMAGE in the editor first.");for(int j=0;j<body.size();j++){String q=body.get(j).trim();if(q.isEmpty()||q.startsWith("#"))continue;Matcher m=Pattern.compile("(?i)^(width|height)\\s*=\\s*(.+)$").matcher(q);if(!m.matches())err(offset+j+1,"Image properties are width and height.");if(m.group(1).equalsIgnoreCase("width"))w=number(m.group(2),offset+j+1);else h=number(m.group(2),offset+j+1);}if(w<=0||h<=0)err(line,"Image width and height must be greater than zero.");graphics.add(new Graphic("image","#ffffff",x,y,0,0,w,h,0,0,name));}
 private void addAnimatedImage(String name,String coords,List<String> body,int offset,int line){
  String[] p=pair(coords,line);float x=number(p[0],line),y=number(p[1],line),w=80,h=80,fps=8;int frames=1;
  if(!images.containsKey(name.toLowerCase(Locale.ROOT)))err(line,"Image '"+name+"' has not been imported. Import its horizontal sprite sheet first.");
  for(int j=0;j<body.size();j++){String q=body.get(j).trim();if(q.isEmpty()||q.startsWith("#"))continue;Matcher prop=Pattern.compile("(?i)^(width|height|frames|fps)\\s*=\\s*(.+)$").matcher(q);if(!prop.matches())err(offset+j+1,"Animated image properties are width, height, frames, and fps.");String key=prop.group(1).toLowerCase(Locale.ROOT);if(key.equals("width"))w=number(prop.group(2),offset+j+1);else if(key.equals("height"))h=number(prop.group(2),offset+j+1);else if(key.equals("frames")){float n=number(prop.group(2),offset+j+1);if(n!=Math.floor(n))err(offset+j+1,"Frames must be a whole number.");frames=(int)n;}else fps=number(prop.group(2),offset+j+1);}
  if(w<=0||h<=0||frames<1||frames>120||fps<=0||fps>60)err(line,"Use positive width/height, 1–120 frames, and fps above 0 up to 60.");
  graphics.add(new Graphic("animated_image","#ffffff",x,y,0,0,w,h,0,0,name,frames,fps));
 }
 private void addText(String value,String coords,List<String> body,int offset,int line){String[] p=pair(coords,line);float x=number(p[0],line),y=number(p[1],line),size=24;String c="#222222";for(int j=0;j<body.size();j++){String q=body.get(j).trim();if(q.isEmpty()||q.startsWith("#"))continue;Matcher m=Pattern.compile("(?i)^(size|color)\\s*=\\s*(.+)$").matcher(q);if(!m.matches())err(offset+j+1,"Text properties are size and color.");if(m.group(1).equalsIgnoreCase("color"))c=colorValue(m.group(2),offset+j+1);else size=number(m.group(2),offset+j+1);}if(size<=0||size>200)err(line,"Text size must be between 1 and 200.");graphics.add(new Graphic("text",c,x,y,0,0,0,0,0,size,value));}
 private void addLine(String coords,List<String> body,int offset,int line){
  Matcher m=Pattern.compile("(?i)^(.+?)\\s+to\\s+(.+)$").matcher(coords);
  if(!m.matches())err(line,"Use: draw line from x, y to x, y");
  String[] a=pair(m.group(1),line),b=pair(m.group(2),line);
  float x=number(a[0],line),y=number(a[1],line),x2=number(b[0],line),y2=number(b[1],line),lw=4;String c="#222222";
  for(int j=0;j<body.size();j++){
   String s=body.get(j).trim();if(s.isEmpty()||s.startsWith("#"))continue;
   Matcher prop=Pattern.compile("(?i)^(color|width)\\s*=\\s*(.+)$").matcher(s);
   if(!prop.matches())err(offset+j+1,"Line properties are color and width.");
   if(prop.group(1).equalsIgnoreCase("color"))c=colorValue(prop.group(2),offset+j+1);else lw=number(prop.group(2),offset+j+1);
  }
  if(lw<=0)err(line,"Line width must be greater than zero.");
  graphics.add(new Graphic("line",c,x,y,x2,y2,0,0,0,lw));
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
   if(s.equalsIgnoreCase("clear console")){out.setLength(0);continue;}
   if(s.equalsIgnoreCase("save game")){if(saves==null)err(l,"Save storage is unavailable.");SharedPreferences.Editor se=saves.edit();se.clear();for(Map.Entry<String,Object> entry:vars.entrySet()){Object value=entry.getValue();String type=value instanceof Number?"N":value instanceof Boolean?"B":"S";se.putString(entry.getKey(),type+":"+String.valueOf(value));}se.apply();appendConsoleLine("Game saved.");continue;}
   if(s.equalsIgnoreCase("load game")){if(saves==null)err(l,"Save storage is unavailable.");Map<String,?> saved=saves.getAll();for(Map.Entry<String,?> entry:saved.entrySet()){if(!(entry.getValue() instanceof String))continue;String raw=(String)entry.getValue();int colon=raw.indexOf(":");if(colon!=1)continue;String value=raw.substring(2);try{if(raw.startsWith("N:"))vars.put(entry.getKey(),value.contains(".")?Double.parseDouble(value):Long.parseLong(value));else if(raw.startsWith("B:"))vars.put(entry.getKey(),Boolean.parseBoolean(value));else vars.put(entry.getKey(),value);}catch(Exception ignored){}}appendConsoleLine("Game loaded.");continue;}
   if(s.equalsIgnoreCase("clear canvas")){graphics.clear();taps.clear();background="#ffffff";continue;}
   Matcher sound=Pattern.compile("(?i)^play\\s+sound\\s+[\"']([a-zA-Z0-9_-]+)[\"']$").matcher(s);
   if(sound.matches()){String name=sound.group(1).toLowerCase(Locale.ROOT);if(!Arrays.asList("click","coin","success","error","jump","pop").contains(name))err(l,"Unknown sound. Try click, coin, success, error, jump, or pop.");soundEvents.add(name);continue;}

   Matcher maxLine=Pattern.compile("(?i)^set\\s+console\\s+max\\s+line\\s+(\\d+)$").matcher(s);
   if(maxLine.matches()){int n=Integer.parseInt(maxLine.group(1));if(n<1||n>10000)err(l,"Console maximum must be between 1 and 10,000.");consoleMaxLines=n;trimConsole();continue;}
   Matcher del=Pattern.compile("(?i)^delete\\s+console\\s+line\\s+(\\d+)$").matcher(s);
   if(del.matches()){int n=Integer.parseInt(del.group(1));List<String> a=consoleLines();if(n<1||n>a.size())err(l,"Console line "+n+" does not exist.");a.remove(n-1);writeConsole(a);continue;}
   Matcher repl=Pattern.compile("(?i)^replace\\s+console\\s+line\\s+(\\d+)\\s+with\\s+(.+)$").matcher(s);
   if(repl.matches()){int n=Integer.parseInt(repl.group(1));List<String> a=consoleLines();if(n<1||n>a.size())err(l,"Console line "+n+" does not exist.");String expression=repl.group(2).trim();if(expression.toLowerCase(Locale.ROOT).startsWith("say")){expression=expression.substring(3).trim();if(expression.startsWith("="))expression=expression.substring(1).trim();}Object v=evaluate(expression,l);a.set(n-1,String.valueOf(v));writeConsole(a);continue;}
   Matcher fn=Pattern.compile("(?i)^create\\s+function\\s+([a-zA-Z_][\\w]*)$").matcher(s);
   if(fn.matches()){int end=findEndLocal(code,i,l);functions.put(fn.group(1).toLowerCase(Locale.ROOT),new ArrayList<>(code.subList(i,end)));i=end+1;continue;}
   Matcher call=Pattern.compile("(?i)^call\\s+([a-zA-Z_][\\w]*)$").matcher(s);
   if(call.matches()){String name=call.group(1).toLowerCase(Locale.ROOT);List<String> body=functions.get(name);if(body==null)err(l,"Function '"+name+"' has not been created.");execute(body,offset+i,depth+1);continue;}
   Matcher scene=Pattern.compile("(?i)^scene\\s+['\"]([^'\"]+)['\"]\\s+do$").matcher(s);
   if(scene.matches()){String name=scene.group(1).trim().toLowerCase(Locale.ROOT);if(name.isEmpty())err(l,"Scene name cannot be empty.");int end=findEndLocal(code,i,l);scenes.put(name,new ArrayList<>(code.subList(i,end)));i=end+1;continue;}
   Matcher goScene=Pattern.compile("(?i)^go\\s+to\\s+scene\\s+['\"]([^'\"]+)['\"]$").matcher(s);
   if(goScene.matches()){switchScene(goScene.group(1),l,depth);continue;}
   Matcher timer=Pattern.compile("(?i)^every\\s+(\\d+(?:\\.\\d+)?)\\s+seconds?\\s+do$").matcher(s);
   if(timer.matches()){double seconds=Double.parseDouble(timer.group(1));if(seconds<=0||seconds>86400)err(l,"Timer interval must be above 0 and no more than 86,400 seconds.");int end=findEndLocal(code,i,l);timers.add(new TimerDef(Math.max(1,(long)(seconds*1000)),new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher tap=Pattern.compile("(?i)^on\\s+tap\\s+at\\s+(.+?)\\s+within\\s+(.+?)\\s+do$").matcher(s);
   if(tap.matches()){String[] point=pair(tap.group(1),l);float tx=number(point[0],l),ty=number(point[1],l),tr=number(tap.group(2),l);if(tr<=0)err(l,"Tap area radius must be greater than zero.");int end=findEndLocal(code,i,l);taps.add(new TapDef(tx,ty,tr,new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher key=Pattern.compile("(?i)^on\\s+key\\s+[\"']([a-z0-9_ -]+)[\"']\\s+do$").matcher(s);
   if(key.matches()){String name=key.group(1).trim().toLowerCase(Locale.ROOT);if(!Arrays.asList("left","right","up","down","space","enter","escape","a","b","x","y").contains(name))err(l,"Supported keys: left, right, up, down, space, enter, escape, a, b, x, y.");int end=findEndLocal(code,i,l);keyHandlers.add(new InputDef(name,new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher swipe=Pattern.compile("(?i)^on\\s+swipe\\s+(left|right|up|down)\\s+do$").matcher(s);
   if(swipe.matches()){int end=findEndLocal(code,i,l);swipeHandlers.add(new InputDef(swipe.group(1).toLowerCase(Locale.ROOT),new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher makeBody=Pattern.compile("(?i)^create\\s+(physics\\s+body|entity)\\s+[\"']([a-zA-Z_][\\w]*)[\"']\\s+at\\s+(.+)$").matcher(s);
   if(makeBody.matches()){boolean entity=makeBody.group(1).equalsIgnoreCase("entity");String name=makeBody.group(2).toLowerCase(Locale.ROOT);if(physicsBodies.containsKey(name))err(l,"An object with that name already exists.");String[] xy=pair(makeBody.group(3),l);float px=number(xy[0],l),py=number(xy[1],l),w=24,h=24,gravity=entity?0f:0.5f,bounce=entity?0f:0.25f;String color="#4488ff";boolean solid=!entity;int end=findEndLocal(code,i,l);
    for(int j=i;j<end;j++){String q=code.get(j).trim();Matcher prop=Pattern.compile("(?i)^(width|height|gravity|bounce)\\s*=\\s*(.+)$").matcher(q);if(prop.matches()){float v=number(prop.group(2),offset+j+1);switch(prop.group(1).toLowerCase(Locale.ROOT)){case "width":w=v;break;case "height":h=v;break;case "gravity":gravity=v;break;case "bounce":bounce=v;break;}}else if(q.matches("(?i)^color\\s*=\\s*.+$"))color=colorValue(q.substring(q.indexOf('=')+1),offset+j+1);else if(q.equalsIgnoreCase("solid = false"))solid=false;}
    if(w<=0||h<=0||w>400||h>300)err(l,"Physics body width and height must be positive and fit the game canvas.");if(bounce<0||bounce>1)err(l,"Bounce must be between 0 and 1.");physicsBodies.put(name,new PhysicsBody(name,px,py,w,h,color,gravity,bounce,solid));syncPhysicsGraphics();i=end+1;continue;}
   Matcher moveTo=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+move\\s+to\\s+(.+)$").matcher(s);
   if(moveTo.matches()){PhysicsBody b=body(moveTo.group(1),l);String[] p=pair(moveTo.group(2),l);b.x=number(p[0],l);b.y=number(p[1],l);syncPhysicsGraphics();continue;}
   Matcher moveBy=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+move\\s+by\\s+(.+)$").matcher(s);
   if(moveBy.matches()){PhysicsBody b=body(moveBy.group(1),l);String[] p=pair(moveBy.group(2),l);b.x+=number(p[0],l);b.y+=number(p[1],l);syncPhysicsGraphics();continue;}
   Matcher stop=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+stop$").matcher(s);
   if(stop.matches()){PhysicsBody b=body(stop.group(1),l);b.vx=0;b.vy=0;continue;}
   Matcher destroy=Pattern.compile("(?i)^destroy\\s+object\\s+[\"']([a-zA-Z_][\\w]*)[\"']$").matcher(s);
   if(destroy.matches()){String name=destroy.group(1).toLowerCase(Locale.ROOT);if(physicsBodies.remove(name)==null)err(l,"Object '"+destroy.group(1)+"' does not exist.");syncPhysicsGraphics();continue;}
   Matcher velocity=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+velocity\\s*=\\s*(.+)$").matcher(s);
   if(velocity.matches()){PhysicsBody b=body(velocity.group(1),l);String[] v=pair(velocity.group(2),l);b.vx=number(v[0],l);b.vy=number(v[1],l);continue;}
   Matcher force=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+apply\\s+force\\s+(.+)$").matcher(s);
   if(force.matches()){PhysicsBody b=body(force.group(1),l);String[] v=pair(force.group(2),l);b.vx+=number(v[0],l);b.vy+=number(v[1],l);continue;}
   Matcher jump=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+jump(?:\\s+(.+))?$").matcher(s);
   if(jump.matches()){PhysicsBody b=body(jump.group(1),l);float power=jump.group(2)==null?8:number(jump.group(2),l);if(power<=0||power>50)err(l,"Jump power must be above 0 and no more than 50.");if(b.y+b.height/2>=299)b.vy=-power;continue;}
   Matcher bg=Pattern.compile("(?i)^draw\\s+background\\s*=\\s*(.+)$").matcher(s);
   if(bg.matches()){background=colorValue(bg.group(1),l);continue;}
   Matcher animatedDraw=Pattern.compile("(?i)^draw\\s+animated\\s+image\\s+([\"'])(.*?)\\1\\s+at\\s+(.+)$").matcher(s);
   if(animatedDraw.matches()){int end=findEndLocal(code,i,l);addAnimatedImage(animatedDraw.group(2),animatedDraw.group(3),code.subList(i,end),offset+i,l);i=end+1;continue;}
   Matcher imageDraw=Pattern.compile("(?i)^draw\\s+image\\s+([\"'])(.*?)\\1\\s+at\\s+(.+)$").matcher(s);
   if(imageDraw.matches()){int end=findEndLocal(code,i,l);addImage(imageDraw.group(2),imageDraw.group(3),code.subList(i,end),offset+i,l);i=end+1;continue;}
   Matcher textDraw=Pattern.compile("(?i)^draw\\s+text\\s+([\"'])(.*?)\\1\\s+at\\s+(.+)$").matcher(s);
   if(textDraw.matches()){int end=findEndLocal(code,i,l);addText(textDraw.group(2),textDraw.group(3),code.subList(i,end),offset+i,l);i=end+1;continue;}
   Matcher line=Pattern.compile("(?i)^draw\\s+line\\s+from\\s+(.+)$").matcher(s);
   if(line.matches()){int end=findEndLocal(code,i,l);addLine(line.group(1),code.subList(i,end),offset+i,l);i=end+1;continue;}
   Matcher shape=Pattern.compile("(?i)^draw\\s+(circle|rectangle|square|triangle)\\s+at\\s+(.+)$").matcher(s);
   if(shape.matches()){int end=findEndLocal(code,i,l);String type=shape.group(1).toLowerCase(Locale.ROOT);addShape(type,shape.group(2),code.subList(i,end),offset+i,l);i=end+1;continue;}
   Matcher btn=Pattern.compile("(?i)^button\\s+([\"'])(.*?)\\1\\s+do$").matcher(s);
   if(btn.matches()){int end=findEndLocal(code,i,l);buttons.add(new ButtonDef(btn.group(2),new ArrayList<>(code.subList(i,end))));i=end+1;continue;}
   Matcher rep=Pattern.compile("(?i)^repeat\\s+(\\d+)\\s+times$").matcher(s);
   if(rep.matches()){int count=Integer.parseInt(rep.group(1));if(count>1000)err(l,"Repeat limit is 1,000.");int end=findEndLocal(code,i,l);List<String> body=code.subList(i,end);for(int n=0;n<count;n++)execute(body,offset+i,depth+1);i=end+1;continue;}
   Matcher wh=Pattern.compile("(?i)^when\\s+(.+?)\\s+(equals|not equals|greater than|less than|at least|at most)\\s+(.+)$").matcher(s);
   if(wh.matches()){Object a=evaluate(wh.group(1),l),b=evaluate(wh.group(3),l);String op=wh.group(2).toLowerCase(Locale.ROOT);int cmp=(a instanceof Number&&b instanceof Number)?Double.compare(((Number)a).doubleValue(),((Number)b).doubleValue()):(a instanceof String&&b instanceof String)?((String)a).compareTo((String)b):Objects.equals(a,b)?0:Integer.MIN_VALUE;boolean yes=op.equals("equals")?Objects.equals(a,b):op.equals("not equals")?!Objects.equals(a,b):op.equals("greater than")?cmp>0:op.equals("less than")?cmp<0:op.equals("at least")?cmp>=0:cmp<=0;int end=findEndLocal(code,i,l);int alt=findOtherwiseLocal(code,i,end);if(yes)execute(code.subList(i,alt<0?end:alt),offset+i,depth+1);else if(alt>=0)execute(code.subList(alt+1,end),offset+alt+1,depth+1);i=end+1;continue;}
   Matcher change=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s+(increase|decrease)\\s+(.+)$").matcher(s);
   if(change.matches()){String k=change.group(1).toLowerCase(Locale.ROOT);if(!vars.containsKey(k))err(l,"Variable '"+k+"' has not been created.");Object a=vars.get(k),b=evaluate(change.group(3),l);if(!(a instanceof Number)||!(b instanceof Number))err(l,"Increase/decrease require numbers.");double v=((Number)a).doubleValue()+("increase".equalsIgnoreCase(change.group(2))?1:-1)*((Number)b).doubleValue();vars.put(k,v==Math.rint(v)?(Object)(long)v:v);continue;}
   Matcher as=Pattern.compile("(?i)^([a-zA-Z_][\\w]*)\\s*=\\s*(.+)$").matcher(s);
   if(as.matches()){Object v=evaluate(as.group(2),l);if(as.group(1).equalsIgnoreCase("say"))appendConsoleLine(String.valueOf(v));else vars.put(as.group(1).toLowerCase(Locale.ROOT),v);continue;}
   err(l,"Instruction not recognised.");
  }
 }
 private void switchScene(String rawName,int line,int depth){String name=rawName.trim().toLowerCase(Locale.ROOT);List<String> body=scenes.get(name);if(body==null)err(line,"Scene '"+rawName+"' has not been created.");buttons.clear();graphics.clear();taps.clear();keyHandlers.clear();swipeHandlers.clear();physicsBodies.clear();timers.clear();background="#ffffff";lastPhysicsTick=0;currentScene=name;execute(body,0,depth+1);}
 private int findOtherwiseLocal(List<String> code,int from,int end){int nested=0;for(int j=from;j<end;j++){String q=code.get(j).trim();if(q.matches("(?i)^(when\\s+.+|repeat\\s+\\d+\\s+times|button\\s+.+\\s+do|create\\s+function\\s+[a-zA-Z_][\\w]*|scene\\s+['\"].+['\"]\\s+do|create\\s+(physics\\s+body|entity)\\s+.+\\s+at\\s+.+|on\\s+tap\\s+at\\s+.+\\s+within\\s+.+\\s+do|on\\s+key\\s+.+\\s+do|on\\s+swipe\\s+(left|right|up|down)\\s+do|every\\s+.+\\s+seconds?\\s+do|draw\\s+(circle|rectangle|square|triangle)\\s+at\\s+.+|draw\\s+line\\s+from\\s+.+|draw\\s+text\\s+.+\\s+at\\s+.+|draw\\s+image\\s+.+\\s+at\\s+.+)$"))nested++;else if(q.equalsIgnoreCase("end"))nested--;else if(nested==0&&q.equalsIgnoreCase("otherwise"))return j;}return -1;}
 private int findEndLocal(List<String> code,int from,int line){
  int nested=0;
  for(int j=from;j<code.size();j++){String s=code.get(j).trim();
   if(s.matches("(?i)^(when\\s+.+|repeat\\s+\\d+\\s+times|button\\s+.+\\s+do|create\\s+function\\s+[a-zA-Z_][\\w]*|scene\\s+['\"].+['\"]\\s+do|create\\s+(physics\\s+body|entity)\\s+.+\\s+at\\s+.+|on\\s+tap\\s+at\\s+.+\\s+within\\s+.+\\s+do|on\\s+key\\s+.+\\s+do|on\\s+swipe\\s+(left|right|up|down)\\s+do|every\\s+.+\\s+seconds?\\s+do|draw\\s+animated\\s+image\\s+.+\\s+at\\s+.+|draw\\s+(circle|rectangle|square|triangle)\\s+at\\s+.+|draw\\s+line\\s+from\\s+.+|draw\\s+text\\s+.+\\s+at\\s+.+|draw\\s+image\\s+.+\\s+at\\s+.+)$"))nested++;
   else if(s.equalsIgnoreCase("end")){if(nested==0)return j;nested--;}
  }
  err(line,"Missing END for this block.");return -1;
 }
}