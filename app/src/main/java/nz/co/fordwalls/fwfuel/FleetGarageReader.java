package nz.co.fordwalls.fwfuel;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import org.json.*;
import java.security.MessageDigest;
import java.util.Locale;
final class FleetGarageReader {
 private static final String PEER="nz.co.fordwalls.fwfleet",AUTH=PEER+".fuel",PIN="26ec57942a7cf4abfb53cb2893582e9c5dfefb8ade426fb489577c5fc7d45f48";
 static String read(Context c){
  try{
   PackageManager pm=c.getPackageManager();ProviderInfo provider=pm.resolveContentProvider(AUTH,0);
   if(provider==null||!PEER.equals(provider.packageName))return "{\"available\":false}";
   PackageInfo p=pm.getPackageInfo(PEER,Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
   Signature[] signatures=Build.VERSION.SDK_INT>=28?p.signingInfo.getApkContentsSigners():p.signatures;
   if(signatures==null||signatures.length!=1)throw new SecurityException();
   StringBuilder hash=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray()))hash.append(String.format(Locale.ROOT,"%02x",b&255));
   if(!PIN.equals(hash.toString()))throw new SecurityException();
   JSONArray rows=new JSONArray();
   try(Cursor cur=c.getContentResolver().query(Uri.parse("content://"+AUTH+"/profiles/v1"),null,null,null,null)){
    if(cur==null)throw new IllegalStateException();
    while(cur.moveToNext()){
     if(rows.length()>=500)throw new IllegalStateException();
     rows.put(new JSONObject().put("id",cur.getString(cur.getColumnIndexOrThrow("source_id"))).put("name",cur.getString(cur.getColumnIndexOrThrow("name"))).put("reg",cur.getString(cur.getColumnIndexOrThrow("registration"))).put("kind",cur.getString(cur.getColumnIndexOrThrow("kind"))).put("odo",cur.getLong(cur.getColumnIndexOrThrow("odometer"))));
    }
   }
   return new JSONObject().put("available",true).put("profiles",rows).toString();
  }catch(Exception e){return "{\"available\":false}";}
 }
}
