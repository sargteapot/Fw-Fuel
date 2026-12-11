package nz.co.fordwalls.fwfuel;
import org.json.*;
import java.math.*;
import java.time.Instant;
import java.util.*;
/** Bounded, local fill projection. No GPS, free-text notes or write capability. */
final class FleetFillSnapshot {
 static final String[] COLUMNS={"source_id","vehicle_id","time","odometer","hubodometer","ml","kind","gross_cents","paid_cents","discount_rate","saving_cents","actual_override","card_name","station","location","pump","tank_status"};
 static final Set<String> KINDS=new HashSet<>(Arrays.asList("91","95","98","Diesel","Premium diesel","LPG","E10","Other petrol","AdBlue","Other fluid"));
 static String str(JSONObject j,String k,int max)throws JSONException{String s=j.optString(k,"");if(s.length()>max)throw new JSONException("Field too long");return s;}
 static BigDecimal num(JSONObject j,String k)throws JSONException{
  if(j.isNull(k))return null;Object v=j.get(k);if(!(v instanceof Number))throw new JSONException("Invalid number");
  try{BigDecimal n=new BigDecimal(v.toString());if(n.signum()<0)throw new IllegalArgumentException();return n;}catch(Exception e){throw new JSONException("Invalid number");}
 }
 static long scaled(BigDecimal x,int scale,long max)throws JSONException{
  if(x==null)return -1;
  try{long n=x.movePointRight(scale).setScale(0,RoundingMode.HALF_UP).longValueExact();if(n<0||n>max)throw new IllegalArgumentException();return n;}catch(Exception e){throw new JSONException("Number out of range");}
 }
 static List<Object[]> read(String raw)throws JSONException{
  if(raw==null||raw.isEmpty())return Collections.emptyList();
  if(raw.length()>10000000)throw new JSONException("Too much data");
  JSONObject data=new JSONObject(raw);if(data.getInt("version")!=1)throw new JSONException("Unknown schema");
  JSONArray vehicles=data.getJSONArray("vehicles"),entries=data.getJSONArray("entries");if(vehicles.length()>500||entries.length()>100000)throw new JSONException("Too many records");
  Set<String> owners=new HashSet<>(),ids=new HashSet<>();
  for(int i=0;i<vehicles.length();i++){String id=str(vehicles.getJSONObject(i),"id",100);if(id.isEmpty()||!owners.add(id))throw new JSONException("Invalid vehicle");}
  List<Object[]> out=new ArrayList<>();
  for(int i=0;i<entries.length();i++){
   JSONObject e=entries.getJSONObject(i);String id=str(e,"id",100),owner=str(e,"vehicleId",100),kind=str(e,"kind",40);
   if(id.isEmpty()||!ids.add(id)||!owners.contains(owner)||!KINDS.contains(kind))throw new JSONException("Invalid fill identity");
   long time;try{time=Instant.parse(e.getString("date")).toEpochMilli();}catch(Exception ex){throw new JSONException("Invalid fill date");}
   if(time<0)throw new JSONException("Invalid fill date");
   BigDecimal litres=num(e,"litres"),price=num(e,"price"),gross=num(e,"gross"),actual=num(e,"cost"),discount=num(e,"discountCpl");
   if(discount==null)discount=BigDecimal.ZERO;
   long ml=scaled(litres,3,10000000),rate=scaled(discount,2,100000);
   if(ml<=0||rate<0)throw new JSONException("Invalid fill quantity");
   long before=scaled(gross!=null?gross:price!=null?price.multiply(litres):null,2,100000000);
   long saving=scaled(litres.multiply(discount).movePointLeft(2),2,100000000);
   if(before>=0&&saving>before)throw new JSONException("Invalid discount");
   long paid=actual!=null?scaled(actual,2,100000000):before<0?-1:before-saving;
   String full=str(e,"full",20);if(!Arrays.asList("full","partial","unknown").contains(full))full="unknown";
   out.add(new Object[]{id,owner,time,scaled(num(e,"odo"),0,100000000),scaled(num(e,"hubo"),0,100000000),ml,kind,before,paid,rate,saving,actual!=null?1:0,str(e,"cardName",80),str(e,"station",500),str(e,"location",500),str(e,"pump",40),full});
  }return out;
 }
}
