package nz.co.fordwalls.fwfuel;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.CancellationSignal;
import android.webkit.*;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

public class MainActivity extends Activity {
 private ExportCentre exports; private WebView web; private String pendingExport; private CancellationSignal locationCancel;
 private final Handler handler = new Handler(Looper.getMainLooper());
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  exports=new ExportCentre(this,"FW Fuel",()->ExportSource.read(getSharedPreferences("fuel",MODE_PRIVATE).getString("data","")));
  getWindow().setStatusBarColor(Color.rgb(16,25,35)); getWindow().setNavigationBarColor(Color.rgb(16,25,35));
  web=new WebView(this); web.setBackgroundColor(Color.rgb(16,25,35));
  WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(false);
  s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
  web.addJavascriptInterface(new Bridge(),"FW");
  web.setWebChromeClient(new WebChromeClient());
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
   @Override public boolean shouldOverrideUrlLoading(WebView v,String url){return true;}
  });
  setContentView(web); web.loadUrl("file:///android_asset/index.html");
  updater=new AppUpdater(this,this::preUpdateBackup);
  handler.postDelayed(()->updater.startup(),1200);
 }
 @Override protected void onResume(){super.onResume();if(web!=null)web.post(()->{if(web!=null&&!isDestroyed())web.evaluateJavascript("if(typeof fleetConnection==='function')fleetConnection(false)",null);});}
 private AppUpdater updater;
 private void preUpdateBackup(){
  String data=getSharedPreferences("fuel",MODE_PRIVATE).getString("data","");
  if(data.isEmpty())data="{\"version\":1,\"vehicles\":[],\"entries\":[],\"selected\":\"\"}";
  try{
   new JSONObject(data);
   android.util.AtomicFile backup=new android.util.AtomicFile(new File(getFilesDir(),"pre-update-recovery.json"));
   FileOutputStream out=backup.startWrite();
   try{out.write(data.getBytes(StandardCharsets.UTF_8));backup.finishWrite(out);}
   catch(Exception e){backup.failWrite(out);throw e;}
  }catch(Exception e){throw new IllegalStateException("Recovery snapshot failed; update cancelled.",e);}
 }
 private void call(String name,String value){runOnUiThread(()->{if(web!=null&&!isDestroyed())web.evaluateJavascript("window."+name+"("+JSONObject.quote(value)+")",null);});}
 private void status(String msg){call("nativeStatus",msg);}
 public class Bridge {
  @JavascriptInterface public void exportCentre(){runOnUiThread(()->exports.show());}
  @JavascriptInterface public String fleetProfiles(){return FleetGarageReader.read(MainActivity.this);}
  @JavascriptInterface public void checkUpdates(){runOnUiThread(()->updater.settings());}
  @JavascriptInterface public void exportRecovery(){runOnUiThread(()->{try{android.util.AtomicFile file=new android.util.AtomicFile(new File(getFilesDir(),"pre-update-recovery.json"));String snapshot=new String(file.readFully(),StandardCharsets.UTF_8);new JSONObject(snapshot);new Bridge().exportFile(snapshot,"FW-Fuel-pre-update-recovery.json","application/json");}catch(Exception e){status("No readable pre-update recovery snapshot.");}});}
  @JavascriptInterface public String load(){return getSharedPreferences("fuel",MODE_PRIVATE).getString("data","");}
  @JavascriptInterface public boolean save(String data){if(data==null||data.length()>10000000)return false;return getSharedPreferences("fuel",MODE_PRIVATE).edit().putString("data",data).commit();}
  @JavascriptInterface public void exportFile(String content,String name,String mime){runOnUiThread(()->{pendingExport=content;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,10);});}
  @JavascriptInterface public void importFile(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,11);});}
  @JavascriptInterface public void locate(String token){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){permissionToken=token;requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},12);}else getLocation(token);});}
  @JavascriptInterface public void autoLocate(String token){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED||checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED)getLocation(token);});}
 }
 private String permissionToken="";
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] result){super.onRequestPermissionsResult(request,permissions,result);if(request==12)getLocation(permissionToken);}
 private void getLocation(String requestToken){
  if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status("Location permission denied. Enter a location manually.");return;}
  LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
  try{
   if(locationCancel!=null)locationCancel.cancel(); locationCancel=new CancellationSignal(); final CancellationSignal token=locationCancel;
   String provider=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED&&lm.isProviderEnabled(LocationManager.GPS_PROVIDER)?LocationManager.GPS_PROVIDER:LocationManager.NETWORK_PROVIDER;
   if(!lm.isProviderEnabled(provider)){status("Location unavailable. Enter a location manually.");return;}
   status("Getting location…");
   if(android.os.Build.VERSION.SDK_INT>=30){lm.getCurrentLocation(provider,token,getMainExecutor(),l->{if(!token.isCanceled()){if(l!=null)sendLocation(l,requestToken);else status("No GPS fix. Try again or enter manually.");token.cancel();}});handler.postDelayed(()->{if(!token.isCanceled()){token.cancel();status("GPS timed out. Enter location manually.");}},20000);}
   else {Location l=lm.getLastKnownLocation(provider);if(l!=null&&System.currentTimeMillis()-l.getTime()<120000)sendLocation(l,requestToken);else status("No recent GPS fix. Enter location manually.");}
  }catch(Exception e){status("Location unavailable. Enter a location manually.");}
 }
 private void sendLocation(Location l,String token){try{JSONObject fix=new JSONObject();fix.put("token",token);fix.put("coords",String.format(java.util.Locale.US,"%.5f, %.5f",l.getLatitude(),l.getLongitude()));fix.put("accuracy",l.hasAccuracy()?(double)l.getAccuracy():JSONObject.NULL);call("nativeLocation",fix.toString());}catch(Exception e){status("Location unavailable.");}}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(exports!=null&&exports.result(r,c,d))return;if(r==51){updater.onPermissionResult();return;}if(c!=RESULT_OK||d==null||d.getData()==null){pendingExport=null;return;}Uri u=d.getData();try{
  if(r==10&&pendingExport!=null){try(OutputStream out=getContentResolver().openOutputStream(u,"wt")){if(out==null)throw new IOException();out.write(pendingExport.getBytes(StandardCharsets.UTF_8));}status("Export saved.");}
  if(r==11){try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>10000000)throw new IOException("File too large");out.write(buf,0,n);}call("nativeImport",new String(out.toByteArray(),StandardCharsets.UTF_8));}}
 }catch(Exception e){status("File operation failed: "+e.getMessage());}finally{pendingExport=null;}}
 @Override public void onBackPressed(){web.evaluateJavascript("window.goBack && window.goBack()",null);}
 @Override protected void onDestroy(){if(locationCancel!=null)locationCancel.cancel();handler.removeCallbacksAndMessages(null);if(web!=null){web.removeJavascriptInterface("FW");web.destroy();}super.onDestroy();}
}
