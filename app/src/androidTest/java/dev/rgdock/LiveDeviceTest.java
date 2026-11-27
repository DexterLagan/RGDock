package dev.rgdock;

import android.os.ParcelFileDescriptor;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.json.JSONObject;
import java.io.*;
import static org.junit.Assert.*;

/** Explicit hardware acceptance harness. Only runs when invoked manually with local pairing arguments. */
public class LiveDeviceTest {
    private String shell(String command)throws Exception{
        try(ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
            InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(fd)) {return new String(in.readAllBytes()).trim();}
    }
    @Test public void embeddedConnectionAndIndependentRecovery()throws Exception{
        var c=InstrumentationRegistry.getInstrumentation().getTargetContext();var args=InstrumentationRegistry.getArguments();
        Session s=Session.get(c);
        String port=args.getString("connectPort");assertNotNull("Provide -e connectPort",port);
        if(args.containsKey("pairCode"))s.pair(Integer.parseInt(args.getString("pairPort")),args.getString("pairCode"));
        s.connect(Integer.parseInt(port));assertTrue(s.status.getBoolean("ok"));
        Bridge bridge=s.bridge;
        String baseline=SafetyPolicy.overrideFrom(shell("wm size"));
        JSONObject preview=bridge.request(new JSONObject().put("op","preview").put("width",1280).put("height",960));
        String stockReport=shell("wm size");
        assertEquals("1280x960",SafetyPolicy.effectiveFrom(stockReport));
        assertEquals("Firmware canonicalizes a physical-size override as reset","reset",SafetyPolicy.overrideFrom(stockReport));
        Thread.sleep(5600);
        assertEquals("Unconfirmed stock-size preview must restore baseline",baseline,SafetyPolicy.overrideFrom(shell("wm size")));
        preview=bridge.request(new JSONObject().put("op","preview").put("width",1280).put("height",720));
        assertEquals("1280x720",SafetyPolicy.overrideFrom(shell("wm size")));
        Thread.sleep(5600);
        assertEquals("Unconfirmed preview must restore baseline",baseline,SafetyPolicy.overrideFrom(shell("wm size")));
        preview=bridge.request(new JSONObject().put("op","preview").put("width",1920).put("height",1080));
        bridge.request(new JSONObject().put("op","keep").put("id",preview.getString("previewId")));
        Thread.sleep(5300);assertEquals("Kept preview must persist","1920x1080",SafetyPolicy.overrideFrom(shell("wm size")));
        JSONObject restore=new JSONObject().put("op","preview");
        if(baseline.equals("reset"))restore.put("reset",true);else {String[] wh=baseline.split("x");restore.put("width",Integer.parseInt(wh[0])).put("height",Integer.parseInt(wh[1]));}
        preview=bridge.request(restore);bridge.request(new JSONObject().put("op","keep").put("id",preview.getString("previewId")));
        preview=bridge.request(new JSONObject().put("op","preview").put("width",1280).put("height",720));
        int helperPid=preview.getInt("pid");assertTrue(helperPid>1);shell("kill -9 "+helperPid);
        Thread.sleep(6500);
        assertEquals("Separate watchdog must recover after SIGKILL of primary helper",baseline,SafetyPolicy.overrideFrom(shell("wm size")));
        s.connect(Integer.parseInt(port));assertEquals(baseline,SafetyPolicy.overrideFrom(s.status.getString("size")));
    }
}
