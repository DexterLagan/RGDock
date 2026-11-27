package dev.rgdock;
import org.junit.Test;
import static org.junit.Assert.*;
public class SafetyPolicyTest {
    @Test public void acceptsSupportedCanvasRangeIncluding4k(){for(int[] size:new int[][]{{1280,960},{1920,1200},{3840,2160},{2160,3840},{2560,1440},{2560,1600},{3200,1800},{1600,900}})SafetyPolicy.validate(size[0],size[1]);}
    @Test public void rejectsOversizedAndMalformedCanvas(){for(int[] size:new int[][]{{0,0},{-1,960},{4000,2160},{3840,3840},{480,3840},{1920,479}}){try{SafetyPolicy.validate(size[0],size[1]);fail("Accepted invalid size");}catch(IllegalArgumentException expected){}}}
    @Test public void restoresOriginalOverrideRatherThanAssumingStock(){String s="Physical size: 1280x960\nOverride size: 1920x1200";assertEquals("1920x1200",SafetyPolicy.overrideFrom(s));assertEquals("1920x1200",SafetyPolicy.effectiveFrom(s));assertEquals("reset",SafetyPolicy.overrideFrom("Physical size: 1280x960"));}
    @Test public void acceptsPhysicalSizeWhenFirmwareCollapsesMatchingOverride(){String physical="Physical size: 1280x960";assertTrue(SafetyPolicy.applied("1280x960",physical));assertTrue(SafetyPolicy.applied("reset",physical));assertFalse(SafetyPolicy.applied("1920x1200",physical));assertFalse(SafetyPolicy.applied("reset",physical+"\nOverride size: 1280x960"));}
    @Test public void deadlineIsExclusiveForConfirmation(){assertFalse(SafetyPolicy.expired(4999,5000));assertTrue(SafetyPolicy.expired(5000,5000));assertTrue(SafetyPolicy.expired(5001,5000));}
    @Test public void rejectsStoredCommandInjection(){for(String v:new String[]{"1280x960; reboot","reset && id","../reset",""}){try{SafetyPolicy.validateOverride(v);fail();}catch(IllegalArgumentException expected){}}}
}
