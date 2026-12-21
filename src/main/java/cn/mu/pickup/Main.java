package cn.mu.pickup;

import android.Manifest;
import com.contrarywind.view.WheelView;
import com.contrarywind.adapter.WheelAdapter;
import java.time.LocalDate;
import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.Gravity.*;

public class Main extends Activity {
    final int ink=0xff472c23, muted=0xff886e60, orange=0xffff892b, cream=0xfffff8ea,
        sky=0xffc2ecff, white=Color.WHITE, blue=0xff15546e;
    Db db;
    SharedPreferences prefs;
    LinearLayout root;
    boolean history,compact;
    Presentation rear;
    int page;
    PopupWindow popup;
    Runnable refresh=this::render;
    int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable bg(int color,int r){
        GradientDrawable b=new GradientDrawable();b.setColor(color);b.setCornerRadius(dp(r));return b;
    }
    LinearLayout box(boolean row){
        LinearLayout l=new LinearLayout(this);l.setOrientation(row?0:1);l.setGravity(row?CENTER_VERTICAL:CENTER_HORIZONTAL);return l;
    }
    void add(LinearLayout p,View v,int w,int h,int margin,float weight){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
        if(p.getOrientation()==0)lp.leftMargin=dp(margin);else lp.topMargin=dp(margin);
        p.addView(v,lp);
    }
    void put(LinearLayout p,View v,int top){add(p,v,MATCH_PARENT,WRAP_CONTENT,top,0);}
    TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(CENTER_VERTICAL);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    TextView btn(String s,int color,int fg,Runnable action){
        TextView t=text(s,15,fg,true);t.setGravity(CENTER);pad(t,10,12);t.setBackground(bg(color,22));
        t.setOnClickListener(v->action.run());return t;
    }
    ImageView toy(){
        ImageView v=new ImageView(this);v.setImageResource(R.drawable.box);return v;
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    String date(long t){return new SimpleDateFormat("MM/dd HH:mm",Locale.CHINA).format(t);}
    protected void onCreate(Bundle state){
        super.onCreate(state);
        prefs=getSharedPreferences("options",0);db=Db.get(this);
        root=box(false);syncDisplay();
        root.addOnLayoutChangeListener((v,a,b,c,d,e,f,g,h)->{
            if(compact!=(getDisplayIdCompat()!=0))root.post(this::render);
        });
        root.setOnApplyWindowInsetsListener((v,i)->{
            if(Build.VERSION.SDK_INT>=30){
                Insets a=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(a.left,a.top,a.right,a.bottom);
            }
            return i;
        });
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        setContentView(root);
        history=state!=null&&state.getBoolean("history");
    }
    void syncDisplay(){
        compact=getDisplayIdCompat()!=0;
        int color=compact?0xffffcb60:cream;
        if(compact)root.setBackground(new CandySky());else root.setBackgroundColor(color);
        Window win=getWindow();
        if(compact&&Build.VERSION.SDK_INT>=30){
            WindowManager.LayoutParams a=win.getAttributes();
            a.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            win.setAttributes(a);
        }
        win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(color));
        win.getDecorView().setSystemUiVisibility(compact?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        win.setStatusBarColor(color);win.setNavigationBarColor(color);
        if(Build.VERSION.SDK_INT>=29)win.setNavigationBarContrastEnforced(!compact);
    }
    int getDisplayIdCompat(){return getWindowManager().getDefaultDisplay().getDisplayId();}
    protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putBoolean("history",history);
    }
    protected void onResume(){super.onResume();Db.refresh.add(refresh);render();PickupNotice.sync(this);}
    protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);history=false;render();
    }
    protected void onStop(){Db.refresh.remove(refresh);closeRear();super.onStop();}
    void closeRear(){if(rear!=null){rear.dismiss();rear=null;}}
    void render(){
        if(isFinishing()||isDestroyed())return;
        if(compact!=(getDisplayIdCompat()!=0))syncDisplay();
        if(popup!=null)popup.dismiss();
        root.removeAllViews();
        List<Item> todo=db.list(false);
        if(compact){add(root,board(todo,true),-1,-1,0,0);return;}
        if(rear!=null&&rear.isShowing())rear.setContentView(board(todo,false));
        List<Item> done=db.list(true);
        ScrollView scroll=new ScrollView(this);
        LinearLayout l=box(false);pad(l,18,14);scroll.addView(l);add(root,scroll,-1,0,0,1);
        LinearLayout bar=box(true);put(l,bar,0);
        add(bar,text("取件助手",25,ink,true),0,-2,0,1);
        add(bar,btn("背屏",sky,blue,this::display),-2,-2,0,0);
        add(bar,btn("设置",white,ink,this::options),-2,-2,8,0);
        if(rear!=null&&rear.isShowing()){
            put(l,btn("背屏  "+(todo.isEmpty()?0:page+1)+" / "+todo.size()+"   ·   下一件  ›",sky,blue,()->{
                if(!todo.isEmpty())page=(page+1)%todo.size();
                render();
            }),12);
        }
        LinearLayout hero=box(true);put(l,hero,18);pad(hero,16,12);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xffffe48d,0xffffb54f});
        g.setCornerRadius(dp(30));hero.setBackground(g);
        LinearLayout stats=box(false);add(hero,stats,0,-2,0,1);
        put(stats,text("待取包裹",15,ink,true),0);
        put(stats,text(todo.size()+" 件",38,ink,true),2);
        put(stats,text("累计已取  "+done.size()+" 件",14,ink,false),4);
        add(hero,toy(),getResources().getConfiguration().screenWidthDp<360?104:136,136,0,0);
        hero.setOnClickListener(v->{history=false;render();});
        LinearLayout tabs=box(true);put(l,tabs,20);
        add(tabs,btn("待取件  "+todo.size(),history?0:ink,history?muted:white,()->{history=false;render();}),0,-2,0,1);
        add(tabs,btn("已取件  "+done.size(),history?ink:0,history?white:muted,()->{history=true;render();}),0,-2,6,1);
        List<Item> visible=history?done:todo;
        if(visible.isEmpty()){
            LinearLayout blank=box(false);put(l,blank,16);blank.setBackground(bg(white,26));pad(blank,12,24);
            TextView message=text(history?"还没有已取记录":"暂时没有待取包裹",18,ink,true);message.setGravity(CENTER);put(blank,message,0);
            TextView tip=text(history?"取完快递，点卡片标记已取件":"粘贴短信，或开启自动识别",14,muted,false);tip.setGravity(CENTER);put(blank,tip,9);
            if(!history)add(blank,btn("自动识别设置  ›",sky,blue,this::options),-2,-2,18,0);
        }else{
            put(l,text(history?"点卡片可恢复待取  ·  长按删除":"点卡片标记已取件  ·  长按删除",13,muted,false),14);
            for(Item i:visible)card(l,i);
        }
        LinearLayout dock=box(true);pad(dock,14,12);put(root,dock,0);
        add(dock,btn("粘贴短信",sky,blue,this::paste),0,52,0,1);
        add(dock,btn("历史扫描",white,ink,this::range),0,52,6,1);
        add(dock,btn("＋ 添加",orange,ink,this::manual),0,52,6,1);
    }
    void card(LinearLayout l,Item i){
        LinearLayout c=box(false);put(l,c,12);pad(c,18,16);c.setBackground(bg(white,23));c.setElevation(dp(2));
        LinearLayout head=box(true);put(c,head,0);
        TextView brand=text(i.name,14,blue,true);brand.setBackground(bg(sky,12));pad(brand,9,4);
        brand.setMaxWidth(dp(140));brand.setMaxLines(1);brand.setEllipsize(android.text.TextUtils.TruncateAt.END);
        add(head,brand,-2,-2,0,0);
        TextView stamp=text(i.src+"  "+date(i.time),12,muted,false);stamp.setGravity(END|CENTER_VERTICAL);add(head,stamp,0,-2,5,1);
        TextView code=text(i.code,33,history?muted:ink,true);code.setLetterSpacing(.04f);put(c,code,9);
        if(!i.place.isEmpty())put(c,text(i.place,15,muted,false),4);
        c.setOnClickListener(v->{
            boolean restore=history;
            TextView action=btn(restore?"  ↶  恢复待取  ":"  ✓  已取件  ",orange,ink,()->{popup.dismiss();db.move(i,restore?0:1);});
            popup=new PopupWindow(action,-2,-2,true);popup.setBackgroundDrawable(bg(0,22));popup.setOutsideTouchable(true);popup.setElevation(dp(7));
            popup.showAsDropDown(v,-dp(12),-dp(63),END);
        });
        c.setOnLongClickListener(v->{removeItem(i);return true;});
    }
    void removeItem(Item i){
        LinearLayout l=form(),preview=box(false);
        preview.setBackground(bg(white,22));pad(preview,18,14);put(l,preview,0);
        TextView tag=text(history?"已取件":"待取件",13,blue,true);
        tag.setBackground(bg(sky,14));pad(tag,12,4);add(preview,tag,-2,-2,0,0);
        TextView code=text(i.code,30,ink,true);code.setGravity(CENTER);put(preview,code,6);
        TextView desc=text(i.label(),15,muted,false);desc.setGravity(CENTER);put(preview,desc,4);
        TextView tip=text("删除后不再计入统计，无法撤销。",14,muted,false);
        tip.setGravity(CENTER);put(l,tip,16);
        Dialog[] d=new Dialog[1];
        d[0]=sheet("删除这条记录？",l,"确认删除",()->{
            d[0].dismiss();db.move(i,-1);
        },true);
    }
    LinearLayout form(){LinearLayout l=box(false);pad(l,20,10);return l;}
    Dialog dialog(String title,LinearLayout l,String yes,Runnable accept){
        return sheet(title,l,yes,accept,false);
    }
    Dialog sheet(String title,View content,String yes,Runnable accept,boolean destructive){
        Dialog d=new Dialog(this,android.R.style.Theme_Material_Light_Dialog_NoActionBar);
        LinearLayout shell=box(false);shell.setBackground(bg(cream,32));pad(shell,0,14);
        add(shell,btnGrip(),42,5,0,0);
        LinearLayout header=box(true);pad(header,20,4);put(shell,header,5);
        add(header,toy(),52,52,0,0);
        add(header,text(title,21,ink,true),0,-2,8,1);
        TextView close=btn("×",white,muted,d::dismiss);close.setContentDescription("关闭");
        add(header,close,44,44,0,0);
        if(content instanceof ListView)add(shell,content,-1,-2,0,1);
        else{
            ScrollView scroll=new ScrollView(this);scroll.addView(content);
            add(shell,scroll,-1,-2,0,1);
        }
        LinearLayout footer=box(true);pad(footer,20,4);put(shell,footer,4);
        if(destructive)add(footer,btn("取消",sky,blue,d::dismiss),0,52,0,1);
        TextView primary=btn(yes,destructive?0xffffb3a0:orange,destructive?0xff79251e:ink,accept);
        add(footer,primary,0,52,destructive?10:0,1);
        d.setContentView(shell);d.setCanceledOnTouchOutside(true);
        Window win=d.getWindow();win.setGravity(BOTTOM);win.setBackgroundDrawable(bg(0,0));
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        win.setWindowAnimations(android.R.style.Animation_InputMethod);
        d.show();win.setLayout(Math.min(dp(520),getResources().getDisplayMetrics().widthPixels-dp(16)),WRAP_CONTENT);
        return d;
    }
    View btnGrip(){View v=new View(this);v.setBackground(bg(0xffe7d6c0,4));return v;}
    EditText field(LinearLayout l,String hint,boolean single){
        EditText e=new EditText(this);e.setHint(hint);e.setSingleLine(single);e.setTextSize(16);
        e.setHintTextColor(0xff998579);e.setTextColor(ink);e.setGravity(START|TOP);e.setLineSpacing(dp(4),1);
        GradientDrawable b=bg(white,20);b.setStroke(dp(1),0xffffdfb4);e.setBackground(b);
        pad(e,16,15);put(l,e,10);return e;
    }
    TextView warning(LinearLayout l,EditText field,String message){
        TextView tip=text(message,14,0xff952d20,false);
        tip.setBackground(bg(0xffffe0d4,14));pad(tip,14,10);put(l,tip,8);tip.setVisibility(View.GONE);
        field.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){tip.setVisibility(View.GONE);}
            public void afterTextChanged(android.text.Editable s){}
        });
        tip.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        return tip;
    }
    String val(EditText e){return e.getText().toString().trim();}
    void manual(){
        LinearLayout l=form();EditText code=field(l,"取件码（必填）",true),name=field(l,"快递 / 驿站名称",true),place=field(l,"取件地址或备注",true);
        TextView error=warning(l,code,"请输入 1–24 个字符的取件码");
        Dialog[] d=new Dialog[1];
        d[0]=dialog("添加包裹",l,"添加",()->{
            if(val(code).isEmpty()||val(code).length()>24){error.setVisibility(View.VISIBLE);code.requestFocus();return;}
            history=false;db.add(Collections.singletonList(new Item(val(code),val(name).isEmpty()?"快递":val(name),val(place),System.currentTimeMillis(),"手动")));d[0].dismiss();
        });
    }
    void paste(){
        LinearLayout l=form();
        put(l,text("快递短信  ·  多条短信请分行粘贴",14,muted,false),0);
        EditText e=field(l,"例如：您的快递已到南门驿站，\n请凭 3-2-109 取件。",false);
        e.setMinLines(5);e.setMaxLines(8);
        TextView error=warning(l,e,"未找到取件码，请检查短信或手动添加。");
        LinearLayout actions=box(true);put(l,actions,10);
        add(actions,btn("清空",white,muted,()->e.setText("")),0,48,0,1);
        add(actions,btn("从剪贴板粘贴",sky,blue,()->{
            ClipData clip=getSystemService(ClipboardManager.class).getPrimaryClip();
            if(clip==null||clip.getItemCount()==0){toast("剪贴板为空");return;}
            CharSequence s=clip.getItemAt(0).getText();
            if(s==null){toast("剪贴板里没有文字");return;}
            if(!val(e).isEmpty())e.append("\n");
            e.append(s);
        }),0,48,10,2);
        Dialog[] d=new Dialog[1];
        d[0]=dialog("粘贴短信",l,"识别取件码",()->{
            List<Item> list=new ArrayList<>();
            for(String line:val(e).split("\\n"))list.addAll(Parse.read(line,System.currentTimeMillis(),"粘贴"));
            if(list.isEmpty()){error.setVisibility(View.VISIBLE);return;}
            d[0].dismiss();confirm(list);
        });
    }
    void confirm(List<Item> list){
        if(list.isEmpty()){toast("所选时段未识别到取件码");return;}
        ListView rows=new ListView(this);
        rows.setDivider(null);rows.setDividerHeight(dp(8));pad(rows,20,10);
        rows.setSelector(android.R.color.transparent);
        rows.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        rows.setAdapter(new BaseAdapter(){
            public int getCount(){return list.size();}
            public Item getItem(int n){return list.get(n);}
            public long getItemId(int n){return n;}
            public View getView(int n,View recycled,ViewGroup parent){
                LinearLayout row=(LinearLayout)recycled;
                if(row==null){
                    row=box(true);pad(row,14,12);
                    TextView mark=text("",17,blue,true);mark.setGravity(CENTER);
                    add(row,mark,30,30,0,0);
                    LinearLayout detail=box(false);add(row,detail,0,-2,12,1);
                    put(detail,text("",20,ink,true),0);
                    put(detail,text("",13,muted,false),4);
                }
                Item item=getItem(n);boolean selected=rows.isItemChecked(n);
                row.setBackground(bg(selected?white:0xffffefdc,18));
                TextView mark=(TextView)row.getChildAt(0);
                mark.setBackground(bg(selected?sky:white,16));mark.setText(selected?"✓":"");
                mark.setContentDescription(selected?"已勾选":"未勾选");
                LinearLayout detail=(LinearLayout)row.getChildAt(1);
                ((TextView)detail.getChildAt(0)).setText(item.code);
                ((TextView)detail.getChildAt(1)).setText(item.label()+"  ·  "+date(item.time));
                return row;
            }
        });
        for(int k=0;k<list.size();k++)rows.setItemChecked(k,true);
        Dialog[] d=new Dialog[1];
        d[0]=sheet("确认导入",rows,"导入待取",()->{
            List<Item> chosen=new ArrayList<>();
            for(int k=0;k<list.size();k++)if(rows.isItemChecked(k))chosen.add(list.get(k));
            if(chosen.isEmpty()){toast("请至少勾选一条");return;}
            d[0].dismiss();history=false;int n=db.add(chosen);
            if(n==0)render();
            toast("新增 "+n+" 条，跳过重复 "+(chosen.size()-n)+" 条");
        },false);
    }
    boolean allowed(String p){return checkSelfPermission(p)==0;}
    void options(){
        LinearLayout l=form();Dialog[] d=new Dialog[1];
        boolean sms=prefs.getBoolean("sms",false)&&allowed(Manifest.permission.RECEIVE_SMS);
        boolean notify=prefs.getBoolean("notices",false);
        boolean access=getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Notices.class));
        boolean enabled=prefs.getBoolean("showCodes",false)&&PickupNotice.available(this);
        put(l,btn(enabled?"通知栏取件码：已开启 · 关闭":"开启通知栏取件码",orange,ink,()->{
            d[0].dismiss();
            if(enabled){showCodes(false);return;}
            if(Build.VERSION.SDK_INT>=33&&!allowed(Manifest.permission.POST_NOTIFICATIONS)
                &&(!prefs.getBoolean("askedPost",false)||shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))){
                prefs.edit().putBoolean("askedPost",true).apply();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},3);
                return;
            }
            showCodes(true);
            if(!PickupNotice.available(this)){
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
            }
        }),4);
        put(l,text("通知栏会显示取件码，展开查看多件。取完自动消失。请注意其他有通知使用权的应用也可能看到取件码。",14,muted,false),8);
        if(enabled&&getSystemService(NotificationManager.class).getNotificationChannel(PickupNotice.CHANNEL)!=null){
            put(l,btn("管理取件提醒 · 系统设置",white,ink,()->{
                d[0].dismiss();
                Intent channel=new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())
                    .putExtra(Settings.EXTRA_CHANNEL_ID,PickupNotice.CHANNEL);
                try{startActivity(channel);}catch(ActivityNotFoundException ex){toast("请在系统通知管理中找到取件助手");}
            }),8);
        }
        put(l,text("仅在本机识别，保存取件卡片，不保存短信或通知原文。历史扫描只读取所选时间段的收件箱。",15,muted,false),16);
        put(l,btn(sms?"新短信识别：已开启 · 关闭":"开启新短信识别",sky,blue,()->{
            d[0].dismiss();
            if(!sms&&!allowed(Manifest.permission.RECEIVE_SMS))requestPermissions(new String[]{Manifest.permission.RECEIVE_SMS},1);
            else prefs.edit().putBoolean("sms",!sms).apply();
        }),16);
        TextView last=text("",14,blue,false);
        last.setBackground(bg(white,16));pad(last,14,12);
        Runnable info=()->{
            long time=prefs.getLong("smsTime",0);
            last.setText(time==0?"开启后，这里会显示最近一次收到短信的时间":
                "最近收到短信  "+date(time)+"\n识别 "+prefs.getInt("smsHits",0)+" 个取件码  ·  新增 "+prefs.getInt("smsAdded",0)+" 件");
        };
        SharedPreferences.OnSharedPreferenceChangeListener listener=(p,k)->info.run();
        if(sms){put(l,last,10);info.run();prefs.registerOnSharedPreferenceChangeListener(listener);}
        put(l,text("通知使用权允许读取其他应用的通知。开启后会从通知标题与正文中匹配取件码。",14,muted,false),16);
        put(l,btn(notify&&access?"通知识别：已开启 · 关闭":"开启通知识别",sky,blue,()->{
            d[0].dismiss();
            prefs.edit().putBoolean("notices",!notify||!access).apply();
            if(!access)openSettings();
        }),10);
        put(l,btn("系统通知使用权设置",cream,ink,this::openSettings),8);
        put(l,text("新短信由系统广播触发，无需保持应用打开。小米手机请允许自启动和通知类短信，后台省电设为无限制。",14,muted,false),16);
        put(l,btn("打开应用设置",white,ink,()->{
            d[0].dismiss();
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
        }),10);
        d[0]=dialog("取件设置",l,"完成",()->d[0].dismiss());
        d[0].setOnDismissListener(x->prefs.unregisterOnSharedPreferenceChangeListener(listener));
    }
    void showCodes(boolean enabled){
        prefs.edit().putBoolean("showCodes",enabled).apply();
        PickupNotice.sync(this);
        if(!enabled)toast("已关闭取件码通知");
        else if(PickupNotice.available(this))toast("有待取包裹时将在通知栏显示");
    }
    void openSettings(){
        try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));}
        catch(ActivityNotFoundException e){toast("请从系统设置开启通知使用权");}
    }
    public void onRequestPermissionsResult(int req,String[] p,int[] grants){
        super.onRequestPermissionsResult(req,p,grants);
        if(req==3){
            if(grants.length>0&&grants[0]==0)showCodes(true);
            else toast("未获得发送通知权限，取件码通知未开启");
            return;
        }
        if(grants.length==0||grants[0]!=0){toast("未获得短信权限，请在应用权限中检查");return;}
        if(req==1){prefs.edit().putBoolean("sms",true).apply();toast("已开启新短信识别");}
        if(req==2)range();
    }
    String stamp(Calendar c){return new SimpleDateFormat("yyyy/MM/dd  HH:mm",Locale.CHINA).format(c.getTime());}
    WheelView wheel(LinearLayout row,List<String> values,int pos,float weight){
        WheelView w=new WheelView(this);
        w.setOnTouchListener((v,event)->{
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN)v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });
        w.setItemsVisibleCount(5);w.setCyclic(false);w.setAlphaGradient(true);
        w.setTextSize(18);w.setLineSpacingMultiplier(2f);w.setGravity(CENTER);
        w.setTextColorOut(muted);w.setTextColorCenter(ink);w.setDividerColor(0xffffbc60);
        w.setAdapter(new WheelAdapter<String>(){
            public int getItemsCount(){return values.size();}
            public String getItem(int i){return i<0||i>=values.size()?"":values.get(i);}
            public int indexOf(String s){return values.indexOf(s);}
        });
        w.setCurrentItem(pos);add(row,w,0,-2,0,weight);return w;
    }
    void pickTime(Calendar c,String title,Runnable changed){
        LinearLayout l=form(),row=box(true);put(l,row,0);row.setBackground(bg(white,20));pad(row,5,8);
        LocalDate today=LocalDate.now();
        LocalDate first=today.minusYears(10);
        LocalDate selected=LocalDate.of(c.get(Calendar.YEAR),c.get(Calendar.MONTH)+1,c.get(Calendar.DAY_OF_MONTH));
        List<String> dates=new ArrayList<>(),hours=new ArrayList<>(),minutes=new ArrayList<>();
        java.time.format.DateTimeFormatter fmt=java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd",Locale.CHINA);
        for(LocalDate d=first;!d.isAfter(today);d=d.plusDays(1))dates.add(d.equals(today)?"今天":d.format(fmt));
        for(int i=0;i<60;i++){
            String n=String.format(Locale.ROOT,"%02d",i);
            if(i<24)hours.add(n+"时");minutes.add(n+"分");
        }
        WheelView day=wheel(row,dates,(int)(selected.toEpochDay()-first.toEpochDay()),2.5f);
        WheelView hour=wheel(row,hours,c.get(Calendar.HOUR_OF_DAY),1);
        WheelView minute=wheel(row,minutes,c.get(Calendar.MINUTE),1);
        Dialog[] d=new Dialog[1];
        d[0]=dialog(title,l,"选好了",()->{
            LocalDate date=first.plusDays(day.getCurrentItem());
            c.set(date.getYear(),date.getMonthValue()-1,date.getDayOfMonth(),hour.getCurrentItem(),minute.getCurrentItem(),0);
            changed.run();d[0].dismiss();
        });
        d[0].setOnDismissListener(x->{day.cancelFuture();hour.cancelFuture();minute.cancelFuture();});
    }
    void range(){
        if(!allowed(Manifest.permission.READ_SMS)){requestPermissions(new String[]{Manifest.permission.READ_SMS},2);return;}
        Calendar end=Calendar.getInstance();end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);
        Calendar start=(Calendar)end.clone();start.add(Calendar.DAY_OF_MONTH,-7);
        LinearLayout l=form(),quick=box(true);put(l,quick,0);
        TextView from=btn("",white,ink,()->{}),to=btn("",white,ink,()->{});
        Runnable update=()->{
            from.setText("开始    "+stamp(start)+"    ›");
            to.setText("结束    "+stamp(end)+"    ›");
        };
        from.setOnClickListener(v->pickTime(start,"开始时间",update));
        to.setOnClickListener(v->pickTime(end,"结束时间",update));
        for(int days:new int[]{1,7,30}){
            add(quick,btn(days==1?"今天":"近 "+days+" 天",sky,blue,()->{
                end.setTimeInMillis(System.currentTimeMillis());end.set(Calendar.SECOND,0);end.set(Calendar.MILLISECOND,0);
                start.setTimeInMillis(end.getTimeInMillis());start.add(Calendar.DAY_OF_MONTH,1-days);
                start.set(Calendar.HOUR_OF_DAY,0);start.set(Calendar.MINUTE,0);update.run();
            }),0,46,days==1?0:6,1);
        }
        put(l,from,14);put(l,to,8);update.run();
        put(l,text("点击时间可精确到分钟。小米手机请同时允许读取「通知类短信」。",14,muted,false),16);
        Dialog[] d=new Dialog[1];
        d[0]=dialog("扫描历史短信",l,"开始扫描",()->{
            long a=start.getTimeInMillis(),b=end.getTimeInMillis()+60000;
            if(a>=b){toast("结束时间不能早于开始时间");return;}
            d[0].dismiss();scan(a,b);
        });
    }
    void scan(long a,long b){
        CancellationSignal signal=new CancellationSignal();
        LinearLayout l=form();
        ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(orange));
        put(l,bar,0);put(l,text("正在本机查找取件码，完成后可勾选导入。",14,muted,false),10);
        Dialog[] dRef=new Dialog[1];
        Dialog progress=dRef[0]=dialog("正在识别短信",l,"取消扫描",()->dRef[0].dismiss());
        progress.setOnDismissListener(d->signal.cancel());
        new Thread(()->{
            List<Item> list=new ArrayList<>();
            try(Cursor c=getContentResolver().query(Telephony.Sms.Inbox.CONTENT_URI,new String[]{"body","date","_id","date_sent"},
                    "date>=? AND date<?",new String[]{""+a,""+b},"date DESC",signal)){
                if(c==null)throw new IllegalStateException();
                while(!signal.isCanceled()&&c.moveToNext()){
                    if(!c.isNull(0))list.addAll(Dedup.sms(c.getString(0),c.getLong(1),c.getLong(3),c.getLong(2)));
                }
            }catch(RuntimeException ex){
                runOnUiThread(()->{if(!isDestroyed()&&!signal.isCanceled()){progress.dismiss();toast("读取失败，请检查短信权限");}});return;
            }
            runOnUiThread(()->{if(!isDestroyed()&&!isFinishing()&&progress.isShowing()&&!signal.isCanceled()){progress.dismiss();confirm(list);}});
        }).start();
    }
    void display(){
        LinearLayout l=form();Dialog[] d=new Dialog[1];
        put(l,text("背屏会明文显示待取码。仅选择自己的屏幕，点取件码切换下一件。",15,muted,false),0);
        put(l,btn("用 MRSS 显示到背屏",orange,ink,()->{
            d[0].dismiss();page=0;
            try{
                startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("mrss://switch?packageName="+getPackageName()))
                    .setPackage("com.tgwgroup.MiRearScreenSwitcher").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }catch(ActivityNotFoundException e){toast("请先安装并配置 MRSS");}
        }),12);
        put(l,text("请先开启 MRSS 转屏服务。",14,muted,false),10);
        for(Display screen:getSystemService(DisplayManager.class).getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)){
            if(screen.getDisplayId()<=1)continue;
            put(l,btn("显示到 "+screen.getName()+" #"+screen.getDisplayId(),sky,blue,()->{
                d[0].dismiss();closeRear();page=0;
                try{
                    rear=new Presentation(this,screen,android.R.style.Theme_Material_NoActionBar_Fullscreen);
                    rear.setContentView(board(db.list(false),false));rear.show();render();toast("已请求副屏显示，保持本应用在前台");
                }catch(RuntimeException ex){rear=null;toast("系统限制访问此屏幕，请尝试 MRSS");}
            }),10);
        }
        if(rear!=null)put(l,btn("停止副屏展示",cream,ink,()->{closeRear();render();d[0].dismiss();}),10);
        d[0]=dialog("背屏展示",l,"完成",()->d[0].dismiss());
    }
    View board(List<Item> list,boolean local){
        Ticket ticket=new Ticket(this,list,local);
        if(!local)ticket.setBackground(new CandySky());
        return ticket;
    }
    void leaveBoard(){
        finish();
    }
    @Override public void onBackPressed(){
        if(compact)leaveBoard();
        else super.onBackPressed();
    }
}
