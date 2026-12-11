package nz.co.fordwalls.fwfuel;

import android.content.*;
import android.content.pm.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import java.security.MessageDigest;

/** Read-only inter-app endpoint; distinct release keys are authenticated at runtime. */
public final class FleetProfilesProvider extends ContentProvider {
    private static final String PEER="nz.co.fordwalls.fwfleet", PIN="26ec57942a7cf4abfb53cb2893582e9c5dfefb8ade426fb489577c5fc7d45f48";
    private static final Uri ENDPOINT=Uri.parse("content://nz.co.fordwalls.fwfuel.fleet/profiles/v1");
    private static final Uri FILLS=Uri.parse("content://nz.co.fordwalls.fwfuel.fleet/fills/v1");
    private static final Uri V2=Uri.parse("content://nz.co.fordwalls.fwfuel.fleet/profiles/v2");
    private static final String[] V2_COLUMNS={"source_id","name","registration","fleet","meter","odometer","hubodometer"};
    private static final String[] COLUMNS={"source_id","name","registration","fleet","meter","reading"};
    @Override public boolean onCreate(){return true;}
    private void authorise(){
        try{
            if(!PEER.equals(getCallingPackage()))throw new SecurityException();
            PackageManager pm=getContext().getPackageManager();
            PackageInfo p=pm.getPackageInfo(PEER,Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
            if(p.applicationInfo==null||p.applicationInfo.uid!=Binder.getCallingUid())throw new SecurityException();
            Signature[] s=Build.VERSION.SDK_INT>=28?p.signingInfo.getApkContentsSigners():p.signatures;
            if(s==null||s.length!=1)throw new SecurityException();
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(s[0].toByteArray());StringBuilder hex=new StringBuilder();
            for(byte b:hash)hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(!PIN.equals(hex.toString()))throw new SecurityException();
        }catch(Exception e){throw new SecurityException("Only permanently signed FW Fleet may read profiles");}
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        authorise();if(FILLS.equals(uri)){if(projection!=null||selection!=null||args!=null||sort!=null)throw new IllegalArgumentException("Unsupported fill query");try{MatrixCursor rows=new MatrixCursor(FleetFillSnapshot.COLUMNS);for(Object[] row:FleetFillSnapshot.read(getContext().getSharedPreferences("fuel",Context.MODE_PRIVATE).getString("data","")))rows.addRow(row);return rows;}catch(org.json.JSONException e){throw new IllegalStateException("Fuel history unavailable");}}
        boolean v2=V2.equals(uri);if((!v2&&!ENDPOINT.equals(uri))||projection!=null||selection!=null||args!=null||sort!=null)throw new IllegalArgumentException("Unsupported profile query");
        try{
            MatrixCursor cursor=new MatrixCursor(v2?V2_COLUMNS:COLUMNS);
            for(FleetProfileSnapshot.Profile p:FleetProfileSnapshot.read(getContext().getSharedPreferences("fuel",Context.MODE_PRIVATE).getString("data","")))
                cursor.addRow(v2?new Object[]{p.id(),p.name(),p.reg(),p.fleet(),p.meter(),p.odometer(),p.hubodometer()}:new Object[]{p.id(),p.name(),p.reg(),p.fleet(),p.meter(),p.reading()});
            return cursor;
        }catch(org.json.JSONException e){throw new IllegalStateException("Fuel profiles unavailable");}
    }
    @Override public String getType(Uri uri){authorise();if(FILLS.equals(uri))return "vnd.android.cursor.dir/vnd.fw.fuel-fill";if(!ENDPOINT.equals(uri)&&!V2.equals(uri))throw new IllegalArgumentException();return "vnd.android.cursor.dir/vnd.fw.vehicle-profile";}
    @Override public Uri insert(Uri uri,ContentValues values){throw new SecurityException("Read only");}
    @Override public int update(Uri uri,ContentValues values,String where,String[] args){throw new SecurityException("Read only");}
    @Override public int delete(Uri uri,String where,String[] args){throw new SecurityException("Read only");}
}
