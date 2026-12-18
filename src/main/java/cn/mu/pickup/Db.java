package cn.mu.pickup;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;

class Db extends SQLiteOpenHelper {
    private static Db instance;
    static synchronized Db get(Context c){
        if(instance==null) instance=new Db(c.getApplicationContext());
        return instance;
    }
    private final Context context;
    private Db(Context c){super(c,"pickup.db",null,1);context=c;}
    public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY,code TEXT,name TEXT,place TEXT,stamp INTEGER,src TEXT,done INTEGER DEFAULT 0)");
        d.execSQL("CREATE INDEX codes ON items(code,stamp)");
    }
    public void onUpgrade(SQLiteDatabase d,int a,int b){}
    synchronized int add(Collection<Item> items){
        SQLiteDatabase d=getWritableDatabase();
        int count=0;
        d.beginTransaction();
        try{
            for(Item i:items){
                long span=i.src.equals("手动")?0:86400000L;
                try(Cursor c=d.rawQuery("SELECT 1 FROM items WHERE code=? AND (name=? OR name='快递' OR ?='快递') AND abs(stamp-?)<=? LIMIT 1",
                        new String[]{i.code,i.name,i.name,""+i.time,""+span})){
                    if(c.moveToFirst()) continue;
                }
                d.execSQL("INSERT INTO items(code,name,place,stamp,src) VALUES(?,?,?,?,?)",new Object[]{i.code,i.name,i.place,i.time,i.src});
                count++;
            }
            d.setTransactionSuccessful();
        }finally{d.endTransaction();}
        if(count>0) changed();
        return count;
    }
    List<Item> list(boolean done){
        List<Item> out=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM items WHERE done="+(done?1:0)+" ORDER BY stamp DESC,id DESC",null)){
            while(c.moveToNext()){
                Item i=new Item(c.getString(1),c.getString(2),c.getString(3),c.getLong(4),c.getString(5));
                i.id=c.getLong(0);out.add(i);
            }
        }
        return out;
    }
    void move(Item i,int state){
        SQLiteDatabase d=getWritableDatabase();
        if(state<0)d.delete("items","id=?",new String[]{""+i.id});
        else d.execSQL("UPDATE items SET done=? WHERE id=?",new Object[]{state,i.id});
        changed();
    }
    static final Set<Runnable> refresh=new java.util.concurrent.CopyOnWriteArraySet<>();
    private void changed(){
        PickupNotice.sync(context);
        for(Runnable r:refresh)new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
    }
}
