package local.ondemand;
import android.view.*;import android.widget.*;import org.json.*;
/** Artwork and supplied catalog facts fill the main area; source actions use a narrow rail. */
final class SelectionInfo {
 static String value(JSONObject j,String key){Object v=j.opt(key);if(v==null||v==JSONObject.NULL)return "";if(v instanceof JSONArray){StringBuilder s=new StringBuilder();JSONArray list=(JSONArray)v;for(int i=0;i<list.length();i++){String t=list.optString(i);if(t.isEmpty())continue;if(s.length()>0)s.append(", ");s.append(t);}return s.toString();}return String.valueOf(v);}
 static void fact(MainActivity a,LinearLayout target,JSONObject m,String key,String label){String v=value(m,key);if(v.isEmpty())return;TextView t=a.text(label+v,12);t.setPadding(0,0,0,a.dp(5));target.addView(t);}
 // Re-evaluate the break after the related shelf and source rail finish sizing.
 static void flowFacts(ScrollView viewport,LinearLayout left,LinearLayout right){
  java.util.List<View> fields=new java.util.ArrayList<>();
  for(int i=2;i<left.getChildCount();i++)fields.add(left.getChildAt(i));
  for(int i=0;i<right.getChildCount();i++)fields.add(right.getChildAt(i));
  int[] last={-1,-1};
  Runnable flow=()->{
   int width=left.getWidth()-left.getPaddingLeft()-left.getPaddingRight();
   int height=viewport.getHeight()-viewport.getChildAt(0).getPaddingBottom();
   if(width<=0||height<=0||(last[0]==width&&last[1]==height))return;
   last[0]=width;last[1]=height;
   int used=left.getChildAt(0).getHeight()+left.getChildAt(1).getHeight();
   int split=0;
   for(View field:fields){
    field.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
    used+=field.getMeasuredHeight();
    if(used>height)break;
    split++;
   }
   for(View field:fields)((ViewGroup)field.getParent()).removeView(field);
   for(int i=0;i<fields.size();i++){
    if(i<split)left.addView(fields.get(i));
    else right.addView(fields.get(i),i-split);
   }
  };
  viewport.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->viewport.post(flow));
  viewport.post(flow);
 }
 static ScrollView create(MainActivity a,String id,String type){ScrollView scroll=new ScrollView(a);scroll.setTag("selection:information");scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);LinearLayout content=new LinearLayout(a);content.setOrientation(1);content.setPadding(0,0,a.dp(12),a.dp(8));scroll.addView(content);JSONObject title=a.selected==null?new JSONObject():a.selected,episode=null;JSONArray episodes=title.optJSONArray("videos");if(type.equals("series")&&episodes!=null)for(int i=0;i<episodes.length();i++){JSONObject ep=episodes.optJSONObject(i);if(ep!=null&&id.equals(ep.optString("id"))){episode=ep;break;}}final JSONObject ep=episode;
 LinearLayout plotColumn=content;
 ImageView image=new ImageView(a);image.setTag("selection:artwork");image.setId(View.generateViewId());image.setFocusable(true);image.setScaleType(ep==null?ImageView.ScaleType.FIT_CENTER:ImageView.ScaleType.CENTER_CROP);image.setBackgroundColor(0xff11151f);image.setContentDescription(ep==null?"Movie poster · hold OK for watched options":"Episode screenshot · hold OK for watched options");image.setOnLongClickListener(v->{TitlePages.watchedMenu(a,id,()->{});return true;});image.setOnFocusChangeListener((v,f)->{v.setBackground(a.shape(0xff11151f,f?0xffedf0ff:0xff303644,8));v.setForeground(f?a.shape(0x00000000,0xffedf0ff,8):null);});image.setOnKeyListener((v,k,e)->{if(k!=19&&k!=20)return false;if(e.getAction()==0)scroll.smoothScrollBy(0,a.dp(k==20?100:-100));return true;});
 if(ep==null){LinearLayout hero=new LinearLayout(a);hero.setGravity(Gravity.TOP);LinearLayout artworkColumn=new LinearLayout(a);artworkColumn.setOrientation(1);artworkColumn.addView(image,new LinearLayout.LayoutParams(-1,a.dp(type.equals("movie")?165:264)));if(type.equals("movie"))MovieTrailer.add(a,title,artworkColumn);hero.addView(artworkColumn,new LinearLayout.LayoutParams(a.dp(type.equals("movie")?110:176),-2));a.poster(image,title.optString("poster"),a.generation);LinearLayout facts=new LinearLayout(a);facts.setOrientation(1);facts.setPadding(a.dp(14),0,0,0);TextView name=a.text(title.optString("name",a.videoName),type.equals("movie")?18:21);name.setTag("selection:title");name.setMaxLines(2);facts.addView(name);TextView kind=a.text(type.equals("series")?"Series":"Movie",11);kind.setPadding(0,a.dp(3),0,a.dp(9));kind.setTextColor(0xffb8c2cc);facts.addView(kind);fact(a,facts,title,"releaseInfo","Released: ");fact(a,facts,title,"runtime","Runtime: ");fact(a,facts,title,"imdbRating","IMDb: ");fact(a,facts,title,"genres","Genres: ");fact(a,facts,title,"country","Country: ");fact(a,facts,title,"director","Director: ");fact(a,facts,title,"writer","Writer: ");hero.addView(facts,new LinearLayout.LayoutParams(0,-2,1));
 if(type.equals("movie")){
  plotColumn=new LinearLayout(a);
  plotColumn.setOrientation(LinearLayout.VERTICAL);
  plotColumn.setPadding(a.dp(16),0,0,0);
  hero.addView(plotColumn,new LinearLayout.LayoutParams(0,-2,1.4f));
  fact(a,plotColumn,title,"cast","Cast: ");
  fact(a,plotColumn,title,"awards","Awards: ");
  fact(a,plotColumn,title,"status","Status: ");
  flowFacts(scroll,facts,plotColumn);
 }
 content.addView(hero);}
 else{TextView episodeTitle=a.text("S"+ep.optInt("season")+" · E"+ep.optInt("episode")+" — "+ep.optString("title",ep.optString("name","Episode")),19);episodeTitle.setTag("selection:title");episodeTitle.setPadding(0,0,0,a.dp(7));content.addView(episodeTitle);int width=a.getResources().getDisplayMetrics().widthPixels-a.dp(40+280+16+12);content.addView(image,new LinearLayout.LayoutParams(-1,Math.min(a.dp(220),width*9/16)));a.screenshot(image,EpisodeInfo.image(ep,title),a.generation);TextView date=a.text("Air date: "+EpisodeInfo.date(ep)+(WatchLibrary.watched(a,id)?" · ✓ Watched":""),12);date.setPadding(0,a.dp(7),0,a.dp(7));content.addView(date);fact(a,content,ep,"runtime","Episode runtime: ");fact(a,content,ep,"imdbRating","Episode IMDb: ");}
 String plot=ep==null?title.optString("description"):ep.optString("overview",ep.optString("description",""));boolean seriesFallback=ep!=null&&plot.isEmpty();if(seriesFallback)plot=title.optString("description");if(!plot.isEmpty()){TextView label=a.text(seriesFallback?"About the series":ep==null?"Synopsis":"About this episode",15);label.setPadding(0,plotColumn==content?a.dp(12):0,0,a.dp(5));plotColumn.addView(label);TextView description=a.text(plot,13);description.setTag("selection:synopsis");description.setLineSpacing(a.dp(2),1);plotColumn.addView(description);}if(ep!=null){TextView label=a.text("Series information",15);label.setPadding(0,a.dp(12),0,a.dp(6));content.addView(label);fact(a,content,title,"releaseInfo","Years: ");fact(a,content,title,"runtime","Typical runtime: ");fact(a,content,title,"imdbRating","Series IMDb: ");fact(a,content,title,"genres","Genres: ");fact(a,content,title,"director","Creator / director: ");fact(a,content,title,"country","Country: ");}if(plotColumn==content){fact(a,content,title,"cast",ep==null?"Cast: ":"Series cast: ");fact(a,content,title,"awards","Awards: ");fact(a,content,title,"status","Status: ");}TextView hint=a.text("↑ ↓ scroll information · → sources · hold OK for watched options",10);hint.setTextColor(0xffa8b4c5);hint.setPadding(0,a.dp(12),0,0);if(!type.equals("movie"))content.addView(hint);return scroll;}
}
