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
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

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
 String currentName="Main.ss";
 LinkedHashMap<String,String> projectFiles=new LinkedHashMap<>();
 LinearLayout tabArea;
 String packageName="MySimpleScriptProject";
 boolean projectLoaded=false;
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
  if(projectFiles.isEmpty())projectFiles.put(currentName,"");
  ScrollView page=new ScrollView(this);page.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(24),dp(18),dp(20));root.setBackgroundColor(0xff0b1020);
  TextView title=new TextView(this);title.setText("SimpleScript Runtime");title.setTextSize(24);title.setTextColor(0xffedf3ff);title.setTypeface(null,1);root.addView(title);
  TextView sub=new TextView(this);sub.setText("OEG · Android Runtime v1.9 · D.3S 3D Runtime");sub.setTextColor(0xff91a4c3);root.addView(sub);
  file=new TextView(this);file.setText("PROJECT FILES");file.setTextColor(0xff91a4c3);file.setPadding(0,dp(10),0,dp(4));root.addView(file);
  HorizontalScrollView tabScroll=new HorizontalScrollView(this);tabScroll.setHorizontalScrollBarEnabled(false);tabArea=new LinearLayout(this);tabArea.setOrientation(0);tabArea.setPadding(0,dp(2),0,dp(6));tabScroll.addView(tabArea);root.addView(tabScroll,new LinearLayout.LayoutParams(-1,-2));refreshTabs();
  LinearLayout fileActions=new LinearLayout(this);Button add=new Button(this);add.setText("+ FILE");fileActions.addView(add,new LinearLayout.LayoutParams(0,-2,1));Button open=new Button(this);open.setText("OPEN");fileActions.addView(open,new LinearLayout.LayoutParams(0,-2,1));Button export=new Button(this);export.setText("EXPORT");fileActions.addView(export,new LinearLayout.LayoutParams(0,-2,1));Button importImage=new Button(this);importImage.setText("IMAGE");fileActions.addView(importImage,new LinearLayout.LayoutParams(0,-2,1));root.addView(fileActions);
  add.setOnClickListener(v->createFileDialog());
  open.setOnClickListener(v->{new AlertDialog.Builder(this).setTitle("Open").setItems(new String[]{"Open source file","Import project ZIP"},(d,w)->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(w==0?"*/*":"application/zip");startActivityForResult(i,w==0?OPEN_FILE:8);}).show();});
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
 void runProgram(){saveCurrentTab();if(currentName.toLowerCase(Locale.ROOT).endsWith(".d3s")){openD3SPreview(editor.getText().toString());return;}engine=new SimpleScript(this);engine.setImages(imageUris);SimpleScript.Result r=engine.run(editor.getText().toString());playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultButtons=r.buttons;engineResultBackground=r.background;showResult(r);buildButtons(r.buttons);graphicsView.setScene(r.graphics,r.background);((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);editor.clearFocus();if(r.ok)openGameMode();}
 void openD3SPreview(String source){gameMode=false;getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);LinearLayout screen=new LinearLayout(this);screen.setOrientation(1);screen.setBackgroundColor(0xff101a2b);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(8),dp(4),dp(8),dp(4));TextView title=new TextView(this);title.setText("D.3S · 3D PREVIEW");title.setTextColor(0xffe5edff);title.setTextSize(16);title.setTypeface(null,1);bar.addView(title,new LinearLayout.LayoutParams(0,-2,1));Button back=new Button(this);back.setText("BACK TO EDITOR");bar.addView(back);back.setOnClickListener(v->{ui();editor.setText(projectFiles.get(currentName));file.setText("FILE · "+currentName);});screen.addView(bar);D3SRuntime preview=new D3SRuntime(this,source,imageUris);screen.addView(preview,new LinearLayout.LayoutParams(-1,0,1));setContentView(screen);}
 void openGameMode(){gameMode=true;getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);LinearLayout screen=new LinearLayout(this);screen.setOrientation(1);screen.setBackgroundColor(0xff080d18);LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),dp(6),dp(10),dp(6));TextView name=new TextView(this);name.setText("SimpleScript · GAME");name.setTextColor(0xffe5edff);name.setTextSize(16);name.setTypeface(null,1);bar.addView(name,new LinearLayout.LayoutParams(0,-2,1));Button back=new Button(this);back.setText("BACK TO EDITOR");bar.addView(back);back.setOnClickListener(v->returnToEditor());screen.addView(bar,new LinearLayout.LayoutParams(-1,-2));gameOutput=new TextView(this);gameOutput.setTextColor(0xffdce8ff);gameOutput.setTextSize(15);gameOutput.setTypeface(Typeface.MONOSPACE);gameOutput.setPadding(dp(12),dp(8),dp(12),dp(8));gameOutput.setBackgroundColor(0xff111b2d);gameOutput.setText(lastResult==null?"Ready":lastResult.text);screen.addView(gameOutput,new LinearLayout.LayoutParams(-1,-2));graphicsView=new GraphicsView(this);screen.addView(graphicsView,new LinearLayout.LayoutParams(-1,0,1));graphicsView.setScene(engineResultGraphics,engineResultBackground);gameButtons=new LinearLayout(this);gameButtons.setOrientation(1);gameButtons.setPadding(dp(12),dp(4),dp(12),dp(8));screen.addView(gameButtons,new LinearLayout.LayoutParams(-1,-2));buildGameButtons(engineResultButtons);setContentView(screen);startGameLoop();}
 void startGameLoop(){if(engine==null)return;gameLoop=new Runnable(){public void run(){if(!gameMode||engine==null)return;SimpleScript.Result r=engine.tick(System.currentTimeMillis());playPendingSounds();lastResult=r;engineResultGraphics=r.graphics;engineResultBackground=r.background;if(gameOutput!=null&&!r.text.equals("(No output)"))gameOutput.setText(r.text);if(graphicsView!=null)graphicsView.setScene(r.graphics,r.background);if(gameButtons!=null)ensureGameButtons(r.buttons);gameHandler.postDelayed(this,50);}};gameHandler.post(gameLoop);}
 void returnToEditor(){if(gameLoop!=null)gameHandler.removeCallbacks(gameLoop);saveCurrentTab();gameMode=false;getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);ui();editor.setText(projectFiles.get(currentName));file.setText("FILE · "+currentName);showResult(lastResult);buildButtons(lastResult.buttons);graphicsView.setScene(lastResult.graphics,lastResult.background);}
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
 void open(Uri uri){try(InputStream in=getContentResolver().openInputStream(uri)){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);String source=b.toString("UTF-8");String name=uri.getLastPathSegment();if(name==null||name.trim().isEmpty())name="Main.ss";int slash=name.lastIndexOf("/");if(slash>=0)name=name.substring(slash+1);if(!name.toLowerCase(Locale.ROOT).endsWith(".ss")&&!name.toLowerCase(Locale.ROOT).endsWith(".d3s"))name="Main.ss";projectFiles.clear();projectFiles.put(name,source);currentName=name;projectLoaded=false;editor.setText(source);refreshTabs();file.setText("FILE · "+currentName);output.setText("File opened. Tap RUN PROGRAM to execute it.");buttonArea.removeAllViews();}catch(Exception e){output.setText("Could not open file: "+e.getMessage());output.setTextColor(0xffff929b);}}
 void exportProgram(){saveCurrentTab();if(projectFiles.size()>1){EditText input=new EditText(this);input.setSingleLine(true);input.setText(packageName);input.setHint("Package name");new AlertDialog.Builder(this).setTitle("Export project ZIP").setMessage("Name the package containing "+projectFiles.size()+" source files.").setView(input).setNegativeButton("CANCEL",null).setPositiveButton("EXPORT ZIP",(d,w)->{String n=input.getText().toString().trim();if(n.isEmpty())n="MySimpleScriptProject";packageName=n.replaceAll("[^A-Za-z0-9_-]","_");Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/zip");i.putExtra(Intent.EXTRA_TITLE,packageName+".zip");startActivityForResult(i,9);}).show();}else{String name=currentName;if(name==null||name.trim().isEmpty())name="Main.ss";Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("text/plain");i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,EXPORT_FILE);}}
 void writeExport(Uri uri){try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("Android could not open the selected destination.");out.write(editor.getText().toString().getBytes("UTF-8"));out.flush();Toast.makeText(this,"Source file exported.",Toast.LENGTH_SHORT).show();}catch(Exception e){showError("Export failed: "+e.getMessage());}}
 void writeProjectZip(Uri uri){saveCurrentTab();try(OutputStream raw=getContentResolver().openOutputStream(uri,"w")){if(raw==null)throw new IOException("Could not open destination.");ZipOutputStream zip=new ZipOutputStream(raw);String root=packageName+"/";for(Map.Entry<String,String> entry:projectFiles.entrySet()){String safe=entry.getKey().replace("\\","/");if(safe.startsWith("/")||safe.contains("../"))throw new IOException("Unsafe project filename: "+safe);zip.putNextEntry(new ZipEntry(root+safe));zip.write(entry.getValue().getBytes("UTF-8"));zip.closeEntry();}StringBuilder manifest=new StringBuilder("SIMPLE_SCRIPT_PROJECT=1\nSTART_FILE=").append(currentName).append("\n");for(String n:projectFiles.keySet())manifest.append("FILE=").append(n).append("\n");zip.putNextEntry(new ZipEntry(root+"Project.ssproject"));zip.write(manifest.toString().getBytes("UTF-8"));zip.closeEntry();zip.finish();zip.close();Toast.makeText(this,"Project exported as "+packageName+".zip",Toast.LENGTH_LONG).show();}catch(Exception e){showError("ZIP export failed: "+e.getMessage());}}
 void importProjectZip(Uri uri){LinkedHashMap<String,String> loaded=new LinkedHashMap<>();String start=null;try(InputStream raw=getContentResolver().openInputStream(uri);ZipInputStream zip=new ZipInputStream(raw)){if(zip==null)throw new IOException("Could not read ZIP.");ZipEntry entry;byte[] buf=new byte[4096];while((entry=zip.getNextEntry())!=null){if(entry.isDirectory())continue;String name=entry.getName().replace("\\","/");if(name.startsWith("/")||name.contains("../"))throw new IOException("Unsafe ZIP entry.");int slash=name.indexOf("/");String relative=slash>=0?name.substring(slash+1):name;if(relative.isEmpty())continue;if(relative.equals("Project.ssproject")){ByteArrayOutputStream data=new ByteArrayOutputStream();int count;while((count=zip.read(buf))>0)data.write(buf,0,count);String manifest=data.toString("UTF-8");for(String line:manifest.split("\n"))if(line.startsWith("START_FILE="))start=line.substring(11).trim();continue;}if(relative.toLowerCase(Locale.ROOT).endsWith(".ss")||relative.toLowerCase(Locale.ROOT).endsWith(".d3s")){ByteArrayOutputStream data=new ByteArrayOutputStream();int count;while((count=zip.read(buf))>0)data.write(buf,0,count);loaded.put(relative,data.toString("UTF-8"));}}if(loaded.isEmpty())throw new IOException("ZIP contains no .ss or .d3s source files.");projectFiles.clear();projectFiles.putAll(loaded);currentName=start!=null&&loaded.containsKey(start)?start:loaded.keySet().iterator().next();packageName=uri.getLastPathSegment()==null?"ImportedProject":uri.getLastPathSegment().replace(".zip","");projectLoaded=true;ui();editor.setText(projectFiles.get(currentName));file.setText("FILE · "+currentName);output.setText("Project imported: "+loaded.size()+" source files.");Toast.makeText(this,"Project imported.",Toast.LENGTH_SHORT).show();}catch(Exception e){showError("Project import failed: "+e.getMessage());}}
 void saveCurrentTab(){if(editor!=null&&projectFiles.containsKey(currentName))projectFiles.put(currentName,editor.getText().toString());}
 void refreshTabs(){if(tabArea==null)return;tabArea.removeAllViews();for(String name:projectFiles.keySet()){Button tab=new Button(this);tab.setText(name);tab.setTextSize(11);tab.setAllCaps(false);tab.setPadding(dp(8),0,dp(8),0);tab.setTextColor(name.equals(currentName)?0xff70a7ff:0xffdce8ff);tabArea.addView(tab);tab.setOnClickListener(v->{saveCurrentTab();currentName=name;editor.setText(projectFiles.get(name));file.setText("FILE · "+name);refreshTabs();});tab.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle(name).setItems(new String[]{"Rename","Close tab"},(d,w)->{if(w==0)renameTab(name);else closeTab(name);}).show();return true;});}Button plus=new Button(this);plus.setText("+");plus.setAllCaps(false);tabArea.addView(plus);plus.setOnClickListener(v->createFileDialog());}
 void createFileDialog(){EditText name=new EditText(this);name.setSingleLine(true);name.setHint("File name (e.g. Player)");String[] types={"SimpleScript (.ss)","D.3S (.d3s)"};final int[] chosen={0};LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(20),dp(8),dp(20),0);box.addView(name);Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,types));box.addView(spinner);new AlertDialog.Builder(this).setTitle("Create project file").setView(box).setNegativeButton("CANCEL",null).setPositiveButton("CREATE",(d,w)->{String n=name.getText().toString().trim().replaceAll("[^A-Za-z0-9_-]","_");if(n.isEmpty())n="NewFile";String ext=spinner.getSelectedItemPosition()==0?".ss":".d3s";if(!n.toLowerCase(Locale.ROOT).endsWith(ext))n+=ext;if(projectFiles.containsKey(n)){Toast.makeText(this,"That filename already exists.",Toast.LENGTH_SHORT).show();return;}saveCurrentTab();projectFiles.put(n,"");currentName=n;editor.setText("");file.setText("FILE · "+n);refreshTabs();}).show();}
 void renameTab(String old){EditText input=new EditText(this);input.setSingleLine(true);input.setText(old.substring(0,old.lastIndexOf(".")));new AlertDialog.Builder(this).setTitle("Rename file").setView(input).setNegativeButton("CANCEL",null).setPositiveButton("RENAME",(d,w)->{String base=input.getText().toString().trim().replaceAll("[^A-Za-z0-9_-]","_");String ext=old.toLowerCase(Locale.ROOT).endsWith(".d3s")?".d3s":".ss";String next=base+ext;if(base.isEmpty()||projectFiles.containsKey(next)){Toast.makeText(this,"Invalid or duplicate name.",Toast.LENGTH_SHORT).show();return;}saveCurrentTab();LinkedHashMap<String,String> copy=new LinkedHashMap<>();for(Map.Entry<String,String> e:projectFiles.entrySet())copy.put(e.getKey().equals(old)?next:e.getKey(),e.getValue());projectFiles.clear();projectFiles.putAll(copy);if(currentName.equals(old))currentName=next;refreshTabs();file.setText("FILE · "+currentName);}).show();}
 void closeTab(String name){if(projectFiles.size()==1){Toast.makeText(this,"A project must keep at least one source file.",Toast.LENGTH_SHORT).show();return;}saveCurrentTab();projectFiles.remove(name);if(currentName.equals(name)){currentName=projectFiles.keySet().iterator().next();editor.setText(projectFiles.get(currentName));}refreshTabs();file.setText("FILE · "+currentName);}
 void showError(String message){if(output!=null){output.setText(message);output.setTextColor(0xffff929b);}else Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
 protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;if(request==OPEN_FILE)open(data.getData());else if(request==EXPORT_FILE)writeExport(data.getData());else if(request==IMPORT_IMAGE)addImportedImage(data.getData());else if(request==8)importProjectZip(data.getData());else if(request==9)writeProjectZip(data.getData());}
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