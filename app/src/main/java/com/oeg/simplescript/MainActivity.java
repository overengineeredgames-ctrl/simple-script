package com.oeg.simplescript;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
 TextView file,output;
 EditText editor;
 LinearLayout buttonArea;
 SimpleScript engine;
 String currentName="my-program.ss";
 static final int OPEN_FILE=5, EXPORT_FILE=6;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}

 public void onCreate(Bundle b){
  super.onCreate(b);ui();
  if(getIntent()!=null&&getIntent().getData()!=null)open(getIntent().getData());
 }

 void ui(){
  ScrollView page=new ScrollView(this);
  page.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);
  root.setOrientation(1);
  root.setPadding(dp(18),dp(24),dp(18),dp(20));
  root.setBackgroundColor(0xff0b1020);

  TextView title=new TextView(this);
  title.setText("SimpleScript Runtime");
  title.setTextSize(24);
  title.setTextColor(0xffedf3ff);
  title.setTypeface(null,1);
  root.addView(title);

  TextView sub=new TextView(this);
  sub.setText("OEG · Android Runtime v0.4");
  sub.setTextColor(0xff91a4c3);
  root.addView(sub);

  file=new TextView(this);
  file.setText("New program · my-program.ss");
  file.setTextColor(0xff91a4c3);
  file.setPadding(0,dp(10),0,dp(8));
  root.addView(file);

  LinearLayout fileActions=new LinearLayout(this);
  fileActions.setOrientation(0);
  Button open=new Button(this);
  open.setText("OPEN FILE");
  fileActions.addView(open,new LinearLayout.LayoutParams(0,-2,1));
  Button export=new Button(this);
  export.setText("EXPORT .SS");
  fileActions.addView(export,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(fileActions);
  open.setOnClickListener(v->{
   Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
   i.addCategory(Intent.CATEGORY_OPENABLE);
   i.setType("*/*");
   startActivityForResult(i,OPEN_FILE);
  });
  export.setOnClickListener(v->exportProgram());

  TextView editorLabel=new TextView(this);
  editorLabel.setText("CODE EDITOR");
  editorLabel.setTextColor(0xff70a7ff);
  editorLabel.setTypeface(null,1);
  editorLabel.setPadding(0,dp(12),0,dp(6));
  root.addView(editorLabel);

  editor=new EditText(this);
  editor.setGravity(Gravity.TOP|Gravity.START);
  editor.setTextSize(14);
  editor.setTypeface(Typeface.MONOSPACE);
  editor.setTextColor(0xffe2ebff);
  editor.setHintTextColor(0xff7183a2);
  editor.setHint("Write your SimpleScript program here...");
  editor.setPadding(dp(12),dp(12),dp(12),dp(12));
  editor.setMinLines(12);
  editor.setMaxLines(24);
  editor.setHorizontallyScrolling(true);
  editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
  editor.setBackgroundColor(0xff111b2d);
  root.addView(editor,new LinearLayout.LayoutParams(-1,dp(270)));

  Button run=new Button(this);
  run.setText("RUN PROGRAM");
  root.addView(run);
  run.setOnClickListener(v->runProgram());

  TextView buttonsLabel=new TextView(this);
  buttonsLabel.setText("PROGRAM BUTTONS");
  buttonsLabel.setTextColor(0xff70a7ff);
  buttonsLabel.setTypeface(null,1);
  buttonsLabel.setPadding(0,dp(12),0,dp(4));
  root.addView(buttonsLabel);

  buttonArea=new LinearLayout(this);
  buttonArea.setOrientation(1);
  root.addView(buttonArea);

  TextView outputLabel=new TextView(this);
  outputLabel.setText("PROGRAM OUTPUT");
  outputLabel.setTextColor(0xff70a7ff);
  outputLabel.setTypeface(null,1);
  outputLabel.setPadding(0,dp(12),0,dp(6));
  root.addView(outputLabel);

  output=new TextView(this);
  output.setText("Write a program above, then tap RUN PROGRAM.");
  output.setTextColor(0xffdce8ff);
  output.setTextSize(14);
  output.setTypeface(Typeface.MONOSPACE);
  output.setPadding(dp(12),dp(12),dp(12),dp(12));
  output.setBackgroundColor(0xff111b2d);
  root.addView(output,new LinearLayout.LayoutParams(-1,-2));

  page.addView(root);
  setContentView(page);
 }

 void runProgram(){
  String source=editor.getText().toString();
  engine=new SimpleScript();
  SimpleScript.Result result=engine.run(source);
  showResult(result);
  buildButtons(result.buttons);
  ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(editor.getWindowToken(),0);
  editor.clearFocus();
 }

 void open(Uri uri){
  try(InputStream in=getContentResolver().openInputStream(uri)){
   ByteArrayOutputStream b=new ByteArrayOutputStream();
   byte[] buf=new byte[4096];int n;
   while((n=in.read(buf))>0)b.write(buf,0,n);
   String source=b.toString("UTF-8");
   editor.setText(source);
   String name=uri.getLastPathSegment();
   if(name==null||name.trim().isEmpty())name="opened-program.ss";
   currentName=name;
   file.setText("FILE · "+currentName);
   output.setText("File opened. Tap RUN PROGRAM to execute it.");
   buttonArea.removeAllViews();
  }catch(Exception e){
   output.setText("Could not open file: "+e.getMessage());
   output.setTextColor(0xffff929b);
  }
 }

 void exportProgram(){
  String name=currentName;
  if(name==null||name.trim().isEmpty())name="my-program.ss";
  if(!name.toLowerCase(Locale.ROOT).endsWith(".ss"))name=name+".ss";
  Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType("text/plain");
  i.putExtra(Intent.EXTRA_TITLE,name);
  startActivityForResult(i,EXPORT_FILE);
 }

 void writeExport(Uri uri){
  try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){
   if(out==null)throw new IOException("Android could not open the selected destination.");
   out.write(editor.getText().toString().getBytes("UTF-8"));
   out.flush();
   Toast.makeText(this,"SimpleScript file exported.",Toast.LENGTH_SHORT).show();
  }catch(Exception e){
   output.setText("Export failed: "+e.getMessage());
   output.setTextColor(0xffff929b);
  }
 }

 protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  if(request==OPEN_FILE)open(data.getData());
  else if(request==EXPORT_FILE)writeExport(data.getData());
 }

 void buildButtons(List<SimpleScript.ButtonDef> defs){
  buttonArea.removeAllViews();
  for(int x=0;x<defs.size();x++){
   final int index=x;
   Button button=new Button(this);
   button.setText(defs.get(x).label);
   buttonArea.addView(button);
   button.setOnClickListener(v->{
    if(engine!=null)showResult(engine.press(index));
   });
  }
 }

 void showResult(SimpleScript.Result result){
  output.setText(result.text);
  output.setTextColor(result.ok?0xffbdebd5:0xffff929b);
 }
}