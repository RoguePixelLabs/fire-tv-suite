package local.pitv;
import android.graphics.*;
import android.graphics.drawable.Drawable;
final class OnTvIcon extends Drawable {
 private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
 public int getIntrinsicWidth(){return 96;}
 public int getIntrinsicHeight(){return 96;}
 public void draw(Canvas c){
  Rect b=getBounds();c.save();c.translate(b.left,b.top);c.scale(b.width()/24f,b.height()/24f);
  ink.setShader(new LinearGradient(1,4,23,21,0xff70ffdb,0xff45aaff,Shader.TileMode.CLAMP));
  c.drawRoundRect(0.5f,2.5f,23.5f,19f,4f,4f,ink);
  c.drawRoundRect(6.5f,20.5f,17.5f,22.5f,1f,1f,ink);
  ink.setShader(null);ink.setColor(0xff0b192c);
  Path play=new Path();play.moveTo(9,5.8f);play.lineTo(17,10.75f);play.lineTo(9,15.7f);play.close();c.drawPath(play,ink);
  c.restore();
 }
 public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 public void setAlpha(int a){ink.setAlpha(a);invalidateSelf();}
 public void setColorFilter(ColorFilter f){ink.setColorFilter(f);invalidateSelf();}
}
