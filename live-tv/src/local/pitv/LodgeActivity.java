package local.pitv;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import android.graphics.Color;

public final class LodgeActivity extends Activity {
    private String URL;
    WebView web;
    TextView error;
    boolean failed;
    void connect() {
        failed=false;
        error.setVisibility(View.GONE);
        web.setVisibility(View.VISIBLE);
        web.loadUrl(URL);
    }
    void offline(){
        failed=true;
        web.setVisibility(View.GONE);
        error.setVisibility(View.VISIBLE);
    }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        int endpoint=getResources().getIdentifier("lodge_url","string",getPackageName());
        URL=endpoint==0 ? "about:blank" : getString(endpoint);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(0xff18132e);
        web=new WebView(this);
        web.setBackgroundColor(0xff18132e);
        WebSettings prefs=web.getSettings();
        prefs.setJavaScriptEnabled(true);
        prefs.setDomStorageEnabled(true);
        prefs.setAllowFileAccess(false);
        prefs.setAllowContentAccess(false);
        prefs.setMediaPlaybackRequiresUserGesture(false);
        prefs.setCacheMode(WebSettings.LOAD_NO_CACHE);
        error=new TextView(this);
        error.setText("Last Light Lodge\n\nStart the Babble Bash host on the PC\nConnect to the same home network, then press OK to retry.");
        error.setTextSize(21);
        error.setTextColor(Color.WHITE);
        error.setGravity(Gravity.CENTER);
        root.addView(web,-1,-1);
        root.addView(error,-1,-1);
        setContentView(root);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest r){
                return !URL.equals(r.getUrl().toString());
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame())offline();
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame())offline();
            }
        });
        if(endpoint==0)offline();else connect();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        String key;
        switch(e.getKeyCode()){
            case KeyEvent.KEYCODE_DPAD_UP:key="up";break;
            case KeyEvent.KEYCODE_DPAD_DOWN:key="down";break;
            case KeyEvent.KEYCODE_DPAD_LEFT:key="left";break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:key="right";break;
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_BUTTON_A:case KeyEvent.KEYCODE_ENTER:key="ok";break;
            case KeyEvent.KEYCODE_BACK:case KeyEvent.KEYCODE_BUTTON_B:key="back";break;
            default:return super.dispatchKeyEvent(e);
        }
        if(e.getAction()==KeyEvent.ACTION_DOWN && e.getRepeatCount()==0){
            if(key.equals("back")){
                if(failed)finish();
                else web.evaluateJavascript("document.querySelector('.overlay') ? (window.remote('back'),true):false",r->{if(!"true".equals(r))finish();});
            }else if(failed){if(key.equals("ok") && !URL.equals("about:blank"))connect();}
            else web.evaluateJavascript("window.remote && window.remote('"+key+"')",null);
        }
        return true;
    }
    @Override protected void onPause(){web.onPause();super.onPause();}
    @Override protected void onResume(){super.onResume();web.onResume();RemoteButtonsService.reportVisibleApp(getPackageName());}
    @Override protected void onDestroy(){web.destroy();super.onDestroy();}
}
