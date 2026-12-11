package nz.co.fordwalls.fwfuel;

import org.json.*;
import java.time.Instant;
import java.util.*;

/** Minimal local profile projection. Never exports fill records, GPS or notes. */
final class FleetProfileSnapshot {
    record Profile(String id,String name,String reg,String fleet,String meter,long reading,long odometer,long hubodometer){}
    static List<Profile> read(String raw)throws JSONException{
        if(raw==null||raw.isEmpty())return Collections.emptyList();
        if(raw.length()>10000000)throw new JSONException("Invalid profile data");
        JSONObject data=new JSONObject(raw);
        if(data.getInt("version")!=1)throw new JSONException("Unknown Fuel schema");
        JSONArray vehicles=data.getJSONArray("vehicles"),entries=data.getJSONArray("entries");
        if(vehicles.length()>500||entries.length()>100000)throw new JSONException("Too many records");
        Map<String,JSONObject> byId=new LinkedHashMap<>();
        Map<String,String> meters=new HashMap<>();
        for(int i=0;i<vehicles.length();i++){
            JSONObject v=vehicles.getJSONObject(i);String id=bounded(v,"id",100);
            String name=bounded(v,"name",100);
            if(id.isEmpty()||name.trim().isEmpty()||byId.put(id,v)!=null)throw new JSONException("Invalid vehicle");
            String mode=v.optString("meterMode","odo");
            meters.put(id,mode.equals("hubo")||(mode.equals("both")&&v.optString("distanceSource").equals("hubo"))?"hubo":"odo");
        }
        Map<String,Instant> dates=new HashMap<>();Map<String,Long> readings=new HashMap<>();Map<String,String> ids=new HashMap<>();
        for(int i=0;i<entries.length();i++){
            JSONObject e=entries.getJSONObject(i);String vehicle=e.optString("vehicleId");if(!meters.containsKey(vehicle))continue;
            for(String meter:new String[]{"odo","hubo"}){
            if(e.isNull(meter))continue;
            String key=vehicle+":"+meter;
            Object value=e.opt(meter);if(!(value instanceof Number))continue;
            double n=((Number)value).doubleValue();if(!Double.isFinite(n)||n<0||n>100000000)continue;
            Instant date;try{date=Instant.parse(e.getString("date"));}catch(Exception ex){continue;}
            String id=e.optString("id");Instant last=dates.get(key);
            if(last==null||date.isAfter(last)||(date.equals(last)&&id.compareTo(ids.get(key))>0)){
                dates.put(key,date);ids.put(key,id);readings.put(key,Math.round(n));
            }
        }
        }
        List<Profile> out=new ArrayList<>();
        for(Map.Entry<String,JSONObject> entry:byId.entrySet()){
            String id=entry.getKey();JSONObject v=entry.getValue();
            out.add(new Profile(id,bounded(v,"name",100),bounded(v,"reg",30),bounded(v,"fleet",30),meters.get(id),readings.getOrDefault(id+":"+meters.get(id),-1L),readings.getOrDefault(id+":odo",-1L),readings.getOrDefault(id+":hubo",-1L)));
        }return out;
    }
    private static String bounded(JSONObject j,String k,int max)throws JSONException{
        String s=j.optString(k,"");if(s.length()>max)throw new JSONException("Field too long");return s;
    }
}
