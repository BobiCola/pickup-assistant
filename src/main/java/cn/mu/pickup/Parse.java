package cn.mu.pickup;

import java.util.*;
import java.util.regex.*;
import java.text.Normalizer;

final class Parse {
    static final Pattern FOOD=Pattern.compile("外卖|外送餐|取餐|餐品|餐柜|送餐|骑手|跑腿|美团|饿了么|饿了麽|淘宝闪购|京东秒送|京东到家|美团闪购|奶茶|瑞幸|星巴克|肯德基|麦当劳|餐已送达|请用餐|餐已放");
    static final String CODE="(?<![A-Z0-9-])((?=[A-Z0-9-]*[0-9])(?:[A-Z0-9]{1,5}(?:-[A-Z0-9]{1,6}){1,3}|[A-Z0-9]{4,9}))(?![A-Z0-9-])";
    static final Pattern PICK=Pattern.compile("(?:取件码|提货码|取货码|取快递码|取件号|取包裹码|开柜码|取件密码|领取码|凭码|凭|使用|提取码|包裹码|取码|取件编号|取件口令|取件码为)[为是\\s:【\\[「(,号]*"+CODE);
    static final Pattern BEFORE=Pattern.compile(CODE+"[】\\] )]*?(?:是您的取件码|取件|取货|领取快递)");
    static final Pattern SITE=Pattern.compile("(?:请到|请至|前往|已放至|已放在|已到达|已存入|已送达|存放在|已入库至|已到|到|至)([^,。;!\\n:【】]{2,36}?)(?=自取|取件|取货|领取|凭|[,。;!\\n]|$)");
    static final Pattern BRAND=Pattern.compile("菜鸟驿站|丰巢|快递兔|兔喜|妈妈驿站|快宝驿站|熊猫快收|中通|申通|圆通|韵达|极兔|顺丰|邮政|京东|德邦|菜鸟|快递柜|驿站");
    static List<Item> read(String raw,long time,String src) {
        List<Item> out=new ArrayList<>();
        if(raw==null||FOOD.matcher(raw).find())return out;
        String s=Normalizer.normalize(raw,Normalizer.Form.NFKC).toUpperCase(Locale.ROOT)
            .replaceAll("[—–－﹣]","-").replaceAll(" *- *","-");
        if(s.matches("(?s).*(验证码|动态密码|已取出|已被取|已签收|取件成功|已领取|已取件|已退回|取餐码|登录).*")) return out;
        Matcher brand=BRAND.matcher(s);
        String name=brand.find()?brand.group():"快递";
        if(name.equals("快递")&&!s.matches("(?s).*(快递|物流|包裹|取件码|取货码|提货码|开柜码|取件密码|取件号).*")) return out;
        Matcher site=SITE.matcher(s);
        String place="";
        Matcher named=Pattern.compile("(?:取件地址|取件地点|驿站地址|驿站名称|自提点|取件点|站点|取件驿站)[: ]+([^,。;!\\n【】]{2,36})").matcher(s);
        if(named.find())place=named.group(1).trim();
        while(place.isEmpty()&&site.find()){
            String p=site.group(1).trim();
            if(!p.matches(".*(取件码|http|HTTP|[0-9]点|请|\\d{7}).*")&&!p.isEmpty()){place=p;break;}
        }
        Set<String> found=new LinkedHashSet<>();
        for(Pattern pattern:new Pattern[]{PICK,BEFORE}){
            Matcher m=pattern.matcher(s);
            while(m.find()){
                found.add(m.group(1));
                Matcher next=Pattern.compile("[、, /]+"+CODE).matcher(s);
                int pos=m.end();
                while(next.region(pos,s.length()).lookingAt()){found.add(next.group(1));pos=next.end();}
            }
        }
        for(String code:found) out.add(new Item(code,name,place,time,src));
        return out;
    }
}
class Item {
    String code,name,place,src;
    String event,delivery;
    long time,id;
    Item(String c,String n,String p,long t,String s){code=c;name=n;place=p;time=t;src=s;}
    String label(){return place.isEmpty()?name:name+" · "+place;}
}
