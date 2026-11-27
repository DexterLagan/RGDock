package dev.rgdock;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.nsd.*;
import android.os.Handler;
import android.os.Looper;
import java.net.*;
import java.util.*;

/** Discover only this handheld's advertised ADB services. Connections always use loopback. */
final class Discovery {
    private final NsdManager nsd;
    private final SharedPreferences prefs;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ArrayDeque<NsdServiceInfo> queue=new ArrayDeque<>();
    private final ArrayList<NsdManager.DiscoveryListener> listeners=new ArrayList<>();
    private boolean resolving=false, stopped;
    Discovery(Context context){nsd=context.getSystemService(NsdManager.class);prefs=context.getSharedPreferences("connection",0);}
    void start(){discover("_adb-tls-connect._tcp.");discover("_adb-tls-pairing._tcp.");}
    private void discover(String type){
        NsdManager.DiscoveryListener listener=new NsdManager.DiscoveryListener(){
            public void onDiscoveryStarted(String t){}
            public void onDiscoveryStopped(String t){}
            public void onStartDiscoveryFailed(String t,int e){}
            public void onStopDiscoveryFailed(String t,int e){}
            public void onServiceLost(NsdServiceInfo info){}
            public void onServiceFound(NsdServiceInfo info){main.post(()->{queue.add(info);resolveNext();});}
        };
        listeners.add(listener);try{nsd.discoverServices(type,NsdManager.PROTOCOL_DNS_SD,listener);}catch(Exception ignored){}
    }
    private void resolveNext(){
        if(stopped||resolving||queue.isEmpty())return;
        resolving=true;NsdServiceInfo info=queue.remove();
        try{nsd.resolveService(info,new NsdManager.ResolveListener(){
            public void onResolveFailed(NsdServiceInfo i,int e){main.post(()->{resolving=false;resolveNext();});}
            public void onServiceResolved(NsdServiceInfo i){main.post(()->{
                try{
                    if(local(i.getHost())){
                        String key=i.getServiceType().contains("pairing")?"pairPort":"connectPort";
                        prefs.edit().putInt(key,i.getPort()).putLong(key+"Seen",System.currentTimeMillis()).apply();
                    }
                }catch(Exception ignored){}
                resolving=false;resolveNext();
            });}
        });}catch(Exception e){resolving=false;main.postDelayed(this::resolveNext,500);}
    }
    private boolean local(InetAddress address)throws Exception{
        if(address==null)return false;if(address.isLoopbackAddress())return true;
        for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces()))
            for(InetAddress a:Collections.list(n.getInetAddresses()))if(a.equals(address))return true;
        return false;
    }
    void stop(){stopped=true;for(var l:listeners)try{nsd.stopServiceDiscovery(l);}catch(Exception ignored){}listeners.clear();}
}
