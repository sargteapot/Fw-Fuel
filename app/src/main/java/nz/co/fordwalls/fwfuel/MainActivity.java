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
 private WebView web; private String pendingExport; private CancellationSignal locationCancel;
 private final Handler handler = new Handler(Looper.getMainLooper());
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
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
  handler.postDelayed(()->checkUpdates(false),1200);
 }
 private boolean checkingUpdates=false;
 private void checkUpdates(boolean manual){
  if(checkingUpdates){if(manual)status("Already checking for updates.");return;}
  android.content.SharedPreferences prefs=getSharedPreferences("update_checks",MODE_PRIVATE);
  long now=System.currentTimeMillis();
  if(!manual&&now-prefs.getLong("last_success",0)<86400000L)return;
  checkingUpdates=true;
  if(manual)status("Checking for updates…");
  new Thread(()->{
   java.net.HttpURLConnection conn=null;
   try{
    conn=(java.net.HttpURLConnection)new java.net.URL("https://api.github.com/repos/sargteapot/Fw-Fuel/releases/latest").openConnection();
    conn.setConnectTimeout(8000);conn.setReadTimeout(8000);
    conn.setInstanceFollowRedirects(false);
    conn.setRequestProperty("Accept","application/vnd.github+json");conn.setRequestProperty("User-Agent","FW-Fuel-Android");
    int response=conn.getResponseCode();
    if(response==404){prefs.edit().putLong("last_success",now).apply();if(manual)status("No signed release has been published yet.");return;}
    if(response!=200)throw new IOException("Update service returned "+response);
    String json;
    try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>1000000)throw new IOException("Response too large");out.write(b,0,n);}json=out.toString("UTF-8");}
    JSONObject release=new JSONObject(json);
    org.json.JSONArray assets=release.getJSONArray("assets");
    long installed=android.os.Build.VERSION.SDK_INT>=28?getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode():getPackageManager().getPackageInfo(getPackageName(),0).versionCode;
    long best=installed;String url=null;
    for(int i=0;i<assets.length();i++){
     JSONObject asset=assets.getJSONObject(i);String name=asset.optString("name");
     java.util.regex.Matcher m=java.util.regex.Pattern.compile("^FW-Fuel-([0-9]+)\\.apk$").matcher(name);
     if(!m.matches())continue;
     long code=Long.parseLong(m.group(1));String link=asset.optString("browser_download_url");
     if(code>best&&link.matches("https://github\\.com/sargteapot/Fw-Fuel/releases/download/v[0-9A-Za-z._-]+/FW-Fuel-[0-9]+\\.apk")&&link.endsWith("/"+name)){best=code;url=link;}
    }
    prefs.edit().putLong("last_success",now).apply();
    if(url==null){if(manual)status("No newer signed APK is available.");return;}
    final String download=url;final String tag=release.optString("tag_name","new version");
    runOnUiThread(()->{if(isFinishing()||isDestroyed())return;new android.app.AlertDialog.Builder(this).setTitle("FW Fuel update available").setMessage(tag+" is available. Download the signed APK and approve the Android installation. Back up your data first if using a debug build.").setNegativeButton("Later",null).setPositiveButton("Download",(dialog,which)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(download)));}catch(Exception e){status("Unable to open browser.");}}).show();});
   }catch(Exception e){if(manual)status("Update check unavailable. Try again when online.");}
   finally{if(conn!=null)conn.disconnect();runOnUiThread(()->checkingUpdates=false);}
  }).start();
 }
 private void call(String name,String value){runOnUiThread(()->web.evaluateJavascript("window."+name+"("+JSONObject.quote(value)+")",null));}
 private void status(String msg){call("nativeStatus",msg);}
 public class Bridge {
  @JavascriptInterface public void checkUpdates(){runOnUiThread(()->MainActivity.this.checkUpdates(true));}
  @JavascriptInterface public String load(){return getSharedPreferences("fuel",MODE_PRIVATE).getString("data","");}
  @JavascriptInterface public boolean save(String data){if(data==null||data.length()>10000000)return false;return getSharedPreferences("fuel",MODE_PRIVATE).edit().putString("data",data).commit();}
  @JavascriptInterface public void exportFile(String content,String name,String mime){runOnUiThread(()->{pendingExport=content;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,10);});}
  @JavascriptInterface public void importFile(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("*/*");startActivityForResult(i,11);});}
  @JavascriptInterface public void locate(){runOnUiThread(()->{if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},12);}else getLocation();});}
 }
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] result){super.onRequestPermissionsResult(request,permissions,result);if(request==12)getLocation();}
 private void getLocation(){
  if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED&&checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){status("Location permission denied. Enter a location manually.");return;}
  LocationManager lm=(LocationManager)getSystemService(LOCATION_SERVICE);
  try{
   if(locationCancel!=null)locationCancel.cancel(); locationCancel=new CancellationSignal(); final CancellationSignal token=locationCancel;
   String provider=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED&&lm.isProviderEnabled(LocationManager.GPS_PROVIDER)?LocationManager.GPS_PROVIDER:LocationManager.NETWORK_PROVIDER;
   if(!lm.isProviderEnabled(provider)){status("Location unavailable. Enter a location manually.");return;}
   status("Getting location…");
   if(android.os.Build.VERSION.SDK_INT>=30){lm.getCurrentLocation(provider,token,getMainExecutor(),l->{if(!token.isCanceled()){if(l!=null)sendLocation(l);else status("No GPS fix. Try again or enter manually.");token.cancel();}});handler.postDelayed(()->{if(!token.isCanceled()){token.cancel();status("GPS timed out. Enter location manually.");}},20000);}
   else {Location l=lm.getLastKnownLocation(provider);if(l!=null&&System.currentTimeMillis()-l.getTime()<120000)sendLocation(l);else status("No recent GPS fix. Enter location manually.");}
  }catch(Exception e){status("Location unavailable. Enter a location manually.");}
 }
 private void sendLocation(Location l){call("nativeLocation",String.format(java.util.Locale.US,"%.5f, %.5f",l.getLatitude(),l.getLongitude()));status("Location captured.");}
 @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(c!=RESULT_OK||d==null||d.getData()==null){pendingExport=null;return;}Uri u=d.getData();try{
  if(r==10&&pendingExport!=null){try(OutputStream out=getContentResolver().openOutputStream(u,"wt")){if(out==null)throw new IOException();out.write(pendingExport.getBytes(StandardCharsets.UTF_8));}status("Export saved.");}
  if(r==11){try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>10000000)throw new IOException("File too large");out.write(buf,0,n);}call("nativeImport",new String(out.toByteArray(),StandardCharsets.UTF_8));}}
 }catch(Exception e){status("File operation failed: "+e.getMessage());}finally{pendingExport=null;}}
 @Override public void onBackPressed(){web.evaluateJavascript("window.goBack && window.goBack()",null);}
 @Override protected void onDestroy(){if(locationCancel!=null)locationCancel.cancel();handler.removeCallbacksAndMessages(null);if(web!=null){web.removeJavascriptInterface("FW");web.destroy();}super.onDestroy();}
}
