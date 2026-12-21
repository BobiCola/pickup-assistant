package cn.mu.pickup;

import android.service.notification.*;
import android.app.Notification;
import android.os.Bundle;

public class Notices extends NotificationListenerService {
    public void onNotificationPosted(StatusBarNotification n){
        if(n.getPackageName().equals(getPackageName())||!getSharedPreferences("options",0).getBoolean("notices",false))return;
        switch(n.getPackageName()){
            case "com.sankuai.meituan":
            case "com.sankuai.meituan.takeoutnew":
            case "me.ele":
            case "com.jingdong.pdj":
                return;
        }
        Bundle e=n.getNotification().extras;
        if(e==null)return;
        String s=e.getCharSequence(Notification.EXTRA_TITLE,"")+" "+e.getCharSequence(Notification.EXTRA_TEXT,"")+" "+e.getCharSequence(Notification.EXTRA_BIG_TEXT,"");
        Db.get(this).add(Dedup.notification(s,n.getPostTime(),n.getKey(),n.getNotification().when));
    }
}
