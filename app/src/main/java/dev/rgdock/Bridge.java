package dev.rgdock;

import android.content.Context;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

final class Bridge {
    private final String token;
    Bridge(Context context) {
        var prefs=context.getSharedPreferences("session",0);
        String saved=prefs.getString("token",null);
        if(saved==null){byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format("%02x",b&255));saved=s.toString();prefs.edit().putString("token",saved).commit();}
        token=saved;
    }
    JSONObject request(JSONObject input) throws Exception {
        input.put("token",token);
        try(Socket s=new Socket()) {
            s.connect(new InetSocketAddress("127.0.0.1",HelperMain.PORT),1000);s.setSoTimeout(10000);
            s.getOutputStream().write((input+"\n").getBytes(StandardCharsets.UTF_8));s.getOutputStream().flush();
            BufferedReader in=new BufferedReader(new InputStreamReader(s.getInputStream(),StandardCharsets.UTF_8));
            String line=in.readLine();if(line==null)throw new IOException("The display helper disconnected");
            JSONObject result=new JSONObject(line);
            if(!result.optBoolean("ok"))throw new IOException(result.optString("error","Display action failed"));
            return result;
        }
    }
    JSONObject request(String op) throws Exception {return request(new JSONObject().put("op",op));}
    String startCommand(Context c) {
        return "CLASSPATH="+Shell.quote(c.getApplicationInfo().sourceDir)+" nohup app_process /system/bin --nice-name=rgdock-helper dev.rgdock.HelperMain "+Shell.quote(token)
                +" > /data/local/tmp/rgdock-helper.log 2>&1 < /dev/null & sleep 1; echo RGDOCK_STARTED";
    }
}
