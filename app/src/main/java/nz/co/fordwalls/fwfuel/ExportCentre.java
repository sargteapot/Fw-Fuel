package nz.co.fordwalls.fwfuel;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.*;
import java.time.Instant;
import java.util.*;
import org.json.*;

final class ExportCentre {
 interface Source{LinkedHashMap<String,JSONArray> read()throws Exception;}
 private static final int SAVE=74;
 private static final String MIME="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
 private final Activity a;private final Source source;private final SharedPreferences prefs;private final String app;
 private volatile boolean working;private Pending pending;
 record Pending(File file,String destination,JSONObject checkpoint,int count){}
 ExportCentre(Activity a,String app,Source source){this.a=a;this.app=app;this.source=source;prefs=a.getSharedPreferences("report_export",Context.MODE_PRIVATE);}
 void show(){
  if(working||pending!=null){toast("Finish the current export first.");return;}
  new AlertDialog.Builder(a).setTitle("Export centre")
   .setItems(new String[]{"Save Excel workbook\nLast: "+checkpointDate("excel"),"Share workbook to ChatGPT\nLast confirmed: "+checkpointDate("chat"),"Save workbook for ChatGPT","Confirm last ChatGPT handoff","Reset checkpoints"},(d,i)->{
    if(i==3){confirmChat();return;}if(i==4){new AlertDialog.Builder(a).setTitle("Reset export checkpoints?").setMessage("All records will count as new. Your actual data is unaffected.").setPositiveButton("Reset",(x,y)->{prefs.edit().clear().commit();toast("Checkpoints reset.");}).setNegativeButton("Cancel",null).show();return;}
    if(i!=0&&prefs.contains("chat_pending_ids")){toast("Confirm or discard your previous ChatGPT handoff first.");confirmChat();return;}
    choose(i==0?"excel":"chat",i==1);
   }).setNegativeButton("Close",null).show();
 }
 private String checkpointDate(String dest){
  String value=prefs.getString(dest+"_at","");
  if(value.isEmpty())return "Never";
  try{return java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM,java.text.DateFormat.SHORT).format(java.util.Date.from(Instant.parse(value)));}catch(Exception e){return value;}
 }
 private void choose(String dest,boolean share){
  new AlertDialog.Builder(a).setTitle("Which records?").setItems(new String[]{"All records","New entries since last export","New and edited entries since last export"},(d,i)->{
   String mode=new String[]{"all","new","changed"}[i];
   new AlertDialog.Builder(a).setTitle(dest.equals("chat")?"Prepare ChatGPT workbook":"Save Excel workbook")
    .setMessage(dest.equals("chat")?"Includes vehicle names, registration, readings and finances. GPS, location, station, work descriptions and free-text notes are excluded. You choose the recipient and new chat; nothing is uploaded automatically. Confirm only after attachment.":"An unencrypted report, not a restorable backup. May include locations and notes; choose a secure save location.")
    .setPositiveButton("Continue",(x,y)->prepare(dest,share,mode)).setNegativeButton("Cancel",null).show();
  }).setNegativeButton("Cancel",null).show();
 }
 private void prepare(String dest,boolean share,String mode){
  if(working||pending!=null)return;working=true;toast("Preparing workbook…");
  new Thread(()->{File file=null;try{
   var report=ReportWorkbook.prepare(app,source.read(),new JSONObject(prefs.getString(dest+"_ids","{}")),mode,dest.equals("chat"),Instant.now().toString());
   File dir=new File(a.getCacheDir(),"reports");if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException();
   File[] files=dir.listFiles();if(files!=null)for(File old:files)if(System.currentTimeMillis()-old.lastModified()>7L*86400000)old.delete();
   file=File.createTempFile(app.replace(' ','-')+"-"+mode+"-",".xlsx",dir);try(OutputStream out=new FileOutputStream(file)){ReportWorkbook.write(report,out);}
   final Pending p=new Pending(file,dest,report.checkpoint(),report.count());a.runOnUiThread(()->{working=false;if(a.isDestroyed()||a.isFinishing())return;pending=p;if(share)share();else save();});
  }catch(Exception e){if(file!=null)file.delete();a.runOnUiThread(()->{working=false;toast("Could not prepare export. Checkpoint unchanged.");});}},"fw-report-export").start();
 }
 private void save(){try{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(MIME);i.putExtra(Intent.EXTRA_TITLE,pending.file().getName());a.startActivityForResult(i,SAVE);}catch(Exception e){pending=null;toast("No save picker available. Checkpoint unchanged.");}}
 private void stage(Pending p){if(!prefs.edit().putString("chat_pending_ids",p.checkpoint().toString()).putString("chat_pending_at",Instant.now().toString()).commit())toast("Pending checkpoint could not be saved.");}
 private void share(){
  Pending p=pending;pending=null;
  try{
   Uri uri=FileProvider.getUriForFile(a,a.getPackageName()+".reports",p.file());Intent i=new Intent(Intent.ACTION_SEND);i.setType(MIME);
   i.putExtra(Intent.EXTRA_STREAM,uri);i.putExtra(Intent.EXTRA_TEXT,"Analyse the attached "+app+" workbook. Use Export info, preserve record IDs, avoid double-counting matching imported records, and distinguish unknown costs from zero. Summarise running costs, vehicle history and trends.");
   i.setClipData(ClipData.newRawUri("FW workbook",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   Intent chat=new Intent(i).setPackage("com.openai.chatgpt");if(chat.resolveActivity(a.getPackageManager())!=null)a.startActivity(chat);else a.startActivity(Intent.createChooser(i,"Share workbook — choose ChatGPT"));
   stage(p);toast("After attaching in ChatGPT, return here to confirm the handoff.");
  }catch(Exception e){toast("Sharing unavailable. Use Save workbook for ChatGPT.");}
 }
 boolean result(int request,int result,Intent data){
  if(request!=SAVE)return false;Pending p=pending;pending=null;if(p==null){toast("Export interrupted; try again. Checkpoint unchanged.");return true;}
  if(result!=Activity.RESULT_OK||data==null||data.getData()==null){p.file().delete();return true;}
  try(OutputStream out=a.getContentResolver().openOutputStream(data.getData(),"wt");InputStream in=new FileInputStream(p.file())){if(out==null)throw new IOException();byte[] b=new byte[32768];for(int n;(n=in.read(b))!=-1;)out.write(b,0,n);}
  catch(Exception e){toast("Save failed. Checkpoint unchanged.");return true;}p.file().delete();
  if(p.destination().equals("excel")){if(prefs.edit().putString("excel_ids",p.checkpoint().toString()).putString("excel_at",Instant.now().toString()).commit())toast("Excel saved • "+p.count()+" records.");else toast("Saved, but checkpoint could not be updated.");}
  else{stage(p);new AlertDialog.Builder(a).setTitle("Workbook saved").setMessage("Open ChatGPT, start a new chat and attach the saved workbook. Return to confirm handoff.").setPositiveButton("Open ChatGPT",(d,w)->openChat()).setNegativeButton("Later",null).show();}
  return true;
 }
 private void openChat(){try{Intent i=a.getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt");if(i!=null)a.startActivity(i);else a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://chatgpt.com/")));}catch(Exception e){toast("Open ChatGPT and attach your saved workbook manually.");}}
 private void confirmChat(){
  String staged=prefs.getString("chat_pending_ids",null);if(staged==null){toast("No pending ChatGPT export.");return;}
  new AlertDialog.Builder(a).setTitle("Confirm ChatGPT handoff").setMessage("Confirm only if the workbook was attached successfully. Otherwise discard the pending handoff and retry; nothing is skipped.")
   .setPositiveButton("Confirm",(d,w)->{if(prefs.edit().putString("chat_ids",staged).putString("chat_at",prefs.getString("chat_pending_at",Instant.now().toString())).remove("chat_pending_ids").remove("chat_pending_at").commit())toast("ChatGPT checkpoint updated.");else toast("Checkpoint could not be saved.");})
   .setNeutralButton("Discard",(d,w)->{prefs.edit().remove("chat_pending_ids").remove("chat_pending_at").commit();toast("Pending handoff discarded.");}).setNegativeButton("Cancel",null).show();
 }
 private void toast(String s){if(!a.isDestroyed()&&!a.isFinishing())Toast.makeText(a,s,Toast.LENGTH_LONG).show();}
}
