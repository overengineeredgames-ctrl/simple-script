package com.oeg.simplescript;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
 TextView file,output;
 LinearLayout buttonArea;
 SimpleScript engine;
 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 public void onCreate(Bundle b){super.onCreate(b);ui();if(getIntent()!=null&&getIntent().getData()!=null)open(getIntent().getData());}
 void ui(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(26),dp(18),dp(18));root.setBackgroundColor(0xff0b1020);
  TextView title=new TextView(this);title.setText("SimpleScript Runtime");title.setTextSize(24);title.setTextColor(0xffedf3ff);title.setTypeface(null,1);root.addView(title);
  TextView sub=new TextView(this);sub.setText("OEG · Android Runtime v0.3");sub.setTextColor(0xff91a4c3);root.addView(sub);
  Button pick=new Button(this);pick.setText("OPEN .SS FILE");root.addView(pick);pick.setOnClickListener(v->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,5);});
  file=new TextView(this);file.setText("No program loaded");file.setTextColor(0xff91a4c3);root.addView(file);
  TextView buttonsLabel=new TextView(this);buttonsLabel.setText("PROGRAM BUTTONS");buttonsLabel.setTextColor(0xff70a7ff);buttonsLabel.setPadding(0,dp(16),0,dp(4));root.addView(buttonsLabel);
  buttonArea=new LinearLayout(this);buttonArea.setOrientation(1);root.addView(buttonArea);
  TextView label=new TextView(this);label.setText("PROGRAM OUTPUT");label.setTextColor(0xff70a7ff);label.setPadding(0,dp(12),0,dp(8));root.addView(label);
  ScrollView sc=new ScrollView(this);output=new TextView(this);output.setText("Choose a .ss file to execute it.");output.setTextColor(0xffdce8ff);output.setTextSize(14);output.setTypeface(Typeface.MONOSPACE);output.setPadding(dp(12),dp(12),dp(12),dp(12));output.setBackgroundColor(0xff111b2d);sc.addView(output);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
 }
 protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==5&&c==RESULT_OK&&d!=null)open(d.getData());}
 void open(Uri u){
  try(InputStream in=getContentResolver().openInputStream(u)){
   ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[4096];int n;while((n=in.read(buf))>0)b.write(buf,0,n);
   String src=b.toString("UTF-8");file.setText("FILE: "+u.getLastPathSegment());engine=new SimpleScript();SimpleScript.Result result=engine.run(src);showResult(result);buildButtons(result.buttons);
  }catch(Exception e){output.setText("Could not open file: "+e.getMessage());}
 }
 void buildButtons(List<SimpleScript.ButtonDef> defs){
  buttonArea.removeAllViews();
  for(int x=0;x<defs.size();x++){final int index=x;Button b=new Button(this);b.setText(defs.get(x).label);buttonArea.addView(b);b.setOnClickListener(v->{SimpleScript.Result r=engine.press(index);showResult(r);});}
 }
 void showResult(SimpleScript.Result r){output.setText(r.text);output.setTextColor(r.ok?0xffbdebd5:0xffff929b);}
}