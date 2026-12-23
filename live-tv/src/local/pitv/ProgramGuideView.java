package local.pitv;
import android.content.*;import android.graphics.*;import android.text.*;import android.view.*;import java.util.*;
final class ProgramGuideView extends View {
 interface Host {void selected(GuideModel.Channel c,GuideModel.Program p);void activate(GuideModel.Channel c,GuideModel.Program p);Bitmap logo(String url,Runnable ready);}
 Runnable menuAction,optionsAction,topAction;final List<GuideModel.Channel> channels;final Host host;TextPaint ink=new TextPaint(Paint.ANTI_ALIAS_FLAG);Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);int row=0,firstRow=0;long selectedTime=System.currentTimeMillis(),window=selectedTime/(30*GuideModel.MINUTE)*(30*GuideModel.MINUTE);long span=2*GuideModel.HOUR;float preferredChannelWidth,channelWidth,header,rowHeight;boolean followNow=true;Runnable ticker=new Runnable(){public void run(){if(!isShown()||getWindowVisibility()!=VISIBLE)return;if(followNow){selectedTime=System.currentTimeMillis();keepVisible();notifySelection();}else invalidate();postDelayed(this,30000);}};
 ProgramGuideView(Context context,List<GuideModel.Channel> data,Host h){super(context);channels=data;host=h;setFocusable(true);setFocusableInTouchMode(true);setBackgroundColor(Color.TRANSPARENT);channelWidth=dp(220);header=dp(26);rowHeight=dp(34);notifySelection();}
 float dp(int n){return TvStyle.dp(getContext(),n);}int visibleRows(){return Math.max(1,(int)((getHeight()-header)/rowHeight));}
 GuideModel.Program program(){return channels.isEmpty()?null:GuideModel.at(channels.get(row),selectedTime);}
 void notifySelection(){if(channels.isEmpty())return;GuideModel.Channel c=channels.get(row);GuideModel.Program p=program();host.selected(c,p);setContentDescription(c.name+" / "+(p==null?"No schedule supplied":p.title+" / "+clock(p.start)+" to "+clock(p.end)));invalidate();}
 String clock(long time){return android.text.format.DateFormat.getTimeFormat(getContext()).format(new Date(time));}
 void jump(long time){followNow=Math.abs(time-System.currentTimeMillis())<60000;selectedTime=time;window=time/(30*GuideModel.MINUTE)*(30*GuideModel.MINUTE);notifySelection();}
 void keepVisible(){if(row<firstRow)firstRow=row;if(row>=firstRow+visibleRows())firstRow=row-visibleRows()+1;if(selectedTime<window)window=selectedTime/(30*GuideModel.MINUTE)*(30*GuideModel.MINUTE);if(selectedTime>=window+span)window=selectedTime-span+30*GuideModel.MINUTE;}
 @Override protected void onSizeChanged(int w,int h,int oldWidth,int oldHeight){
  super.onSizeChanged(w,h,oldWidth,oldHeight);
  if(preferredChannelWidth>0)channelWidth=Math.min(preferredChannelWidth,w*.36f);
  if(h>header){
   int count=Math.max(1,Math.round((h-header)/dp(34)));
   rowHeight=Math.max(1,(float)Math.floor((h-header)/count));
   keepVisible();
  }
 }
 @Override public boolean onKeyDown(int key,KeyEvent event){if(key==KeyEvent.KEYCODE_MENU&&optionsAction!=null){optionsAction.run();return true;}if(channels.isEmpty()){if(key==KeyEvent.KEYCODE_DPAD_UP&&topAction!=null){topAction.run();return true;}if(key==KeyEvent.KEYCODE_DPAD_LEFT&&menuAction!=null){menuAction.run();return true;}return super.onKeyDown(key,event);}if(key==KeyEvent.KEYCODE_DPAD_UP){if(row==0){if(topAction!=null){topAction.run();return true;}return super.onKeyDown(key,event);}row--;}else if(key==KeyEvent.KEYCODE_DPAD_DOWN){if(row<channels.size()-1)row++;}else if(key==KeyEvent.KEYCODE_DPAD_LEFT&&menuAction!=null&&selectedTime<=System.currentTimeMillis()+GuideModel.MINUTE){menuAction.run();return true;}else if(key==KeyEvent.KEYCODE_DPAD_LEFT){followNow=false;selectedTime=GuideModel.move(channels.get(row),selectedTime,-1);}else if(key==KeyEvent.KEYCODE_DPAD_RIGHT){followNow=false;selectedTime=GuideModel.move(channels.get(row),selectedTime,1);}else if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){if(optionsAction!=null){event.startTracking();return true;}host.activate(channels.get(row),program());return true;}else if(key==KeyEvent.KEYCODE_CHANNEL_UP)row=Math.max(0,row-visibleRows());else if(key==KeyEvent.KEYCODE_CHANNEL_DOWN)row=Math.min(channels.size()-1,row+visibleRows());else return super.onKeyDown(key,event);keepVisible();notifySelection();return true;}
 @Override public boolean onKeyLongPress(int key,KeyEvent event){if(optionsAction!=null&&(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)){optionsAction.run();return true;}return super.onKeyLongPress(key,event);}
 @Override public boolean onKeyUp(int key,KeyEvent event){if(optionsAction!=null&&(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)){if(!event.isCanceled()&&!channels.isEmpty())host.activate(channels.get(row),program());return true;}return super.onKeyUp(key,event);}
 @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()!=android.view.MotionEvent.ACTION_UP)return true;int index=firstRow+(int)((e.getY()-header)/rowHeight);if(e.getY()<header||index>=channels.size()||index<0)return true;long time=window+(long)((Math.max(channelWidth,e.getX())-channelWidth)/Math.max(1,getWidth()-channelWidth)*span);boolean same=index==row&&GuideModel.at(channels.get(index),time)==program();row=index;followNow=false;selectedTime=time;requestFocus();notifySelection();if(e.getX()<channelWidth||same)host.activate(channels.get(row),program());return true;}
 @Override public void onVisibilityAggregated(boolean visible){
  super.onVisibilityAggregated(visible);
  removeCallbacks(ticker);
  if(visible)postDelayed(ticker,30000);
 }
 @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);removeCallbacks(ticker);if(visibility==VISIBLE)postDelayed(ticker,30000);}
 @Override protected void onAttachedToWindow(){super.onAttachedToWindow();removeCallbacks(ticker);postDelayed(ticker,30000);}
 @Override protected void onDetachedFromWindow(){removeCallbacks(ticker);super.onDetachedFromWindow();}
 void rect(Canvas canvas,float x,float y,float w,float h,int color){fill.setColor(color);if(h>dp(25)&&w>dp(12))canvas.drawRoundRect(x,y,x+w,y+h,dp(4),dp(4),fill);else canvas.drawRect(x,y,x+w,y+h,fill);}
 void text(Canvas canvas,String text,float x,float y,float width,int color,int size){ink.setColor(color);ink.setTextSize(dp(size));canvas.drawText(TextUtils.ellipsize(text==null?"":text,ink,Math.max(1,width),TextUtils.TruncateAt.END).toString(),x,y,ink);}
 void drawChannel(Canvas canvas,int index,String name,float x,float y){
  float center=y+rowHeight/2;
  String number=String.format(Locale.ROOT,"%03d",index+1);
  ink.setTextSize(dp(10));
  float numberWidth=ink.measureText(number)+dp(7);
  text(canvas,number,x,center+dp(3),numberWidth,index==row?0xffd4d1ff:0xffb6b7c2,10);
  x+=numberWidth;
  float space=channelWidth-x-dp(7);
  int color=index==row?Color.WHITE:0xffe7e7ed;
  ink.setTextSize(dp(11));
  int split=ink.breakText(name,true,Math.max(1,space),null);
  if(split<=0||split>=name.length()||rowHeight<dp(29)){
   text(canvas,name,x,center+dp(3),space,color,11);return;
  }
  int word=name.lastIndexOf(' ',split);
  if(word>split/2)split=word;
  text(canvas,name.substring(0,split).trim(),x,center-dp(3),space,color,11);
  text(canvas,name.substring(split).trim(),x,center+dp(9),space,color,11);
 }
 @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float width=getWidth(),timeline=width-channelWidth;long now=System.currentTimeMillis();rect(canvas,0,0,channelWidth,header,0xff1c1d23);text(canvas,android.text.format.DateFormat.format("EEE, MMM d",new Date(window)).toString(),dp(10),dp(18),channelWidth-dp(20),0xffc4c5d1,12);int slots=Math.max(1,(int)(span/(30*GuideModel.MINUTE)));for(int n=0;n<=slots;n++){float x=channelWidth+timeline*n/(float)slots;rect(canvas,x,0,1,getHeight(),0xff101115);text(canvas,clock(window+n*30*GuideModel.MINUTE),x+dp(5),dp(18),timeline/slots-dp(5),0xffc4c5d1,12);}for(int index=firstRow;index<Math.min(channels.size(),firstRow+visibleRows());index++){GuideModel.Channel ch=channels.get(index);float y=header+(index-firstRow)*rowHeight;rect(canvas,0,y,channelWidth-dp(2),rowHeight-dp(2),index==row?0xff393751:0xff1c1d23);Bitmap logo=ch.logo==null?null:host.logo(ch.logo,()->invalidate());float textX=dp(10);if(logo!=null){canvas.drawBitmap(logo,null,new RectF(dp(8),y+dp(6),dp(33),y+rowHeight-dp(6)),fill);textX=dp(40);}drawChannel(canvas,index,ch.name,textX,y);rect(canvas,channelWidth,y,timeline,rowHeight-dp(2),index==row?0xff333441:0xff1e1f25);if(ch.programs.isEmpty()){
   boolean highlight=index==row&&hasFocus();
   rect(canvas,channelWidth+dp(1),y+dp(1),timeline-dp(2),rowHeight-dp(4),highlight?0xffc5c2ff:0xff23242c);
   text(canvas,"No schedule supplied",channelWidth+dp(8),y+rowHeight/2+dp(4),timeline-dp(16),highlight?0xff12131b:0xffaaabb9,12);
  }
  java.util.HashSet<Long> drawnStarts=new java.util.HashSet<>();for(int pi=0;pi<ch.programs.size();pi++){GuideModel.Program p=ch.programs.get(pi);if(!drawnStarts.add(p.start))continue;long visualEnd=p.end;for(int next=pi+1;next<ch.programs.size();next++){long start=ch.programs.get(next).start;if(start>p.start){visualEnd=Math.min(visualEnd,start);break;}}if(visualEnd<=window||p.start>=window+span)continue;float x=channelWidth+timeline*GuideModel.fraction(p.start,window,span),end=channelWidth+timeline*GuideModel.fraction(visualEnd,window,span);boolean selected=index==row&&p==program(),live=p.start<=now&&p.end>now;rect(canvas,x+dp(1),y+dp(1),Math.max(1,end-x-dp(2)),rowHeight-dp(4),selected&&hasFocus()?0xffc5c2ff:selected?0xff44425d:live?0xff2a2b34:0xff23242c);int save=canvas.save();canvas.clipRect(x+dp(2),y,end-dp(2),y+rowHeight-dp(3));text(canvas,p.title,x+dp(7),y+rowHeight/2+dp(4),end-x-dp(14),selected&&hasFocus()?0xff12131b:0xfff3f3f6,13);canvas.restoreToCount(save);}}if(now>=window&&now<window+span){float x=channelWidth+timeline*GuideModel.fraction(now,window,span);rect(canvas,x,header,dp(1),getHeight()-header,0xffff818e);fill.setColor(0xffff818e);Path triangle=new Path();triangle.moveTo(x-dp(4),header-dp(5));triangle.lineTo(x+dp(4),header-dp(5));triangle.lineTo(x,header);triangle.close();canvas.drawPath(triangle,fill);}if(channels.isEmpty())text(canvas,"No channels in this group",dp(20),header+dp(40),width-dp(40),TvStyle.INK,16);}
}
