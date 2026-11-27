package dev.rgdock;

import android.content.Context;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.PairingConnectionCtx;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import java.io.*;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Date;
import java.util.concurrent.TimeUnit;

final class EmbeddedAdb extends AbsAdbConnectionManager {
    private final PrivateKey key;
    private final Certificate cert;
    EmbeddedAdb(Context context) throws Exception {
        setApi(Build.VERSION.SDK_INT);setHostAddress("127.0.0.1");setTimeout(12,TimeUnit.SECONDS);setThrowOnUnauthorised(true);
        File dir=new File(context.getFilesDir(),"adb");if(!dir.exists()&&!dir.mkdir())throw new IOException("Cannot save pairing identity");
        File keyFile=new File(dir,"identity.pk8"), certFile=new File(dir,"identity.der");
        if(keyFile.exists()&&certFile.exists()){
            key=KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyFile.toPath())));
            try(InputStream in=new FileInputStream(certFile)){cert=CertificateFactory.getInstance("X.509").generateCertificate(in);}
        } else {
            KeyPairGenerator gen=KeyPairGenerator.getInstance("RSA");gen.initialize(2048);java.security.KeyPair pair=gen.generateKeyPair();key=pair.getPrivate();
            X500Name name=new X500Name("CN=RG Dock local ADB");long now=System.currentTimeMillis();
            var builder=new JcaX509v3CertificateBuilder(name,new BigInteger(128,new SecureRandom()),new Date(now-86400000L),new Date(now+10L*365*86400000L),name,pair.getPublic());
            cert=new JcaX509CertificateConverter().getCertificate(builder.build(new JcaContentSignerBuilder("SHA256withRSA").build(key)));
            Files.write(keyFile.toPath(),key.getEncoded());Files.write(certFile.toPath(),cert.getEncoded());
        }
    }
    @Override protected PrivateKey getPrivateKey(){return key;}
    @Override protected Certificate getCertificate(){return cert;}
    @Override protected String getDeviceName(){return "RG-Dock";}
    void connectLocal(int port) throws Exception {
        if(port<1||port>65535)throw new IllegalArgumentException("Enter the connection port shown in Wireless debugging");
        if(!isConnected()&&!connect("127.0.0.1",port))throw new IOException("Could not connect. Enable Wireless debugging and check the connection port.");
    }
    void reconnectLocal(int port) throws Exception {
        if(port<1||port>65535)throw new IllegalArgumentException("Enter the connection port shown in Wireless debugging");
        try{disconnect();}catch(Exception ignored){}
        if(!connect("127.0.0.1",port))throw new IOException("Could not reconnect. Enable Wireless debugging and check the connection port.");
    }
    void pairLocal(int port,String code) throws Exception {
        if(port<1||port>65535||!code.matches("[0-9]{6}"))throw new IllegalArgumentException("Enter the pairing port and six-digit code");
        PairingConnectionCtx pairing=new PairingConnectionCtx("127.0.0.1",port,code.getBytes(StandardCharsets.UTF_8),key,cert,getDeviceName());
        try {
            TimedOperation.run("Pairing",12,TimeUnit.SECONDS,pairing::start,()->safeClose(pairing));
        } finally { safeClose(pairing); }
    }
    void startHelper(Context context,Bridge bridge) throws Exception {
        if(!isConnected())throw new IOException("Connect to local ADB first");
        try(AdbStream stream=openStream("shell:"+bridge.startCommand(context))){
            try {
                TimedOperation.run("Helper startup",3,TimeUnit.SECONDS,()->{
                    try(InputStream in=stream.openInputStream()){byte[] b=new byte[512];while(in.read(b)!=-1){} }
                },()->safeClose(stream));
            } catch(Exception detachedOrTimedOut) {
                // Detached shells may never report EOF on some vendor ADB builds. Bridge verification below is authoritative.
            }
        }
        Exception last=null;
        for(int i=0;i<25;i++){
            try{var status=bridge.request("status");if(!status.getString("version").equals(BuildConfig.HELPER_VERSION))throw new IOException("An older RG Dock helper is running; disconnect it before updating");return;}
            catch(Exception e){last=e;Thread.sleep(120);}
        }
        throw new IOException("Display helper did not start. Reconnect Wireless debugging, then retry.",last);
    }
    private static void safeClose(AutoCloseable closeable){try{closeable.close();}catch(Throwable ignored){}}
}
