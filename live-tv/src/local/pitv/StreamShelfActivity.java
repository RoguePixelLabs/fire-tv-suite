package local.pitv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** Local TV artwork and shortcuts. Artemis owns pairing, credentials and streaming. */
public final class StreamShelfActivity extends Activity {
    private static final String CLIENT = "com.limelight.noir";
    private static final String[] ITEMS = {"GTA","Mario Kart World","Steam Big Picture","Virtual Desktop","Desktop","Artemis"};
    private static final String[] LABELS = {"OPEN WORLD","KART RACING","GAME LIBRARY","VIRTUAL DISPLAY","PC DISPLAY","STREAMING CLIENT"};
    private static final String[] NOTES = {"Select Play in the launcher to start the game.","Start a race on your PC.","Browse your Steam games with a controller.","Stream a separate Windows screen.","Stream your main Windows screen.","Open the full library and streaming settings."};
    private static final int[] INK = {0xffff85ba,0xffffe06b,0xff6ce1ff,0xffdbadff,0xffffb875,0xff70ffdc};
    private final ImageView[] cards = new ImageView[ITEMS.length];
    private ImageView wall, next;
    private FrameLayout stage;
    private TextView title, note, genre, count;
    private View dust, glow;
    private int choice, current = -1;
    private float scale;
    private boolean visible;

    private int px(float v){return Math.round(v*scale);}
    private void add(View view,int x,int y,int w,int h){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(px(w),px(h));
        p.leftMargin=px(x);p.topMargin=px(y);stage.addView(view,p);
    }
    private TextView text(int x,int y,int w,int h,int size,boolean strong){
        TextView v=new TextView(this);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        v.setTextColor(Color.WHITE);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setSingleLine();
        v.setTypeface(Typeface.create(strong?"sans-serif-black":"sans-serif-medium",Typeface.NORMAL));
        v.setShadowLayer(px(3),0,px(1),0xee020316);
        add(v,x,y,w,h);
        return v;
    }
    private ImageView background(){
        ImageView v=new ImageView(this);
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        add(v,0,0,960,540);return v;
    }
    private void shade(GradientDrawable.Orientation dir,int... colors){
        View v=new View(this);v.setBackground(new GradientDrawable(dir,colors));add(v,0,0,960,540);
    }
    private int res(String name){return getResources().getIdentifier(name,"drawable",getPackageName());}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(0xff060920);
        setContentView(root);
        choice=state==null?getPreferences(0).getInt("choice",0):state.getInt("choice");
        root.post(()->{
            if(isFinishing()||isDestroyed())return;
            scale=Math.min(root.getWidth()/960f,root.getHeight()/540f);
            stage=new FrameLayout(this);
            root.addView(stage,new FrameLayout.LayoutParams(px(960),px(540),Gravity.CENTER));
            wall=background();next=background();
            shade(GradientDrawable.Orientation.LEFT_RIGHT,0xee03071b,0x27040717,0x00000000);
            shade(GradientDrawable.Orientation.BOTTOM_TOP,0xff040616,0xf205061b,0x13030617,0x00000000,0x38030719);
            dust=new View(this){
                final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                @Override protected void onDraw(Canvas c){
                    if(!visible)return;
                    float time=(SystemClock.uptimeMillis()%100000)/100000f;
                    p.setColor(INK[choice]);
                    for(int n=0;n<32;n++){
                        float f=(n*.618f+time*(2+n%3))%1;
                        p.setAlpha((int)(145*Math.sin(Math.PI*f)));
                        c.drawCircle(((n*137)%960+8*(float)Math.sin(f*6.28))*scale,(1-f)*getHeight(),scale*(.5f+.3f*(n%4)),p);
                    }
                    postInvalidateDelayed(48);
                }
            };
            add(dust,0,0,960,320);
            TextView brand=text(54,29,600,24,13,true);
            brand.setLetterSpacing(.14f);brand.setText("ARTEMIS    /    GAME STREAMING");
            count=text(785,29,120,24,14,true);count.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            genre=text(55,118,450,21,12,true);genre.setLetterSpacing(.19f);
            title=text(51,140,560,73,54,true);title.setLetterSpacing(-.04f);
            note=text(55,217,600,26,16,false);
            TextView help=text(55,484,850,26,14,false);
            help.setText("◀   ▶    Browse                 OK    Open                 Back    Game Room");
            help.setTextColor(0xffe0e2f5);
            glow=new View(this){
                final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
                {setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
                @Override protected void onDraw(Canvas c){
                    paint.setColor(INK[choice]);
                    paint.setShadowLayer(px(15),0,0,INK[choice]);
                    c.drawRoundRect(px(25),px(25),getWidth()-px(25),getHeight()-px(25),px(5),px(5),paint);
                }
            };
            add(glow,25,269,190,221);
            for(int i=0;i<ITEMS.length;i++){
                final int id=i;
                ImageView card=cards[i]=new ImageView(this);
                card.setId(View.generateViewId());
                card.setContentDescription(ITEMS[i]);
                card.setScaleType(ImageView.ScaleType.FIT_XY);
                card.setImageResource(res("scard"+i));
                card.setPadding(px(4),px(4),px(4),px(4));
                card.setFocusable(true);card.setFocusableInTouchMode(true);
                card.setOnFocusChangeListener((v,on)->highlight(id,on));
                card.setOnClickListener(v->open(id));
                card.setAlpha(.79f);
                add(card,54+i*144,307,132,161);
            }
            for(int i=0;i<cards.length;i++){
                cards[i].setNextFocusLeftId(cards[Math.max(0,i-1)].getId());
                cards[i].setNextFocusRightId(cards[Math.min(cards.length-1,i+1)].getId());
            }
            cards[choice].requestFocus();
        });
    }
    private void highlight(int i,boolean on){
        ImageView v=cards[i];
        GradientDrawable stroke=new GradientDrawable();
        stroke.setColor(0xff0c0d25);stroke.setCornerRadius(px(4));
        stroke.setStroke(px(on?3:1),on?INK[i]:0x554f5476);
        v.setBackground(stroke);
        if(on){
            choice=i;
            glow.setTranslationX(px(i*144));
            glow.invalidate();
            title.setText(ITEMS[i]);
            note.setText(NOTES[i]);
            genre.setText(LABELS[i]);genre.setTextColor(INK[i]);
            count.setText("0"+(i+1)+"   /   06");
            if(current!=i){
                next.animate().cancel();
                if(current>=0)wall.setImageDrawable(next.getDrawable());
                next.setImageResource(res("swall"+i));
                next.setAlpha(current<0?1f:0f);
                next.animate().alpha(1f).setDuration(270).start();
                current=i;
            }
        }
        float s=on?1.07f:1;
        v.animate().scaleX(s).scaleY(s).translationY(on?-px(8):0).alpha(on?1:.79f).setDuration(150).start();
    }
    private void open(int id){
        try{
            int host=getResources().getIdentifier("stream_host","string",getPackageName());
            if(id<ITEMS.length-1 && host!=0){
                Intent shortcut=new Intent(Intent.ACTION_MAIN)
                    .setClassName(CLIENT,"com.limelight.ShortcutTrampoline")
                    .putExtra("Name",getString(host)).putExtra("AppName",ITEMS[id]);
                startActivity(shortcut);return;
            }
            Intent all=getPackageManager().getLeanbackLaunchIntentForPackage(CLIENT);
            if(all==null)all=getPackageManager().getLaunchIntentForPackage(CLIENT);
            if(all!=null){all.setFlags(0);startActivity(all);return;}
        }catch(android.content.ActivityNotFoundException | SecurityException ignored){}
        Toast.makeText(this,"Artemis unavailable. Check the installed app.",Toast.LENGTH_LONG).show();
    }
    @Override protected void onSaveInstanceState(Bundle b){b.putInt("choice",choice);super.onSaveInstanceState(b);}
    @Override protected void onPause(){
        visible=false;
        getPreferences(0).edit().putInt("choice",choice).apply();
        super.onPause();
    }
    @Override protected void onResume(){
        super.onResume();visible=true;
        RemoteButtonsService.reportVisibleApp(getPackageName());
        if(dust!=null)dust.invalidate();
        if(cards[choice]!=null)cards[choice].requestFocus();
    }
}
