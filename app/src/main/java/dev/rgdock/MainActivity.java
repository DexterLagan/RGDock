package dev.rgdock;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.util.*;

public final class MainActivity extends Activity {
    private final int BG=Color.rgb(16,21,20), CARD=Color.rgb(26,34,32), BORDER=Color.rgb(49,64,59), INK=Color.rgb(235,242,235), MUTED=Color.rgb(157,176,165), MINT=Color.rgb(172,243,200), ORANGE=Color.rgb(244,192,133);
    private Session session;
    private LinearLayout root,content;
    private TextView connectionChip,currentSize,signalText,messageText;
    private EditText widthField,heightField,connectPort,pairPort,pairCode;
    private String page="Display";
    private final Handler ui=new Handler(Looper.getMainLooper());
    private AlertDialog previewDialog;
    private Runnable countdown;
    private boolean finishingPreview, started;
    private int selectedW=1920,selectedH=1200;
    private final int[][] presets={{1280,960},{1280,720},{1600,900},{1920,1080},{1920,1200},{2560,1440},{2560,1600},{3200,1800},{3840,2160}};
    private final String[] names={"Handheld","720p","900p","1080p","1200p","1440p","1600p · 16:10","1800p","4K UHD"};

    @Override public void onCreate(Bundle state){
        super.onCreate(state);session=Session.get(this);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(state!=null)page=state.getString("page","Display");
        render();
        if(!getPreferences(0).getBoolean("introSeen",false))ui.post(()->showGuide(true));
        started=true;
    }
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        if(request==10 && grants.length>0 && grants[0]==PackageManager.PERMISSION_GRANTED) {
            session.startService(true); toast("Pairing notification ready. Open Wireless debugging to get a code.");
        }
    }
    @Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("page",page);}
    @Override public void onResume(){super.onResume();if(started)refresh(false);}
    @Override public void onDestroy(){if(countdown!=null)ui.removeCallbacks(countdown);super.onDestroy();}
    @Override public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);if(previewDialog==null)render();}
    private int d(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(d(radius));return g;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setFontFeatureSettings("kern");return t;}
    private TextView title(String s,int size){TextView t=text(s,size,INK);t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));return t;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void gap(LinearLayout parent,int size){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,d(size)));}
    private void note(LinearLayout parent,String s){TextView t=text(s,13,MUTED);t.setLineSpacing(d(3),1);parent.addView(t);}
    private Button button(String label,boolean primary,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(primary?BG:INK);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setBackground(shape(primary?MINT:Color.rgb(41,54,48),12));b.setPadding(d(16),d(8),d(16),d(8));b.setMinHeight(d(44));b.setMinimumHeight(d(44));
        b.setOnClickListener(v->action.run());return b;
    }
    private void addButton(LinearLayout p,String label,boolean primary,Runnable action){Button b=button(label,primary,action);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=d(10);p.addView(b,lp);}
    private LinearLayout card(LinearLayout parent){LinearLayout c=column();c.setPadding(d(22),d(20),d(22),d(20));GradientDrawable bg=shape(CARD,20);bg.setStroke(d(1),BORDER);c.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=d(16);parent.addView(c,lp);return c;}
    private EditText number(String hint,String value){EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);e.setHint(hint);e.setText(value);e.setTextColor(INK);e.setHintTextColor(MUTED);e.setTextSize(20);e.setPadding(d(14),d(10),d(14),d(10));e.setBackground(shape(BG,10));e.setSelectAllOnFocus(true);return e;}
    private void labeledField(LinearLayout p,String label,EditText field){p.addView(text(label,12,MUTED));gap(p,7);p.addView(field,new LinearLayout.LayoutParams(-1,-2));gap(p,10);}
    private void render(){
        root=column();root.setBackgroundColor(BG);root.setPadding(d(20),d(12),d(20),d(12));setContentView(root);
        LinearLayout header=row();TextView brand=title("RG Dock",25);header.addView(brand);TextView tag=text("  /  DISPLAY COMPANION",10,MUTED);tag.setLetterSpacing(.1f);header.addView(tag,new LinearLayout.LayoutParams(0,-2,1));
        connectionChip=text(session.status==null?"○  Setup needed":"●  Connected",12,session.status==null?ORANGE:MINT);connectionChip.setPadding(d(12),d(8),d(12),d(8));connectionChip.setBackground(shape(CARD,20));header.addView(connectionChip);root.addView(header);gap(root,20);
        LinearLayout body=row();body.setGravity(Gravity.TOP);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        TextView navProbe=text("Connection",14,INK);int navWidth=Math.max(d(146),(int)Math.ceil(navProbe.getPaint().measureText("Connection"))+d(60));
        LinearLayout nav=column();nav.setPadding(0,d(10),d(20),0);body.addView(nav,new LinearLayout.LayoutParams(navWidth,-1));
        for(String label:new String[]{"Display","Screen","Connection","About"}){
            Button n=button(label,false,()->{page=label;render();});n.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);if(page.equals(label)){n.setTextColor(MINT);n.setBackground(shape(Color.rgb(35,54,43),12));}
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=d(8);nav.addView(n,lp);
        }
        View spacer=new View(this);nav.addView(spacer,new LinearLayout.LayoutParams(1,0,1));note(nav,"RG477M\nAndroid 14 · V1.32\n\n"+BuildConfig.VERSION_NAME.replace('-', ' '));
        ScrollView scroll=new ScrollView(this);scroll.setClipToPadding(false);scroll.setFillViewport(true);body.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));content=column();content.setPadding(0,0,d(3),d(16));scroll.addView(content);
        if(!session.supported()){LinearLayout c=card(content);c.addView(title("This build is device-specific",18));note(c,"Controls are disabled. Detected "+Build.MODEL+" / Android "+Build.VERSION.RELEASE+" / "+Build.DISPLAY+". Supported: RG477M, Android 14, stock V1.32.");}
        switch(page){case "Display":displayPage();break;case "Screen":screenPage();break;case "Connection":connectionPage();break;default:aboutPage();}
    }
    private void heading(String over,String name,String detail){TextView eyebrow=text(over,11,MINT);eyebrow.setLetterSpacing(.12f);content.addView(eyebrow);gap(content,6);content.addView(title(name,30));gap(content,6);note(content,detail);gap(content,22);}
    private void displayPage(){
        heading("MAKE ROOM TO PLAY","A better view.","Match Android’s canvas to your glasses, monitor or TV.");
        LinearLayout live=card(content);LinearLayout top=row();currentSize=title(currentSizeLabel(),23);top.addView(currentSize,new LinearLayout.LayoutParams(0,-2,1));Button refresh=button("Refresh",false,()->refresh(true));top.addView(refresh);live.addView(top);gap(live,8);
        signalText=text(signals(),13,MUTED);signalText.setLineSpacing(d(3),1);live.addView(signalText);
        gap(live,10);note(live,"Rendering size and video signal are separate. A 4K canvas does not enable 4K60 unless the firmware and display support that signal.");
        LinearLayout c=card(content);c.addView(title("Choose a rendering resolution",18));gap(c,14);
        for(int line=0;line<(presets.length+2)/3;line++){
            LinearLayout options=row();
            for(int col=0;col<3;col++){
                final int i=line*3+col;
                Button b=button(names[i]+"\n"+presets[i][0]+" × "+presets[i][1],false,()->{selectedW=presets[i][0];selectedH=presets[i][1];widthField.setText(""+selectedW);heightField.setText(""+selectedH);});b.setTextSize(13);b.setContentDescription(names[i]+" rendering preset "+presets[i][0]+" by "+presets[i][1]);
                int presetHeight=d(66)+(int)(d(30)*Math.max(0,getResources().getConfiguration().fontScale-1));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,presetHeight,1);if(col<2)lp.rightMargin=d(8);options.addView(b,lp);
            }
            c.addView(options);gap(c,8);
        }
        gap(c,8);LinearLayout sizes=row();LinearLayout w=column(),h=column();widthField=number("Width",""+selectedW);heightField=number("Height",""+selectedH);labeledField(w,"WIDTH / PX",widthField);labeledField(h,"HEIGHT / PX",heightField);
        sizes.addView(w,new LinearLayout.LayoutParams(0,-2,1));TextView times=text(" × ",24,MUTED);times.setPadding(d(12),d(10),d(12),0);sizes.addView(times);sizes.addView(h,new LinearLayout.LayoutParams(0,-2,1));c.addView(sizes);
        addButton(c,"Test for 5 seconds",true,()->{
            try{selectedW=Integer.parseInt(widthField.getText().toString());selectedH=Integer.parseInt(heightField.getText().toString());SafetyPolicy.validate(selectedW,selectedH);beginPreview(false);}
            catch(Exception e){error(e.getMessage());}
        });
        addButton(c,"Test stock 1280 × 960",false,()->beginPreview(true));gap(c,12);note(c,"Every change reverts unless you choose Keep within five seconds. Kept rendering settings survive reboot and affect the handheld too.");
        LinearLayout modes=card(content);modes.addView(title("What your display reports",18));gap(modes,10);note(modes,supportedModes());
        gap(modes,10);note(modes,"This alpha changes rendering resolution, not USB-C signal timing. Only modes reported here should be considered supported; an unlisted 120 Hz mode cannot be unlocked by this app.");
    }
    private String currentSizeLabel(){
        if(session.status==null)return "Connect to read rendering size";
        try{return SafetyPolicy.effectiveFrom(session.status.getString("size")).replace("x"," × ")+"  /  Android canvas";}catch(Exception e){return "Rendering size unavailable";}
    }
    private String signals(){
        StringBuilder b=new StringBuilder();for(Display display:getSystemService(DisplayManager.class).getDisplays()){
            if(b.length()>0)b.append('\n');Display.Mode m=display.getMode();b.append(display.getDisplayId()==0?"Built-in panel":"External signal").append("  ").append(m.getPhysicalWidth()).append(" × ").append(m.getPhysicalHeight()).append(" · ").append(Math.round(m.getRefreshRate())).append(" Hz");
        }return b.toString();
    }
    private String supportedModes(){
        StringBuilder b=new StringBuilder();for(Display display:getSystemService(DisplayManager.class).getDisplays()){
            if(display.getDisplayId()==0)continue;
            b.append(display.getName()).append('\n');Set<String> seen=new LinkedHashSet<>();
            for(Display.Mode m:display.getSupportedModes())seen.add(m.getPhysicalWidth()+" × "+m.getPhysicalHeight()+" at "+Math.round(m.getRefreshRate())+" Hz");
            for(String mode:seen)b.append("• ").append(mode).append('\n');
        }
        return b.length()==0?"Connect your glasses or TV to see its physical output modes.":b.toString().trim();
    }
    private void screenPage(){
        heading("LESS LIGHT. SAME GAME.","Just the big screen.","Switch off the internal panel while your external picture keeps running.");
        LinearLayout c=card(content);c.addView(title("Internal panel",20));gap(c,8);
        String state=session.status==null?"Connect first":session.status.optString("screen","on");note(c,"Current control state: "+state);
        addButton(c,"Turn internal screen off",true,()->setScreen("power"));
        gap(c,8);note(c,"Powers down the internal panel. Touch input is unavailable while it is off.");
        addButton(c,"Darken panel · keep touch",false,()->new AlertDialog.Builder(this).setTitle("Keep touch input active?").setMessage("This alternative sets the internal display brightness to −1. Touch remains active, so accidental taps can still control your game. Some firmware may leave a faint backlight.\n\nVolume buttons or the notification restore the screen.").setPositiveButton("Try brightness −1",(a,b)->setScreen("brightness")).setNegativeButton("Cancel",null).show());
        addButton(c,"Restore internal screen",false,()->setScreen("on"));
        LinearLayout recovery=card(content);recovery.addView(title("Always a way back",18));gap(recovery,10);note(recovery,"• Press a physical volume key to restore the panel.\n• Use Screen on in the RG Dock notification.\n• Unplug the external display to restore automatically.\n• If the app stops responding, its screen-off lease expires in 30 seconds.\n\nScreen-off control requires an external display. The app keeps a display session active while the panel is off.");
        addButton(recovery,"Add Quick Settings tile",false,()->getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,ScreenTile.class),"RG Dock screen",android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_notification),getMainExecutor(),result->{}));
    }
    private void setScreen(String mode){
        requireReady(()->task("Updating internal panel…",()->session.call(new JSONObject().put("op","screen").put("mode",mode)),result->{session.startService(false);render();}));
    }
    private void connectionPage(){
        heading("ONE APP. NO SHIZUKU.","Your local connection.","Authorize RG Dock through Android’s Wireless debugging. No root or computer required.");
        LinearLayout c=card(content);
        if(session.status!=null){
            c.addView(title("Connected and ready",24));gap(c,8);
            note(c,"The local display helper is active. Android canvas: "+currentSizeLabel().replace("  /  Android canvas","")+". Resolution and screen controls are ready to use.");
            gap(c,8);TextView active=text("●  ACTIVE LOCAL SESSION",12,MINT);active.setLetterSpacing(.08f);c.addView(active);
            addButton(c,"Refresh connection status",false,()->refresh(true));
            LinearLayout manage=card(content);manage.addView(title("Manage connection",18));gap(manage,8);
            note(manage,"Pairing controls are hidden because this handheld is already connected. Disconnect only when updating, uninstalling, or troubleshooting.");
            addButton(manage,"Disconnect & restore internal screen",false,()->task("Disconnecting…",()->{try{session.bridge.request("shutdown");}catch(Exception ignored){}session.status=null;stopService(new Intent(this,DockService.class));session.message="Disconnected. Kept resolution is unchanged.";return null;},r->render()));
            return;
        }
        messageText=text(session.message,15,ORANGE);c.addView(messageText);gap(c,10);
        addButton(c,"Open setup guide",false,()->showGuide(false));
        addButton(c,"Begin pairing · show code notification",true,()->{
            if(!session.supported()){error("This alpha supports RG477M / Android 14 / V1.32 only.");return;}
            if(checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);return;}
            session.startService(true);toast("Open Developer options, then pair using the RG Dock notification.");
        });
        addButton(c,"Open Developer options",false,()->{try{startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));}catch(Exception e){startActivity(new Intent(Settings.ACTION_SETTINGS));}});
        LinearLayout manual=card(content);manual.addView(title("Manual pairing",18));gap(manual,8);note(manual,"Use split screen if Android closes its pairing-code dialog when you switch apps. Notification pairing above avoids that problem.");gap(manual,12);
        var p=getSharedPreferences("connection",0);
        pairPort=number("Pairing port",portText(p.getInt("pairPort",0)));pairCode=number("6-digit code","");pairCode.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        LinearLayout fields=row();LinearLayout left=column(),right=column();labeledField(left,"PAIRING PORT",pairPort);labeledField(right,"PAIRING CODE",pairCode);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.rightMargin=d(12);fields.addView(left,lp);fields.addView(right,new LinearLayout.LayoutParams(0,-2,1));manual.addView(fields);
        addButton(manual,"Pair this handheld",false,()->{
            String code=pairCode.getText().toString().trim();int port=parsePort(pairPort);
            if(port==0)return;task("Pairing locally…",()->{session.pair(port,code);return null;},r->{pairCode.setText("");render();});
        });
        LinearLayout connect=card(content);connect.addView(title("Start the display helper",18));gap(connect,8);note(connect,"The connection port is on the main Wireless debugging page. It is different from the pairing port and may change after reboot.");gap(connect,12);
        connectPort=number("Connection port",portText(p.getInt("connectPort",0)));labeledField(connect,"CONNECTION PORT / AUTO-DISCOVERED WHEN AVAILABLE",connectPort);
        addButton(connect,session.status==null?"Connect & enable controls":"Reconnect / check helper",true,()->{
            int port=parsePort(connectPort);if(port==0)return;
            task("Connecting to this handheld…",()->{session.connect(port);return session.status;},r->{page="Display";render();});
        });
        addButton(connect,"Refresh discovered ports",false,()->{session.startService(true);ui.postDelayed(this::render,1800);});
        addButton(connect,"Disconnect & restore internal screen",false,()->task("Disconnecting…",()->{try{session.bridge.request("shutdown");}catch(Exception ignored){}session.status=null;stopService(new Intent(this,DockService.class));session.message="Disconnected. Kept resolution is unchanged.";return null;},r->render()));
        gap(connect,10);note(connect,"RG Dock only connects to 127.0.0.1. Its private pairing key stays on this device. There are no accounts, ads, analytics or remote servers.");
    }
    private String portText(int p){return p==0?"":String.valueOf(p);}
    private int parsePort(EditText e){try{int p=Integer.parseInt(e.getText().toString());if(p<1||p>65535)throw new Exception();return p;}catch(Exception ex){error("Enter a valid port from the Wireless debugging screen.");return 0;}}
    private void aboutPage(){
        heading("BUILT FOR YOUR HANDHELD","Dock. Adjust. Play.","RG Dock · "+BuildConfig.VERSION_NAME.replace('-', ' '));
        LinearLayout c=card(content);c.addView(title("Supported configuration",19));gap(c,10);note(c,"Anbernic RG477M\nStock V1.32 firmware · Android 14\nARM64\n\nThis is a development alpha. The controls remain disabled on other devices or firmware. Validate on a charged handheld before sharing broadly.");
        LinearLayout s=card(content);s.addView(title("What the five-second preview protects",19));gap(s,10);note(s,"A separate helper process restores the previous rendering size unless you confirm Keep. Closing the app does not cancel recovery. Input is limited to 480–3840 pixels per side, at most 8.3 megapixels.\n\nNo app can guarantee recovery if the entire OS crashes or firmware ignores commands. RG Dock changes Android’s logical canvas; it does not overclock a monitor or send custom hardware timings.");
        LinearLayout p=card(content);p.addView(title("After reboot",19));gap(p,10);note(p,"Your kept rendering resolution remains saved. To use screen controls or change resolution again, enable Wireless debugging, open Connection, and connect. Pairing usually only needs to be completed once.\n\nThe display helper runs locally under your ADB authorization. It accepts only RG Dock’s fixed display operations with a private session token.");
        LinearLayout l=card(content);l.addView(title("Open-source components",19));gap(l,10);note(l,"LibADB Android 3.1.1 · Apache-2.0\nConscrypt 2.5.3 · Apache-2.0\nBouncy Castle 1.81 · MIT\nSPAKE2 native dependency · LGPL-3.0 / bundled notices\n\nSources, dependency licenses and build instructions are included with the release package.\n\nAndroid 14 display-control loading follows the approach documented by scrcpy (Apache-2.0). No Shizuku component is required.");
    }
    private void showGuide(boolean first){
        ScrollView scroll=new ScrollView(this);LinearLayout guide=column();guide.setPadding(d(24),d(8),d(24),d(16));scroll.addView(guide);
        String[][] steps={
            {"1  Enable Developer options","Open Settings → About device. Tap Build number seven times. Enter your device PIN if Android asks."},
            {"2  Enable debugging","Open Settings → System → Developer options. Turn on USB debugging and Wireless debugging. Connect to Wi-Fi and approve Android’s network prompt."},
            {"3  Pair RG Dock once","In RG Dock’s Connection page, tap Begin pairing. Allow notifications. Open Wireless debugging → Pair device with pairing code. Keep that dialog open, pull down notifications, and enter its six-digit code in RG Dock’s notification."},
            {"4  Connect locally","Return to RG Dock. Its connection port is usually discovered automatically; otherwise copy the port from the main Wireless debugging page. Tap Connect & enable controls."},
            {"5  Test before keeping","Choose a resolution and tap Test for 5 seconds. Press Keep only if both screens remain usable. Otherwise do nothing: the previous rendering size returns automatically."},
            {"After a reboot","Your kept resolution persists. The display helper does not start automatically: enable Wireless debugging and reconnect in RG Dock. You usually do not need to pair again."}
        };
        for(String[] step:steps){guide.addView(title(step[0],17));gap(guide,6);note(guide,step[1]);gap(guide,18);}
        note(guide,"RG477M V1.32 only. No root or Shizuku is needed. RG Dock controls this handheld only; it cannot silently authorize itself or enable unsupported video-output modes.");
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Welcome to RG Dock").setView(scroll).setPositiveButton("Go to Connection",(a,b)->{getPreferences(0).edit().putBoolean("introSeen",true).apply();page="Connection";render();}).setNegativeButton(first?"Explore first":"Close",(a,b)->getPreferences(0).edit().putBoolean("introSeen",true).apply()).create();
        dialog.setOnShowListener(v->dialog.getWindow().setLayout(Math.min(d(680),getResources().getDisplayMetrics().widthPixels-d(32)),Math.min(d(620),getResources().getDisplayMetrics().heightPixels-d(48))));dialog.show();
    }
    interface Job {JSONObject run()throws Exception;}
    interface Done {void run(JSONObject result)throws Exception;}
    private void task(String label,Job job,Done done){
        if(session.busy){toast("Please wait for the current action.");return;}session.busy=true;session.message=label;toast(label);
        session.jobs.execute(()->{
            JSONObject result=null;Exception failure=null;try{result=job.run();}catch(Exception e){failure=e;}
            final JSONObject value=result;final Exception error=failure;
            ui.post(()->{session.busy=false;if(isFinishing()||isDestroyed())return;if(error!=null){session.message=error.getMessage();error(error.getMessage());}else try{done.run(value);}catch(Exception e){error(e.getMessage());}});
        });
    }
    private void requireReady(Runnable action){if(session.status==null||!session.supported()){error("Open Connection and enable display controls first.");return;}action.run();}
    private void beginPreview(boolean reset){
        requireReady(()->task("Arming five-second recovery…",()->session.call(new JSONObject().put("op","preview").put("reset",reset).put("width",selectedW).put("height",selectedH)),this::showPreview));
    }
    private void showPreview(JSONObject result)throws Exception{
        finishingPreview=false;String id=result.getString("previewId");long end=SystemClock.elapsedRealtime()+result.getLong("remainingMs");
        TextView detail=text("",18,INK);detail.setPadding(d(24),d(12),d(24),d(12));
        previewDialog=new AlertDialog.Builder(this).setTitle("Keep this resolution?").setView(detail).setPositiveButton("Keep",null).setNegativeButton("Revert now",null).setCancelable(false).create();
        previewDialog.setOnShowListener(v->{
            previewDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->finishPreview(true,id));
            previewDialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(x->finishPreview(false,id));
        });previewDialog.show();
        countdown=new Runnable(){public void run(){
            if(previewDialog==null||finishingPreview)return;
            long left=end-SystemClock.elapsedRealtime();detail.setText("Android canvas: "+SafetyPolicy.effectiveFrom(result.optString("size")).replace("x"," × ")+"\n\nReverting in "+Math.max(0,(left+999)/1000)+" seconds…");
            if(left<=0){finishPreview(false,id);return;}ui.postDelayed(this,100);
        }};ui.post(countdown);
    }
    private void finishPreview(boolean keep,String id){
        if(finishingPreview)return;finishingPreview=true;if(countdown!=null)ui.removeCallbacks(countdown);
        if(previewDialog!=null){previewDialog.dismiss();previewDialog=null;}
        task(keep?"Saving resolution…":"Restoring previous resolution…",()->session.call(keep?new JSONObject().put("op","keep").put("id",id):new JSONObject().put("op","revert")),r->{session.message=keep?"Resolution kept. It will survive reboot.":"Previous resolution restored.";render();toast(session.message);});
    }
    private void refresh(boolean notify){
        if(session.busy||previewDialog!=null)return;
        session.jobs.execute(()->{try{session.refreshStatus();if(session.message.equals("Connect once to enable display controls."))session.message="Connected. Display controls are ready.";}catch(Exception e){session.status=null;session.message=e.getMessage();}ui.post(()->{
            if(isFinishing()||isDestroyed())return;
            if(connectionChip!=null){connectionChip.setText(session.status==null?"○  Setup needed":"●  Connected");connectionChip.setTextColor(session.status==null?ORANGE:MINT);}
            if(currentSize!=null)currentSize.setText(currentSizeLabel());if(signalText!=null)signalText.setText(signals());
            if(page.equals("Connection")) {
                var p=getSharedPreferences("connection",0);
                if(connectPort!=null && connectPort.getText().length()==0)connectPort.setText(portText(p.getInt("connectPort",0)));
                if(pairPort!=null && pairPort.getText().length()==0)pairPort.setText(portText(p.getInt("pairPort",0)));
                if(messageText!=null)messageText.setText(session.message);
            }
            if(notify)toast("Display information refreshed.");
        });});
    }
    private void error(String detail){new AlertDialog.Builder(this).setTitle("Action not completed").setMessage(detail==null?"Please reconnect and try again.":detail).setPositiveButton("OK",null).show();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
