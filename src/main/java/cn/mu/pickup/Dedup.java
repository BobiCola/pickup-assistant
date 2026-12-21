package cn.mu.pickup;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.*;

final class Dedup {
    static final long DAY=86_400_000L;
    static final String ADD_PICKED="ALTER TABLE items ADD COLUMN picked_at INTEGER";
    static final String CREATE_EVENTS="CREATE TABLE events(event_key TEXT NOT NULL, code TEXT NOT NULL, "+
        "item_id INTEGER NOT NULL REFERENCES items(id) ON DELETE CASCADE, PRIMARY KEY(event_key,code))";
    static final String REMEMBER="INSERT OR IGNORE INTO events(event_key,code,item_id) VALUES(?,?,?)";
    static final String BY_EVENT="SELECT item_id FROM events WHERE code=? AND event_key IN (?,?) LIMIT 1";
    // rawQuery binds strings. Explicit numeric bounds also allow the (code,stamp) index.
    // Legacy rows have no pickup time: do not infer that they were picked up today.
    static final String BY_TIME="SELECT id,name,place FROM items WHERE code=? "+
        "AND stamp BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER) "+
        "AND (done=0 OR CAST(? AS INTEGER)<=COALESCE(picked_at,stamp)) "+
        "AND src<>'手动' ORDER BY stamp DESC,id DESC";

    static boolean manual(Item i){return "手动".equals(i.src);}
    static String[] eventArgs(Item i){
        return new String[]{i.code,i.event==null?"":i.event,i.delivery==null?"":i.delivery};
    }
    static String[] args(Item i){
        return new String[]{i.code,Long.toString(i.time-DAY),Long.toString(i.time+DAY),Long.toString(i.time)};
    }
    private static String clean(String s){
        return Normalizer.normalize(s,Normalizer.Form.NFKC).replaceAll("\\s+","").toUpperCase(Locale.ROOT);
    }
    static boolean compatible(Item i,String oldName,String oldPlace){
        String a=clean(oldPlace),b=clean(i.place);
        boolean sameSite=!a.isEmpty()&&a.equals(b);
        if(!a.isEmpty()&&!b.isEmpty()&&!sameSite)return false;
        if(oldName.equals(i.name))return true;
        return sameSite&&("快递".equals(oldName)||"快递".equals(i.name));
    }
    static String fingerprint(String value){
        try{
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(bytes);
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    static List<Item> sms(String body,long received,long sent,long row){
        List<Item> items=Parse.read(body,received,row<0?"短信":"历史短信");
        if(items.isEmpty())return items;
        String event=row<0?null:"inbox:"+row+":"+received;
        // Both SMS_RECEIVED and the inbox can carry the same service-centre timestamp.
        String delivery=sent>0?"sms:"+fingerprint(sent+"\n"+body):null;
        for(Item i:items){i.event=event;i.delivery=delivery;}
        return items;
    }
    static List<Item> notification(String text,long posted,String key,long when){
        List<Item> items=Parse.read(text,posted,"通知");
        if(!items.isEmpty()){
            String event="notification:"+fingerprint(key+"\n"+(when>0?when:posted)+"\n"+text);
            for(Item i:items)i.event=event;
        }
        return items;
    }
}
