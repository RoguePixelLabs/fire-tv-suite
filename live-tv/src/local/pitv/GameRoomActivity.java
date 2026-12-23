package local.pitv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

/** A TV shelf. Only installed, playable titles participate in D-pad navigation. */
public final class GameRoomActivity extends Activity {
    private static final String[] TITLES = {"Babble Bash","Game Streaming","Last Light Lodge","Draw & Guess"};
    private static final String[] ART = {"box_babble","box_stream","box_lodge","box_draw"};
    private static final String[] PACKAGES = {"local.babblebash","com.limelight.noir"};
    private static final String[] DESCRIPTIONS = {
        "Babble Bash   •   Guess the phrase with up to 24 players on their phones.",
        "Game Streaming   •   Play PC games on this TV with Artemis.",
        "Last Light Lodge   •   Horror trivia and memory trials for 1–8 players."
    };
    private final FrameLayout[] cards = new FrameLayout[TITLES.length];
    private FrameLayout scene;
    private TextView detail;
    private int selected;
    private float scale;
    private int px(float v){return Math.round(v*scale);}
    private FrameLayout.LayoutParams box(float x,float y,float w,float h){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(px(w),px(h));
        p.leftMargin=px(x);p.topMargin=px(y);return p;
    }
    private ImageView art(String name){
        ImageView image=new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_XY);
        image.setImageResource(getResources().getIdentifier(name,"drawable",getPackageName()));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
    private TextView line(int y,int size,int color,String text){
        TextView t=new TextView(this);
        t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,px(size));
        t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        t.setTextColor(color);t.setGravity(Gravity.CENTER);
        t.setShadowLayer(px(3),0,px(2),Color.BLACK);
        t.setText(text);scene.addView(t,box(36,y,888,29));return t;
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(0xff090b26);
        setContentView(root);
        selected=state==null?0:state.getInt("choice",0);
        root.post(()->{
            if(isFinishing()||isDestroyed())return;
            scale=Math.min(root.getWidth()/960f,root.getHeight()/540f);
            scene=new FrameLayout(this);
            root.addView(scene,new FrameLayout.LayoutParams(px(960),px(540),Gravity.CENTER));
            scene.addView(art("arcade_sky"),box(0,0,960,540));
            detail=line(420,15,0xfffff3d5,DESCRIPTIONS[selected]);
            detail.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            line(464,12,0xffe3d9ff,"◀   ▶    Choose                 OK    Play                 Back    Home");
            for(int i=0;i<cards.length;i++){
                final int id=i;
                FrameLayout card=new FrameLayout(this);cards[i]=card;
                card.setId(View.generateViewId());
                card.addView(art(ART[i]),box(5,5,180,246));
                card.setContentDescription(TITLES[i]+(i<DESCRIPTIONS.length?"":", coming soon"));
                scene.addView(card,box(80+203*i,136,190,256));
                if(i>=DESCRIPTIONS.length)continue;
                card.setFocusable(true);card.setFocusableInTouchMode(true);
                card.setOnClickListener(v->open(id));
                card.setOnFocusChangeListener((v,focus)->highlight(id,focus));
            }
            for(int i=0;i<DESCRIPTIONS.length;i++){
                cards[i].setNextFocusLeftId(cards[Math.max(0,i-1)].getId());
                cards[i].setNextFocusRightId(cards[Math.min(DESCRIPTIONS.length-1,i+1)].getId());
                cards[i].setNextFocusUpId(cards[i].getId());
                cards[i].setNextFocusDownId(cards[i].getId());
            }
            cards[selected].requestFocus();
        });
    }
    private void highlight(int i,boolean on){
        FrameLayout card=cards[i];
        if(on){
            selected=i;
            detail.setText(DESCRIPTIONS[i]);
            GradientDrawable border=new GradientDrawable();
            border.setColor(0xff201137);border.setStroke(px(3),0xffffe682);
            border.setCornerRadius(px(9));card.setBackground(border);
        }else card.setBackground(null);
        float zoom=on?1.06f:1f;
        card.setScaleX(zoom);card.setScaleY(zoom);card.setTranslationY(on?-px(5):0);
    }
    private void open(int id){
        if(id==2){startActivity(new Intent(this, LodgeActivity.class));return;}
        if(id==1){startActivity(new Intent(this, StreamShelfActivity.class));return;}
        Intent action=getPackageManager().getLeanbackLaunchIntentForPackage(PACKAGES[id]);
        if(action==null)action=getPackageManager().getLaunchIntentForPackage(PACKAGES[id]);
        // Keep the app above this shelf so Back does not cycle through old app tasks.
        if(action!=null){action.setFlags(0);startActivity(action);return;}
        Toast.makeText(this,TITLES[id]+" is not installed",Toast.LENGTH_SHORT).show();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putInt("choice",selected);super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){
        super.onResume();
        RemoteButtonsService.reportVisibleApp(getPackageName());
        if(cards[selected]!=null)cards[selected].requestFocus();
    }
}
