package com.oeg.simplescript;

import android.content.Context;
import android.graphics.*;
import android.net.Uri;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.io.InputStream;
import java.util.*;
import java.util.regex.*;

public class D3SRuntime extends View {
 static class Obj {
  String name,type,color="#3988ff",texture="";
  float x,y,z,rx,ry,rz,sx=1,sy=1,sz=1,spinX,spinY,spinZ;
  float vx,vy,vz,mass=1,restitution=.35f; boolean collider=false,gravity=false,dynamic=false;
 }
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final ArrayList<Obj> objects=new ArrayList<>();
 final Map<String,String> imageUris;
 final Map<String,Bitmap> textures=new HashMap<>();
 float camX=0,camY=3,camZ=9,lookX=0,lookY=0,lookZ=0;
 float ambient=.35f,lightX=-.4f,lightY=-1f,lightZ=-.3f,gravityY=-9.8f;
 String background="#101a2b",status="D.3S Runtime 0.4 · Physics";
 int selected=-1,collisions=0; boolean draggingObject=false;
 float touchX,touchY,lastTouchX,lastTouchY;
 long lastFrame=SystemClock.uptimeMillis();

 D3SRuntime(Context c,String source,Map<String,String> images){
  super(c);imageUris=images==null?new HashMap<>():new HashMap<>(images);
  setLayerType(View.LAYER_TYPE_SOFTWARE,null);parse(source);
  setOnTouchListener((v,e)->{
   if(e.getAction()==MotionEvent.ACTION_DOWN){
    touchX=e.getX();touchY=e.getY();lastTouchX=touchX;lastTouchY=touchY;
    selected=pickObject(touchX,touchY);draggingObject=selected>=0;
    status=selected>=0?"Selected: "+objects.get(selected).name:"D.3S Runtime 0.3";
    invalidate();return true;
   }
   if(e.getAction()==MotionEvent.ACTION_MOVE){
    float dx=e.getX()-lastTouchX,dy=e.getY()-lastTouchY;lastTouchX=e.getX();lastTouchY=e.getY();
    if(draggingObject&&selected>=0){
     Obj o=objects.get(selected);float depth=Math.max(2,project(o.x,o.y,o.z)[2]);float factor=depth/Math.max(1,Math.min(getWidth(),getHeight()))*2.2f;
     o.x+=dx*factor;o.z+=dy*factor;
     status="Moving: "+o.name;
    }else{camX-=dx*.025f;camY+=dy*.025f;camY=Math.max(-20,Math.min(20,camY));}
    invalidate();return true;
   }
   if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){
    draggingObject=false;updateCollisions();invalidate();return true;
   }
   return true;
  });
 }
 void parse(String src){
  LinkedHashMap<String,Obj> named=new LinkedHashMap<>();
  String[] lines=src.split("\\r?\\n");
  Pattern create=Pattern.compile("^\\s*([A-Za-z_]\\w*)\\s*=\\s*create\\s+(cube|box|sphere|plane|cylinder)\\s*$",Pattern.CASE_INSENSITIVE);
  Pattern vec=Pattern.compile("\\(\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*\\)");
  for(String raw:lines){
   String s=raw.trim();if(s.isEmpty()||s.startsWith("#"))continue;
   Matcher m=create.matcher(s);
   if(m.matches()){Obj o=new Obj();o.name=m.group(1);o.type=m.group(2).toLowerCase(Locale.ROOT);named.put(o.name,o);continue;}
   String low=s.toLowerCase(Locale.ROOT);
   if(low.startsWith("camera position")){float[] v=vector(s,vec);if(v!=null){camX=v[0];camY=v[1];camZ=v[2];}continue;}
   if(low.startsWith("camera look at")){float[] v=vector(s,vec);if(v!=null){lookX=v[0];lookY=v[1];lookZ=v[2];}continue;}
   if(low.startsWith("world background")){background=quoted(s);continue;}
   if(low.startsWith("light ambient")){ambient=numberAfterEquals(s,.35f);ambient=Math.max(0,Math.min(1,ambient));continue;}
   if(low.startsWith("light direction")){float[] v=vector(s,vec);if(v!=null){lightX=v[0];lightY=v[1];lightZ=v[2];}continue;}
   int eq=s.indexOf('=');if(eq<1)continue;
   String left=s.substring(0,eq).trim(),right=s.substring(eq+1).trim();int dot=left.indexOf(' ');if(dot<0)continue;
   String name=left.substring(0,dot),prop=left.substring(dot+1).trim().toLowerCase(Locale.ROOT);Obj o=named.get(name);if(o==null)continue;
   if(prop.equals("position")){float[] v=vector(right,vec);if(v!=null){o.x=v[0];o.y=v[1];o.z=v[2];}}
   else if(prop.equals("rotation")){float[] v=vector(right,vec);if(v!=null){o.rx=v[0];o.ry=v[1];o.rz=v[2];}}
   else if(prop.equals("spin")||prop.equals("rotation speed")){float[] v=vector(right,vec);if(v!=null){o.spinX=v[0];o.spinY=v[1];o.spinZ=v[2];}}
   else if(prop.equals("scale")){float[] v=vector(right,vec);if(v!=null){o.sx=v[0];o.sy=v[1];o.sz=v[2];}else try{o.sx=o.sy=o.sz=Float.parseFloat(right);}catch(Exception ignored){}}
   else if(prop.equals("color"))o.color=quoted(right);
   else if(prop.equals("texture"))o.texture=quoted(right).toLowerCase(Locale.ROOT);
   else if(prop.equals("collider"))o.collider=right.equalsIgnoreCase("true")||right.equalsIgnoreCase("yes");
   else if(prop.equals("gravity")){o.gravity=right.equalsIgnoreCase("true")||right.equalsIgnoreCase("yes");if(o.gravity){o.collider=true;o.dynamic=true;}}
   else if(prop.equals("velocity")){float[] v=vector(right,vec);if(v!=null){o.vx=v[0];o.vy=v[1];o.vz=v[2];o.dynamic=true;}}
   else if(prop.equals("mass"))o.mass=Math.max(.01f,numberAfterEquals("="+right,1));
   else if(prop.equals("restitution")||prop.equals("bounce"))o.restitution=Math.max(0,Math.min(1,numberAfterEquals("="+right,.35f)));
  }
  objects.addAll(named.values());
 }
 int pickObject(float x,float y){
  int best=-1;float bestDist=Float.MAX_VALUE;
  for(int i=0;i<objects.size();i++){Obj o=objects.get(i);float[] q=project(o.x,o.y,o.z);float dx=x-q[0],dy=y-q[1],d=dx*dx+dy*dy;float radius=Math.max(25,Math.max(o.sx,Math.max(o.sy,o.sz))*18);
   if(d<radius*radius&&d<bestDist){best=i;bestDist=d;}
  }return best;
 }
 void stepPhysics(float dt){
  boolean moving=false;
  for(Obj o:objects){if(o.gravity){o.vy+=gravityY*dt;}if(o.gravity||o.vx!=0||o.vy!=0||o.vz!=0){o.x+=o.vx*dt;o.y+=o.vy*dt;o.z+=o.vz*dt;moving=true;}}
  // Horizontal plane objects act as simple solid floors.
  for(Obj body:objects){if(!body.collider||body.type.equals("plane"))continue;float r=bodyRadius(body);
   for(Obj floor:objects){if(!floor.type.equals("plane"))continue;float top=floor.y+Math.abs(floor.sy)*.05f;if(body.y-r<top&&body.y-r>top-1.0f&&body.vy<=0){body.y=top+r;body.vy=-body.vy*body.restitution;if(Math.abs(body.vy)<.08f)body.vy=0;}}
  }
  // Basic sphere approximations for object-to-object solid response.
  for(int i=0;i<objects.size();i++){Obj a=objects.get(i);if(!a.collider||a.type.equals("plane"))continue;
   for(int j=i+1;j<objects.size();j++){Obj b=objects.get(j);if(!b.collider||b.type.equals("plane"))continue;
    float dx=b.x-a.x,dy=b.y-a.y,dz=b.z-a.z,dist=(float)Math.sqrt(dx*dx+dy*dy+dz*dz),sum=bodyRadius(a)+bodyRadius(b);
    if(dist>=sum)continue;if(dist<.0001f){dx=.001f;dist=.001f;}float nx=dx/dist,ny=dy/dist,nz=dz/dist,overlap=sum-dist;
    float ia=a.dynamic?1f/a.mass:0f,ib=b.dynamic?1f/b.mass:0f,total=ia+ib;if(total<=0)continue;
    a.x-=nx*overlap*(ia/total);a.y-=ny*overlap*(ia/total);a.z-=nz*overlap*(ia/total);
    b.x+=nx*overlap*(ib/total);b.y+=ny*overlap*(ib/total);b.z+=nz*overlap*(ib/total);
    float rv=(b.vx-a.vx)*nx+(b.vy-a.vy)*ny+(b.vz-a.vz)*nz;
    if(rv<0){float e=Math.min(a.restitution,b.restitution),impulse=-(1+e)*rv/total;float ix=impulse*nx,iy=impulse*ny,iz=impulse*nz;
     a.vx-=ix*ia;a.vy-=iy*ia;a.vz-=iz*ia;b.vx+=ix*ib;b.vy+=iy*ib;b.vz+=iz*ib;}
   }
  }
  if(moving)postInvalidateDelayed(16);
 }
 float bodyRadius(Obj o){return Math.max(.1f,Math.max(Math.abs(o.sx),Math.max(Math.abs(o.sy),Math.abs(o.sz))));}
 void updateCollisions(){
  collisions=0;
  for(int i=0;i<objects.size();i++){Obj a=objects.get(i);if(!a.collider)continue;
   for(int j=i+1;j<objects.size();j++){Obj b=objects.get(j);if(!b.collider)continue;
    float dx=a.x-b.x,dy=a.y-b.y,dz=a.z-b.z;
    float ra=Math.max(Math.abs(a.sx),Math.max(Math.abs(a.sy),Math.abs(a.sz)));
    float rb=Math.max(Math.abs(b.sx),Math.max(Math.abs(b.sy),Math.abs(b.sz)));
    if(dx*dx+dy*dy+dz*dz<=(ra+rb)*(ra+rb))collisions++;
   }
  }
 }
 float numberAfterEquals(String s,float fallback){try{return Float.parseFloat(s.substring(s.indexOf('=')+1).trim());}catch(Exception e){return fallback;}}
 float[] vector(String s,Pattern pat){Matcher m=pat.matcher(s);if(!m.find())return null;try{return new float[]{Float.parseFloat(m.group(1)),Float.parseFloat(m.group(2)),Float.parseFloat(m.group(3))};}catch(Exception e){return null;}}
 String quoted(String s){int a=s.indexOf('"'),b=s.lastIndexOf('"');return a>=0&&b>a?s.substring(a+1,b):s.trim();}
 int color(String s){try{return Color.parseColor(s);}catch(Exception e){switch(s.toLowerCase(Locale.ROOT)){case "blue":return Color.BLUE;case "red":return Color.RED;case "green":return Color.GREEN;case "yellow":return Color.YELLOW;case "orange":return 0xffff9800;case "purple":return 0xff9c27b0;case "white":return Color.WHITE;case "black":return Color.BLACK;case "gray":case "grey":return Color.GRAY;default:return 0xff3988ff;}}}
 float[] project(float x,float y,float z){
  float yaw=(float)Math.atan2(camX-lookX,camZ-lookZ);
  float pitch=(float)Math.atan2(camY-lookY,Math.sqrt((camX-lookX)*(camX-lookX)+(camZ-lookZ)*(camZ-lookZ)));
  float dx=x-camX,dy=y-camY,dz=z-camZ;
  float xx=(float)(dx*Math.cos(yaw)-dz*Math.sin(yaw)),zz=(float)(dx*Math.sin(yaw)+dz*Math.cos(yaw));
  float yy=(float)(dy*Math.cos(pitch)-zz*Math.sin(pitch)),depth=(float)(dy*Math.sin(pitch)+zz*Math.cos(pitch));
  if(depth<.15f)depth=.15f;float f=Math.min(getWidth(),getHeight())*.9f;
  return new float[]{getWidth()*.5f+xx*f/depth,getHeight()*.53f-yy*f/depth,depth};
 }
 protected void onDraw(Canvas c){
  super.onDraw(c);long now=SystemClock.uptimeMillis();float dt=Math.min(.08f,(now-lastFrame)/1000f);lastFrame=now;
  boolean animated=false;
  for(Obj o:objects){if(o.spinX!=0||o.spinY!=0||o.spinZ!=0){o.rx+=o.spinX*dt;o.ry+=o.spinY*dt;o.rz+=o.spinZ*dt;animated=true;}}
  boolean physics=false;for(Obj o:objects)if(o.gravity||o.vx!=0||o.vy!=0||o.vz!=0){physics=true;break;}if(physics){stepPhysics(dt);animated=true;}
  c.drawColor(color(background));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x334b6688);
  for(int i=-10;i<=10;i++){line3(c,i,0,-10,i,0,10);line3(c,-10,0,i,10,0,i);}
  p.setStyle(Paint.Style.FILL);
  updateCollisions();
  for(int i=0;i<objects.size();i++){Obj o=objects.get(i);if(o.type.equals("sphere"))drawSphere(c,o);else if(o.type.equals("plane"))drawPlane(c,o);else if(o.type.equals("cylinder"))drawCylinder(c,o);else drawCube(c,o);}
  if(selected>=0&&selected<objects.size()){float[] q=project(objects.get(selected).x,objects.get(selected).y,objects.get(selected).z);p.setColor(Color.YELLOW);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawCircle(q[0],q[1],22,p);p.setStyle(Paint.Style.FILL);}
  p.setColor(Color.WHITE);p.setTextSize(13);p.setStyle(Paint.Style.FILL);
  c.drawText(status+"  ·  "+objects.size()+" objects",12,22,p);
  c.drawText("Tap an object to select · drag object to move · drag empty space to orbit",12,getHeight()-14,p);
  if(collisions>0)c.drawText("Collisions: "+collisions,12,42,p);
  if(animated)postInvalidateDelayed(16);
 }
 void line3(Canvas c,float ax,float ay,float az,float bx,float by,float bz){float[] a=project(ax,ay,az),b=project(bx,by,bz);p.setStyle(Paint.Style.STROKE);c.drawLine(a[0],a[1],b[0],b[1],p);}
 float[] world(Obj o,float x,float y,float z){
  x*=o.sx;y*=o.sy;z*=o.sz;float cy=(float)Math.cos(o.ry),sy=(float)Math.sin(o.ry),cx=(float)Math.cos(o.rx),sx=(float)Math.sin(o.rx),cz=(float)Math.cos(o.rz),sz=(float)Math.sin(o.rz);
  float x1=x*cy+z*sy,z1=-x*sy+z*cy,y1=y*cx-z1*sx,z2=y*sx+z1*cx,x2=x1*cz-y1*sz,y2=x1*sz+y1*cz;
  return new float[]{x2+o.x,y2+o.y,z2+o.z};
 }
 int litColor(int base,float shade){
  float k=Math.max(.12f,Math.min(1.25f,ambient+(1-ambient)*shade));
  return Color.argb(Color.alpha(base),Math.min(255,(int)(Color.red(base)*k)),Math.min(255,(int)(Color.green(base)*k)),Math.min(255,(int)(Color.blue(base)*k)));
 }
 Bitmap texture(String name){
  if(name.isEmpty())return null;if(textures.containsKey(name))return textures.get(name);
  String uri=imageUris.get(name);if(uri==null)return null;
  try(InputStream in=getContext().getContentResolver().openInputStream(Uri.parse(uri))){Bitmap b=BitmapFactory.decodeStream(in);if(b!=null)textures.put(name,b);return b;}catch(Exception e){return null;}
 }
 void drawPoly(Canvas c,Obj o,float[][] pts,int shade){
  Path path=new Path();float minX=Float.MAX_VALUE,minY=Float.MAX_VALUE,maxX=-Float.MAX_VALUE,maxY=-Float.MAX_VALUE;float[][] wp=new float[3][];
  for(int i=0;i<pts.length;i++){float[] w=world(o,pts[i][0],pts[i][1],pts[i][2]),q=project(w[0],w[1],w[2]);if(i<3)wp[i]=w;if(i==0)path.moveTo(q[0],q[1]);else path.lineTo(q[0],q[1]);minX=Math.min(minX,q[0]);maxX=Math.max(maxX,q[0]);minY=Math.min(minY,q[1]);maxY=Math.max(maxY,q[1]);}
  path.close();float ax=wp[1][0]-wp[0][0],ay=wp[1][1]-wp[0][1],az=wp[1][2]-wp[0][2],bx=wp[2][0]-wp[0][0],by=wp[2][1]-wp[0][1],bz=wp[2][2]-wp[0][2];float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;float nl=(float)Math.sqrt(nx*nx+ny*ny+nz*nz),ll=(float)Math.sqrt(lightX*lightX+lightY*lightY+lightZ*lightZ);float diffuse=nl>0&&ll>0?Math.max(0,(nx*lightX+ny*lightY+nz*lightZ)/(nl*ll)):0;float finalShade=Math.max(0,Math.min(1,ambient+(1-ambient)*diffuse));Bitmap bmp=texture(o.texture);
  if(bmp!=null&&maxX>minX&&maxY>minY){
   p.setShader(new BitmapShader(bmp,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
   Matrix matrix=new Matrix();matrix.setScale((maxX-minX)/Math.max(1,bmp.getWidth()),(maxY-minY)/Math.max(1,bmp.getHeight()));matrix.postTranslate(minX,minY);p.getShader().setLocalMatrix(matrix);
   p.setColor(Color.WHITE);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);p.setShader(null);
  }else{p.setColor(litColor(color(o.color),finalShade));p.setStyle(Paint.Style.FILL);c.drawPath(path,p);}
  p.setColor(0x99000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);
 }
 void drawCube(Canvas c,Obj o){
  float[][][] f={{{-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}},{{1,-1,-1},{-1,-1,-1},{-1,1,-1},{1,1,-1}},{{-1,1,1},{1,1,1},{1,1,-1},{-1,1,-1}},{{-1,-1,-1},{1,-1,-1},{1,-1,1},{-1,-1,1}},{{1,-1,1},{1,-1,-1},{1,1,-1},{1,1,1}},{{-1,-1,-1},{-1,-1,1},{-1,1,1},{-1,1,-1}}};
  int[] sh={100,65,85,45,75,55};for(int i=0;i<f.length;i++)drawPoly(c,o,f[i],sh[i]);
 }
 void drawPlane(Canvas c,Obj o){drawPoly(c,o,new float[][]{{-2,0,-2},{2,0,-2},{2,0,2},{-2,0,2}},85);}
 void drawSphere(Canvas c,Obj o){int rings=8,steps=16;for(int r=0;r<rings;r++){float a=(float)(-Math.PI/2+Math.PI*r/rings),b=(float)(-Math.PI/2+Math.PI*(r+1)/rings);for(int t=0;t<steps;t++){float u=(float)(2*Math.PI*t/steps),v=(float)(2*Math.PI*(t+1)/steps);drawPoly(c,o,new float[][]{{(float)Math.cos(a)*(float)Math.cos(u),(float)Math.sin(a),(float)Math.cos(a)*(float)Math.sin(u)},{(float)Math.cos(a)*(float)Math.cos(v),(float)Math.sin(a),(float)Math.cos(a)*(float)Math.sin(v)},{(float)Math.cos(b)*(float)Math.cos(v),(float)Math.sin(b),(float)Math.cos(b)*(float)Math.sin(v)},{(float)Math.cos(b)*(float)Math.cos(u),(float)Math.sin(b),(float)Math.cos(b)*(float)Math.sin(u)}},60+(r*35/rings));}}}
 void drawCylinder(Canvas c,Obj o){for(int i=0;i<16;i++){float a=(float)(2*Math.PI*i/16),b=(float)(2*Math.PI*(i+1)/16);drawPoly(c,o,new float[][]{{(float)Math.cos(a),-1,(float)Math.sin(a)},{(float)Math.cos(b),-1,(float)Math.sin(b)},{(float)Math.cos(b),1,(float)Math.sin(b)},{(float)Math.cos(a),1,(float)Math.sin(a)}},65+(i%3)*10);}}
}
