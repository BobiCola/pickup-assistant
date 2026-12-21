package cn.mu.pickup;

import java.sql.*;
import java.util.List;

// Host-only: exercise the production SQL with the same string binds as rawQuery.
public class DedupTest {
    static final long T=1700000000000L, DAY=86400000L;
    static final String BODY="【中通】取件码 A123，取件地址：南门";
    static int total;
    static void check(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        total++;
    }
    static Item item(long offset,String name,String place){
        return new Item("A123",name,place,T+offset,"短信");
    }
    static boolean hit(Connection c,String sql,String[] values) throws SQLException{
        try(PreparedStatement p=c.prepareStatement(sql)){
            for(int k=0;k<values.length;k++)p.setString(k+1,values[k]);
            try(ResultSet rs=p.executeQuery()){return rs.next();}
        }
    }
    static boolean byTime(Connection c,long offset) throws SQLException{
        return hit(c,Dedup.BY_TIME,Dedup.args(item(offset,"中通","南门")));
    }
    static boolean seen(Connection c,Item i) throws SQLException{
        return hit(c,Dedup.BY_EVENT,Dedup.eventArgs(i));
    }
    static void save(Connection c,Item i) throws SQLException{
        try(PreparedStatement p=c.prepareStatement(Dedup.REMEMBER)){
            for(String key:new String[]{i.event,i.delivery}){
                if(key==null)continue;
                p.setString(1,key);p.setString(2,i.code);p.setLong(3,1);p.executeUpdate();
            }
        }
    }
    public static void main(String[] args) throws Exception{
        try(Connection c=DriverManager.getConnection("jdbc:sqlite::memory:");Statement s=c.createStatement()){
            s.execute("PRAGMA foreign_keys=ON");
            s.execute("CREATE TABLE items(id INTEGER PRIMARY KEY,code TEXT,name TEXT,place TEXT,stamp INTEGER,src TEXT,done INTEGER DEFAULT 0)");
            s.execute("CREATE INDEX codes ON items(code,stamp)");
            s.execute("INSERT INTO items VALUES(1,'A123','中通','南门',"+T+",'短信',1)");
            s.execute(Dedup.ADD_PICKED);
            s.execute(Dedup.CREATE_EVENTS);
            check(byTime(c,0),"legacy exact timestamp");
            check(!byTime(c,1),"legacy done without completion timestamp");
            s.execute("UPDATE items SET done=0");
            check(byTime(c,3600000),"same day");
            check(byTime(c,DAY)&&byTime(c,-DAY),"inclusive 24h");
            check(!byTime(c,DAY+1)&&!byTime(c,-DAY-1),"outside 24h");
            check(!byTime(c,3*DAY),"three days apart");
            check(Dedup.compatible(item(1,"中通"," 南 门 "),"中通","南门"),"spaces");
            check(!Dedup.compatible(item(1,"中通","北门"),"中通","南门"),"different sites");
            check(!Dedup.compatible(item(1,"圆通","南门"),"中通","南门"),"different carriers");
            check(!Dedup.compatible(item(1,"快递",""),"中通","南门"),"no wildcard");
            check(Dedup.compatible(item(1,"快递","南门"),"中通","南门"),"same known site");
            check(Dedup.manual(new Item("A123","中通","南门",T,"手动")),"manual bypass");
            s.execute("UPDATE items SET src='手动'");
            check(!byTime(c,1),"manual cannot suppress auto");
            s.execute("UPDATE items SET src='短信',done=1,picked_at="+(T+5000));
            check(byTime(c,4999),"older message before pickup");
            check(!byTime(c,5001),"new message after pickup");
            check(!byTime(c,3*DAY),"three days after pickup");
            Item live=Dedup.sms(BODY,T,T-500,-1).get(0);
            Item scan=Dedup.sms(BODY,T+100,T-500,10).get(0);
            save(c,live);
            check(seen(c,scan),"broadcast and inbox share delivery");
            save(c,scan);
            check(seen(c,Dedup.sms(BODY,T+100,0,10).get(0)),"repeat scan with missing sent date");
            check(!seen(c,Dedup.sms(BODY,T+6000,T+5500,10).get(0)),"inbox ID reused");
            List<Item> multi=Dedup.sms("快递取件码:A123、B234",T,0,11);
            save(c,multi.get(0));
            check(!seen(c,multi.get(1)),"multiple codes in one message");
            save(c,Dedup.notification(BODY,T,"app:1",T).get(0));
            check(seen(c,Dedup.notification(BODY,T+8000,"app:1",T).get(0)),"old notification reposted");
            check(!seen(c,Dedup.notification(BODY,T+8000,"app:1",T+8000).get(0)),"new notification with reused key");
            s.execute("UPDATE items SET done=0,picked_at=NULL");
            check(byTime(c,5001),"restored pending");
            s.execute("DELETE FROM items");
            check(!seen(c,scan),"delete removes aliases");
        }
        System.out.println(total+" dedup checks passed");
    }
}
