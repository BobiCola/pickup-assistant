package cn.mu.pickup;

import android.content.*;
import android.provider.Telephony;
import android.telephony.SmsMessage;

public class Sms extends BroadcastReceiver {
    public void onReceive(Context c,Intent intent){
        if(!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())||
           !c.getSharedPreferences("options",0).getBoolean("sms",false))return;
        StringBuilder s=new StringBuilder();
        long sent=0;
        for(SmsMessage part:Telephony.Sms.Intents.getMessagesFromIntent(intent)){
            if(sent==0)sent=part.getTimestampMillis();
            s.append(part.getMessageBody());
        }
        long now=System.currentTimeMillis();
        java.util.List<Item> hits=Dedup.sms(s.toString(),now,sent,-1);
        int added=hits.isEmpty()?0:Db.get(c).add(hits);
        c.getSharedPreferences("options",0).edit().putLong("smsTime",now)
            .putInt("smsHits",hits.size()).putInt("smsAdded",added).apply();
    }
}
