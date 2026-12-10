package com.tripmind.app;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Simple consistent line icons, drawn without external font assets. */
public final class MlakuIcon extends View {
 private final String icon; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public MlakuIcon(Context c,String icon,int color){super(c);this.icon=icon;p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
 private void line(Canvas c,float... xy){Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);c.drawPath(path,p);}
 @Override protected void onDraw(Canvas c){super.onDraw(c);float scale=Math.min(getWidth(),getHeight())/32f;c.save();c.translate((getWidth()-24*scale)/2,(getHeight()-24*scale)/2);c.scale(scale,scale);switch(icon){
 case "home":line(c,2,11,12,2,22,11);line(c,5,9,5,22,10,22,10,15,14,15,14,22,19,22,19,9);break;
 case "search":c.drawCircle(10,10,7,p);line(c,15,15,22,22);break;
 case "plus":line(c,4,12,20,12);line(c,12,4,12,20);break;
 case "trips":c.drawRoundRect(4,3,20,22,2,2,p);line(c,8,8,16,8);line(c,8,12,16,12);line(c,8,16,14,16);break;
 case "activity":line(c,1,13,6,13,9,4,14,20,17,12,23,12);break;
 case "clock":c.drawCircle(12,12,10,p);line(c,12,5,12,12,17,15);break;
 case "back":line(c,15,5,8,12,15,19);line(c,8,12,22,12);break;
 case "food":line(c,5,2,5,9,8,12,8,22);line(c,8,2,8,10);line(c,11,2,11,9,8,12);line(c,19,2,16,10,16,13,19,13,19,22);break;
 case "camera":c.drawRoundRect(2,6,22,21,2,2,p);line(c,7,6,9,3,16,3,18,6);c.drawCircle(12,13,4,p);break;
 case "image":c.drawRoundRect(2,3,22,21,2,2,p);c.drawCircle(8,9,2,p);line(c,3,19,9,13,13,17,16,14,21,19);break;
 default:Path pin=new Path();pin.moveTo(12,23);pin.cubicTo(8,17,3,14,3,9);pin.cubicTo(3,-1,21,-1,21,9);pin.cubicTo(21,14,16,19,12,23);c.drawPath(pin,p);c.drawCircle(12,9,3,p);
 }c.restore();}
}
