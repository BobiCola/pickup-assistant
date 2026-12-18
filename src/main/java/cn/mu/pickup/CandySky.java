package cn.mu.pickup;

import android.graphics.*;
import android.graphics.drawable.Drawable;

// The backdrop spans the camera inset; only the ticket is inset.
final class CandySky extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader sky;
    protected void onBoundsChange(Rect b){
        sky=new LinearGradient(0,0,b.width()*.87f,b.height(),
            new int[]{0xffffa738,0xffffd560,0xffffe7a5},null,Shader.TileMode.CLAMP);
    }
    public void draw(Canvas c){
        Rect b=getBounds();
        float h=b.height(),w=b.width();
        if(w<=0||h<=0)return;
        p.setShader(sky);p.setColor(Color.WHITE);c.drawRect(b,p);p.setShader(null);
        p.setColor(0x3cffffff);
        c.drawCircle(w*.97f,-h*.06f,h*.29f,p);
        p.setColor(0x32ff8525);
        c.drawCircle(w*.16f,h*1.14f,h*.47f,p);
        if(w/h>1.45f){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(h*.017f);
            p.setColor(0x60fff6ce);
            c.drawCircle(w*.158f,h*.25f,h*.253f,p);
            c.drawCircle(w*.158f,h*.75f,h*.253f,p);
            p.setStyle(Paint.Style.FILL);
            star(c,w*.274f,h*.502f,h*.054f,0xfffffaf0);
            star(c,w*.056f,h*.496f,h*.035f,0xffb7edff);
        }
    }
    private void star(Canvas c,float x,float y,float r,int color){
        p.setColor(color);Path s=new Path();s.moveTo(x,y-r);
        s.quadTo(x,y,x+r,y);s.quadTo(x,y,x,y+r);
        s.quadTo(x,y,x-r,y);s.quadTo(x,y,x,y-r);c.drawPath(s,p);
    }
    public void setAlpha(int a){}
    public void setColorFilter(ColorFilter f){}
    public int getOpacity(){return PixelFormat.OPAQUE;}
}
