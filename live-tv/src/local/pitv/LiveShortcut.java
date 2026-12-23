package local.pitv;
public class LiveShortcut extends android.app.Activity {
 public void onCreate(android.os.Bundle b){
  super.onCreate(b);
  startActivity(new android.content.Intent(this,IptvActivity.class).putExtra("section","home"));
  finish();
 }
}
