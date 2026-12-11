package nz.co.fordwalls.fwfuel;
import org.junit.Test;
import static org.junit.Assert.*;
public class FleetProfileSnapshotTest {
 @Test public void separateMetersAndLatestReading()throws Exception{
  String raw="{\"version\":1,\"vehicles\":[{\"id\":\"a\",\"name\":\"Truck\",\"reg\":\"TEST\",\"meterMode\":\"both\",\"distanceSource\":\"hubo\"},{\"id\":\"b\",\"name\":\"Car\"}],\"entries\":[{\"vehicleId\":\"a\",\"id\":\"old\",\"date\":\"2026-01-01T00:00:00Z\",\"odo\":500,\"hubo\":100},{\"vehicleId\":\"a\",\"id\":\"new\",\"date\":\"2026-02-01T00:00:00Z\",\"odo\":600,\"hubo\":120}]}";
  var rows=FleetProfileSnapshot.read(raw);assertEquals(2,rows.size());assertEquals("hubo",rows.get(0).meter());assertEquals(120,rows.get(0).reading());assertEquals(600,rows.get(0).odometer());assertEquals(120,rows.get(0).hubodometer());assertEquals(-1,rows.get(1).odometer());assertEquals(-1,rows.get(1).reading());
 }
}
