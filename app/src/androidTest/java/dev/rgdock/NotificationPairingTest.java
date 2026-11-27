package dev.rgdock;
import android.app.RemoteInput;
import android.content.Intent;
import android.os.Bundle;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
public class NotificationPairingTest {
    @Test public void pairingNotificationUsesDiscoveredLocalPort()throws Exception{
        var c=InstrumentationRegistry.getInstrumentation().getTargetContext();var args=InstrumentationRegistry.getArguments();
        String code=args.getString("pairCode");assertNotNull(code);
        Session s=Session.get(c);s.startService(true);
        var prefs=c.getSharedPreferences("connection",0);prefs.edit().putBoolean("paired",false).apply();
        long end=System.currentTimeMillis()+12000;
        while(System.currentTimeMillis()<end && (prefs.getInt("pairPort",0)==0 || System.currentTimeMillis()-prefs.getLong("pairPortSeen",0)>30000))Thread.sleep(100);
        assertTrue("Pairing port must be discovered from local NSD",prefs.getInt("pairPort",0)>0);
        Intent intent=new Intent(c,PairReceiver.class);Bundle results=new Bundle();results.putCharSequence("pairCode",code);
        RemoteInput.addResultsToIntent(new RemoteInput[]{new RemoteInput.Builder("pairCode").setLabel("code").build()},intent,results);
        c.sendBroadcast(intent);
        end=System.currentTimeMillis()+30000;
        while(System.currentTimeMillis()<end&&!prefs.getBoolean("paired",false))Thread.sleep(100);
        assertTrue(s.message,prefs.getBoolean("paired",false));
    }
}
