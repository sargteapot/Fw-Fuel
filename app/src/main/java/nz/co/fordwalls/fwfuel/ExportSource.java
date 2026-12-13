package nz.co.fordwalls.fwfuel;
import org.json.*;import java.util.*;
final class ExportSource {
 static LinkedHashMap<String,JSONArray> read(String raw)throws Exception{
  JSONObject root=raw==null||raw.isEmpty()?new JSONObject():new JSONObject(raw);
  if(root.has("version")&&root.getInt("version")!=1)throw new IllegalArgumentException("Unknown Fuel schema");
  LinkedHashMap<String,JSONArray> tables=new LinkedHashMap<>();tables.put("Vehicles",array(root,"vehicles"));JSONArray fills=array(root,"entries");
  Map<String,Object[]> map=new HashMap<>();if(raw!=null&&!raw.isEmpty())for(Object[] p:FleetFillSnapshot.read(raw))map.put((String)p[0],p);
  for(int i=0;i<fills.length();i++){JSONObject row=fills.getJSONObject(i);Object[] p=map.get(row.getString("id"));if(p!=null){long gross=((Number)p[7]).longValue(),paid=((Number)p[8]).longValue();row.put("pump_total_nzd",gross<0?JSONObject.NULL:gross/100.0);row.put("paid_nzd",paid<0?JSONObject.NULL:paid/100.0);row.put("discount_saving_nzd",((Number)p[10]).longValue()/100.0);}}
  tables.put("Fuel and fluids",fills);tables.put("Fuel cards",array(root,"cards"));tables.put("Saved stops",array(root,"stops"));return tables;
 }
 private static JSONArray array(JSONObject o,String k){JSONArray a=o.optJSONArray(k);return a==null?new JSONArray():a;}
}
