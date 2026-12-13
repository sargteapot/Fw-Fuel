package nz.co.fordwalls.fwfuel;
import org.junit.Test;import static org.junit.Assert.*;import java.util.*;import java.io.*;import java.util.zip.*;import org.json.*;
public class ReportWorkbookTest {
 @Test public void checkpointsAndPrivacy()throws Exception{
  LinkedHashMap<String,JSONArray> tables=new LinkedHashMap<>();tables.put("Vehicles",new JSONArray("[{\"id\":\"v\",\"name\":\"=1+1\"}]"));tables.put("Fuel and fluids",new JSONArray("[{\"id\":\"a\",\"cost\":null,\"gps\":\"secret\",\"litres\":12.5}]"));
  var all=ReportWorkbook.prepare("FW",tables,new JSONObject(),"all",true,"now");assertEquals(1,all.count());assertFalse(all.sheets().get(2).columns().contains("gps"));
  assertEquals(0,ReportWorkbook.prepare("FW",tables,all.checkpoint(),"new",true,"now").count());tables.get("Fuel and fluids").getJSONObject(0).put("litres",13);
  assertEquals(0,ReportWorkbook.prepare("FW",tables,all.checkpoint(),"new",true,"now").count());assertEquals(1,ReportWorkbook.prepare("FW",tables,all.checkpoint(),"changed",true,"now").count());assertEquals(1,ReportWorkbook.prepare("FW",tables,new JSONObject(),"new",true,"now").count());
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();ReportWorkbook.write(all,bytes);Map<String,String> zip=new HashMap<>();try(ZipInputStream z=new ZipInputStream(new ByteArrayInputStream(bytes.toByteArray()))){for(ZipEntry e;(e=z.getNextEntry())!=null;)zip.put(e.getName(),new String(z.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}
  assertTrue(zip.containsKey("[Content_Types].xml"));assertTrue(zip.get("xl/worksheets/sheet2.xml").contains("=1+1"));assertFalse(zip.get("xl/worksheets/sheet2.xml").contains("<f>"));assertTrue(zip.get("xl/worksheets/sheet3.xml").contains("<v>12.5</v>"));assertFalse(zip.get("xl/worksheets/sheet3.xml").contains("secret"));
 }
}
