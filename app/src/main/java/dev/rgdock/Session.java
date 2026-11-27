package dev.rgdock;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class Session {
    private static Session instance;
    static synchronized Session get(Context c){if(instance==null)instance=new Session(c.getApplicationContext());return instance;}
    final Context context;
    final Bridge bridge;
    final ExecutorService jobs=Executors.newSingleThreadExecutor();
    volatile JSONObject status;
    volatile String message="Connect once to enable display controls.";
    volatile boolean busy;
    private EmbeddedAdb adb;
    private Session(Context c){context=c;bridge=new Bridge(c);}
    synchronized EmbeddedAdb adb()throws Exception{if(adb==null)adb=new EmbeddedAdb(context);return adb;}
    boolean supported(){return Build.MODEL.equalsIgnoreCase("RG477M")&&Build.VERSION.SDK_INT==34&&Build.DISPLAY.equalsIgnoreCase("V1.32");}
    void startService(boolean setup){context.startForegroundService(new Intent(context,DockService.class).setAction(setup?"setup":"ready"));}
    void pair(int port,String code)throws Exception{adb().pairLocal(port,code);context.getSharedPreferences("connection",0).edit().putBoolean("paired",true).apply();message="Paired. Return to RG Dock and connect.";}
    void connect(int port)throws Exception{
        if(!supported())throw new IllegalStateException("This alpha is restricted to RG477M / Android 14 / V1.32.");
        try{status=bridge.request("status");}catch(Exception ignored){adb().connectLocal(port);adb().startHelper(context,bridge);status=bridge.request("status");}
        message="Connected. Display controls are ready.";startService(false);
    }
    JSONObject call(String op)throws Exception{status=bridge.request(op);return status;}
    JSONObject call(JSONObject r)throws Exception{status=bridge.request(r);return status;}
}
