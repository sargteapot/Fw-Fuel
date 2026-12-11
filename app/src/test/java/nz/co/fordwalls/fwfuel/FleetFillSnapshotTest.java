package nz.co.fordwalls.fwfuel;
import org.junit.Test;
import static org.junit.Assert.*;
public class FleetFillSnapshotTest {
 @Test public void historicalDiscountAndUnknown()throws Exception{
  String raw="{\"version\":1,\"vehicles\":[{\"id\":\"a\"}],\"entries\":[{\"id\":\"old\",\"vehicleId\":\"a\",\"date\":\"2026-01-01T00:00:00Z\",\"kind\":\"Diesel\",\"litres\":50,\"gross\":100,\"discountCpl\":4,\"odo\":500,\"hubo\":100},{\"id\":\"ad\",\"vehicleId\":\"a\",\"date\":\"2026-01-01T00:00:00Z\",\"kind\":\"AdBlue\",\"litres\":5}]}";
  var rows=FleetFillSnapshot.read(raw);assertEquals(2,rows.size());assertEquals(9800L,rows.get(0)[8]);assertEquals(500L,rows.get(0)[3]);assertEquals(100L,rows.get(0)[4]);assertEquals(-1L,rows.get(1)[8]);assertEquals(-1L,rows.get(1)[3]);assertEquals("AdBlue",rows.get(1)[6]);
 }
}
