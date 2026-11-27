package dev.rgdock;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONObject;
import java.net.SocketTimeoutException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

final class Session {
    private static Session instance;
    static synchronized Session get(Context c){if(instance==null)instance=new Session(c.getApplicationContext());return instance;}
    final Context context;
    final Bridge bridge;
    final ExecutorService jobs=Executors.newSingleThreadExecutor();
    final ExecutorService pairJobs=Executors.newSingleThreadExecutor();
    volatile JSONObject status;
    volatile String message="Connect once to enable display controls.";
    volatile boolean busy;
    private final AtomicBoolean pairing=new AtomicBoolean();
    private EmbeddedAdb adb;
    private Session(Context c){context=c;bridge=new Bridge(c);}
    synchronized EmbeddedAdb adb()throws Exception{if(adb==null)adb=new EmbeddedAdb(context);return adb;}
    boolean supported(){return Build.MODEL.equalsIgnoreCase("RG477M")&&Build.VERSION.SDK_INT==34&&Build.DISPLAY.equalsIgnoreCase("V1.32");}
    void startService(boolean setup){context.startForegroundService(new Intent(context,DockService.class).setAction(setup?"setup":"ready"));}
    void pair(int port,String code)throws Exception{
        if(!pairing.compareAndSet(false,true))throw new IllegalStateException("A pairing attempt is already running. Wait up to 12 seconds, then try Connect.");
        try{
            try{adb().pairLocal(port,code);}
            catch(SocketTimeoutException timeout){
                var p=context.getSharedPreferences("connection",0);int connectPort=p.getInt("connectPort",0);long age=System.currentTimeMillis()-p.getLong("connectPortSeen",0);
                if(connectPort==0||age>120000)throw timeout;
                // Some vendor pairing daemons save the key, close their socket, but never let the client read EOF.
                // A successful authenticated connection is stronger proof of success than the stale pairing stream.
                adb().connectLocal(connectPort);
            }
            context.getSharedPreferences("connection",0).edit().putBoolean("paired",true).apply();message="Paired and verified. Return to RG Dock and connect.";
        }
        finally{pairing.set(false);}
    }
    void connect(int port)throws Exception{
        if(!supported())throw new IllegalStateException("This alpha is restricted to RG477M / Android 14 / V1.32.");
        if(pairing.get())throw new IllegalStateException("Pairing is still finishing. Wait up to 12 seconds, then try Connect again.");
        try{accept(bridge.request("status"));}
        catch(Exception ignored){
            EmbeddedAdb local=adb();local.connectLocal(port);
            try{local.startHelper(context,bridge);}
            catch(Exception first){if(local.isConnected())throw first;local.reconnectLocal(port);local.startHelper(context,bridge);}
            accept(bridge.request("status"));
        }
        message="Connected. Display controls are ready.";startService(false);
    }
    JSONObject refreshStatus()throws Exception{return accept(bridge.request("status"));}
    JSONObject heartbeat()throws Exception{return accept(bridge.request("heartbeat"));}
    JSONObject call(String op)throws Exception{return accept(bridge.request(op));}
    JSONObject call(JSONObject r)throws Exception{return accept(bridge.request(r));}
    private JSONObject accept(JSONObject next)throws Exception{
        if(!BuildConfig.HELPER_VERSION.equals(next.optString("version"))||!next.optBoolean("recoveryReady")){
            status=null;message="RG Dock was updated. Reconnect once to update the display helper.";try{bridge.request("shutdown");}catch(Exception ignored){}
            throw new IllegalStateException("The display helper is outdated. Reconnect once to update it.");
        }
        status=next;return next;
    }
}
