package cn.mu.pickup;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.text.*;
import android.view.*;
import java.util.List;

final class Ticket extends View {
    private final Main host;
    private final List<Item> items;
    private final boolean local;
    private final TextPaint paint=new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable toy;
    private final RectF exit=new RectF();
    private float startX,startY;
    private final int slop;

    Ticket(Main host,List<Item> items,boolean local){
        super(host);
        this.host=host;this.items=items;this.local=local;
        toy=host.getDrawable(R.drawable.box);
        slop=ViewConfiguration.get(host).getScaledTouchSlop();
        setOnClickListener(v->turn(1));
        turn(0);
    }
    private void turn(int step){
        int n=items.size();
        host.page=n==0?0:Math.floorMod(host.page+step,n);
        setContentDescription(n==0?"暂无待取包裹":items.get(host.page).label()+"，取件码 "+
            items.get(host.page).code+"，第 "+(host.page+1)+" 件，共 "+n+" 件"+(n>1?"，点击下一件":""));
        invalidate();
    }
    public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:startX=x;startY=y;return true;
            case MotionEvent.ACTION_UP:
                if(Math.abs(x-startX)>slop*2&&Math.abs(x-startX)>Math.abs(y-startY)){
                    turn(x<startX?1:-1);
                }else if(local&&((exit.contains(startX,startY)&&exit.contains(x,y))||(exitButton.contains(startX,startY)&&exitButton.contains(x,y)))){
                    host.leaveBoard();
                }else if(Math.abs(y-startY)<slop*2)performClick();
                break;
        }
        return true;
    }
    private void pill(Canvas c,float x,float y,float w,float h,float r,int color){
        paint.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,paint);
    }
    private void line(Canvas c,String s,float x,float y,float width,float size,int color,boolean bold,boolean fit){
        paint.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        paint.setTextSize(size);paint.setTextAlign(Paint.Align.CENTER);paint.setColor(color);
        if(fit)paint.setTextSize(size*Math.min(1f,width/Math.max(1,paint.measureText(s))));
        else s=TextUtils.ellipsize(s,paint,width,TextUtils.TruncateAt.END).toString();
        c.drawText(s,x,y-(paint.ascent()+paint.descent())/2,paint);
    }
    private void mascot(Canvas c,float x,float y,float size){
        toy.setBounds(Math.round(x-size/2),Math.round(y-size/2),Math.round(x+size/2),Math.round(y+size/2));
        toy.draw(c);
    }
    private void star(Canvas c,float x,float y,float r,int color){
        paint.setColor(color);
        Path p=new Path();p.moveTo(x,y-r);
        p.quadTo(x,y,x+r,y);p.quadTo(x,y,x,y+r);
        p.quadTo(x,y,x-r,y);p.quadTo(x,y,x,y-r);c.drawPath(p,paint);
    }
    protected void onDraw(Canvas c){
        super.onDraw(c);
        float w=getWidth(),h=getHeight();
        if(w<=0||h<=0)return;
        exitButton.setEmpty();
        boolean tall=h>w*1.37f;
        float u=Math.min(w,h),cx=w/2;
        float tw=Math.min(w*.91f,h*2.15f),th=tall?Math.min(w*.95f,h*.55f):h*.74f;
        float x=cx-tw/2,y=tall?h*.53f-th*.36f:h*.21f;
        float r=Math.min(tw,th)*.09f;
        int count=items.size();
        Item item=count==0?null:items.get(host.page%count);
        String index=count==0?"待取 0 件":"待取  "+(host.page+1)+" / "+count;
        int ink=host.ink;
        float b=u*(tall?.102f:.126f),by=tall?u*.102f:h*.103f;
        float left=x+(tall?0:Math.min(u*.22f,tw*.23f));
        float bw=Math.min(tw*.52f,b*3.4f);
        pill(c,left,by-b/2,bw,b,b/2,host.sky);
        line(c,index,left+bw/2,by,bw*.88f,b*.48f,host.blue,true,true);
        if(local){
            float ex=x+tw-b/2;
            pill(c,ex-b/2,by-b/2,b,b,b/2,host.cream);
            line(c,"×",ex,by,b,b*.75f,ink,true,true);
            exit.set(ex-b*.9f,by-b*.82f,ex+b*.9f,by+b*.82f);
        }
        pill(c,x,y+u*.012f,tw,th,r,0x2ba45310);
        pill(c,x,y,tw,th,r,host.cream);
        if(tall){
            float size=Math.min(u*.56f,(y-b*1.6f)*1.05f);
            mascot(c,cx,y-size*.40f,size);
            star(c,cx-size*.65f,y-size*.57f,u*.033f,0xff6cbfe8);
            star(c,cx+size*.64f,y-size*.36f,u*.041f,host.orange);
        }else mascot(c,x+u*.095f,by,u*.218f);
        float unit=Math.min(tw,th);
        float py=y+th*(tall?.19f:.15f);
        float ph=unit*.15f,pw=Math.min(tw*.7f,ph*4.4f);
        pill(c,cx-pw/2,py-ph/2,pw,ph,ph/2,0xffffcb72);
        line(c,item==null?"已取完":item.name,cx,py,pw*.85f,ph*.57f,0xff974311,true,false);
        line(c,item==null?"暂无待取":item.code,cx,y+th*.455f,tw*.9f,th*.34f,ink,true,true);
        float seam=y+th*.69f;
        for(int i=0;i<24;i++)pill(c,x+tw*(.05f+i*.038f),seam,tw*.019f,Math.max(1,unit*.006f),2,0xffffd59e);
        paint.setColor(0xffffdb82);
        c.drawCircle(x,seam,r*.45f,paint);c.drawCircle(x+tw,seam,r*.45f,paint);
        String place=item==null?"所有包裹都取好啦":item.place.isEmpty()?item.src+"  ·  "+host.date(item.time):item.place;
        line(c,place,cx,y+th*.84f,tw*.88f,unit*.085f,host.muted,true,false);
        if(tall){
            float bottom=y+th,space=h-bottom;
            float bh=Math.min(space*.42f,u*.135f);
            float mid=bottom+space*.48f;
            pill(c,cx-tw*.31f,mid-bh/2,tw*.62f,bh,bh/2,host.orange);
            line(c,count>1?"下一件   ›":local?"关闭卡片":"取件助手",cx,mid,tw*.52f,bh*.37f,ink,true,true);
            if(count<=1&&local)exitButton.set(cx-tw*.31f,mid-bh/2,cx+tw*.31f,mid+bh/2);
            if(count>1)line(c,"左右滑动切换包裹",cx,bottom+space*.8f,tw,bh*.26f,host.muted,false,true);
        }
    }
    private final RectF exitButton=new RectF();
}
