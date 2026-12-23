package local.ontvcatalog;
import android.content.*;
import android.database.Cursor;
import android.net.*;
import android.os.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;

public final class Catalog extends ContentProvider {
 private final ExecutorService pool=Executors.newFixedThreadPool(3);
 public boolean onCreate(){return true;}
 public Bundle call(String method,String arg,Bundle input){
  Context ctx=getContext();
  ctx.enforceCallingPermission("local.ontvcatalog.READ","Private catalog");
  if(!"local.pitv".equals(getCallingPackage())||!"fetch".equals(method))throw new SecurityException();
  String address=input.getString("url","");
  String type=input.getString("type","");
  try{
   ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createReliablePipe();
   pool.execute(()->send(pipe[1],address,type));
   Bundle result=new Bundle();result.putParcelable("pipe",pipe[0]);return result;
  }catch(IOException e){return null;}
 }
 void send(ParcelFileDescriptor pipe,String address,String type){
  HttpURLConnection conn=null;
  try{
   URL url=new URL(address);
   if(!("http".equals(url.getProtocol())||"https".equals(url.getProtocol()))||url.getUserInfo()!=null)throw new IOException();
   ConnectivityManager cm=getContext().getSystemService(ConnectivityManager.class);
   Network route=cm.getActiveNetwork();
   NetworkCapabilities caps=cm.getNetworkCapabilities(route);
   DataOutputStream out=new DataOutputStream(new ParcelFileDescriptor.AutoCloseOutputStream(pipe));
   if(caps==null||!caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)){
    out.writeInt(-1);out.close();return;
   }
   conn=(HttpURLConnection)route.openConnection(url);
   conn.setConnectTimeout(15000);conn.setReadTimeout(30000);conn.setInstanceFollowRedirects(false);
   conn.setRequestProperty("User-Agent","guide".equals(type)?"PiTV/weekly-guide":"channels".equals(type)?"PiTV/0.3":"PiTV/0.2");
   int status=conn.getResponseCode();
   android.util.Log.i("OnTvCatalog","VPN "+type+" HTTP "+status);
   out.writeInt(status);
   if(status==200)try(InputStream in=conn.getInputStream()){
    byte[] buf=new byte[32768];int n;
    while((n=in.read(buf))!=-1)out.write(buf,0,n);
   }
   out.close();
  }catch(Exception e){
   android.util.Log.w("OnTvCatalog",e.getClass().getSimpleName());
   try{pipe.closeWithError("Catalog connection failed");}catch(Exception ignored){}
  }finally{if(conn!=null)conn.disconnect();}
 }
 public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;}
 public String getType(Uri u){return null;}
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
