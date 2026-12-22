package com.dotstudio.frontgrid;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.IOException;
import java.math.BigInteger;
import java.net.*;
import java.security.*;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.security.spec.ECGenParameterSpec;
import java.util.ArrayList;
import java.util.Date;
import javax.net.ssl.*;
import javax.security.auth.x500.X500Principal;

/** JSSE TLS, a nonexportable AndroidKeyStore host identity and explicit out-of-band pairing.
 * No global trust-store change, cleartext fallback, TrustAll mode, cloud CA or custom cipher.
 * The probe ALWAYS rejects: only after manual comparison is the exact certificate installed in
 * a per-connection trust store and a new authenticated TLS connection allowed to carry JOIN. */
final class LanTls {
    private static final String ALIAS="frontgrid.lan.host.ec.v1";
    private LanTls(){}
    static final class Identity {
        final SSLContext context;final X509Certificate cert;
        Identity(SSLContext c,X509Certificate cert){this.context=c;this.cert=cert;}
        SSLServerSocket listen(LanWifi wifi,int port) throws IOException{
            SSLServerSocket s=(SSLServerSocket)context.getServerSocketFactory().createServerSocket();
            try{
                s.setEnabledProtocols(modern(s.getEnabledProtocols()));s.setNeedClientAuth(false);
                s.setReuseAddress(true);s.bind(new InetSocketAddress(wifi.ip,port),8);
                return s;
            }catch(RuntimeException|IOException e){try{s.close();}catch(IOException ignored){}throw e;}
        }
    }
    static synchronized Identity host() throws GeneralSecurityException,IOException{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(!ks.containsAlias(ALIAS)){
            KeyPairGenerator gen=KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC,"AndroidKeyStore");
            // DIGEST_NONE lets the platform TLS stack sign its own prehashed challenge; the
            // key is private to this process/alias, used by JSSE only, and is never exported.
            gen.initialize(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_SIGN|KeyProperties.PURPOSE_VERIFY)
                .setAlgorithmParameterSpec(new ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_NONE,KeyProperties.DIGEST_SHA256,KeyProperties.DIGEST_SHA384,KeyProperties.DIGEST_SHA512)
                .setCertificateSubject(new X500Principal("CN=Frontgrid LAN"))
                .setCertificateSerialNumber(BigInteger.ONE)
                .setCertificateNotBefore(new Date(1577836800000L)).setCertificateNotAfter(new Date(2524608000000L)).build());
            gen.generateKeyPair();
        }
        X509Certificate cert=(X509Certificate)ks.getCertificate(ALIAS);
        PrivateKey key=(PrivateKey)ks.getKey(ALIAS,null);
        if(cert==null||key==null)throw new GeneralSecurityException("Не найдена личность хоста в Android Keystore.");
        verifySelf(cert);
        // Only this one application alias can be selected, even if other keys are added later.
        X509KeyManager manager=new X509KeyManager(){
            public String[] getClientAliases(String t,java.security.Principal[] i){return null;}
            public String chooseClientAlias(String[] t,java.security.Principal[] i,Socket s){return null;}
            private boolean supports(String t){return t!=null&&(t.equals("EC")||t.equals("ECDSA")||t.startsWith("EC_"));}
            public String[] getServerAliases(String t,java.security.Principal[] i){return supports(t)?new String[]{ALIAS}:null;}
            public String chooseServerAlias(String t,java.security.Principal[] i,Socket s){return supports(t)?ALIAS:null;}
            public X509Certificate[] getCertificateChain(String a){return ALIAS.equals(a)?new X509Certificate[]{cert}:null;}
            public PrivateKey getPrivateKey(String a){return ALIAS.equals(a)?key:null;}
        };
        SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(new KeyManager[]{manager},null,null);
        return new Identity(ssl,cert);
    }
    private static String[] modern(String[] enabled) throws SSLException{
        ArrayList<String> r=new ArrayList<>();
        for(String p:enabled)if("TLSv1.2".equals(p)||"TLSv1.3".equals(p))r.add(p);
        if(r.isEmpty())throw new SSLException("На устройстве не доступен TLS 1.2 или новее.");
        return r.toArray(new String[0]);
    }
    private static void verifySelf(X509Certificate leaf) throws CertificateException{
        if(leaf==null||!leaf.getSubjectX500Principal().equals(leaf.getIssuerX500Principal()))throw new CertificateException("Неизвестный сертификат хоста.");
        try{leaf.checkValidity();leaf.verify(leaf.getPublicKey());}
        catch(GeneralSecurityException ex){throw new CertificateException("Сертификат хоста недействителен. Проверьте часы обоих устройств.",ex);}
    }
    static String fingerprint(X509Certificate cert) throws GeneralSecurityException{
        byte[] bytes=MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
        final char[] table="0123456789ABCDEF".toCharArray();StringBuilder b=new StringBuilder(64);
        for(byte v:bytes){b.append(table[(v&255)>>>4]);b.append(table[v&15]);}
        return b.toString();
    }
    static String display(String digest,boolean full){
        int n=Math.min(digest.length(),full?64:16);StringBuilder b=new StringBuilder();
        for(int i=0;i<n;i++){if(i>0&&i%4==0)b.append(full&&i%16==0?'\n':' ');b.append(digest.charAt(i));}return b.toString();
    }
    private abstract static class ServerOnly implements X509TrustManager{
        public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
        public void checkClientTrusted(X509Certificate[] c,String a)throws CertificateException{throw new CertificateException("Клиентский сертификат не запрашивался.");}
    }
    private static SSLSocket wrap(Socket connected,X509TrustManager tm) throws GeneralSecurityException,IOException{
        SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(null,new TrustManager[]{tm},null);
        SSLSocket s=(SSLSocket)ssl.getSocketFactory().createSocket(connected,connected.getInetAddress().getHostAddress(),connected.getPort(),true);
        try{s.setUseClientMode(true);s.setEnabledProtocols(modern(s.getEnabledProtocols()));s.setSoTimeout(5500);return s;}
        catch(IOException|RuntimeException ex){try{s.close();}catch(IOException ignored){}throw ex;}
    }
    /** Closes the supplied raw socket, even on invalid certs/timeouts. Never returns a connection. */
    static X509Certificate probe(Socket connected) throws GeneralSecurityException,IOException{
        X509Certificate[] shown={null};
        try(Socket raw=connected;SSLSocket s=wrap(raw,new ServerOnly(){
            public void checkServerTrusted(X509Certificate[] c,String auth)throws CertificateException{
                if(c!=null&&c.length==1){verifySelf(c[0]);shown[0]=c[0];}
                throw new CertificateException("Предварительный просмотр: соединение не подтверждено.");
            }
        })){
            try{s.startHandshake();}catch(IOException expected){if(shown[0]==null)throw expected;}
            if(shown[0]==null)throw new SSLHandshakeException("Сертификат хоста не получен.");
            return shown[0];
        }
    }
    /** Input is exactly the certificate whose fingerprint the player compared on both screens. */
    static SSLSocket approved(Socket connected,X509Certificate checked) throws GeneralSecurityException,IOException{
        SSLSocket result=null;
        try{
            verifySelf(checked);
            KeyStore store=KeyStore.getInstance(KeyStore.getDefaultType());store.load(null,null);store.setCertificateEntry("checked-host",checked);
            TrustManagerFactory tmf=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());tmf.init(store);
            X509TrustManager validator=null;for(TrustManager t:tmf.getTrustManagers())if(t instanceof X509TrustManager)validator=(X509TrustManager)t;
            if(validator==null)throw new GeneralSecurityException("Системная проверка TLS недоступна.");
            final X509TrustManager tm=validator;
            final byte[] pinned=checked.getEncoded();
            result=wrap(connected,new ServerOnly(){
                public void checkServerTrusted(X509Certificate[] chain,String auth)throws CertificateException{
                    if(chain==null||chain.length!=1||!MessageDigest.isEqual(pinned,chain[0].getEncoded()))
                        throw new CertificateException("Код хоста изменился. Подключение отклонено.");
                    tm.checkServerTrusted(chain,auth);
                }
            });
            result.startHandshake();return result;
        }catch(GeneralSecurityException|IOException|RuntimeException e){
            try{if(result!=null)result.close();else connected.close();}catch(IOException ignored){}throw e;
        }
    }
}
