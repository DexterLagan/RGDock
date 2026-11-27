package dev.rgdock;
import android.app.*;
import android.content.*;
import android.os.Bundle;

public final class PairReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent){
        Bundle results=RemoteInput.getResultsFromIntent(intent);if(results==null)return;
        String code=String.valueOf(results.getCharSequence("pairCode","")).trim();
        PendingResult pending=goAsync();Session s=Session.get(c);
        s.pairJobs.execute(()->{
            try{
                var p=c.getSharedPreferences("connection",0);
                int port=p.getInt("pairPort",0);long age=System.currentTimeMillis()-p.getLong("pairPortSeen",0);
                if(age>120000||port==0)throw new IllegalStateException("Pairing port not discovered. Keep the pairing-code dialog open and try again, or use manual pairing in RG Dock.");
                s.pair(port,code);
            }catch(Exception e){s.message="Pairing failed: "+e.getMessage();}
            finally{
                Notification n=new Notification.Builder(c,"display_session").setSmallIcon(R.drawable.ic_notification).setContentTitle("RG Dock setup").setContentText(s.message).setStyle(new Notification.BigTextStyle().bigText(s.message))
                        .setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)).build();
                c.getSystemService(NotificationManager.class).notify(DockService.ID,n);pending.finish();
            }
        });
    }
}
