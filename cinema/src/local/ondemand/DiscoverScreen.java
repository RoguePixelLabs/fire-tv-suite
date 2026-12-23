package local.ondemand;
import android.view.*;import android.widget.*;import android.graphics.Color;import android.graphics.drawable.GradientDrawable;import org.json.*;import java.util.*;import java.util.concurrent.*;
/** Top navigation, a focus-driven feature panel and dense horizontal shelves. */
final class DiscoverScreen {
 static final boolean PHONE=false;
 final MainActivity a;final int token;final List<View> recommended=new ArrayList<>(),recent=new ArrayList<>(),shows=new ArrayList<>();Button[] tabs;LinearLayout nav;View contentFocus;LinearLayout movies,history,series;String lastPoster="";int lastTab;boolean enterWhenReady,closed;final ExecutorService previews=Executors.newSingleThreadExecutor();Future<?> pending;Runnable previewDelay;int previewVersion;JSONObject featured;String featuredType="movie";FrameLayout hero,art;TextView title,description,facts,kind;Button play,info,save,rate;ScrollView scroll;JSONArray movieData=new JSONArray(),seriesData=new JSONArray();
 DiscoverScreen(MainActivity app){a=app;a.screen("Cinema","");a.discover=this;token=a.generation;lastPoster=a.homePoster;show();}
 boolean active(){return !closed&&token==a.generation&&!a.isDestroyed();}
 int cardWidth(){return a.dp(PHONE?112:108);}
 int cardHeight(){return a.dp(PHONE?194:179);}
 void show(){
 a.page.removeAllViews();
 a.page.setOrientation(LinearLayout.VERTICAL);
 a.page.setPadding(0,0,0,0);
 a.page.setBackgroundColor(0xff080808);
 nav=new LinearLayout(a);
 nav.setOrientation(LinearLayout.HORIZONTAL);
 nav.setGravity(Gravity.CENTER);
 nav.setTag("home:navigation");
 nav.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xd0080808,0x80080808,0x00080808}));
 nav.setPadding(a.dp(8),0,a.dp(8),a.dp(6));
 String[] labels={"Movies","Series","Discover","Search"};

 Runnable[] navActions={()->a.go(()->a.browse("movie")),()->a.go(()->a.browse("series")),()->a.go(()->new DiscoverBrowser(a)),a::openSearch};
 tabs=new Button[labels.length];
 for(int i=0;i<labels.length;i++){
  final int index=i;

  Button button=a.button(labels[i],navActions[i]);
  if(labels[i].equals("Search"))button.setOnLongClickListener(v->{a.settings();return true;});
  tabs[i]=button;
  button.setTag("nav:"+labels[i]);
  button.setContentDescription(labels[i]);
  button.setSingleLine(true);
  button.setTextSize(14);
  MenuIcon icon=new MenuIcon(labels[i]);
  icon.setBounds(0,0,a.dp(16),a.dp(16));
  button.setCompoundDrawables(icon,null,null,null);
  button.setCompoundDrawablePadding(a.dp(6));
  styleTab(button,false);
  button.setGravity(Gravity.CENTER);

  LinearLayout.LayoutParams tabSize=new LinearLayout.LayoutParams(-2,a.dp(32));
  tabSize.leftMargin=tabSize.rightMargin=a.dp(3);
  button.setPadding(a.dp(10),0,a.dp(10),0);
  nav.addView(button,tabSize);
  button.setOnFocusChangeListener((view,focused)->{
   styleTab(button,focused);

   if(focused)lastTab=index;
  });
  button.setOnKeyListener((view,key,event)->{
   if(key!=21&&key!=22&&key!=19&&key!=20)return false;
   if(event.getAction()==KeyEvent.ACTION_DOWN){
    if(key==20)returnToContent();
    else if(key==21)tabs[Math.max(0,index-1)].requestFocus();
    else if(key==22)tabs[Math.min(tabs.length-1,index+1)].requestFocus();
   }
   return true;
  });
 }
 // Only the shelves move. Align by row heading instead of the focused card edge.
 scroll=new ScrollView(a){
  @Override protected int computeScrollDeltaToGetChildRectOnScreen(android.graphics.Rect rect){return 0;}
 };
 scroll.setTag("home:scroll");
 scroll.setFillViewport(true);
 scroll.setVerticalScrollBarEnabled(false);
 a.rows=new LinearLayout(a);
 a.rows.setOrientation(LinearLayout.VERTICAL);
 scroll.addView(a.rows);
 a.page.addView(scroll,new LinearLayout.LayoutParams(-1,cardHeight()+a.dp(44)));
 hero=new FrameLayout(a);hero.setTag("home:hero");hero.setBackgroundColor(0xff141414);a.page.addView(hero,0,new LinearLayout.LayoutParams(-1,0,1));
 art=new FrameLayout(a);hero.addView(art,new FrameLayout.LayoutParams(-1,-1));
 View shade=new View(a);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xff080808,0xe0080808,0x90080808,0x00080808}));hero.addView(shade,new FrameLayout.LayoutParams(-1,-1));View floor=new View(a);floor.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x00080808,0x00080808,0xff080808}));hero.addView(floor,new FrameLayout.LayoutParams(-1,-1));
 LinearLayout copy=new LinearLayout(a);copy.setOrientation(1);copy.setPadding(a.dp(PHONE?14:18),a.dp(PHONE?54:58),a.dp(14),a.dp(8));
 kind=a.text("FEATURED ON CINEMA",10);kind.setTextColor(0xffd7d7d7);kind.setLetterSpacing(.16f);copy.addView(kind);
 title=a.text("Find your next favorite",PHONE?27:29);title.setTag("home:feature-title");title.setTypeface(null,1);title.setMaxLines(2);title.setShadowLayer(4,0,1,Color.BLACK);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=a.dp(6);copy.addView(title,tp);
 facts=a.text("",11);facts.setTextColor(0xffcccccc);facts.setSingleLine(true);facts.setEllipsize(android.text.TextUtils.TruncateAt.END);copy.addView(facts);
 description=a.text("Browse movies and series, save your favorites, and pick up your recently watched titles.",PHONE?13:12);description.setTag("home:feature-description");description.setMaxLines(2);description.setEllipsize(android.text.TextUtils.TruncateAt.END);description.setLineSpacing(a.dp(2),1);LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2);dp.topMargin=a.dp(7);dp.bottomMargin=a.dp(10);copy.addView(description,dp);
 LinearLayout actions=new LinearLayout(a);play=action("▶ Play",()->openFeature());play.setTag("home:play");info=action("More info",()->{if(featured!=null)CinemaLibrary.information(a,featured,featuredType);});info.setTag("home:info");actions.addView(play,new LinearLayout.LayoutParams(a.dp(76),a.dp(27)));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(a.dp(88),a.dp(27));ip.leftMargin=a.dp(8);actions.addView(info,ip);copy.addView(actions);
 LinearLayout choices=new LinearLayout(a);save=action("+ My List",()->{if(featured!=null){CinemaLibrary.toggle(a,featured,featuredType);updateActions();}});save.setTag("home:save");rate=action("Rate",()->{if(featured!=null)CinemaLibrary.ratingMenu(a,featured,featuredType,this::refreshTastes);});rate.setTag("home:rate");choices.addView(save,new LinearLayout.LayoutParams(a.dp(90),a.dp(23)));choices.addView(rate,new LinearLayout.LayoutParams(a.dp(57),a.dp(23)));copy.addView(choices);
 FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(PHONE?-1:a.dp(440),-1);hero.addView(copy,cp);
 hero.addView(nav,new FrameLayout.LayoutParams(-1,a.dp(54),Gravity.TOP));
 history=shelf("Recently watched");fillRecent();movies=shelf("Recommended movies");movies.addView(a.text("Loading movies…",12));series=shelf("Popular series");series.addView(a.text("Loading series…",12));
 wireHero();if(a.restoreFocus.isEmpty())tabs[0].requestFocus();else restore(false);
 loadCatalog("movie");loadCatalog("series");
 a.migrateHistory(()->{if(active()){fillRecent();restore(true);}});
 }
 Button action(String label,Runnable run){Button b=a.button(label,run);b.setTextSize(12);b.setPadding(a.dp(8),0,a.dp(8),0);b.setMinHeight(0);b.setMinimumHeight(0);b.setTextColor(Color.WHITE);b.setBackground(a.shape(0xff333333,0,4));b.setOnFocusChangeListener((v,f)->{b.setTextColor(f?Color.BLACK:Color.WHITE);b.setBackground(a.shape(f?Color.WHITE:0xff333333,0,4));});return b;}
 static final class MenuIcon extends android.graphics.drawable.Drawable {
  final android.graphics.Paint pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  final String label;
  MenuIcon(String name){
   label=name;
   pen.setStyle(android.graphics.Paint.Style.STROKE);
   pen.setStrokeWidth(2);
   pen.setStrokeCap(android.graphics.Paint.Cap.ROUND);
   pen.setStrokeJoin(android.graphics.Paint.Join.ROUND);
  }
  void color(int c){pen.setColor(c);invalidateSelf();}
  public void setAlpha(int alpha){pen.setAlpha(alpha);invalidateSelf();}
  public void setColorFilter(android.graphics.ColorFilter filter){pen.setColorFilter(filter);invalidateSelf();}
  public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
  public void draw(android.graphics.Canvas c){
   android.graphics.Rect bounds=getBounds();
   c.save();
   c.translate(bounds.left,bounds.top);
   c.scale(bounds.width()/24f,bounds.height()/24f);
   android.graphics.Path path=new android.graphics.Path();
   switch(label){
    case "Movies":
     c.drawRoundRect(2,4,22,20,2,2,pen);
     c.drawLine(2,10,22,10,pen);
     for(int x=4;x<=16;x+=6)c.drawLine(x,4,x+4,10,pen);
     break;
    case "Series":
     c.drawRoundRect(2,4,22,17,3,3,pen);
     c.drawLine(8,21,16,21,pen);
     path.moveTo(10,8);path.lineTo(15,10.5f);path.lineTo(10,13);path.close();
     break;
    case "Discover":
     c.drawCircle(12,12,10,pen);
     path.moveTo(17,7);path.lineTo(14,14);path.lineTo(7,17);path.lineTo(10,10);path.close();
     break;
    case "Search":
     c.drawCircle(10,10,7.5f,pen);
     c.drawLine(15.5f,15.5f,21.5f,21.5f,pen);
     break;
   }
   c.drawPath(path,pen);
   c.restore();
  }
 }
 void styleTab(Button button,boolean focused){
  button.setTextColor(focused?Color.BLACK:Color.WHITE);
  ((MenuIcon)button.getCompoundDrawables()[0]).color(focused?Color.BLACK:Color.WHITE);
  button.setBackground(a.shape(focused?Color.WHITE:0x881c1e28,focused?Color.WHITE:0x28ffffff,10));
 }
 void enterMenu(View from){
  contentFocus=from;
  tabs[lastTab].requestFocus();
 }
 void returnToContent(){
  View target=contentFocus;
  if(target==null||!target.isAttachedToWindow())target=lastPoster.isEmpty()?null:a.page.findViewWithTag(lastPoster);
  if(target==null)target=play;
  target.requestFocus();
 }
 void loadCatalog(String type){final Api api=a.api;a.worker.submit(()->{try{JSONArray data=api.get(Api.META+"/catalog/"+type+"/top.json",true).optJSONArray("metas");a.clock.post(()->{if(!active())return;if(type.equals("movie")){movieData=data;fill(movies,recommended,CinemaLibrary.ranked(a,data,type),"recommended",type);if(featured==null&&!recommended.isEmpty()){JSONObject first=CinemaLibrary.ranked(a,data,type).optJSONObject(0);feature(first,"movie");}}else{seriesData=data;fill(series,shows,CinemaLibrary.ranked(a,data,type),"popular",type);}restore(true);});}catch(Exception e){a.clock.post(()->{if(!active())return;LinearLayout row=type.equals("movie")?movies:series;row.removeAllViews();row.addView(a.button("Could not load "+(type.equals("movie")?"movies":"series")+" · Retry",()->loadCatalog(type)));});}});}
 LinearLayout shelf(String label){TextView heading=a.text(label,PHONE?18:16);heading.setTypeface(null,1);heading.setPadding(a.dp(18),a.dp(7),0,a.dp(5));a.rows.addView(heading,new LinearLayout.LayoutParams(-1,a.dp(34)));HorizontalScrollView h=new HorizontalScrollView(a);h.setHorizontalScrollBarEnabled(false);h.setFocusable(false);h.setClipToPadding(false);h.setPadding(a.dp(18),a.dp(4),a.dp(18),a.dp(4));LinearLayout row=new LinearLayout(a);row.setClipChildren(false);h.addView(row);a.rows.addView(h,new LinearLayout.LayoutParams(-1,cardHeight()+a.dp(10)));return row;}
 void fillRecent(){JSONArray data=new JSONArray();for(JSONObject m:WatchLibrary.recent(a))data.put(m);fill(history,recent,data,"recent","");View historyStrip=(View)history.getParent();historyStrip.getLayoutParams().height=recent.isEmpty()?a.dp(32):cardHeight()+a.dp(10);historyStrip.requestLayout();if(recent.isEmpty())history.addView(a.text("Your watched movies and series will appear here.",12));}
 void fill(LinearLayout row,List<View> cards,JSONArray data,String label,String media){String focus=a.getCurrentFocus()==null?"":String.valueOf(a.getCurrentFocus().getTag());row.removeAllViews();cards.clear();if(data!=null)for(int i=0;i<Math.min(30,data.length());i++){JSONObject m=data.optJSONObject(i);if(m==null)continue;String type=media.isEmpty()?m.optString("type","movie"):media;View card=PosterCard.create(a,m,"home:"+label+":"+type+":"+m.optString("id"),()->open(m,type));View.OnFocusChangeListener previous=card.getOnFocusChangeListener();card.setOnFocusChangeListener((v,f)->{if(previous!=null)previous.onFocusChange(v,f);if(f){lastPoster=String.valueOf(v.getTag());a.homePoster=lastPoster;feature(m,type);alignShelf(row,v);}});card.setOnLongClickListener(v->{CinemaLibrary.menu(a,m,type,this::refreshTastes);return true;});LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(cardWidth(),cardHeight());p.rightMargin=a.dp(9);row.addView(card,p);cards.add(card);}wire();View keep=a.page.findViewWithTag(focus);if(keep!=null)keep.requestFocus();if(enterWhenReady&&!firstRow().isEmpty()){enterWhenReady=false;remembered().requestFocus();}}
 void feature(JSONObject m,String type){if(m==null)return;featured=m;featuredType=type;int version=++previewVersion;if(previewDelay!=null)a.clock.removeCallbacks(previewDelay);if(pending!=null)pending.cancel(true);paintFeature(m,type,true);final Api api=a.api;previewDelay=()->{if(!active()||version!=previewVersion)return;pending=previews.submit(()->{try{JSONObject full=api.meta(type,m.optString("id"));a.clock.post(()->{if(active()&&version==previewVersion){featured=full;paintFeature(full,type,true);}});}catch(Exception ignored){}});};a.clock.postDelayed(previewDelay,300);}
 void paintFeature(JSONObject m,String type,boolean image){title.setText(m.optString("name"));kind.setText(type.equals("series")?"CINEMA SERIES":"CINEMA FILM");String genres=SelectionInfo.value(m,"genres");facts.setText(m.optString("releaseInfo")+(m.optString("runtime").isEmpty()?"":" · "+m.optString("runtime"))+(genres.isEmpty()?"":" · "+genres));description.setText(m.optString("description",type.equals("series")?"Explore seasons and episodes.":"Choose a source to watch, or see more information."));play.setText(type.equals("series")?"Episodes":"▶ Play");updateActions();if(image){String url=m.optString("background",m.optString("fanart",m.optString("poster")));if(!url.isEmpty()){ImageView backdrop=new ImageView(a);backdrop.setTag("home:backdrop");backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);art.removeAllViews();art.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));a.artwork(backdrop,url,token,1920,1080,"");}}}
 void updateActions(){if(featured!=null){save.setText(CinemaLibrary.saved(a,featured,featuredType)?"✓ My List":"+ My List");rate.setText(CinemaLibrary.rating(a,featured,featuredType)>0?"Liked":"Rate");}}
 void refreshTastes(){fill(movies,recommended,CinemaLibrary.ranked(a,movieData,"movie"),"recommended","movie");fill(series,shows,CinemaLibrary.ranked(a,seriesData,"series"),"popular","series");fillRecent();updateActions();}
 void openFeature(){if(featured!=null)open(featured,featuredType);}
 void open(JSONObject m,String type){View focused=a.getCurrentFocus();if(focused!=null&&String.valueOf(focused.getTag()).startsWith("home:"))a.homePoster=String.valueOf(focused.getTag());a.selected=m;a.type=type;a.go(a::detail);}
 List<View> firstRow(){return !recent.isEmpty()?recent:!recommended.isEmpty()?recommended:shows;}
 View first(){List<View> row=firstRow();return row.isEmpty()?tabs[0]:row.get(0);}
 View remembered(){
  List<View> row=firstRow();
  if(row.isEmpty()){enterWhenReady=true;return play;}
  View previous=lastPoster.isEmpty()?null:a.page.findViewWithTag(lastPoster);
  return previous!=null&&(recent.contains(previous)||recommended.contains(previous)||shows.contains(previous))?previous:row.get(0);
 }
 boolean backToMenu(){View f=a.getCurrentFocus();if(f!=null&&f!=tabs[lastTab]&&(String.valueOf(f.getTag()).startsWith("home:"))){enterMenu(f);return true;}return false;}
 void alignShelf(LinearLayout row,View card){
  View strip=(View)row.getParent();
  View heading=a.rows.getChildAt(a.rows.indexOfChild(strip)-1);
  card.postOnAnimation(()->{
   if(!active()||!card.hasFocus())return;
   scroll.smoothScrollTo(0,heading.getTop());
  });
 }
 void wireHero(){Button[] bs={play,info,save,rate};for(int i=0;i<bs.length;i++){final int at=i;bs[i].setOnKeyListener((v,k,e)->{if((k==19||(k==21&&at==0))){if(e.getAction()==0)enterMenu(v);return true;}View next=k==20?remembered():k==21?bs[at-1]:k==22?bs[Math.min(bs.length-1,at+1)]:null;if(next==null)return false;if(e.getAction()==0)next.requestFocus();return true;});}}
 View vertical(View from,List<View> target){if(target.isEmpty())return from;int[] p=new int[2];from.getLocationOnScreen(p);int center=p[0]+from.getWidth()/2,best=Integer.MAX_VALUE;View result=target.get(0);for(View v:target){int[] q=new int[2];v.getLocationOnScreen(q);int distance=Math.abs(q[0]+v.getWidth()/2-center);if(distance<best){best=distance;result=v;}}return result;}
 void wire(){
  wireRow(recent,null,recommended.isEmpty()?shows:recommended);
  wireRow(recommended,recent.isEmpty()?null:recent,shows);
  wireRow(shows,!recommended.isEmpty()?recommended:recent.isEmpty()?null:recent,null);
 }
 void wireRow(List<View> cards,List<View> above,List<View> below){for(int i=0;i<cards.size();i++){final int at=i;cards.get(i).setOnKeyListener((v,k,e)->{if(k==21&&at==0){if(e.getAction()==0)enterMenu(v);return true;}View next=k==21?cards.get(at-1):k==22?cards.get(Math.min(cards.size()-1,at+1)):k==19?(above==null?play:vertical(v,above)):k==20?(below==null?v:vertical(v,below)):null;if(next==null)return false;if(e.getAction()==0)next.requestFocus();return true;});}}
 void restore(boolean loaded){if(!a.restoreFocus.isEmpty()){View v=a.page.findViewWithTag(a.restoreFocus);if(v!=null){v.requestFocus();a.restoreFocus="";return;}if(!loaded)return;}View f=a.getCurrentFocus();if(f==null||!f.isAttachedToWindow())first().requestFocus();}
 void close(){closed=true;if(previewDelay!=null)a.clock.removeCallbacks(previewDelay);if(pending!=null)pending.cancel(true);previews.shutdownNow();}
}
