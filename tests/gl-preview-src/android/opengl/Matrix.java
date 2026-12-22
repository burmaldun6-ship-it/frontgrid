package android.opengl;

import java.util.Arrays;

public final class Matrix {
 public static void perspectiveM(float[] p,int i,float fovy,float aspect,float n,float f){
  Arrays.fill(p,i,i+16,0f);
  float y=(float)(1.0/Math.tan(Math.toRadians(fovy)*.5));
  p[i]=y/aspect;p[i+5]=y;p[i+10]=(n+f)/(n-f);p[i+11]=-1;
  p[i+14]=(2*n*f)/(n-f);
 }
 public static void setLookAtM(float[] m,int o,float x,float y,float z,float tx,float ty,float tz,float upx,float upy,float upz){
  float fx=tx-x,fy=ty-y,fz=tz-z,fs=(float)Math.sqrt(fx*fx+fy*fy+fz*fz);
  fx/=fs;fy/=fs;fz/=fs;
  float sx=fy*upz-fz*upy,sy=fz*upx-fx*upz,sz=fx*upy-fy*upx,ss=(float)Math.sqrt(sx*sx+sy*sy+sz*sz);
  sx/=ss;sy/=ss;sz/=ss;
  float ux=sy*fz-sz*fy,uy=sz*fx-sx*fz,uz=sx*fy-sy*fx;
  m[o]=sx;m[o+1]=ux;m[o+2]=-fx;m[o+3]=0;
  m[o+4]=sy;m[o+5]=uy;m[o+6]=-fy;m[o+7]=0;
  m[o+8]=sz;m[o+9]=uz;m[o+10]=-fz;m[o+11]=0;
  m[o+12]=-(sx*x+sy*y+sz*z);m[o+13]=-(ux*x+uy*y+uz*z);m[o+14]=fx*x+fy*y+fz*z;m[o+15]=1;
 }
 public static void multiplyMM(float[] out,int o,float[] a,int i,float[] b,int j){
  for(int col=0;col<4;col++)for(int row=0;row<4;row++){
   float n=0;for(int k=0;k<4;k++)n+=a[i+k*4+row]*b[j+col*4+k];
   out[o+col*4+row]=n;
  }
 }
}

