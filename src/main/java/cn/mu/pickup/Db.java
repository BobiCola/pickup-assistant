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
    private Db(Context c){super(c,"pickup.db",null,2);context=c;}
    @Override public void onConfigure(SQLiteDatabase d){d.setForeignKeyConstraintsEnabled(true);}
    public void onCreate(SQLiteDatabase d){
        d.execSQL("CREATE TABLE items(id INTEGER PRIMARY KEY,code TEXT,name TEXT,place TEXT,stamp INTEGER,src TEXT,done INTEGER DEFAULT 0)");
        d.execSQL("CREATE INDEX codes ON items(code,stamp)");
        onUpgrade(d,1,2);
    }
    public void onUpgrade(SQLiteDatabase d,int a,int b){
        if(a<2){
            d.execSQL(Dedup.ADD_PICKED);
            d.execSQL(Dedup.CREATE_EVENTS);
            d.execSQL("CREATE INDEX event_items ON events(item_id)");
        }
    }
    private long match(SQLiteDatabase d,Item i){
        if(Dedup.manual(i))return -1;
        if(i.event!=null||i.delivery!=null){
            try(Cursor c=d.rawQuery(Dedup.BY_EVENT,Dedup.eventArgs(i))){
                if(c.moveToFirst())return c.getLong(0);
            }
        }
        long fallback=-1;
        try(Cursor c=d.rawQuery(Dedup.BY_TIME,Dedup.args(i))){
            while(c.moveToNext()){
                String place=c.getString(2);
                if(!Dedup.compatible(i,c.getString(1),place))continue;
                if(!place.isEmpty()||i.place.isEmpty())return c.getLong(0);
                if(fallback<0)fallback=c.getLong(0);
            }
        }
        return fallback;
    }
    synchronized int add(Collection<Item> items){
        SQLiteDatabase d=getWritableDatabase();
        int count=0;
        boolean enriched=false;
        d.beginTransaction();
        try{
            for(Item i:items){
                long id=match(d,i);
                if(id<0){
                    ContentValues values=new ContentValues();
                    values.put("code",i.code);values.put("name",i.name);values.put("place",i.place);
                    values.put("stamp",i.time);values.put("src",i.src);
                    id=d.insertOrThrow("items",null,values);
                    count++;
                }else{
                    if(!i.place.isEmpty()){
                        ContentValues extra=new ContentValues();
                        extra.put("place",i.place);
                        enriched|=d.update("items",extra,"id=? AND place=''",new String[]{Long.toString(id)})>0;
                    }
                    if(!"快递".equals(i.name)){
                        ContentValues extra=new ContentValues();
                        extra.put("name",i.name);
                        enriched|=d.update("items",extra,"id=? AND name='快递'",new String[]{Long.toString(id)})>0;
                    }
                }
                // A merged message also needs an identity for subsequent inbox scans.
                if(i.event!=null)d.execSQL(Dedup.REMEMBER,new Object[]{i.event,i.code,id});
                if(i.delivery!=null)d.execSQL(Dedup.REMEMBER,new Object[]{i.delivery,i.code,id});
            }
            d.setTransactionSuccessful();
        }finally{d.endTransaction();}
        if(count>0||enriched)changed();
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
        else d.execSQL("UPDATE items SET done=?,picked_at=? WHERE id=?",
                new Object[]{state,state==1?System.currentTimeMillis():null,i.id});
        changed();
    }
    static final Set<Runnable> refresh=new java.util.concurrent.CopyOnWriteArraySet<>();
    private void changed(){
        PickupNotice.sync(context);
        for(Runnable r:refresh)new android.os.Handler(android.os.Looper.getMainLooper()).post(r);
    }
}
