package dev.rgdock;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import java.util.concurrent.*;

public final class DockService extends Service {
    private static final String CHANNEL="display_session";
    static final int ID=477;
    private ScheduledExecutorService heartbeat;
    private Discovery discovery;
    private boolean setup;
    private PowerManager.WakeLock wake;
    @Override public void onCreate(){
        super.onCreate();getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL,"Display controls",NotificationManager.IMPORTANCE_LOW));
        wake=getSystemService(PowerManager.class).newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK,"RGDock:external-display");wake.setReferenceCounted(false);
        discovery=new Discovery(this);discovery.start();
        heartbeat=Executors.newSingleThreadScheduledExecutor();
        heartbeat.scheduleWithFixedDelay(()->{
            try{
                Session s=Session.get(this);s.status=s.bridge.request("heartbeat");
                boolean off=!s.status.optString("screen","on").equals("on");
                if(off&&!wake.isHeld())wake.acquire(35000);else if(off)wake.acquire(35000);else if(wake.isHeld())wake.release();
            }catch(Exception e){Session.get(this).status=null;if(wake.isHeld())wake.release();}
        },1,5,TimeUnit.SECONDS);
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?"ready":intent.getAction();
        setup="setup".equals(action);
        startForeground(ID,notification(setup?"Pair with this handheld":"Display controls ready"));
        if("restore".equals(action))Session.get(this).jobs.execute(()->{try{Session.get(this).call(new org.json.JSONObject().put("op","screen").put("mode","on"));}catch(Exception ignored){}});
        if("stop".equals(action))Session.get(this).jobs.execute(()->{try{Session.get(this).bridge.request("shutdown");}catch(Exception ignored){}Session.get(this).status=null;stopSelf();});
        return START_NOT_STICKY;
    }
    private PendingIntent action(String a){return PendingIntent.getService(this,a.hashCode(),new Intent(this,DockService.class).setAction(a),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
    Notification notification(String text){
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle("RG Dock").setContentText(text).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true);
        if(setup){
            Intent pair=new Intent(this,PairReceiver.class);
            PendingIntent pi=PendingIntent.getBroadcast(this,14,pair,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
            RemoteInput input=new RemoteInput.Builder("pairCode").setLabel("6-digit pairing code").build();
            b.addAction(new Notification.Action.Builder(null,"Enter pairing code",pi).addRemoteInput(input).setAllowGeneratedReplies(false).build());
        }else{
            b.addAction(new Notification.Action.Builder(null,"Screen on",action("restore")).build());
            b.addAction(new Notification.Action.Builder(null,"Disconnect",action("stop")).build());
        }
        return b.build();
    }
    @Override public void onDestroy(){
        if(discovery!=null)discovery.stop();if(heartbeat!=null)heartbeat.shutdownNow();if(wake!=null&&wake.isHeld())wake.release();
        // Helper's 30-second lease restores the panel if this process disappears.
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
