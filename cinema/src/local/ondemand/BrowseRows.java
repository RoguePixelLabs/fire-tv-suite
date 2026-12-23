package local.ondemand;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

final class BrowseRows {
 final MainActivity a;
 final String type;
 final List<List<View>> lines=new ArrayList<>();
 final Set<String> shown=new HashSet<>();
 final Map<String,JSONObject> pool=new LinkedHashMap<>();
 final List<Runnable> loaders=new ArrayList<>();
 int token;
 BrowseRows(MainActivity app,String t){a=app;type=t;}
 void show(){
  a.type=type;
  a.screen(type.equals("movie")?"Movies":"Series","Finding titles…");
  token=a.generation;
  a.load(()->{
   int year=Calendar.getInstance().get(Calendar.YEAR);
   long start=android.os.SystemClock.elapsedRealtime();
   for(int page:new int[]{0,-1,50,100,150}){
    if(a.generation!=token||android.os.SystemClock.elapsedRealtime()-start>6000)break;
    try{
     String url=DiscoverFilter.url(type,"",page<0?year:0,Math.max(0,page));
     JSONArray items=a.api.get(url,true,2500,3500).optJSONArray("metas");
     if(items==null)continue;
     for(int i=0;i<items.length();i++){
      JSONObject m=items.optJSONObject(i);
      if(m==null||m.optString("id").isEmpty()||m.optString("poster").isEmpty()
        ||!type.equals(m.optString("type",type))||EpisodeInfo.upcoming(m)
        ||CinemaLibrary.rating(a,m,type)<0)continue;
      pool.putIfAbsent(m.optString("id"),m);
     }
    }catch(Exception ignored){}
   }
   if(pool.isEmpty())throw new java.io.IOException("Catalog unavailable");
   return this::render;
  });
 }
 void render(){
  List<JSONObject> all=new ArrayList<>(pool.values()),fresh=new ArrayList<>(),rated=new ArrayList<>(),personal=new ArrayList<>();
  List<JSONObject> likes=CinemaLibrary.list(a,true),recent=new ArrayList<>();
  Set<String> seen=new HashSet<>();
  for(JSONObject m:likes)seen.add(m.optString("id"));
  for(JSONObject m:WatchLibrary.recent(a)){
   String id=m.optString("id");
   if(!type.equals(m.optString("type")))continue;
   seen.add(id);
   if(recent.size()<12&&CinemaLibrary.rating(a,m,type)>=0)
    recent.add(pool.containsKey(id)?pool.get(id):m);
  }
  Map<JSONObject,Integer> affinity=new HashMap<>();
  long cutoff=System.currentTimeMillis()-180L*86400000;
  for(JSONObject m:all){
   if(EpisodeInfo.release(m)>=cutoff)fresh.add(m);
   if(SimilarMovies.rating(m)>=7)rated.add(m);
   if(!seen.contains(m.optString("id"))){
    int score=2*CinemaLibrary.score(m,likes,type)+CinemaLibrary.score(m,recent,type);
    if(score>0){personal.add(m);affinity.put(m,score);}
   }
  }
  fresh.sort((x,y)->Long.compare(EpisodeInfo.release(y),EpisodeInfo.release(x)));
  rated.sort((x,y)->Double.compare(SimilarMovies.rating(y),SimilarMovies.rating(x)));
  personal.sort((x,y)->Integer.compare(affinity.get(y),affinity.get(x)));
  shelf("Trending Now",all,1);
  shelf("New Releases",fresh,1);
  shelf("Top Rated",rated,1);
  shelf("For You",personal,1);
  int genres=0;
  for(String genre:new String[]{"Action","Comedy","Drama","Sci-Fi","Thriller","Animation","Crime","Documentary","Family","Romance"}){
   List<JSONObject> group=new ArrayList<>();
   for(JSONObject m:all)if(DiscoverFilter.accepts(m,genre,0))group.add(m);
   if(shelf(genre,group,4)&&++genres==4)break;
  }
  if(lines.isEmpty()){a.status.setText("No titles available");return;}
  a.status.setText(shown.size()+" titles · "+lines.size()+" rows · ↑ ↓ change rows · ← → browse · Hold OK for options");
  ScrollView scroll=(ScrollView)a.rows.getParent();
  scroll.setOnScrollChangeListener((v,x,y,ox,oy)->loadVisible());
  a.focus();
  a.rows.post(this::loadVisible);
 }
 void loadVisible(){if(token==a.generation)for(Runnable load:loaders)load.run();}
 boolean shelf(String title,List<JSONObject> candidates,int minimum){
  List<JSONObject> items=new ArrayList<>();
  for(JSONObject m:candidates){
   if(!shown.contains(m.optString("id")))items.add(m);
   if(items.size()==20)break;
  }
  if(items.size()<minimum)return false;
  int rowIndex=lines.size();
  List<View> cards=new ArrayList<>();lines.add(cards);
  TextView heading=a.text(title,16);
  heading.setTypeface(null,1);heading.setPadding(a.dp(4),a.dp(5),0,0);
  a.rows.addView(heading,new LinearLayout.LayoutParams(-1,a.dp(31)));
  HorizontalScrollView strip=new HorizontalScrollView(a);
  strip.setHorizontalScrollBarEnabled(false);strip.setFocusable(false);
  LinearLayout row=new LinearLayout(a);
  strip.addView(row);a.rows.addView(strip,new LinearLayout.LayoutParams(-1,a.dp(194)));
  boolean[] loaded=new boolean[items.size()];
  for(JSONObject m:items){
   int at=cards.size();
   String id=m.optString("id");shown.add(id);
   View card=PosterCard.create(a,m,"browse:"+type+":"+id,()->{
    a.selected=m;a.type=type;a.go(a::detail);
   });
   card.setOnLongClickListener(v->{CinemaLibrary.menu(a,m,type,()->{
    if(token==a.generation){a.restoreFocus=(String)v.getTag();a.browse(type);}
   });return true;});
   card.setOnKeyListener((v,key,e)->{
    if(key<19||key>22)return false;
    if(e.getAction()==KeyEvent.ACTION_DOWN){
     int r=rowIndex+(key==19?-1:key==20?1:0);
     if(r>=0&&r<lines.size()){
      List<View> dest=lines.get(r);
      int col=at+(key==21?-1:key==22?1:0);
      dest.get(Math.max(0,Math.min(dest.size()-1,col))).requestFocus();
     }
    }
    return true;
   });
   card.setOnFocusChangeListener(wrapFocus(card,strip,heading));
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(a.dp(105),a.dp(186));
   p.setMargins(a.dp(4),a.dp(4),a.dp(4),a.dp(4));row.addView(card,p);cards.add(card);
  }
  Runnable load=()->{
   if(token!=a.generation||!strip.getGlobalVisibleRect(new android.graphics.Rect()))return;
   int start=Math.max(0,strip.getScrollX()/a.dp(113)-1);
   int end=Math.min(items.size(),start+strip.getWidth()/a.dp(113)+4);
   for(int i=start;i<end;i++)if(!loaded[i]){
    loaded[i]=true;
    a.poster((ImageView)((LinearLayout)cards.get(i)).getChildAt(0),items.get(i).optString("poster"),token);
   }
  };
  loaders.add(load);strip.setOnScrollChangeListener((v,x,y,ox,oy)->load.run());
  return true;
 }
 View.OnFocusChangeListener wrapFocus(View card,HorizontalScrollView strip,TextView heading){
  View.OnFocusChangeListener previous=card.getOnFocusChangeListener();
  return (v,f)->{
   if(previous!=null)previous.onFocusChange(v,f);
   if(f)v.post(()->{
    if(token!=a.generation||!v.hasFocus())return;
    ScrollView parent=(ScrollView)a.rows.getParent();
    if(heading.getTop()<parent.getScrollY())parent.scrollTo(0,heading.getTop());
    else if(strip.getBottom()>parent.getScrollY()+parent.getHeight())parent.scrollTo(0,strip.getBottom()-parent.getHeight());
    loadVisible();
   });
  };
 }
}

