package nz.co.fordwalls.fwfuel;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.json.*;

/** XLSX reporting without external dependencies, formulas, macros or network access. */
final class ReportWorkbook {
 record Sheet(String name,List<String> columns,List<List<Object>> rows){}
 record Report(List<Sheet> sheets,JSONObject checkpoint,int count){}
 static String hash(String text)throws Exception{
  byte[] bytes=MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
  StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();
 }
 static List<String> keys(JSONObject o){List<String> out=new ArrayList<>();o.keys().forEachRemaining(out::add);Collections.sort(out);return out;}
 static Report prepare(String app,LinkedHashMap<String,JSONArray> tables,JSONObject prior,String mode,boolean chat,String now)throws Exception{
  if(!Arrays.asList("all","new","changed").contains(mode))throw new IOException("Invalid scope");
  JSONObject checkpoint=new JSONObject(prior.toString());List<Sheet> sheets=new ArrayList<>();int count=0;
  List<List<Object>> info=new ArrayList<>();
  info.add(Arrays.asList("App",app));info.add(Arrays.asList("Exported UTC",now));info.add(Arrays.asList("Scope",mode.equals("all")?"All records":mode.equals("new")?"New entries":"New and edited entries"));
  info.add(Arrays.asList("Reference","All vehicle profiles included on every export. Match records by stable ID and source; imported Fuel records may also appear in Fleet."));
  info.add(Arrays.asList("Missing amounts","Blank is unknown, not zero. ISO dates are text. Currency amounts are NZD."));
  info.add(Arrays.asList("Deletions","Not reported; do not treat missing records as deleted."));
  info.add(Arrays.asList("Privacy",chat?"GPS, station, location, notes, work descriptions and workshop omitted":"Recorded locations and notes may be included; unencrypted report."));
  sheets.add(new Sheet("Export info",Arrays.asList("Field","Value"),info));
  for(var entry:tables.entrySet()){
   String name=entry.getKey();JSONArray input=entry.getValue();if(input.length()>100000)throw new IOException("Too many records");
   JSONObject old=prior.optJSONObject(name);if(old==null)old=new JSONObject();
   JSONObject next=checkpoint.optJSONObject(name);if(next==null){next=new JSONObject();checkpoint.put(name,next);}
   List<JSONObject> included=new ArrayList<>();List<String> status=new ArrayList<>();TreeSet<String> cols=new TreeSet<>();Set<String> seen=new HashSet<>();
   for(int i=0;i<input.length();i++){
    JSONObject raw=input.getJSONObject(i),row=new JSONObject();
    for(String k:keys(raw)){if(chat&&Arrays.asList("gps","gpsAccuracy","station","location","notes","workshop","description","source_fingerprint").contains(k))continue;row.put(k,raw.get(k));}
    String id=raw.optString("id","");if(id.isEmpty()&&name.equals("Saved stops"))id=hash(raw.optString("gps")+"|"+raw.optString("station")+"|"+raw.optString("location"));
    if(id.isEmpty())throw new IOException("Missing ID: "+name);if(!seen.add(id)){if(name.equals("Saved stops"))continue;throw new IOException("Duplicate ID: "+name);}
    row.put("id",id);String digest=hash(row.toString());boolean known=old.has(id),changed=known&&!digest.equals(old.optString(id)),reference=name.equals("Vehicles");
    if(reference||mode.equals("all")||!known||mode.equals("changed")&&changed){
     included.add(row);status.add(!known?"new":changed?"edited":reference?"reference":"existing");cols.addAll(keys(row));next.put(id,digest);if(!reference)count++;
    }
   }
   cols.remove("id");List<String> headers=new ArrayList<>(Arrays.asList("id","export_status"));headers.addAll(cols);
   List<List<Object>> rows=new ArrayList<>();for(int i=0;i<included.size();i++){JSONObject r=included.get(i);List<Object> cells=new ArrayList<>();cells.add(r.getString("id"));cells.add(status.get(i));for(String k:cols){Object v=r.opt(k);cells.add(v==null||v==JSONObject.NULL?null:v instanceof JSONObject||v instanceof JSONArray?v.toString():v);}rows.add(cells);}
   sheets.add(new Sheet(name,headers,rows));info.add(Arrays.asList(name+" exported",rows.size()));
  }return new Report(sheets,checkpoint,count);
 }
 private static String esc(String s){StringBuilder b=new StringBuilder();for(int i=0;i<s.length();){int c=s.codePointAt(i);i+=Character.charCount(c);switch(c){case 38:b.append("&amp;");break;case 60:b.append("&lt;");break;case 62:b.append("&gt;");break;case 34:b.append("&quot;");break;case 39:b.append("&apos;");break;default:if(c==9||c==10||c==13||c>=32&&c<=0xD7FF||c>=0xE000&&c<=0xFFFD||c>=0x10000&&c<=0x10FFFF)b.appendCodePoint(c);}}return b.toString();}
 private static String col(int i){StringBuilder b=new StringBuilder();for(int n=i+1;n>0;n=(n-1)/26)b.append((char)('A'+(n-1)%26));return b.reverse().toString();}
 private static final String NS="http://schemas.openxmlformats.org/spreadsheetml/2006/main",R="http://schemas.openxmlformats.org/officeDocument/2006/relationships",P="http://schemas.openxmlformats.org/package/2006/relationships",T="http://schemas.openxmlformats.org/package/2006/content-types";
 private static void put(ZipOutputStream z,String path,String s)throws IOException{z.putNextEntry(new ZipEntry(path));z.write(s.getBytes(StandardCharsets.UTF_8));z.closeEntry();}
 static void write(Report report,OutputStream target)throws IOException{
  try(ZipOutputStream z=new ZipOutputStream(target)){
   StringBuilder types=new StringBuilder("<Types xmlns=\""+T+"\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
   StringBuilder book=new StringBuilder("<workbook xmlns=\""+NS+"\" xmlns:r=\""+R+"\"><bookViews><workbookView/></bookViews><sheets>"),rels=new StringBuilder("<Relationships xmlns=\""+P+"\">");
   int n=0;for(Sheet sheet:report.sheets()){
    n++;types.append("<Override PartName=\"/xl/worksheets/sheet"+n+".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
    book.append("<sheet name=\""+esc(sheet.name())+"\" sheetId=\""+n+"\" r:id=\"rId"+n+"\"/>");rels.append("<Relationship Id=\"rId"+n+"\" Type=\""+R+"/worksheet\" Target=\"worksheets/sheet"+n+".xml\"/>");
    z.putNextEntry(new ZipEntry("xl/worksheets/sheet"+n+".xml"));Writer w=new BufferedWriter(new OutputStreamWriter(z,StandardCharsets.UTF_8));
    w.write("<worksheet xmlns=\""+NS+"\"><sheetViews><sheetView workbookViewId=\"0\"><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews><cols><col min=\"1\" max=\""+sheet.columns().size()+"\" width=\"23\" customWidth=\"1\"/></cols><sheetData>");
    writeRow(w,1,new ArrayList<Object>(sheet.columns()),true);int row=1;for(List<Object> cells:sheet.rows())writeRow(w,++row,cells,false);
    w.write("</sheetData><autoFilter ref=\"A1:"+col(sheet.columns().size()-1)+row+"\"/></worksheet>");w.flush();z.closeEntry();
   }
   rels.append("<Relationship Id=\"rIdStyles\" Type=\""+R+"/styles\" Target=\"styles.xml\"/></Relationships>");
   put(z,"[Content_Types].xml",types.append("</Types>").toString());put(z,"_rels/.rels","<Relationships xmlns=\""+P+"\"><Relationship Id=\"rId1\" Type=\""+R+"/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");put(z,"xl/workbook.xml",book.append("</sheets></workbook>").toString());put(z,"xl/_rels/workbook.xml.rels",rels.toString());
   put(z,"xl/styles.xml","<styleSheet xmlns=\""+NS+"\"><fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><color rgb=\"FFFFFFFF\"/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts><fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF183451\"/><bgColor indexed=\"64\"/></patternFill></fill></fills><borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/><xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/></cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>");
  }
 }
 private static void writeRow(Writer w,int row,List<Object> cells,boolean header)throws IOException{
  w.write("<row r=\""+row+"\">");for(int i=0;i<cells.size();i++){Object v=cells.get(i);if(v==null)continue;String c="<c r=\""+col(i)+row+"\""+(header?" s=\"1\"":"");
   if(v instanceof Number&&Double.isFinite(((Number)v).doubleValue()))w.write(c+"><v>"+v+"</v></c>");
   else if(v instanceof Boolean)w.write(c+" t=\"b\"><v>"+((Boolean)v?"1":"0")+"</v></c>");
   else{String s=String.valueOf(v);if(s.length()>32767)s=s.substring(0,32767);w.write(c+" t=\"inlineStr\"><is><t xml:space=\"preserve\">"+esc(s)+"</t></is></c>");}
  }w.write("</row>");
 }
}
