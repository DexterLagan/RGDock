package dev.rgdock;

import android.os.Build;
import android.os.Process;
import android.os.SystemClock;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.*;

/** Runs as ADB's shell UID, with a fixed allowlist of display operations. Never executes client-supplied shell code. */
public final class HelperMain {
    public static final int PORT = 47732;
    private final String token;
    private final File base;
    private final File recoveryApk;
    private final PanelControl panels;
    private final ServerSocket server;
    private volatile boolean running = true;
    private volatile long leaseUntil;
    private java.lang.Process volumeEvents;
    private PreviewJournal preview;
    private String previewId;
    private final ScheduledExecutorService watch = Executors.newSingleThreadScheduledExecutor();

    public static void main(String[] args) throws Exception {
        if (Process.myUid() != 2000) throw new SecurityException("Start this helper through authorized ADB.");
        if (args.length == 2 && args[0].equals("--recover")) {
            // An independent process owns rollback, even if the app or primary helper disappears.
            for (;;) {
                try { PreviewJournal.recovery(args[1]); return; }
                catch (Exception e) { System.err.println("Recovery retry: " + e); Thread.sleep(500); }
            }
        }
        if (args.length != 1 || !args[0].matches("[0-9a-f]{64}")) throw new IllegalArgumentException("Invalid session token");
        if (!Build.MODEL.equalsIgnoreCase("RG477M") || Build.VERSION.SDK_INT != 34
                || !Shell.run("getprop", "ro.build.display.id").equalsIgnoreCase("V1.32"))
            throw new UnsupportedOperationException("This alpha supports RG477M / Android 14 / V1.32 only.");
        new HelperMain(args[0]).serve();
    }
    private HelperMain(String token) throws Exception {
        this.token = token;
        base = new File("/data/local/tmp/rgdock-" + token.substring(0, 16));
        if (!base.exists() && !base.mkdir()) throw new IOException("Cannot create recovery directory");
        android.system.Os.chmod(base.getPath(),0700);
        String classpath=System.getenv("CLASSPATH");
        if(classpath==null||!classpath.startsWith("/data/app/")||!new File(classpath).isFile())
            throw new IllegalStateException("Invalid helper classpath");
        recoveryApk=new File(base,"recovery.apk");
        File stagedApk=new File(base,"recovery.apk.tmp");
        Files.copy(new File(classpath).toPath(),stagedApk.toPath(),StandardCopyOption.REPLACE_EXISTING);
        Files.move(stagedApk.toPath(),recoveryApk.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        android.system.Os.chmod(recoveryApk.getPath(),0600);
        server = new ServerSocket(); server.setReuseAddress(true);
        server.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), PORT));
        panels = new PanelControl();
        try {
            volumeEvents = new ProcessBuilder("getevent", "-l").redirectErrorStream(true).start();
            Thread keys = new Thread(() -> {
                try (BufferedReader lines = new BufferedReader(new InputStreamReader(volumeEvents.getInputStream()))) {
                    String line;
                    while (running && (line = lines.readLine()) != null) {
                        if ((line.contains("KEY_VOLUMEUP") || line.contains("KEY_VOLUMEDOWN")) && line.contains("DOWN")) {
                            try { panels.restore(); } catch (Exception e) { System.err.println("Volume-key restore: " + e); }
                        }
                    }
                } catch (Exception ignored) {}
            }, "volume-key-restore");
            keys.setDaemon(true); keys.start();
        } catch (Exception e) { System.err.println("Volume-key events unavailable; notification recovery remains available"); }
        watch.scheduleWithFixedDelay(this::tick, 1, 1, TimeUnit.SECONDS);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { try { restoreAll(); } catch (Exception ignored) {} }));
    }
    private void tick() {
        try {
            if (!panels.state().equals("on") && (SystemClock.elapsedRealtime() >= leaseUntil || !panels.externalPresent())) panels.restore();
        } catch (Exception e) { System.err.println("Panel recovery: " + e); }
    }
    private void serve() throws Exception {
        ExecutorService clients=Executors.newFixedThreadPool(2);
        try {
            while (running) {
                Socket socket;
                try { socket=server.accept(); } catch(SocketException e) { if(!running)break; throw e; }
                clients.execute(() -> handle(socket));
            }
        } finally { watch.shutdownNow(); clients.shutdownNow(); if(volumeEvents!=null)volumeEvents.destroy(); restoreAll(); server.close(); }
    }
    private void handle(Socket socket) {
        try (Socket s=socket) {
            s.setSoTimeout(3000);
            InputStream in=s.getInputStream(); ByteArrayOutputStream bytes=new ByteArrayOutputStream();
            int b; while ((b=in.read())!=-1 && b!='\n') { if(bytes.size()>=4096)throw new IOException("Request too large");bytes.write(b); }
            JSONObject request=new JSONObject(bytes.toString(StandardCharsets.UTF_8));
            if (!MessageDigest.isEqual(token.getBytes(StandardCharsets.US_ASCII), request.optString("token").getBytes(StandardCharsets.US_ASCII))) throw new SecurityException("Unauthorized session");
            JSONObject response;
            try { response=dispatch(request).put("ok",true); }
            catch (Exception e) { Throwable cause=e;while(cause.getCause()!=null)cause=cause.getCause();response=new JSONObject().put("ok",false).put("error",cause.toString()); }
            s.getOutputStream().write((response+"\n").getBytes(StandardCharsets.UTF_8));s.getOutputStream().flush();
        } catch(Exception e) { System.err.println("Local request rejected: "+e.getClass().getSimpleName()); }
    }
    private synchronized JSONObject dispatch(JSONObject r) throws Exception {
        String op=r.getString("op");
        switch(op) {
            case "status": return status();
            case "heartbeat": leaseUntil=SystemClock.elapsedRealtime()+30000; return status();
            case "preview": {
                if(preview!=null && preview.read().getString("state").equals("pending")) throw new IllegalStateException("Finish the current preview first");
                panels.restore();
                String target;
                if(r.optBoolean("reset")) target="reset";
                else { int w=r.getInt("width"),h=r.getInt("height");SafetyPolicy.validate(w,h);target=w+"x"+h; }
                String before=SafetyPolicy.overrideFrom(Shell.run("wm","size"));
                previewId=UUID.randomUUID().toString();
                File dir=new File(base,previewId);if(!dir.mkdir())throw new IOException("Cannot arm recovery");
                preview=new PreviewJournal(dir);
                JSONObject state=new JSONObject().put("id",previewId).put("before",before).put("target",target).put("state","pending")
                        .put("deadline",SystemClock.elapsedRealtime()+15000);
                preview.write(state);
                new ProcessBuilder("sh","-c","CLASSPATH="+Shell.quote(recoveryApk.getPath())+" nohup app_process /system/bin --nice-name=rgdock-recovery dev.rgdock.HelperMain --recover "+Shell.quote(dir.getPath())+" > "+Shell.quote(new File(dir,"recovery.log").getPath())+" 2>&1 < /dev/null &").start().waitFor();
                long waitUntil=SystemClock.elapsedRealtime()+2500;
                while(!new File(dir,"ready").exists()&&SystemClock.elapsedRealtime()<waitUntil)Thread.sleep(25);
                if(!new File(dir,"ready").exists()){preview.revert();throw new IllegalStateException("Rollback could not be armed; no resolution was changed");}
                try {
                    // Hold the same cross-process lock for apply + deadline update.
                    preview.locked(() -> {
                        Shell.size(target);
                        String actual=SafetyPolicy.overrideFrom(Shell.run("wm","size"));
                        if(!actual.equals(target))throw new IllegalStateException("Firmware did not apply the requested rendering size");
                        state.put("deadline",SystemClock.elapsedRealtime()+SafetyPolicy.PREVIEW_MS); preview.write(state); return null;
                    });
                } catch(Exception e) { preview.revert(); throw e; }
                return status().put("previewId",previewId);
            }
            case "keep": {
                if(preview==null || !preview.keep(r.getString("id"))) {
                    if(preview!=null)preview.revert();throw new IllegalStateException("The five-second preview expired; the previous setting was restored.");
                }
                return status();
            }
            case "revert": if(preview!=null)preview.revert();return status();
            case "screen": {
                if(preview!=null && preview.read().getString("state").equals("pending"))throw new IllegalStateException("Finish the resolution preview first");
                panels.set(r.getString("mode"));leaseUntil=SystemClock.elapsedRealtime()+30000;return status();
            }
            case "shutdown": {
                restoreAll();running=false;server.close();return new JSONObject().put("stopped",true);
            }
            default: throw new IllegalArgumentException("Unsupported operation");
        }
    }
    private synchronized JSONObject status() throws Exception {
        JSONObject s=new JSONObject().put("pid",Process.myPid()).put("version",BuildConfig.HELPER_VERSION).put("recoveryReady",recoveryApk.isFile()).put("size",Shell.run("wm","size")).put("screen",panels.state())
                .put("external",panels.externalPresent());
        if(preview!=null) {
            JSONObject p=preview.locked(preview::read);
            s.put("previewState",p.getString("state")).put("previewId",p.getString("id"));
            s.put("remainingMs",p.getString("state").equals("pending")?Math.max(0,p.getLong("deadline")-SystemClock.elapsedRealtime()):0);
        }
        return s;
    }
    private synchronized void restoreAll() throws Exception {
        try { if(preview!=null)preview.revert(); } finally { panels.restore(); }
    }
}
