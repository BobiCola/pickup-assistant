package cn.mu.pickup;

import android.app.*;
import android.content.*;
import android.widget.RemoteViews;
import android.view.View;
import java.util.List;

final class PickupNotice {
    static final String CHANNEL="pickup_reminders";
    private static final int ID=151;
    static void migrate(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel old=nm.getNotificationChannel("pickup_codes");
        if(old==null||nm.getNotificationChannel(CHANNEL)!=null)return;
        nm.cancel(150);
        if(old.getImportance()==NotificationManager.IMPORTANCE_NONE){
            c.getSharedPreferences("options",0).edit().putBoolean("showCodes",false).apply();
        }
        channel(nm);
    }
    private static void channel(NotificationManager nm){
        if(nm.getNotificationChannel(CHANNEL)!=null)return;
        NotificationChannel ch=new NotificationChannel(CHANNEL,"取件提醒",NotificationManager.IMPORTANCE_DEFAULT);
        ch.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
        nm.createNotificationChannel(ch);
    }
    static boolean available(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=nm.getNotificationChannel(CHANNEL);
        return nm.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    private static final int PAGE=3;

    private static String station(Item item){
        if(!item.place.isEmpty())return item.place;
        return item.name.equals("快递")?"未注明站点":item.name;
    }
    private static RemoteViews grid(Context c,List<Item> items,int page,boolean detail){
        String pkg=c.getPackageName();
        RemoteViews grid=new RemoteViews(pkg,R.layout.notice_grid);
        grid.removeAllViews(R.id.parcel_rows);
        int first=page*PAGE,count=Math.min(PAGE,items.size()-first);
        int cols=detail?1:count;
        int layout=detail?R.layout.notice_detail:count==1?R.layout.notice_single:R.layout.notice_compact;
        for(int start=0;start<count;start+=cols){
            RemoteViews row=new RemoteViews(pkg,R.layout.notice_row);
            for(int i=start;i<Math.min(count,start+cols);i++){
                Item item=items.get(first+i);
                RemoteViews tile=new RemoteViews(pkg,layout);
                tile.setTextViewText(R.id.parcel_code,item.code);
                String label=detail?item.label():station(item);
                if(!detail&&count==3&&label.contains(" · "))label=label.substring(0,label.indexOf(" · "));
                tile.setTextViewText(R.id.parcel_label,label);
                row.addView(R.id.parcel_row,tile);
            }
            grid.addView(R.id.parcel_rows,row);
        }
        int pages=(items.size()+PAGE-1)/PAGE;
        if(pages>1){
            Intent next=new Intent(c,PageTurn.class).putExtra("page",(page+1)%pages);
            PendingIntent turn=PendingIntent.getBroadcast(c,0,next,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            grid.setViewVisibility(R.id.parcel_next,View.VISIBLE);
            grid.setTextViewText(R.id.parcel_next,(page+1)+"/"+pages+"\n翻页");
            grid.setOnClickPendingIntent(R.id.parcel_next,turn);
        }
        return grid;
    }
    static Notification.Builder build(Context c,List<Item> items,int page){
        int n=items.size();
        Intent open=new Intent(c,Main.class).setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pending=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        String title="待取 "+n+" 件";
        return new Notification.Builder(c,CHANNEL)
            .setSmallIcon(R.drawable.ic_parcel).setColor(0xffcc600c)
            .setSubText(title).setContentTitle(title).setContentText(items.get(page*PAGE).code+" · "+station(items.get(page*PAGE)))
            .setStyle(new Notification.DecoratedCustomViewStyle())
            .setCustomContentView(grid(c,items,page,false))
            .setCustomBigContentView(grid(c,items,page,true))
            .setContentIntent(pending).setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_SECRET).setShowWhen(false)
            .setCategory(Notification.CATEGORY_REMINDER);
    }
    public static final class PageTurn extends BroadcastReceiver {
        public void onReceive(Context c,Intent intent){
            sync(c,intent.getIntExtra("page",0));
        }
    }
    static void sync(Context c){sync(c,0);}
    static void sync(Context c,int page){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        migrate(c);
        if(!c.getSharedPreferences("options",0).getBoolean("showCodes",false)||!available(c)){
            nm.cancel(ID);return;
        }
        List<Item> items=Db.get(c).list(false);
        items.removeIf(item->!item.src.equals("手动")&&Parse.FOOD.matcher(item.label()).find());
        if(items.isEmpty()){nm.cancel(ID);return;}
        channel(nm);
        if(page<0||page>(items.size()-1)/PAGE)page=0;
        try{nm.notify(ID,build(c,items,page).build());}
        catch(SecurityException ignored){nm.cancel(ID);}
    }
}
