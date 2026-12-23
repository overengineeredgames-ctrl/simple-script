package com.oeg.simplescript;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import java.util.*;
import java.util.regex.*;

public class D3SRuntime extends View {
 static class Obj { String name,type,color="#3988ff"; float x,y,z,rx,ry,rz,sx=1,sy=1,sz=1; }
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 final ArrayList<Obj> objects=new ArrayList<>();
 float camX=0,camY=3,camZ=9,lookX=0,lookY=0,lookZ=0;
 String background="#101a2b", status="D.3S Runtime 0.1";
 float touchX,touchY;
 D3SRuntime(Context c,String source){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);parse(source);setOnTouchListener((v,e)->{if(e.getAction()==0){touchX=e.getX();touchY=e.getY();return true;}if(e.getAction()==1){float dx=e.getX()-touchX,dy=e.getY()-touchY;camX-=dx*.025f;camY+=dy*.025f;invalidate();return true;}return true;});}
 void parse(String src){
  LinkedHashMap<String,Obj> named=new LinkedHashMap<>();
  String[] lines=src.split("\\r?\\n");
  Pattern create=Pattern.compile("^\\s*([A-Za-z_]\\w*)\\s*=\\s*create\\s+(cube|box|sphere|plane|cylinder)\\s*$",Pattern.CASE_INSENSITIVE);
  Pattern vec=Pattern.compile("\\(\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*,\\s*(-?[0-9.]+)\\s*\\)");
  for(String raw:lines){String s=raw.replaceAll("#.*$","").trim();if(s.isEmpty())continue;Matcher m=create.matcher(s);
   if(m.matches()){Obj o=new Obj();o.name=m.group(1);o.type=m.group(2).toLowerCase(Locale.ROOT);named.put(o.name,o);continue;}
   String low=s.toLowerCase(Locale.ROOT);
   if(low.startsWith("camera position")){float[] v=vector(s,vec);if(v!=null){camX=v[0];camY=v[1];camZ=v[2];}continue;}
   if(low.startsWith("camera look at")){float[] v=vector(s,vec);if(v!=null){lookX=v[0];lookY=v[1];lookZ=v[2];}continue;}
   if(low.startsWith("world background")){background=quoted(s);continue;}
   int eq=s.indexOf('=');if(eq<1)continue;String left=s.substring(0,eq).trim(),right=s.substring(eq+1).trim();int dot=left.indexOf(' ');if(dot<0)continue;String name=left.substring(0,dot),prop=left.substring(dot+1).trim().toLowerCase(Locale.ROOT);Obj o=named.get(name);if(o==null)continue;
   if(prop.equals("position")){float[] v=vector(right,vec);if(v!=null){o.x=v[0];o.y=v[1];o.z=v[2];}}
   else if(prop.equals("rotation")){float[] v=vector(right,vec);if(v!=null){o.rx=v[0];o.ry=v[1];o.rz=v[2];}}
   else if(prop.equals("scale")){float[] v=vector(right,vec);if(v!=null){o.sx=v[0];o.sy=v[1];o.sz=v[2];}else try{o.sx=o.sy=o.sz=Float.parseFloat(right);}catch(Exception ignored){}}
   else if(prop.equals("color"))o.color=quoted(right);
  }
  objects.addAll(named.values());
 }
 float[] vector(String s,Pattern pat){Matcher m=pat.matcher(s);if(!m.find())return null;try{return new float[]{Float.parseFloat(m.group(1)),Float.parseFloat(m.group(2)),Float.parseFloat(m.group(3))};}catch(Exception e){return null;}}
 String quoted(String s){int a=s.indexOf('"'),b=s.lastIndexOf('"');return a>=0&&b>a?s.substring(a+1,b):s.trim();}
 int color(String s){try{return Color.parseColor(s);}catch(Exception e){switch(s.toLowerCase(Locale.ROOT)){case "blue":return Color.BLUE;case "red":return Color.RED;case "green":return Color.GREEN;case "yellow":return Color.YELLOW;case "orange":return 0xffff9800;case "purple":return 0xff9c27b0;case "white":return Color.WHITE;case "black":return Color.BLACK;case "gray":case "grey":return Color.GRAY;default:return 0xff3988ff;}}}
 float[] project(float x,float y,float z){float yaw=(float)Math.atan2(camX-lookX,camZ-lookZ),pitch=(float)Math.atan2(camY-lookY,Math.sqrt((camX-lookX)*(camX-lookX)+(camZ-lookZ)*(camZ-lookZ)));float dx=x-camX,dy=y-camY,dz=z-camZ;float xx=(float)(dx*Math.cos(yaw)-dz*Math.sin(yaw));float zz=(float)(dx*Math.sin(yaw)+dz*Math.cos(yaw));float yy=(float)(dy*Math.cos(pitch)-zz*Math.sin(pitch));float depth=(float)(dy*Math.sin(pitch)+zz*Math.cos(pitch));if(depth<.15f)depth=.15f;float f=Math.min(getWidth(),getHeight())*.9f;return new float[]{getWidth()*.5f+xx*f/depth,getHeight()*.53f-yy*f/depth,depth};}
 protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(color(background));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(0x334b6688);for(int i=-10;i<=10;i++){line3(c,i,0,-10,i,0,10);line3(c,-10,0,i,10,0,i);}p.setStyle(Paint.Style.FILL);
  for(Obj o:objects){if(o.type.equals("sphere"))drawSphere(c,o);else if(o.type.equals("plane"))drawPlane(c,o);else if(o.type.equals("cylinder"))drawCylinder(c,o);else drawCube(c,o);}
  p.setColor(Color.WHITE);p.setTextSize(13);p.setStyle(Paint.Style.FILL);c.drawText(status+"  ·  "+objects.size()+" objects",12,22,p);c.drawText("Drag to orbit camera",12,getHeight()-14,p);
 }
 void line3(Canvas c,float ax,float ay,float az,float bx,float by,float bz){float[] a=project(ax,ay,az),b=project(bx,by,bz);p.setStyle(Paint.Style.STROKE);c.drawLine(a[0],a[1],b[0],b[1],p);}
 float[] world(Obj o,float x,float y,float z){x*=o.sx;y*=o.sy;z*=o.sz;float cy=(float)Math.cos(o.ry),sy=(float)Math.sin(o.ry),cx=(float)Math.cos(o.rx),sx=(float)Math.sin(o.rx),cz=(float)Math.cos(o.rz),sz=(float)Math.sin(o.rz);float x1=x*cy+z*sy,z1=-x*sy+z*cy;float y1=y*cx-z1*sx,z2=y*sx+z1*cx;float x2=x1*cz-y1*sz,y2=x1*sz+y1*cz;return new float[]{x2+o.x,y2+o.y,z2+o.z};}
 void drawPoly(Canvas c,Obj o,float[][] pts,int shade){Path path=new Path();for(int i=0;i<pts.length;i++){float[] w=world(o,pts[i][0],pts[i][1],pts[i][2]),q=project(w[0],w[1],w[2]);if(i==0)path.moveTo(q[0],q[1]);else path.lineTo(q[0],q[1]);}path.close();int base=color(o.color);p.setColor(Color.rgb(Math.min(255,Color.red(base)*shade/100),Math.min(255,Color.green(base)*shade/100),Math.min(255,Color.blue(base)*shade/100)));p.setStyle(Paint.Style.FILL);c.drawPath(path,p);p.setColor(0x99000000);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.2f);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);}
 void drawCube(Canvas c,Obj o){float[][][] f={{{-1,-1,1},{1,-1,1},{1,1,1},{-1,1,1}},{{1,-1,-1},{-1,-1,-1},{-1,1,-1},{1,1,-1}},{{-1,1,1},{1,1,1},{1,1,-1},{-1,1,-1}},{{-1,-1,-1},{1,-1,-1},{1,-1,1},{-1,-1,1}},{{1,-1,1},{1,-1,-1},{1,1,-1},{1,1,1}},{{-1,-1,-1},{-1,-1,1},{-1,1,1},{-1,1,-1}}};int[] sh={100,65,85,45,75,55};for(int i=0;i<f.length;i++)drawPoly(c,o,f[i],sh[i]);}
 void drawPlane(Canvas c,Obj o){drawPoly(c,o,new float[][]{{-2,0,-2},{2,0,-2},{2,0,2},{-2,0,2}},85);}
 void drawSphere(Canvas c,Obj o){int rings=8,steps=16;for(int r=0;r<rings;r++){float a=(float)(-Math.PI/2+Math.PI*r/rings),b=(float)(-Math.PI/2+Math.PI*(r+1)/rings);for(int t=0;t<steps;t++){float u=(float)(2*Math.PI*t/steps),v=(float)(2*Math.PI*(t+1)/steps);drawPoly(c,o,new float[][]{{(float)Math.cos(a)*(float)Math.cos(u),(float)Math.sin(a),(float)Math.cos(a)*(float)Math.sin(u)},{(float)Math.cos(a)*(float)Math.cos(v),(float)Math.sin(a),(float)Math.cos(a)*(float)Math.sin(v)},{(float)Math.cos(b)*(float)Math.cos(v),(float)Math.sin(b),(float)Math.cos(b)*(float)Math.sin(v)},{(float)Math.cos(b)*(float)Math.cos(u),(float)Math.sin(b),(float)Math.cos(b)*(float)Math.sin(u)}},60+(r*35/rings));}}}
 void drawCylinder(Canvas c,Obj o){for(int i=0;i<16;i++){float a=(float)(2*Math.PI*i/16),b=(float)(2*Math.PI*(i+1)/16);drawPoly(c,o,new float[][]{{(float)Math.cos(a),-1,(float)Math.sin(a)},{(float)Math.cos(b),-1,(float)Math.sin(b)},{(float)Math.cos(b),1,(float)Math.sin(b)},{(float)Math.cos(a),1,(float)Math.sin(a)}},65+(i%3)*10);}}
}