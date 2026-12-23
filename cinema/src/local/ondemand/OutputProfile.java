package local.ondemand;
import android.app.Activity;
import android.media.*;
import android.view.Display;
import java.util.*;
final class OutputProfile {
 static volatile boolean uhd,dv,hdr,hlg,atmos,digital;
 static volatile Set<String> formats=Collections.emptySet();
 static void refresh(Activity a){
  Display d=a.getWindowManager().getDefaultDisplay();
  uhd=d.getMode().getPhysicalWidth()>=3840;
  dv=hdr=hlg=false;
  for(int t:d.getHdrCapabilities().getSupportedHdrTypes()){
   dv|=t==1; hdr|=t==2||t==4; hlg|=t==3;
  }
  Set<String> found=new HashSet<>();
  for(MediaCodecInfo c:new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()){
   if(c.isEncoder()||(android.os.Build.VERSION.SDK_INT>=29&&!c.isHardwareAccelerated()))continue;
   for(String mime:c.getSupportedTypes())if(mime.startsWith("video/"))try{
    MediaCodecInfo.VideoCapabilities cap=c.getCapabilitiesForType(mime).getVideoCapabilities();
    if(cap.isSizeSupported(1920,1080))found.add(mime);
    if(cap.isSizeSupported(3840,2160))found.add(mime+"4K");
   }catch(RuntimeException ignored){}
  }
  formats=found;
  atmos=direct(18);digital=atmos||direct(6)||direct(5);
  android.util.Log.i("CinemaProfile","4K="+uhd+" HDR="+hdr+" DV="+dv+" JOC="+atmos+" digital="+digital+" formats="+found);
 }
 static boolean direct(int enc){
  if(android.os.Build.VERSION.SDK_INT<29)return false;
  try{return AudioTrack.isDirectPlaybackSupported(new AudioFormat.Builder().setEncoding(enc).setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_OUT_5POINT1).build(),new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build());}catch(RuntimeException e){return false;}
 }
 static boolean compatible(SourcePolicy.Source s){
  if(s.quality<720||s.quality>2160||s.bits>10||s.quality>1080&&!uhd)return false;
  if(s.header!=null&&(s.header.width>3840||s.header.height>2160))return false;
  if(s.dv?!dv:s.hdr&&!(SourcePolicy.has(s.label,"hlg")?hlg:hdr))return false;
  if(s.codec.equals("H.264")&&s.bits>8)return false;
  String mime=s.dv?"dolby-vision":s.codec.equals("HEVC")?"hevc":s.codec.equals("H.264")?"avc":s.codec.equals("AV1")?"av01":s.codec.equals("VP9")?"x-vnd.on2.vp9":"unknown";
  return formats.contains("video/"+mime+(s.quality>1080?"4K":""));
 }
 static int bonus(SourcePolicy.Source s){
  int rank=hdr&&SourcePolicy.hdr10(s)?8:hdr&&s.hdr&&!s.dv?4:0;
  if(atmos&&SourcePolicy.has(s.label,"atmos|eac3.joc")&&!SourcePolicy.has(s.label,"true[ ._-]?hd"))rank+=3;
  else if(digital&&SourcePolicy.has(s.label,"eac3|ddp|dolby digital"))rank++;
  return rank;
 }
}
