package cn.mu.pickup;
import java.util.*;
public class ParserTest {
    static int total;
    static void test(String message,String... expected){
        List<String> got=new ArrayList<>();
        for(Item i:Parse.read(message,0,"test"))got.add(i.code);
        if(!got.equals(Arrays.asList(expected)))throw new AssertionError(message+" -> "+got);
        total++;
    }
    public static void main(String[] args){
        test("【菜鸟驿站】您的中通快递已到阳光小区南门，请凭 3-2-109 取件","3-2-109");
        test("【丰巢】取件码：８７３６５２，请至一号柜取件。","873652");
        String dummyPhone="0".repeat(11);
        test("【兔喜】凭A-12-345取件，电话"+dummyPhone,"A-12-345");
        test("【顺丰】请凭码 35 — 8 — 123 领取快递","35-8-123");
        test("快递取件码:1234、5678","1234","5678");
        test("包裹取件码为【A592】","A592");
        test("【菜鸟】取件码1234 取件码1234","1234");
        test("【京东】请凭123456登录，验证码不要告诉他人");
        test("【菜鸟】已取件，取件码1234");
        test("请凭123456入场");
        test("【快递】请联系"+dummyPhone+"取件");
        test("快递取件码："+dummyPhone);
        test("【中通】快递单号123456789012已发出");
        test("【银行】交易验证码654321");
        test("【妈妈驿站】请凭 2-3-005 到南门取件","2-3-005");
        test("【美团】您的订单已放柜，取件码 1212");
        test("【京东外卖】取件码 5678");
        test("【淘宝闪购】请凭取货码 3210 取货");
        test("【饿了么】骑手已送达，取件码 A123");
        test("【丰巢】餐品已到，请凭 6677 取件");
        test("【京东物流】取件码 4189，取件地址：小区南门","4189");
        if(!Parse.read("【京东物流】取件码 4189，取件地址：小区南门",0,"test").get(0).place.equals("小区南门"))throw new AssertionError("site");
        System.out.println(total+" cases passed");
    }
}
