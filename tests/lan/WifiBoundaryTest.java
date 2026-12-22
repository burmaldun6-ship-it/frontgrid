package com.dotstudio.frontgrid;

import java.io.IOException;
import java.net.InetAddress;

/** JVM checks of the Android adapter's pure IPv4/certificate display policy. No real network. */
public final class WifiBoundaryTest {
    private static int cases;
    private static void yes(boolean value,String what){cases++;if(!value)throw new AssertionError(what);}
    private static void bad(String s){try{LanWifi.parse(s);throw new AssertionError("accepted "+s);}catch(IOException ok){cases++;}}
    private static void near(String own,int prefix,String dest,boolean wanted)throws IOException{
        yes(LanWifi.neighbor(LanWifi.parse(own),prefix,LanWifi.parse(dest))==wanted,own+"/"+prefix+" "+dest);
    }
    public static void main(String[] args)throws Exception{
        for(String bad:new String[]{"", "example.org", "localhost","::1","10.0.0.999","010.1.1.1","127.0.0.1",
            "0.0.0.0","0.1.2.3","224.0.0.1","255.255.255.255","1.2.3","1.2.3.4.","1.-2.3.4","1.2.\u0663.4","1.2.3.4:80"})bad(bad);
        yes(LanWifi.parse(" 192.0.2.70 ").getHostAddress().equals("192.0.2.70"),"literal digits/no DNS");
        near("192.0.2.70",26,"192.0.2.100",true);near("192.0.2.70",26,"192.0.2.70",false);
        near("192.0.2.70",26,"192.0.2.127",false);near("192.0.2.70",26,"192.0.2.64",false);
        near("192.0.2.70",26,"192.0.2.63",false);near("192.0.2.70",26,"203.0.113.8",false);
        near("10.16.128.1",20,"10.16.143.254",true);near("10.16.128.1",20,"10.16.144.1",false);
        near("10.16.128.1",20,"10.16.143.255",false);near("10.16.128.1",20,"10.16.128.0",false);
        near("169.254.2.3",16,"169.254.239.8",true);near("169.254.2.3",16,"169.253.2.4",false);
        near("10.0.2.16",24,"10.0.2.17",true);near("198.51.100.12",31,"198.51.100.13",true);
        near("198.51.100.12",32,"198.51.100.13",false);near("198.51.100.12",0,"203.0.113.20",false);
        for(String i:new String[]{"wlan0","wlan1","ap0","softap0","swlan0","ap_br_wlan0","ap_br0"})yes(LanWifi.wlanName(i),"missing Wi-Fi "+i);
        for(String i:new String[]{"rmnet0","rmnet_data0","ccmni0","tun0","eth0","v4-wlan0","bt-pan","lo","apn0"})yes(!LanWifi.wlanName(i),"non Wi-Fi "+i);
        String hex="0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF";
        yes(LanTls.display(hex,false).equals("0123 4567 89AB CDEF"),"manual 16 hex comparison");
        String full=LanTls.display(hex,true);yes(full.replaceAll("\\s","").equals(hex)&&full.split("\n").length==4,"full fingerprint preserves all 32 bytes");
        System.out.println("PASS "+cases+" IPv4/CIDR/interface/fingerprint checks");
    }
}
