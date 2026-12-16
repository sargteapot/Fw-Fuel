package nz.co.fordwalls.fwfuel;
import android.content.*;
import android.content.pm.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import java.security.MessageDigest;
import java.util.*;

public final class SpendFuelProvider extends ContentProvider {
    static final String PEER="nz.co.fordwalls.fwspend", PIN="c094cc070cd8222a63366e04a79a9ab441224213f7f82cf0b6a6451639276a27";
    static final Uri VEHICLES=Uri.parse("content://nz.co.fordwalls.fwfuel.spend/vehicles/v1"), FILLS=Uri.parse("content://nz.co.fordwalls.fwfuel.spend/fills/v1");
    @Override public boolean onCreate(){return true;}
    void authorise(){
        try{
            if(!PEER.equals(getCallingPackage()))throw new SecurityException();
            PackageInfo p=getContext().getPackageManager().getPackageInfo(PEER,Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
            if(p.applicationInfo==null||p.applicationInfo.uid!=Binder.getCallingUid())throw new SecurityException();
            Signature[] s=Build.VERSION.SDK_INT>=28?(p.signingInfo==null?null:p.signingInfo.getApkContentsSigners()):p.signatures;
            if(s==null||s.length!=1)throw new SecurityException();
            StringBuilder h=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(s[0].toByteArray()))h.append(String.format(Locale.ROOT,"%02x",x&255));
            if(!PIN.equals(h.toString()))throw new SecurityException();
        }catch(Exception e){throw new SecurityException("Only permanently signed FW Spend can read this endpoint");}
    }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
        authorise();if(projection!=null||selection!=null||sort!=null)throw new IllegalArgumentException("Unsupported query");
        String raw=getContext().getSharedPreferences("fuel",Context.MODE_PRIVATE).getString("data","");
        try{
            if(VEHICLES.equals(uri)&&args==null){
                MatrixCursor c=new MatrixCursor(new String[]{"vehicle_id","name","registration","fleet"});
                for(FleetProfileSnapshot.Profile v:FleetProfileSnapshot.read(raw))c.addRow(new Object[]{v.id(),v.name(),v.reg(),v.fleet()});return c;
            }
            if(FILLS.equals(uri)&&args!=null&&args.length>0&&args.length<=500){
                Set<String> selected=new HashSet<>();for(String id:args){if(id==null||id.isEmpty()||id.length()>100||!selected.add(id))throw new IllegalArgumentException("Invalid vehicle selection");}
                MatrixCursor c=new MatrixCursor(new String[]{"source_id","vehicle_id","time","paid_cents","kind","ml","station","actual_override"});
                for(Object[] row:FleetFillSnapshot.read(raw))if(selected.contains((String)row[1]))c.addRow(new Object[]{row[0],row[1],row[2],row[8],row[6],row[5],row[13],row[11]});return c;
            }
            throw new IllegalArgumentException("Unsupported endpoint");
        }catch(org.json.JSONException e){throw new IllegalStateException("Fuel data unavailable");}
    }
    @Override public String getType(Uri uri){authorise();if(VEHICLES.equals(uri)||FILLS.equals(uri))return "vnd.android.cursor.dir/vnd.fw.spend-fuel";throw new IllegalArgumentException();}
    @Override public Uri insert(Uri uri,ContentValues v){throw new SecurityException("Read only");}
    @Override public int update(Uri uri,ContentValues v,String w,String[] a){throw new SecurityException("Read only");}
    @Override public int delete(Uri uri,String w,String[] a){throw new SecurityException("Read only");}
}
