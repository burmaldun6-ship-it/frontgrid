package com.dotstudio.frontgrid;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import java.io.IOException;
import java.net.*;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

/** Local-only transport: never resolves names, never falls back to the default/mobile route.
 * The Android Wi-Fi transport is authoritative; a tethering AP interface may have no Network.
 * Every listener is bound to the selected IPv4, and accepted peers are filtered BEFORE TLS. */
final class LanWifi {
    final Inet4Address ip;
    final int prefix;
    final String iface;
    private final Network network;
    private final Context app;
    private LanWifi(Context c,Network n,String iface,Inet4Address ip,int prefix) {
        this.app=c;this.network=n;this.iface=iface;this.ip=ip;this.prefix=prefix;
    }
    static Inet4Address parse(String s) throws IOException {
        String[] parts=s.trim().split("\\.",-1);
        if(parts.length!=4)throw badIp();
        byte[] raw=new byte[4];
        for(int i=0;i<4;i++){
            String p=parts[i];if(p.length()==0||p.length()>3||(p.length()>1&&p.charAt(0)=='0'))throw badIp();
            int v=0;for(int j=0;j<p.length();j++){char ch=p.charAt(j);if(ch<'0'||ch>'9')throw badIp();v=v*10+ch-'0';}
            if(v>255)throw badIp();raw[i]=(byte)v;
        }
        Inet4Address ip=(Inet4Address)InetAddress.getByAddress(raw);
        if(!unicast(ip))throw badIp();return ip;
    }
    private static IOException badIp(){return new IOException("Введите IPv4 хоста: четыре числа через точку.");}
    static boolean unicast(InetAddress ip) {
        if(!(ip instanceof Inet4Address))return false;
        int first=ip.getAddress()[0]&255;
        return first>0&&first!=127&&first<224;
    }
    private static long bits(InetAddress ip){
        byte[] b=ip.getAddress();return ((b[0]&255L)<<24)|((b[1]&255L)<<16)|((b[2]&255L)<<8)|(b[3]&255L);
    }
    static boolean neighbor(InetAddress local,int prefix,InetAddress dest) {
        if(prefix<1||prefix>32||!unicast(local)||!unicast(dest)||local.equals(dest))return false;
        long host=(1L<<(32-prefix))-1,mask=(~host)&0xffffffffL,l=bits(local),d=bits(dest);
        if((l&mask)!=(d&mask))return false;
        return prefix>=31||((d&host)!=0&&(d&host)!=host);
    }
    private static final String NO_WIFI="Нет локальной сети Wi-Fi. Подключитесь к одной сети с друзьями или включите точку доступа.";
    private static void collectNetwork(Context c,ConnectivityManager cm,Network n,List<LanWifi> out){
        if(n==null)return;
        NetworkCapabilities cap=cm.getNetworkCapabilities(n);
        if(cap==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            ||cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)||cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))return;
        LinkProperties lp=cm.getLinkProperties(n);
        if(lp==null||lp.getInterfaceName()==null)return;
        for(LinkAddress la:lp.getLinkAddresses()){
            if(!unicast(la.getAddress())||la.getPrefixLength()<1||la.getPrefixLength()>32)continue;
            LanWifi next=new LanWifi(c,n,lp.getInterfaceName(),(Inet4Address)la.getAddress(),la.getPrefixLength());
            add(out,next);
        }
    }
    private static void add(List<LanWifi> list,LanWifi item){
        for(LanWifi i:list)if(i.iface.equals(item.iface)&&i.ip.equals(item.ip))return;
        list.add(item);
    }
    /** OEM hotspot interfaces; no eth/rmnet/tun/ppp/BT fallback. wlanN uplinks also qualify. */
    static boolean wlanName(String name){
        if(name==null)return false;
        String s=name.toLowerCase(Locale.ROOT);
        return s.matches("(wlan|swlan|wifi|softap|sap|ap)[0-9]+")
            ||s.matches("(ap_|ap_br_|br_)(wlan|swlan|wifi|softap|ap)[0-9]+")
            ||s.matches("(ap|softap)_br[0-9]+");
    }
    private static List<LanWifi> list(Context ctx) throws IOException {
        Context c=ctx.getApplicationContext();
        ConnectivityManager cm=(ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
        if(cm==null)throw new IOException(NO_WIFI);
        List<LanWifi> result=new ArrayList<>();
        try{
            collectNetwork(c,cm,cm.getActiveNetwork(),result);
            for(Network n:cm.getAllNetworks())collectNetwork(c,cm,n,result);
            Enumeration<NetworkInterface> all=NetworkInterface.getNetworkInterfaces();
            while(all!=null&&all.hasMoreElements()){
                NetworkInterface ni=all.nextElement();
                if(!wlanName(ni.getName())||!ni.isUp()||ni.isLoopback()||ni.isPointToPoint())continue;
                for(InterfaceAddress ia:ni.getInterfaceAddresses()){
                    InetAddress ip=ia.getAddress();int p=ia.getNetworkPrefixLength();
                    if(unicast(ip)&&p>=1&&p<=32)add(result,new LanWifi(c,null,ni.getName(),(Inet4Address)ip,p));
                }
            }
        }catch(SecurityException ex){throw new IOException("Android запретил доступ к локальной сети.",ex);}
        return result;
    }
    static LanWifi pick(Context c,Inet4Address dest) throws IOException {
        List<LanWifi> choices=list(c);
        if(choices.isEmpty())throw new IOException(NO_WIFI);
        // Prefer a regular LAN prefix to a link-local address when an interface exposes both.
        LanWifi link=null;
        for(LanWifi w:choices)if((dest==null?w.prefix<32:neighbor(w.ip,w.prefix,dest))){
            if(!w.ip.isLinkLocalAddress())return w;
            if(link==null)link=w;
        }
        if(link!=null)return link;
        throw new IOException(dest==null?"У Wi-Fi нет доступной подсети IPv4.":"Этот IP вне вашей подсети Wi-Fi или принадлежит вашему устройству.");
    }
    boolean present(){
        try{
            for(LanWifi w:list(app))if(ip.equals(w.ip)&&prefix==w.prefix&&iface.equals(w.iface)
                 &&(network==null?w.network==null:network.equals(w.network)))return true;
        }catch(Exception ignored){}
        return false;
    }
    boolean admit(Socket socket){
        return ip.equals(socket.getLocalAddress())&&neighbor(ip,prefix,socket.getInetAddress())&&present();
    }
    Socket connect(Inet4Address dest,int port) throws IOException{
        if(!neighbor(ip,prefix,dest)||!present())throw new IOException("Эта сеть Wi-Fi недоступна.");
        Socket s=new Socket(Proxy.NO_PROXY);
        try{
            if(network!=null)network.bindSocket(s);
            s.bind(new InetSocketAddress(ip,0));s.connect(new InetSocketAddress(dest,port),4500);
            s.setTcpNoDelay(true);s.setSoTimeout(5500);
            return s;
        }catch(IOException|RuntimeException ex){try{s.close();}catch(IOException ignored){}throw ex;}
    }
}
