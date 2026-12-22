package com.oeg.simplescript;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
 TextView file,output,gameOutput;
 EditText editor;
 LinearLayout buttonArea;
 LinearLayout gameButtons;
 boolean gameMode=false;
 String shownSceneName="";
 GraphicsView graphicsView;
 SimpleScript engine;
 Handler gameHandler=new Handler(Looper.getMainLooper());
 ToneGenerator tone=new ToneGenerator(AudioManager.STREAM_MUSIC,75);
 Runnable gameLoop;
 SimpleScript.Result lastResult;
 List<SimpleScript.Graphic> engineResultGraphics=new ArrayList<>();
 List<SimpleScript.ButtonDef> engineResultButtons=new ArrayList<>();
 String engineResultBackground="#ffffff";
 String currentName="my-program.ss";
 float swipeStartX,swipeStartY;
 static final int IMPORT_IMAGE=7;
 final Map<String,String> imageUris=new HashMap<>();
 static final int OPEN_FILE=5, EXPORT_FILE=6;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}

 public void onCreate(Bundle b){
  super.onCreate(b);ui();
  if(getIntent()!=null&&getIntent().getData()!=null)open(getIntent().getData());
 }

 void ui(){
  ScrollView page=new ScrollView(this);page.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(24),dp(18),dp(20));root.setBackgroundColor(0xff0b1020);
  TextView title=new TextView(this);title.setText("SimpleScript Runtime");title.setTextSize(24);title.setTextColor(0xffedf3ff);title.setTypeface(null,1);root.addView(title);
  TextView sub=new TextView(this);sub.setText("OEG · Android Runtime v1.6 · Scenes & Game States");sub.setTextColor(0xff91a4c3);root.addView(sub);
  file=new TextView(this);file.setText("New program · my-program.ss");file.setTextColor(0xff91a4c3);file.setPadding(0,dp(10),0,dp(8));root.addView(file);
  LinearLayout fileActions=new LinearLayout(this);Button open=new Button(this);open.setText("OPEN FILE");fileActions.addView(open,new LinearLayout.LayoutParams(0,-2,1));Button export=new Button(this);export.setText("EXPORT .SS");fileActions.addView(export,new LinearLayout.LayoutParams(0,-2,1));Button importImage=new Button(this);importImage.setText("IMPORT IMAGE");fileActions.addView(importImage,new LinearLayout.LayoutParams(0,-2,1));root.addView(fileActions);
  open.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,OPEN_FILE);});
  export.setOnClickListener(v->exportProgram());
  importImage.setOnClickListener(v->importImage());
  TextView editorLabel=label("CODE EDITOR");root.addView(editorLabel);
  editor=new EditText(this);editor.setGravity(Gravity.TOP|Gravity.START);editor.setTextSize(14);editor.setTypeface(Typeface.MONOSPACE);editor.setTextColor(0xffe2ebff);editor.setHintTextColor(0xff7183a2);editor.setHint("Write your SimpleScript program here...");editor.setPadding(dp(12),dp(12),dp(12),dp(12));editor.setMinLines(12);editor.setMaxLines(24);editor.setHorizontallyScrolling(true);editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);editor.setBackgroundColor(0xff111b2d);root.addView(editor,new LinearLayout.LayoutParams(-1,dp(270)));
  Button run=new Button(this);run.setText("RUN PROGRAM");root.addView(run);run.setOnClickListener(v->runProgram());
  root.addView(label("GRAPHICS PREVIEW"));
  graphicsView=new GraphicsView(this);LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(260));gp.topMargin=dp(6);root.addView(graphicsView,gp);
  root.addView(label("PROGRAM BUTTONS"));buttonArea=new LinearLayout(this);buttonArea.setOrientation(1);root.addView(buttonArea);
  root.addView(label("PROGRAM OUTPUT"));
  output=new TextView(this);output.setText("Write a program above, then tap RUN PROGRAM.");output.setTextColor(0xffdce8ff);output.setTextSize(14);output.setTypeface(Typeface.MONOSPACE);output.setPadding(dp(12),dp(12),dp(12),dp(12));output.setBackgroundColor(0xff111b2d);root.addView(output,new LinearLayout.LayoutParams(-1,-2));
  page.addView(root);setContentView(page);
 }
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(0xff70a7ff);t.setTypeface(null,1);t.setPadding(0,dp(12),0,dp(6));return t;}
 void runProgram(){engine=new SimpleScript(this);engine.setImages(imageUris);SimpleScript.Result r=engine.run(editor.getText().toString());playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultButtons=r.buttons;engineResultBackground=r.background;showResult(r);buildButtons(r.buttons);graphicsView.setScene(r.graphics,r.background);((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);editor.clearFocus();if(r.ok)openGameMode();}
 void openGameMode(){gameMode=true;getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);LinearLayout screen=new LinearLayout(this);screen.setOrientation(1);screen.setBackgroundColor(0xff080d18);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),dp(6),dp(10),dp(6));TextView name=new TextView(this);name.setText("SimpleScript · GAME");name.setTextColor(0xffe5edff);name.setTextSize(16);name.setTypeface(null,1);bar.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button back=new Button(this);back.setText("BACK TO EDITOR");bar.addView(back);back.setOnClickListener(v->returnToEditor());screen.addView(bar,new LinearLayout.LayoutParams(-1,-2));gameOutput=new TextView(this);gameOutput.setTextColor(0xffdce8ff);gameOutput.setTextSize(15);gameOutput.setTypeface(Typeface.MONOSPACE);gameOutput.setPadding(dp(12),dp(8),dp(12),dp(8));gameOutput.setBackgroundColor(0xff111b2d);gameOutput.setText(lastResult==null?"Ready":lastResult.text);screen.addView(gameOutput,new LinearLayout.LayoutParams(-1,-2));graphicsView=new GraphicsView(this);screen.addView(graphicsView,new LinearLayout.LayoutParams(-1,0,1));graphicsView.setScene(engineResultGraphics,engineResultBackground);gameButtons=new LinearLayout(this);gameButtons.setOrientation(1);gameButtons.setPadding(dp(12),dp(4),dp(12),dp(8));screen.addView(gameButtons,new LinearLayout.LayoutParams(-1,-2));buildGameButtons(engineResultButtons);setContentView(screen);startGameLoop();}
 void startGameLoop(){if(engine==null)return;gameLoop=new Runnable(){public void run(){if(!gameMode||engine==null)return;SimpleScript.Result r=engine.tick(System.currentTimeMillis());playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultBackground=r.background;if(gameOutput!=null&&!r.text.equals("(No output)"))gameOutput.setText(r.text);if(graphicsView!=null)graphicsView.setScene(r.graphics,r.background);if(gameButtons!=null)ensureGameButtons(r.buttons);gameHandler.postDelayed(this,50);}};gameHandler.post(gameLoop);}
 void returnToEditor(){if(gameLoop!=null)gameHandler.removeCallbacks(gameLoop);String source=editor.getText().toString();gameMode=false;getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);ui();editor.setText(source);file.setText("FILE · "+currentName);showResult(lastResult);buildButtons(lastResult.buttons);graphicsView.setScene(lastResult.graphics,lastResult.background);}
 void ensureGameButtons(List<SimpleScript.ButtonDef> defs){String scene=engine==null?"":engine.currentSceneName();boolean same=scene.equals(shownSceneName)&&gameButtons.getChildCount()==defs.size();if(same){for(int i=0;i<defs.size();i++){if(!(gameButtons.getChildAt(i) instanceof Button)||!((Button)gameButtons.getChildAt(i)).getText().toString().equals(defs.get(i).label)){same=false;break;}}}if(!same)buildGameButtons(defs);}
 void buildGameButtons(List<SimpleScript.ButtonDef> defs){shownSceneName=engine==null?"":engine.currentSceneName();gameButtons.removeAllViews();for(int x=0;x<defs.size();x++){final int index=x;Button b=new Button(this);b.setText(defs.get(x).label);gameButtons.addView(b);b.setOnClickListener(v->{if(engine!=null){SimpleScript.Result r=engine.press(index);playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultBackground=r.background;showResult(r);if(gameOutput!=null)gameOutput.setText(r.text);graphicsView.setScene(r.graphics,r.background);ensureGameButtons(r.buttons);}});}}

 @Override public boolean dispatchKeyEvent(KeyEvent event){
  if(gameMode&&engine!=null&&event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0){
   String name=inputName(event.getKeyCode());
   if(name!=null){handleInputResult(engine.key(name));return true;}
  }
  return super.dispatchKeyEvent(event);
 }
 String inputName(int code){
  switch(code){
   case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_A:return "left";
   case KeyEvent.KEYCODE_DPAD_RIGHT:case KeyEvent.KEYCODE_D:return "right";
   case KeyEvent.KEYCODE_DPAD_UP:case KeyEvent.KEYCODE_W:return "up";
   case KeyEvent.KEYCODE_DPAD_DOWN:case KeyEvent.KEYCODE_S:return "down";
   case KeyEvent.KEYCODE_SPACE:return "space";
   case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_BUTTON_START:return "enter";
   case KeyEvent.KEYCODE_ESCAPE:case KeyEvent.KEYCODE_BACK:return "escape";
   case KeyEvent.KEYCODE_BUTTON_A:return "a";
   case KeyEvent.KEYCODE_BUTTON_B:return "b";
   case KeyEvent.KEYCODE_BUTTON_X:return "x";
   case KeyEvent.KEYCODE_BUTTON_Y:return "y";
   default:return null;
  }
 }
 void handleInputResult(SimpleScript.Result r){
  playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultBackground=r.background;
  if(gameOutput!=null)gameOutput.setText(r.text);
  if(graphicsView!=null)graphicsView.setScene(r.graphics,r.background);
  if(gameButtons!=null)ensureGameButtons(r.buttons);
 }
 void importImage(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/*");startActivityForResult(i,IMPORT_IMAGE);}
 void addImportedImage(Uri uri){try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}catch(Exception ignored){}String raw=uri.getLastPathSegment();if(raw==null||raw.trim().isEmpty())raw="image"+(imageUris.size()+1);int slash=raw.lastIndexOf('/');if(slash>=0)raw=raw.substring(slash+1);int dot=raw.lastIndexOf('.');if(dot>0)raw=raw.substring(0,dot);String name=raw.replaceAll("[^A-Za-z0-9_-]","_").toLowerCase(Locale.ROOT);if(name.isEmpty())name="image"+(imageUris.size()+1);imageUris.put(name,uri.toString());if(engine!=null)engine.setImages(imageUris);Toast.makeText(this,"Imported image as: "+name,Toast.LENGTH_LONG).show();if(output!=null)output.setText("Image imported: "+name+"\nUse: draw image \""+name+"\" at 200, 150");}
 void open(Uri uri){try(InputStream in=getContentResolver().openInputStream(uri)){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);editor.setText(b.toString("UTF-8"));String name=uri.getLastPathSegment();if(name==null||name.trim().isEmpty())name="opened-program.ss";currentName=name;file.setText("FILE · "+currentName);output.setText("File opened. Tap RUN PROGRAM to execute it.");buttonArea.removeAllViews();}catch(Exception e){output.setText("Could not open file: "+e.getMessage());output.setTextColor(0xffff929b);}}
 void exportProgram(){String name=currentName;if(name==null||name.trim().isEmpty())name="my-program.ss";if(!name.toLowerCase(Locale.ROOT).endsWith(".ss"))name=name+".ss";Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/plain");i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,EXPORT_FILE);}
 void writeExport(Uri uri){try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Android could not open the selected destination.");out.write(editor.getText().toString().getBytes("UTF-8"));out.flush();Toast.makeText(this,"SimpleScript file exported.",Toast.LENGTH_SHORT).show();}catch(Exception e){output.setText("Export failed: "+e.getMessage());output.setTextColor(0xffff929b);}}
 protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;if(request==OPEN_FILE)open(data.getData());else if(request==EXPORT_FILE)writeExport(data.getData());else if(request==IMPORT_IMAGE)addImportedImage(data.getData());}
 void buildButtons(List<SimpleScript.ButtonDef> defs){buttonArea.removeAllViews();for(int x=0;x<defs.size();x++){final int index=x;Button b=new Button(this);b.setText(defs.get(x).label);buttonArea.addView(b);b.setOnClickListener(v->{if(engine!=null){SimpleScript.Result r=engine.press(index);showResult(r);graphicsView.setScene(r.graphics,r.background);}});}}
 void showResult(SimpleScript.Result r){output.setText(r.text);output.setTextColor(r.ok?0xffbdebd5:0xffff929b);}
 void playPendingSounds(){if(engine==null)return;for(String sound:engine.drainSoundEvents()){int toneType=ToneGenerator.TONE_PROP_BEEP;switch(sound){case "click":toneType=ToneGenerator.TONE_PROP_ACK;break;case "coin":toneType=ToneGenerator.TONE_PROP_PROMPT;break;case "success":toneType=ToneGenerator.TONE_PROP_ACK;break;case "error":toneType=ToneGenerator.TONE_PROP_NACK;break;case "jump":toneType=ToneGenerator.TONE_DTMF_4;break;case "pop":toneType=ToneGenerator.TONE_PROP_BEEP2;break;}tone.startTone(toneType,sound.equals("coin")?180:90);}}
 @Override protected void onDestroy(){if(gameLoop!=null)gameHandler.removeCallbacks(gameLoop);if(tone!=null)tone.release();super.onDestroy();}

 class GraphicsView extends View {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);List<SimpleScript.Graphic> shapes=new ArrayList<>();String bg="#ffffff";final Map<String,Bitmap> imageCache=new HashMap<>();
  GraphicsView(Context c){super(c);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){swipeStartX=e.getX();swipeStartY=e.getY();return true;}if(e.getAction()==MotionEvent.ACTION_UP&&engine!=null){float dx=e.getX()-swipeStartX,dy=e.getY()-swipeStartY;if(Math.max(Math.abs(dx),Math.abs(dy))>dp(45)){String direction=Math.abs(dx)>Math.abs(dy)?(dx<0?"left":"right"):(dy<0?"up":"down");handleInputResult(engine.swipe(direction));}else{float scale=Math.min(getWidth()/400f,getHeight()/300f);float ox=(getWidth()-400*scale)/2f,oy=(getHeight()-300*scale)/2f;float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;if(x>=0&&x<=400&&y>=0&&y<=300)handleInputResult(engine.tap(x,y));}return true;}return true;});}
  void setScene(List<SimpleScript.Graphic> g,String b){shapes=new ArrayList<>(g);bg=b;invalidate();}
  int color(String s){try{if(s.startsWith("#")){if(s.length()==7)return Color.parseColor(s);if(s.length()==9)return (int)Long.parseLong(s.substring(1),16);}switch(s){case "brown":return Color.rgb(150,82,35);case "black":return Color.BLACK;case "white":return Color.WHITE;case "red":return Color.RED;case "green":return Color.GREEN;case "blue":return Color.BLUE;case "yellow":return Color.YELLOW;case "orange":return 0xffff9800;case "purple":return 0xff9c27b0;case "pink":return 0xffe91e63;case "gray":case "grey":return Color.GRAY;default:return Color.parseColor(s);}}catch(Exception e){return Color.BLACK;}}
  protected void onDraw(Canvas c){super.onDraw(c);boolean animated=false;for(SimpleScript.Graphic item:shapes)if(item.type.equals("animated_image")&&item.frames>1){animated=true;break;}if(animated)postInvalidateDelayed(33);float scale=Math.min(getWidth()/400f,getHeight()/300f);float ox=(getWidth()-400*scale)/2f,oy=(getHeight()-300*scale)/2f;c.drawColor(0xff182235);c.save();c.translate(ox,oy);c.scale(scale,scale);paint.setStyle(Paint.Style.FILL);paint.setColor(color(bg));c.drawRect(0,0,400,300,paint);
   for(SimpleScript.Graphic g:shapes){paint.setColor(color(g.color));paint.setStrokeWidth(g.lineWidth);paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.FILL);
    if(g.type.equals("circle"))c.drawCircle(g.x,g.y,g.radius,paint);
    else if(g.type.equals("line")){paint.setStyle(Paint.Style.STROKE);c.drawLine(g.x,g.y,g.x2,g.y2,paint);}
    else if(g.type.equals("text")){paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(g.lineWidth);Paint.FontMetrics fm=paint.getFontMetrics();float baseline=g.y-(fm.ascent+fm.descent)/2f;c.drawText(g.text,g.x,baseline,paint);}
    else if(g.type.equals("image")){String uri=imageUris.get(g.text.toLowerCase(Locale.ROOT));if(uri!=null){Bitmap bitmap=imageCache.get(uri);if(bitmap==null){try(InputStream stream=getContentResolver().openInputStream(Uri.parse(uri))){bitmap=BitmapFactory.decodeStream(stream);if(bitmap!=null)imageCache.put(uri,bitmap);}catch(Exception ignored){}}if(bitmap!=null){paint.setAlpha(255);c.drawBitmap(bitmap,null,new RectF(g.x-g.width/2f,g.y-g.height/2f,g.x+g.width/2f,g.y+g.height/2f),paint);}}}
    else if(g.type.equals("animated_image")){String uri=imageUris.get(g.text.toLowerCase(Locale.ROOT));if(uri!=null){Bitmap bitmap=imageCache.get(uri);if(bitmap==null){try(InputStream stream=getContentResolver().openInputStream(Uri.parse(uri))){bitmap=BitmapFactory.decodeStream(stream);if(bitmap!=null)imageCache.put(uri,bitmap);}catch(Exception ignored){}}if(bitmap!=null){int fw=bitmap.getWidth()/g.frames;if(fw>0){int frame=(int)((android.os.SystemClock.uptimeMillis()/1000f*g.fps)%g.frames);Rect src=new Rect(frame*fw,0,(frame+1)*fw,bitmap.getHeight());RectF dst=new RectF(g.x-g.width/2f,g.y-g.height/2f,g.x+g.width/2f,g.y+g.height/2f);paint.setAlpha(255);c.drawBitmap(bitmap,src,dst,paint);}}}}
    else if(g.type.equals("physics_body")){c.drawRect(g.x-g.width/2f,g.y-g.height/2f,g.x+g.width/2f,g.y+g.height/2f,paint);}
    else if(g.type.equals("rectangle")||g.type.equals("square")){float w=g.type.equals("square")?g.width:g.width,h=g.type.equals("square")?g.width:g.height;c.drawRect(g.x-w/2f,g.y-h/2f,g.x+w/2f,g.y+h/2f,paint);}
    else if(g.type.equals("triangle")){Path p=new Path();p.moveTo(g.x,g.y-g.height/2f);p.lineTo(g.x-g.width/2f,g.y+g.height/2f);p.lineTo(g.x+g.width/2f,g.y+g.height/2f);p.close();c.drawPath(p,paint);}
   }c.restore();
  }
 }
}