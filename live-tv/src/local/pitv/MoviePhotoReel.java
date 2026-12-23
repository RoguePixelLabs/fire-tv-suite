package local.pitv;
import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.io.*;import java.net.*;import java.util.concurrent.*;
final class MoviePhotoReel extends LinearLayout {
 final String[] TITLES=new String[18];
 volatile HttpURLConnection request;
 final Runnable refresh=()->{if(this.active&&!this.closed)this.worker.submit(this::loadFeed);};
 byte[] read(InputStream in)throws IOException{
  try(InputStream stream=in;ByteArrayOutputStream buf=new ByteArrayOutputStream()){
   byte[] block=new byte[8192];int n;
   while((n=stream.read(block))!=-1){
    if(closed||buf.size()+n>2500000)throw new IOException();
    buf.write(block,0,n);
   }return buf.toByteArray();
  }
 }
 byte[] fetch(String url)throws IOException{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  request=c;c.setConnectTimeout(4500);c.setReadTimeout(6000);
  try{if(closed)throw new IOException();return read(c.getInputStream());}
  finally{c.disconnect();request=null;}
 }
 void store(File f,byte[] data)throws IOException{
  File tmp=File.createTempFile("spot",".tmp",f.getParentFile());
  try{try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);}
   tmp.renameTo(f);
  }finally{tmp.delete();}
 }
 void loadFeed(){
  File dir=new File(getContext().getCacheDir(),"spotlight");dir.mkdirs();
  File feed=new File(dir,"catalog.json");long ttl=21600000L;
  try{
   if(!feed.exists()||System.currentTimeMillis()-feed.lastModified()>ttl){
    try{byte[] data=fetch("https://v3-cinemeta.strem.io/catalog/movie/top.json");
     if(new org.json.JSONObject(new String(data,"UTF-8")).getJSONArray("metas").length()>0)store(feed,data);
    }catch(Exception ignored){}
   }
   org.json.JSONArray items=new org.json.JSONObject(new String(read(new FileInputStream(feed)),"UTF-8")).getJSONArray("metas");
   java.util.ArrayList<org.json.JSONObject> choices=new java.util.ArrayList<>();
   java.util.HashSet<String> ids=new java.util.HashSet<>();
   for(int i=0;i<items.length();i++){
    org.json.JSONObject m=items.optJSONObject(i);if(m==null)continue;
    String id=m.optString("id");
    if(id.matches("tt[0-9]+")&&!m.optString("name").isEmpty()&&ids.add(id))choices.add(m);
   }
   java.util.Collections.shuffle(choices);
   final String[] titles=new String[18];final Bitmap[] pics=new Bitmap[18];
   int count=0;
   for(org.json.JSONObject m:choices){
    if(closed||count>=18)break;
    String id=m.optString("id");File f=new File(dir,id+".jpg");
    try{
     byte[] bytes=f.exists()?read(new FileInputStream(f)):fetch("https://images.metahub.space/poster/small/"+id+"/img");
     BitmapFactory.Options opt=new BitmapFactory.Options();opt.inPreferredConfig=Bitmap.Config.RGB_565;
     Bitmap pic=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
     if(pic==null){f.delete();continue;}
     if(!f.exists())store(f,bytes);
     String year=m.optString("year",m.optString("releaseInfo",""));
     titles[count]=m.optString("name")+(year.isEmpty()?"":" · "+year);pics[count++]=pic;
     final int size=count;
     if(size>=3)handler.post(()->{
      if(closed)return;
      if(size==3){order.clear();index=1;}
      while(order.size()<size){int i=order.size();images[i]=pics[i];TITLES[i]=titles[i];order.add(i);}
      showPhoto(false);
     });
    }catch(Exception ignored){}
   }
   File[] saved=dir.listFiles();if(saved!=null&&!closed)for(File file:saved){
    String name=file.getName();if(name.endsWith(".jpg")&&!ids.contains(name.substring(0,name.length()-4)))file.delete();
   }
   android.util.Log.i("OnTVSpotlight","Posters loaded: "+count);
  }catch(Exception ignored){}
  if(!closed)handler.post(()->{if(closed)return;if(order.isEmpty())caption.setText("Posters unavailable · retrying");handler.postDelayed(refresh,order.isEmpty()?60000:ttl);});
 }
 void savePosition(){} void freeze(){if(due>0)remaining=Math.max(1,due-SystemClock.uptimeMillis());due=0;handler.removeCallbacks(rotate);}
 final java.util.ArrayList<Integer> order=new java.util.ArrayList<>();final Handler handler=new Handler();final ExecutorService worker=Executors.newSingleThreadExecutor();final Bitmap[] images=new Bitmap[TITLES.length];final ImageView image;final ImageView[] posters=new ImageView[3];final TextView caption;volatile boolean active=false,closed=false;int index=0;long remaining=8000,due;final Runnable rotate=new Runnable(){public void run(){due=0;if(!active||closed||hasFocus())return;index=(index+1)%Math.max(1,order.size());remaining=8000;savePosition();showPhoto();schedule();}};
 MoviePhotoReel(Context c){super(c);setOrientation(VERTICAL);setPadding(0,TvStyle.dp(c,6),0,0);setFocusable(true);setClickable(true);setBackground(TvStyle.shape(c,0x00000000,0x00000000));setOnFocusChangeListener((v,focused)->{setBackground(TvStyle.shape(c,0x00000000,focused?TvStyle.CYAN:0x00000000));freeze();if(!focused&&active)schedule();});setOnKeyListener((v,key,event)->{if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)move(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1);return true;}return false;});setOnClickListener(v->move(1));LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER);for(int n=0;n<3;n++){ImageView poster=new ImageView(c);poster.setScaleType(ImageView.ScaleType.FIT_CENTER);poster.setFocusable(false);poster.setAlpha(n==1?1f:0.55f);poster.setScaleY(n==1?1f:0.82f);posters[n]=poster;LayoutParams lp=new LayoutParams(0,-1,n==1?1.15f:0.85f);lp.setMargins(TvStyle.dp(c,4),0,TvStyle.dp(c,4),0);row.addView(poster,lp);}image=posters[1];addView(row,new LayoutParams(-1,0,1));caption=TvStyle.text(c,"Loading movie posters…",14);caption.setGravity(Gravity.CENTER);caption.setSingleLine(true);addView(caption,new LayoutParams(-1,TvStyle.dp(c,26)));caption.setEllipsize(android.text.TextUtils.TruncateAt.END);}
 void move(int direction){index=(index+direction+Math.max(1,order.size()))%Math.max(1,order.size());remaining=8000;due=0;handler.removeCallbacks(rotate);savePosition();showPhoto();schedule();}
 void showPhoto(){showPhoto(true);}
 void showPhoto(boolean animate){if(order.isEmpty())return;index=index%order.size();caption.setText(TITLES[order.get(index)]);setContentDescription("Movie Spotlight: "+TITLES[order.get(index)]+". Left or right to browse.");for(int n=0;n<3;n++){int item=order.get((index+n-1+order.size())%order.size());posters[n].setImageBitmap(images[item]);posters[n].setContentDescription(TITLES[item]+" movie poster");}if(animate&&active&&!getContext().getSharedPreferences("tv",0).getBoolean("reduceMotion",false)){image.animate().cancel();image.setAlpha(0.3f);image.setTranslationX(TvStyle.dp(getContext(),12));image.animate().alpha(1f).translationX(0).setDuration(450).start();}}
 void schedule(){handler.removeCallbacks(rotate);if(active&&!closed&&!hasFocus()){due=android.os.SystemClock.uptimeMillis()+remaining;handler.postDelayed(rotate,remaining);}}
 void resume(){if(closed||active)return;active=true;refresh.run();showPhoto(false);schedule();}
 void pause(){freeze();active=false;savePosition();image.animate().cancel();}
 void close(){pause();closed=true;HttpURLConnection pending=request;if(pending!=null)pending.disconnect();worker.shutdownNow();handler.removeCallbacksAndMessages(null);for(ImageView poster:posters)poster.setImageDrawable(null);for(Bitmap bitmap:images)if(bitmap!=null)bitmap.recycle();}
}

