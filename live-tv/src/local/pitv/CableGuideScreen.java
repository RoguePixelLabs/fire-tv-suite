package local.pitv;

import android.graphics.*;import android.graphics.drawable.GradientDrawable;
import android.view.*;import android.widget.*;import org.json.*;import java.util.*;

/** A single guide surface with navigation, groups, preview and schedules. */
final class CableGuideScreen extends LinearLayout { static final java.util.regex.Pattern PREFIX=java.util.regex.Pattern.compile("(?i)^(US|USA|UK|GB|CA|AU|NZ)[|:]\\s*");
 final IptvActivity app;JSONArray channels;final List<GuideModel.Channel> model;
 ProgramGuideView grid;final GuidePreview preview;TextView groupName;JSONArray boundSource;String boundGroup;int boundRules;
 final TextView programme,schedule,description,technical,next,status;
 final ListView groups;final ArrayList<String> names=new ArrayList<>(),ids=new ArrayList<>();
 TextView nowTool,dayTool;String activeSection="TV";final Map<String,TextView> sections=new HashMap<>();FrameLayout listArea;GuideCatalogPanel catalog;boolean catalogActive=false;LinearLayout groupColumn,navigation;boolean menuFocusOnLoad=false; boolean groupsOpen=false; final android.os.Handler clockHandler=new android.os.Handler();
 String selectedStream="";int selectedIndex=-1;final Set<String> logos=new HashSet<>(),shortRequests=new HashSet<>();
 CableGuideScreen(IptvActivity activity,JSONArray source){
  super(activity);app=activity;app.mark("build "+source.length());channels=filteredChannels(source);app.mark("filtered "+channels.length());boundSource=source;boundGroup=app.liveGroup;boundRules=displayRules();model=new ArrayList<>();setOrientation(VERTICAL);setBackgroundColor(0xff101115);setPadding(dp(6),dp(5),dp(12),dp(6));
  LinearLayout header=new LinearLayout(app);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView heading=text("Live TV",18);heading.setTypeface(Typeface.DEFAULT_BOLD);heading.setTextColor(Color.WHITE);heading.setPadding(dp(6),0,0,0);
  header.addView(heading,new LayoutParams(0,-1,1));
  TextClock clock=new TextClock(app);clock.setTextColor(Color.WHITE);clock.setTextSize(13);clock.setGravity(Gravity.CENTER);clock.setFormat12Hour("h:mm a");clock.setFormat24Hour("HH:mm");
  header.addView(clock,new LayoutParams(dp(104),-1));addView(header,new LayoutParams(-1,dp(38)));
  LinearLayout body=new LinearLayout(app);LayoutParams bodyLp=new LayoutParams(-1,0,1);bodyLp.topMargin=dp(6);addView(body,bodyLp);
  navigation=new LinearLayout(app);navigation.setOrientation(VERTICAL);navigation.setBackgroundColor(0xff18191f);body.addView(navigation,new LayoutParams(dp(28),-1));
  nav(navigation,"TV",()->{if(app.liveGroup.equals("@adults")){app.leaveVelvet();showTv();app.openLive(false);}else{if(catalogActive)showTv();showGroups();}},true);
  nav(navigation,"Movies",()->showCatalog("vod"),false);
  nav(navigation,"Series",()->showCatalog("series"),false);
  nav(navigation,"Velvet",()->app.requestVelvet(),false);
  nav(navigation,"Search",this::search,false);
  View space=new View(app);navigation.addView(space,new LayoutParams(1,0,1));
  nav(navigation,"Settings",this::settings,false);
  nav(navigation,"Home",app::exitToLauncher,false);
  groupColumn=new LinearLayout(app);groupColumn.setOrientation(VERTICAL);groupColumn.setPadding(dp(5),0,dp(12),0);body.addView(groupColumn,new LayoutParams(dp(202),-1));groupColumn.setVisibility(GONE);
  TextView groupTitle=text("CHANNEL GROUPS",10);groupTitle.setLetterSpacing(.08f);groupTitle.setTextColor(TvStyle.SILVER);groupColumn.addView(groupTitle,new LayoutParams(-1,dp(26)));
  nav(groupColumn,app.languageLabel()+" ▾",()->app.languageSettings(this::changeLanguage),false);
  languageButton=(TextView)groupColumn.getChildAt(groupColumn.getChildCount()-1);
  rebuildGroups();
  groups=new ListView(app);groups.setDividerHeight(0);groups.setSelector(shape(0xff454366,ACCENT));groups.setAdapter(new BaseAdapter(){public int getCount(){return names.size();}public Object getItem(int i){return names.get(i);}public long getItemId(int i){return i;}public View getView(int i,View old,android.view.ViewGroup parent){TextView row=text(names.get(i),11);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(3),dp(6),dp(3));row.setSingleLine(true);row.setEllipsize(android.text.TextUtils.TruncateAt.END);row.setMinHeight(dp(26));if(ids.get(i).equals(app.liveGroup)){row.setTextColor(ACCENT);row.setBackgroundColor(0xff302f46);}return row;}});groupColumn.addView(groups,new LayoutParams(-1,0,1));groups.setOnItemClickListener((p,v,i,id)->selectGroup(ids.get(i),names.get(i)));groups.setOnKeyListener((v,key,e)->{if(key==KeyEvent.KEYCODE_DPAD_RIGHT&&e.getAction()==KeyEvent.ACTION_DOWN){gridFocus();return true;}if(key==KeyEvent.KEYCODE_DPAD_LEFT&&e.getAction()==KeyEvent.ACTION_DOWN){navigation.getChildAt(0).requestFocus();return true;}return false;});
  LinearLayout content=new LinearLayout(app);content.setOrientation(VERTICAL);content.setPadding(dp(9),0,0,0);body.addView(content,new LayoutParams(0,-1,1));
  LinearLayout overview=new LinearLayout(app);overview.setPadding(0,0,0,dp(6));overview.setBackgroundColor(0xff101115);content.addView(overview,new LayoutParams(-1,dp(213)));
  preview=new GuidePreview(app);app.guidePreview=preview;LayoutParams previewLp=new LayoutParams(dp(368),dp(207));previewLp.rightMargin=dp(12);overview.addView(preview,previewLp);
  LinearLayout info=new LinearLayout(app);info.setOrientation(VERTICAL);overview.addView(info,new LayoutParams(0,-1,1));programme=text("Choose a channel",21);programme.setTypeface(Typeface.DEFAULT_BOLD);programme.setMaxLines(1);programme.setEllipsize(android.text.TextUtils.TruncateAt.END);schedule=text("",12);schedule.setSingleLine(true);schedule.setEllipsize(android.text.TextUtils.TruncateAt.END);schedule.setTextColor(ACCENT);description=text("",12);description.setMaxLines(3);next=text("",11);next.setMaxLines(1);next.setTextColor(TvStyle.SILVER);technical=text("",10);technical.setVisibility(GONE);technical.setMaxLines(2);technical.setEllipsize(android.text.TextUtils.TruncateAt.END);technical.setTextColor(TvStyle.SILVER);info.addView(programme);info.addView(schedule);info.addView(description,new LayoutParams(-1,0,1));LinearLayout timing=new LinearLayout(app);timing.setGravity(Gravity.CENTER_VERTICAL);
  progress=new ProgressBar(app,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(1000);
  progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
  timing.addView(progress,new LayoutParams(0,dp(12),1));remaining=text("",11);remaining.setPadding(dp(10),0,0,0);timing.addView(remaining);
  info.addView(timing,new LayoutParams(-1,dp(21)));timing.setVisibility(GONE);info.addView(next);info.addView(technical);preview.information=message->technical.setText(message);preview.setFocusable(true);preview.setClickable(true);preview.setOnClickListener(v->{if(selectedIndex>=0)tune(model.get(selectedIndex));});preview.setOnFocusChangeListener((v,f)->preview.setBackground(shape(0xff0d0e12,f?ACCENT:0xff33343e)));
  LinearLayout tools=new LinearLayout(app);tools.setGravity(Gravity.CENTER_VERTICAL);LayoutParams toolsLp=new LayoutParams(-1,dp(33));toolsLp.topMargin=dp(4);content.addView(tools,toolsLp);
  activeSection=app.liveGroup.equals("@adults")?"Velvet":"TV";paintSections();groupName=text(app.liveGroupName+" · "+channels.length()+" channels",12);groupName.setSingleLine(true);groupName.setEllipsize(android.text.TextUtils.TruncateAt.END);tools.addView(groupName,new LayoutParams(0,-1,1));
  nowTool=tool(tools,"Now",()->{if(catalogActive)catalog.back();else{gridFocus();grid.jump(System.currentTimeMillis());}});dayTool=tool(tools,"Day",()->{if(catalogActive)catalog.categories();else chooseDay();});tool(tools,"Options",()->options());
  for(int t=0;t<tools.getChildCount();t++){View holder=tools.getChildAt(t);if(holder instanceof LinearLayout){View button=((LinearLayout)holder).getChildAt(0);if(button!=null)button.setOnKeyListener((v,key,e)->{if(e.getAction()==KeyEvent.ACTION_DOWN&&key==KeyEvent.KEYCODE_DPAD_DOWN){gridFocus();return true;}return false;});}}

  for(int i=0;i<channels.length();i++){JSONObject ch=channels.optJSONObject(i);GuideModel.Channel item=new GuideModel.Channel();item.name=PREFIX.matcher(ch.optString("name")).replaceFirst("");item.logo=ch.optString("stream_icon");item.sourceIndex=i;item.programs=app.lazyPrograms(ch);model.add(item);}
  int initialSelection=app.liveSelection;grid=new ProgramGuideView(app,model,new ProgramGuideView.Host(){public void selected(GuideModel.Channel ch,GuideModel.Program ep){selection(ch,ep);}public void activate(GuideModel.Channel ch,GuideModel.Program ep){watch(ch,ep);}public Bitmap logo(String url,Runnable ready){return image(url,ready);}});
  grid.preferredChannelWidth=dp(268);grid.channelWidth=grid.preferredChannelWidth;grid.rowHeight=dp(40);grid.span=2*GuideModel.HOUR;grid.optionsAction=()->options();grid.menuAction=()->showGroups();grid.topAction=()->nowTool.requestFocus();grid.row=Math.min(initialSelection,Math.max(0,model.size()-1));listArea=new FrameLayout(app);content.addView(listArea,new LayoutParams(-1,0,1));listArea.addView(grid,new FrameLayout.LayoutParams(-1,-1));catalog=new GuideCatalogPanel(this);catalog.setVisibility(GONE);listArea.addView(catalog,new FrameLayout.LayoutParams(-1,-1));
  status=text("↑↓ Browse     ← Groups     → Schedule     OK Preview / Watch     Hold OK Options     CH ± Page     Back Return",10);status.setGravity(Gravity.CENTER);status.setTextSize(11);status.setSingleLine(true);status.setTextColor(TvStyle.SILVER);status.setPadding(0,dp(7),0,0);content.addView(status);
  app.guideModelCache=model;app.guideSourceCache=channels;app.activeProgramGuide=grid;app.guideModelKey="";restoreBookmark();post(()->{grid.requestFocus();grid.keepVisible();grid.notifySelection();if(app.cableScreen==this&&!app.liveGroup.isEmpty()&&!app.liveGroup.startsWith("@")&&!ids.contains(app.liveGroup)&&!listedLanguage.equals("en")&&!listedLanguage.equals("all"))changeLanguage();});
 }
 final TextView languageButton;
 String listedLanguage;
 boolean reopenGroups;
 String languageGroupKey(String code){return "tvGroupByLanguage_"+app.favoriteKey()+"_"+code;}
 void rebuildGroups(){
  listedLanguage=app.languageChoice();
  languageButton.setText(app.languageLabel()+" ▾");
  names.clear();ids.clear();
  if(app.m3uMode&&app.playlist!=null){
   Set<String> added=new HashSet<>();
   for(Playlist.Entry item:app.playlist){
    String name=item.group;
    if(name!=null&&!name.isEmpty()&&added.add(name)&&!AdultGroups.matches(name)&&ChannelLanguage.matches("",name,"",listedLanguage)){
     names.add(name);ids.add(name);
    }
   }
  }else{
   try{
    JSONArray cats=new JSONArray(app.store.get("language-groups_"+app.favoriteKey()));
    for(int i=0;i<cats.length();i++){
     JSONObject c=cats.optJSONObject(i);if(c==null)continue;
     String name=c.optString("category_name"),id=c.optString("category_id");
     if(!id.isEmpty()&&!AdultGroups.matches(name)&&ChannelLanguage.matches("",name,"",listedLanguage)){
      names.add(name);ids.add(id);
     }
    }
   }catch(Exception ignored){}
  }
 }
 void changeLanguage(){
  if(app.liveGroup.equals("@adults")){app.liveChannels(app.liveSource);return;}
  if(!app.demo&&ids.contains(app.liveGroup))
   app.getPreferences(0).edit().putString(languageGroupKey(listedLanguage),app.liveGroup).apply();
  rebuildGroups();
  ((BaseAdapter)groups.getAdapter()).notifyDataSetChanged();
  String saved=app.demo?null:app.getPreferences(0).getString(languageGroupKey(listedLanguage),null);
  int index=ids.indexOf(saved);
  if(index<0)index=0;
  reopenGroups=true;
  if(ids.isEmpty())selectGroup("","All channels");else selectGroup(ids.get(index),names.get(index));
 }
 void showCatalog(String kind){if(app.leaveVelvet())app.openLive(false);activeSection=kind.equals("vod")?"Movies":"Series";paintSections();nowTool.setText("Back");dayTool.setText("Groups");saveBookmark();catalogActive=true;updateProgress(null);groupsOpen=false;paintSections();groupColumn.setVisibility(GONE);grid.setVisibility(GONE);catalog.setVisibility(VISIBLE);catalog.open(kind);status.setText("↑↓ Browse   OK Open / Watch   Back Previous list   TV Live guide");}
 void showTv(){activeSection=app.liveGroup.equals("@adults")?"Velvet":"TV";paintSections();nowTool.setText("Now");dayTool.setText("Day");catalog.cancel();catalogActive=false;catalog.setVisibility(GONE);grid.setVisibility(VISIBLE);groupName.setText(app.liveGroupName+" · "+channels.length()+" channels");status.setText("↑↓ Browse     ← Groups     → Schedule     OK Preview / Watch     Hold OK Options     CH ± Page     Back Return");gridFocus();grid.notifySelection();}
 int displayRules(){return app.guideRules()^app.getSharedPreferences("television",0).getAll().hashCode()^app.getSharedPreferences("channel-language",0).getAll().hashCode()^app.getSharedPreferences("hidden-channels",0).getAll().hashCode()^app.favorites.toString().hashCode();}
 JSONArray filteredChannels(JSONArray source){JSONArray filtered=app.languageChannels(source);JSONArray channels=new JSONArray();for(int i=0;i<filtered.length();i++){JSONObject item=filtered.optJSONObject(i);if(app.liveGroup.equals("@adults")||app.liveGroup.isEmpty()||app.liveGroup.equals("@favorites")&&app.isFavorite("live",item)||app.liveGroup.equals(item.optString("category_id",item.optString("group"))))channels.put(item);}if(app.getSharedPreferences("television",0).getBoolean("sortAZ",false)){ArrayList<JSONObject> sorted=new ArrayList<>();for(int i=0;i<channels.length();i++)sorted.add(channels.optJSONObject(i));Collections.sort(sorted,(a,b)->a.optString("name").compareToIgnoreCase(b.optString("name")));while(channels.length()>0)channels.remove(channels.length()-1);for(JSONObject item:sorted)channels.put(item);} return channels;}
 void bindSource(JSONArray source){if(reopenGroups){reopenGroups=false;post(()->{if(app.cableScreen==this)showGroups();});}if(menuFocusOnLoad){menuFocusOnLoad=false;post(()->focusSection());}if(!catalogActive){activeSection=app.liveGroup.equals("@adults")?"Velvet":"TV";paintSections();}if(boundSource==source&&boundGroup.equals(app.liveGroup)&&boundRules==displayRules())return;boolean sameGroup=boundGroup.equals(app.liveGroup);JSONObject position=bookmark();saveBookmark();boundSource=source;boundGroup=app.liveGroup;boundRules=displayRules();channels=filteredChannels(source);model.clear();for(int i=0;i<channels.length();i++){JSONObject ch=channels.optJSONObject(i);GuideModel.Channel item=new GuideModel.Channel();item.name=PREFIX.matcher(ch.optString("name")).replaceFirst("");item.logo=ch.optString("stream_icon");item.sourceIndex=i;item.programs=app.lazyPrograms(ch);model.add(item);}selectedIndex=-1;grid.row=Math.min(app.liveSelection,Math.max(0,model.size()-1));grid.firstRow=0;if(sameGroup)applyBookmark(position);else restoreBookmark();groupName.setText(app.liveGroupName+" · "+channels.length()+" channels");app.guideModelCache=model;app.guideSourceCache=channels;app.activeProgramGuide=grid;app.guideModelKey="";grid.keepVisible();grid.notifySelection();grid.invalidate();if(model.isEmpty()){updateProgress(null);programme.setText("No channels in this group");schedule.setText("");description.setText("");next.setText("");}gridFocus();}
 String bookmarkKey(){return app.favoriteKey()+":"+app.liveGroup;}
 JSONObject bookmark(){JSONObject b=new JSONObject();try{b.put("channel",grid.row>=0&&grid.row<model.size()?channels.optJSONObject(model.get(grid.row).sourceIndex).optString("stream_id"):"");b.put("row",grid.row);b.put("first",grid.firstRow);b.put("time",grid.selectedTime);b.put("window",grid.window);b.put("follow",grid.followNow);}catch(Exception ignored){}return b;}
 void saveBookmark(){if(!app.demo&&grid!=null)app.getSharedPreferences("guide-position",0).edit().putString(app.favoriteKey()+":"+boundGroup,bookmark().toString()).apply();}
 void restoreBookmark(){try{String value=app.getSharedPreferences("guide-position",0).getString(bookmarkKey(),null);if(value!=null){applyBookmark(new JSONObject(value));long now=System.currentTimeMillis();if(grid.followNow||grid.selectedTime<now){grid.followNow=true;grid.selectedTime=now;grid.window=now/(30*GuideModel.MINUTE)*(30*GuideModel.MINUTE);}}}catch(Exception ignored){}}
 void applyBookmark(JSONObject b){if(b==null||model.isEmpty())return;String id=b.optString("channel");int row=-1;for(int i=0;i<model.size();i++){JSONObject ch=channels.optJSONObject(model.get(i).sourceIndex);if(ch!=null&&id.equals(ch.optString("stream_id"))){row=i;break;}}if(row<0)row=Math.max(0,Math.min(b.optInt("row",0),model.size()-1));grid.row=row;int offset=Math.max(0,b.optInt("row",row)-b.optInt("first",0));grid.firstRow=Math.max(0,row-offset);grid.followNow=b.optBoolean("follow",true);grid.selectedTime=grid.followNow?System.currentTimeMillis():b.optLong("time",System.currentTimeMillis());grid.window=b.optLong("window",grid.window);if(grid.getHeight()>0)grid.keepVisible();}
 boolean containsChannel(String id){for(int i=0;i<channels.length();i++){JSONObject ch=channels.optJSONObject(i);if(ch!=null&&id.equals(ch.optString("stream_id")))return true;}return false;}
 void focusChannel(String id){for(int i=0;i<model.size();i++){JSONObject ch=channels.optJSONObject(model.get(i).sourceIndex);if(ch!=null&&id.equals(ch.optString("stream_id"))){grid.row=i;grid.keepVisible();grid.notifySelection();grid.invalidate();return;}}}
 int dp(int n){return TvStyle.dp(app,n);}TextView text(String value,int size){return TvStyle.text(app,value,size);}
 GradientDrawable shape(int fill,int border){GradientDrawable d=new GradientDrawable();d.setColor(fill);d.setCornerRadius(dp(8));d.setStroke(dp(1),border);return d;}
 static final class GuideIcon extends android.graphics.drawable.Drawable {
  final android.graphics.Paint pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  final String label;
  GuideIcon(String name){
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
    case "TV":
     c.drawRoundRect(2,6,22,21,3,3,pen);
     path.moveTo(7,1);path.lineTo(12,6);path.lineTo(17,1);break;
    case "Velvet":
     c.drawRoundRect(5,10,19,21,2,2,pen);c.drawArc(8,2,16,18,180,180,false,pen);c.drawPoint(12,15,pen);break;
    case "Search":
     c.drawCircle(10,10,7,pen);c.drawLine(15,15,22,22,pen);break;
    case "Settings":
     for(int i=0;i<8;i++){c.save();c.rotate(45*i,12,12);c.drawLine(12,2,12,4.5f,pen);c.restore();}
     c.drawCircle(12,12,7.5f,pen);c.drawCircle(12,12,3,pen);break;
    case "Home":
     path.moveTo(2,11);path.lineTo(12,2);path.lineTo(22,11);path.moveTo(5,9);path.lineTo(5,21);path.lineTo(19,21);path.lineTo(19,9);break;
   }
   c.drawPath(path,pen);c.restore();
  }
 }
 static final int ACCENT=0xffbab7ff;
 ProgressBar progress;TextView remaining;
 void paintSections(){
  for(Map.Entry<String,TextView> item:sections.entrySet()){
   TextView v=item.getValue();boolean selected=item.getKey().equals(activeSection);
   v.setBackground(shape(v.isFocused()?Color.WHITE:selected?ACCENT:0,0));
   v.setTextColor(v.isFocused()||selected?0xff12131b:Color.WHITE);
   ((GuideIcon)v.getCompoundDrawables()[0]).color(v.getCurrentTextColor());
  }
 }
 void expandRail(boolean wide){
  navigation.getLayoutParams().width=dp(wide?90:28);
  for(Map.Entry<String,TextView> item:sections.entrySet())item.getValue().setText(wide?item.getKey():"");
  navigation.requestLayout();
 }
 void railItem(String name,Runnable action){
  TextView b=text("",11);b.setContentDescription(name);b.setGravity(Gravity.CENTER_VERTICAL);b.setFocusable(true);b.setClickable(true);
  GuideIcon icon=new GuideIcon(name);icon.setBounds(0,0,dp(14),dp(14));b.setCompoundDrawables(icon,null,null,null);
  b.setPadding(dp(7),0,0,0);b.setCompoundDrawablePadding(dp(6));b.setSingleLine(true);
  sections.put(name,b);b.setOnClickListener(v->action.run());
  b.setOnKeyListener((v,k,e)->{
   if(k!=22&&!(k==19&&name.equals("TV")))return false;
   if(e.getAction()==0){if(k==22){if(groupsOpen)focusGroups();else gridFocus();}}
   return true;
  });
  b.setOnFocusChangeListener((v,f)->{
   if(f)expandRail(true);else navigation.post(()->{if(!navigation.hasFocus())expandRail(false);});
   paintSections();
  });
  navigation.addView(b,new LayoutParams(-1,dp(30)));
 }
 void updateProgress(GuideModel.Program ep){
  long now=System.currentTimeMillis();
  boolean live=ep!=null&&ep.start<=now&&ep.end>now;
  ((View)progress.getParent()).setVisibility(live?VISIBLE:GONE);
  if(live){
   progress.setProgress((int)(1000L*(now-ep.start)/(ep.end-ep.start)));
   remaining.setText(((ep.end-now+59999)/60000)+" min left");
  }
 }
 void nav(LinearLayout parent,String name,Runnable action,boolean selected){if(parent==navigation){railItem(name,action);return;}TextView b=text(name,parent==groupColumn?11:12);b.setTextColor(0xffeeeeF4);b.setSingleLine(true);b.setEllipsize(android.text.TextUtils.TruncateAt.END);b.setGravity(Gravity.CENTER);b.setPadding(dp(3),0,dp(3),0);b.setFocusable(true);b.setClickable(true);b.setBackground(shape(selected?0xff353448:0xff22232b,0xff33343e));b.setOnFocusChangeListener((v,f)->b.setBackground(shape(f?0xff454366:name.equals(activeSection)?0xff353448:0xff22232b,f?ACCENT:0xff33343e)));b.setOnClickListener(v->action.run());LayoutParams lp=new LayoutParams(-1,dp(parent==groupColumn?26:29));lp.bottomMargin=dp(4);if(parent==groupColumn)b.setOnKeyListener((v,k,e)->{if(e.getAction()!=KeyEvent.ACTION_DOWN)return false;if(k==KeyEvent.KEYCODE_DPAD_DOWN)return groups.requestFocus();if(k==KeyEvent.KEYCODE_DPAD_RIGHT){gridFocus();return true;}if(k==KeyEvent.KEYCODE_DPAD_LEFT){focusSection();return true;}return false;});parent.addView(b,lp);}
 TextView tool(LinearLayout parent,String title,Runnable action){LinearLayout wrapper=new LinearLayout(app);LayoutParams lp=new LayoutParams(dp(title.equals("Options")?67:58),dp(29));lp.leftMargin=dp(5);parent.addView(wrapper,lp);nav(wrapper,title,action,false);return (TextView)wrapper.getChildAt(0);}
 void focusSection(){TextView target=sections.get(activeSection);if(target!=null)target.requestFocus();}
 void gridFocus(){if(catalogActive){catalog.requestFocus();return;}groupsOpen=false;paintSections();groupColumn.setVisibility(GONE);if(grid!=null)grid.requestFocus();}
 void focusGroups(){if(ids.isEmpty())languageButton.requestFocus();else groups.requestFocus();}
 void showGroups(){if(catalogActive){catalog.categories();return;}if(app.liveGroup.equals("@adults")){focusSection();return;}groupsOpen=true;paintSections();groupColumn.setVisibility(VISIBLE);focusGroups();if(!ids.isEmpty())groups.setSelection(Math.max(0,ids.indexOf(app.liveGroup)));}
 boolean backPanel(){if(catalogActive){catalog.back();return true;}if(groupsOpen){gridFocus();return true;}if(!navigation.hasFocus()){if(app.guideOverPlayback&&grid.hasFocus()){app.fullScreenPlayback();return true;}focusSection();return true;}if(app.liveGroup.equals("@adults")){app.leaveVelvet();showTv();menuFocusOnLoad=true;app.openLive(false);return true;}app.exitToLauncher();return true;}
 void selectGroup(String id,String name){
  if(catalogActive)showTv();
  if(id.equals("@adults")&&!app.velvetUnlocked){app.requestVelvet();return;}
  if(!app.demo){app.getPreferences(0).edit().putBoolean("explicitAll_"+app.favoriteKey(),id.isEmpty()).apply();if(id.equals("@adults")&&!app.liveGroup.isEmpty()&&!app.liveGroup.startsWith("@"))app.getPreferences(0).edit().putString("normalTvGroup_"+app.favoriteKey(),app.liveGroup).apply();else if(!id.isEmpty()&&!id.startsWith("@"))app.getPreferences(0).edit().putString("normalTvGroup_"+app.favoriteKey(),id).apply();app.getPreferences(0).edit().putString("liveGroup_"+app.favoriteKey(),id).putString("liveGroupName_"+app.favoriteKey(),name).apply();}
  app.liveGroup=id;app.liveGroupName=name;app.liveSelection=0;app.liveSource=null;app.openLive(false);
 }

 void selection(GuideModel.Channel ch,GuideModel.Program ep){if(programme==null||catalogActive)return;JSONObject source=channels.optJSONObject(ch.sourceIndex);updateProgress(ep);selectedIndex=ch.sourceIndex;app.liveSelection=ch.sourceIndex;programme.setText(ep==null?ch.name:ep.title);schedule.setText(ep==null?"Programme information unavailable":ch.name+"   "+clock(ep.start)+" – "+clock(ep.end));description.setText(ep==null?"":ep.description);next.setText("");long now=System.currentTimeMillis();for(GuideModel.Program item:ch.programs)if(item.start>now){next.setText("Next: "+item.title+" · "+clock(item.start));break;}if(app.hasLivePlayback()){technical.setText(app.player.video.technical()+"\n"+app.player.video.health()+"\n"+StreamInfo.connection(app,app.player.url));}else{preview.state.setText("OK: preview · OK again: full screen");preview.setImageBitmap(image(ch.logo,()->{}));}}

 String clock(long time){return android.text.format.DateFormat.getTimeFormat(app).format(new Date(time));}
 Bitmap image(String url,Runnable ready){if(url==null||url.isEmpty())return null;Bitmap bitmap=app.images.get(url);if(bitmap!=null)return bitmap;if(url.startsWith("http")&&logos.add(url))app.artwork.submit(()->{try{Bitmap found=app.poster(url);if(found!=null){app.images.put(url,found);app.runOnUiThread(()->{if(app.cableScreen==this){ready.run();if(selectedIndex>=0&&channels.optJSONObject(selectedIndex)!=null&&channels.optJSONObject(selectedIndex).optString("stream_icon").equals(url))preview.setImageBitmap(found);grid.invalidate();}});}}catch(Exception ignored){}});return null;}
 void watch(GuideModel.Channel ch,GuideModel.Program ep){if(app.demo){app.message("Connect a provider to watch");return;}tune(ch);}
 void refreshSchedules(){for(GuideModel.Channel channel:model)channel.programs=app.lazyPrograms(channels.optJSONObject(channel.sourceIndex));grid.notifySelection();grid.invalidate();}
 void tune(GuideModel.Channel ch){JSONObject channel=channels.optJSONObject(ch.sourceIndex);if(channel==null)return;String id=channel.optString("stream_id");if(app.hasLivePlayback()&&id.equals(app.playingId)){app.fullScreenPlayback();return;}preview.suspend();app.previewChannelFromGuide(channels,ch.sourceIndex);}
 void chooseDay(){String[] labels={"Yesterday","Today","Tomorrow","In two days"};new android.app.AlertDialog.Builder(app).setTitle("Guide day").setItems(labels,(d,i)->{grid.jump(System.currentTimeMillis()+(i-1)*24*GuideModel.HOUR);gridFocus();}).show();}
 void showSearch(String title,String hint,String initial,java.util.function.Consumer<String> find){
  EditText input=new EditText(app);
  input.setSingleLine();
  input.setHint(hint);
  input.setText(initial);
  input.setSelection(initial.length());
  input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
  android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(app)
    .setTitle(title).setView(input).setPositiveButton("Find",null).setNegativeButton("Cancel",null).create();
  dialog.setOnShowListener(d->{
   View button=dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE);
   button.setOnClickListener(v->{
    if(!dialog.isShowing())return;
    String value=input.getText().toString().trim();
    android.view.inputmethod.InputMethodManager ime=app.getSystemService(android.view.inputmethod.InputMethodManager.class);
    if(ime!=null)ime.hideSoftInputFromWindow(input.getWindowToken(),0);
    input.clearFocus();
    dialog.dismiss();
    find.accept(value);
   });
   input.setOnEditorActionListener((v,action,event)->{
    if(event!=null){
     int code=event.getKeyCode();
     if(code!=KeyEvent.KEYCODE_ENTER&&code!=KeyEvent.KEYCODE_NUMPAD_ENTER)return false;
     if(event.getAction()!=KeyEvent.ACTION_UP||event.isCanceled())return true;
    }else if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE
      &&action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
      &&action!=android.view.inputmethod.EditorInfo.IME_ACTION_GO
      &&action!=android.view.inputmethod.EditorInfo.IME_NULL)return false;
    button.performClick();
    return true;
   });
  });
  dialog.show();
 }
 void search(){
  if(catalogActive){catalog.search();return;}
  showSearch("Find channel","Channel name","",term->{
   if(term.isEmpty())return;
   String value=term.toLowerCase(Locale.ROOT);
   for(int i=0;i<model.size();i++)if(model.get(i).name.toLowerCase(Locale.ROOT).contains(value)){
    grid.row=i;grid.keepVisible();grid.notifySelection();gridFocus();grid.invalidate();return;
   }
   android.widget.Toast.makeText(app,"No matching channel in this group",0).show();
  });
 }
 void options(){if(catalogActive){catalog.options();return;}if(selectedIndex<0)return;new android.app.AlertDialog.Builder(app).setTitle("Television options").setItems(new String[]{"Channel options","Refresh program guide","Channel language","Stream information","All Channels","Favorites","Recent"},(d,i)->{if(i==4){app.leaveVelvet();selectGroup("","All channels");}else if(i==5||i==6)savedList(i==6);else if(i==0)app.itemActions("live",channels.optJSONObject(selectedIndex),channels,selectedIndex);else if(i==1){app.guideLoaded=0;app.forceGuideRefresh=true;app.refreshGuideInBackground();}else if(i==2)app.languageSettings(this::changeLanguage);else app.message(technical.length()==0?"Play a channel to view stream information.":technical.getText().toString());}).show();}
 void savedList(boolean recent){if(catalogActive)showTv();boolean leftVelvet=app.leaveVelvet();JSONArray data=new JSONArray();if(recent){try{data=new JSONArray(app.store.get("recent_"+app.favoriteKey()));}catch(Exception ignored){}}else for(int i=0;i<app.favorites.length();i++){JSONObject entry=app.favorites.optJSONObject(i);if(entry!=null&&entry.optString("kind").equals("live")&&entry.optJSONObject("item")!=null)data.put(entry.optJSONObject("item"));}if(data.length()==0){if(leftVelvet){showTv();app.openLive(false);}app.message(recent?"Watched channels will appear here.":"Hold OK on a channel to add it to Favorites.");return;}app.liveGroup="";app.liveGroupName=recent?"Recently watched":"Favorites";app.liveSelection=0;app.liveChannels(data);}
 void settings(){if(app.leaveVelvet()){showTv();app.openLive(false);}new android.app.AlertDialog.Builder(app).setTitle("Television settings").setItems(new String[]{"Guide and preview","Provider connection / guide source","Restore hidden channels","Open TiviMate","Audio settings"},(d,i)->{if(i==0)preferences();else if(i==1)app.go(()->app.menu());else if(i==2){app.getSharedPreferences("hidden-channels",0).edit().clear().apply();app.liveChannels(app.liveSource);}else if(i==4)MainActivity.openAudioSettings(app);else{android.content.Intent intent=app.getPackageManager().getLeanbackLaunchIntentForPackage("ar.tvplayer.tv");if(intent!=null)app.startActivity(intent);}}).show();}
 void preferences(){android.content.SharedPreferences p=app.getSharedPreferences("television",0);String[] labels={"Play live preview while browsing","Mute guide preview","Sort channels A–Z"};boolean[] values={p.getBoolean("preview",true),p.getBoolean("previewMuted",true),p.getBoolean("sortAZ",false)};new android.app.AlertDialog.Builder(app).setTitle("Guide and preview").setMultiChoiceItems(labels,values,(d,i,on)->values[i]=on).setPositiveButton("Save",(d,w)->{p.edit().putBoolean("preview",values[0]).putBoolean("previewMuted",values[1]).putBoolean("sortAZ",values[2]).apply();app.liveChannels(app.liveSource);}).setNegativeButton("Cancel",null).show();}

}
