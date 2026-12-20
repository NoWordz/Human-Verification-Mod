package com.niuqu.humanverification;

import net.minecraft.client.Minecraft;
import java.nio.file.Path;
import java.util.ArrayList;
import static com.niuqu.humanverification.Panel.*;
import static com.niuqu.humanverification.TrustBook.*;

public final class TrustPanel {
    private static final Path FILE=LocalData.path.resolveSibling("humanverification-trust.dat");
    private static TrustBook book;
    private static boolean dirty;
    private static void error(Exception e){LocalData.log.log(System.Logger.Level.ERROR,"Trust archive: "+FILE,e);}
    private static void load(){
        if(book!=null)return;
        try{
            book=TrustBook.load(FILE,VerificationScreen.data.history);
        }catch(Exception e){error(e);}
    }
    private static void save(){
        try{book.save(FILE);dirty=false;}catch(Exception e){dirty=true;error(e);}
    }
    private static void toast(int id){
        var titles=new String[]{"首次留档","一次无误","全题通过","四方会签","身份复原"};
        var descriptions=new String[]{"第一份验证记录已入档。档案柜暂不提问。","本轮无误通过；抽检组正在寻找抽检组。","全部验证题目均已通过。题库要求复核此结论。","四家服务商均已留下签名，笔迹彼此不认。","身份申诉已获批准，请确认签收自己的副本。"};
        var display=new net.minecraft.advancements.DisplayInfo(
            new net.minecraft.world.item.ItemStackTemplate(id==2?net.minecraft.world.item.Items.NETHER_STAR:net.minecraft.world.item.Items.REPEATER),
            net.minecraft.network.chat.Component.literal(titles[id]),net.minecraft.network.chat.Component.literal(descriptions[id]),
            java.util.Optional.empty(),net.minecraft.advancements.AdvancementType.TASK,true,false,false);
        var advancement=new net.minecraft.advancements.AdvancementHolder(
            net.minecraft.resources.Identifier.fromNamespaceAndPath("humanverification","local/achievement_"+id),
            new net.minecraft.advancements.Advancement(java.util.Optional.empty(),java.util.Optional.of(display),
                net.minecraft.advancements.AdvancementRewards.EMPTY,java.util.Map.of(),
                net.minecraft.advancements.AdvancementRequirements.EMPTY,false));
        Minecraft.getInstance().gui.toastManager().addToast(new net.minecraft.client.gui.components.toasts.AdvancementToast(advancement));
    }
    static void record(int kind,int reason,boolean missed,long ms){record(kind,reason,missed,ms,false);}
    static void record(int kind,int reason,boolean missed,long ms,boolean appeal){
        load();
        if(book==null)return;
        try{
            book.record(kind,reason,missed,ms,appeal);
            if(reason==1){
                if(book.discovered()==1&&book.claimAchievement(0))toast(0);
                if(!missed&&book.sum(-1).clean()==1&&book.claimAchievement(1))toast(1);
                if(book.mastered()==Challenge.COUNT&&book.claimAchievement(2))toast(2);
                int providers=0;for(int i=0;i<4;i++)if(book.sum(i).seen()>0)providers++;
                if(providers==4&&book.claimAchievement(3))toast(3);
                if(book.restored()&&book.claimAchievement(4))toast(4);
            }
            save();
        }catch(RuntimeException e){error(e);}
    }
    private final Panel p;
    private boolean opened,confirm,chinese;
    private record Location(int tab,int page,int detail){}
    private final ArrayList<Location> trail=new ArrayList<>();
    private int tab,page,detail=-1;
    private record Hit(int x,int y,int w,int h,Runnable run){}
    private final ArrayList<Hit> hits=new ArrayList<>();
    TrustPanel(Panel panel){p=panel;}
    void open(){load();opened=true;select(0);}
    int route(){return ((tab*8+page)*64+detail+1)*2+(confirm?1:0);}
    boolean active(){return opened && p.kind<0;}
    private void select(int i){trail.clear();tab=i;page=0;detail=-1;confirm=false;hits.clear();}
    private void follow(int target,int index){
        trail.add(new Location(tab,page,detail));
        tab=target;page=0;detail=index;
    }
    boolean back(){
        if(!active())return false;
        p.ui.clear();
        if(confirm)confirm=false;
        else if(!trail.isEmpty()){
            var previous=trail.removeLast();
            tab=previous.tab;page=previous.page;detail=previous.detail;
        }else if(detail>=0)detail=-1;
        else opened=false;
        hits.clear();return true;
    }
    void click(int x,int y){
        if(!active())return;
        for(var hit:hits)if(x>=hit.x && x<hit.x+hit.w && y>=hit.y && y<hit.y+hit.h){
            hits.clear();p.ui.clear();hit.run.run();return;
        }
    }
    private String t(String key,String fallback){
        // Chinese copy lives here; I18n otherwise inherits en_us before reporting a missing key.
        if(chinese)return fallback;
        String value=p.t("trust."+key);
        return value.equals("screen.humanverification.trust."+key)?fallback:value;
    }
    private void button(int x,int y,int w,int h,String label,boolean primary,Runnable run){
        p.button(25+hits.size(),x,y,w,h,label,primary);
        hits.add(new Hit(x,y,w,h,run));
    }
    private void line(int y,String label){p.region(210,y-18,484,y+18,17,dark,false,true,HvTokens.TYPE_COMPACT_LINE,label);}
    private void row(int i,String label,String value){
        int y=76+i*44;
        p.listRow(i,204,y,496,41);
        int gap=HvTokens.LAYOUT_GAP;
        p.region(218,y+1,207,y+40,16,dark,false,true,HvTokens.TYPE_COMPACT_LINE,label);
        p.flow(425+gap,y+1,690-425-gap,y+40,16,blue,true,HvTokens.TYPE_COMPACT_LINE,value);p.page.end();
    }
    private static final String[] TABS={"身份概览","验证统计","验证图鉴","成就","风控报告","背景档案","本地资料"};
    private String title(int i){return t("tab"+i,TABS[i]);}
    private String unknown(){return t("unknown","未知");}
    private String brandName(int b){return b==2?t("jeetest","勾验Jeetest"):PanelArt.brand(BRANDS[b]);}
    void draw(){
        chinese=Minecraft.getInstance().getLanguageManager().getSelected().startsWith("zh_");
        hits.clear();
        p.box(0,0,184,500,0xff15243d);
        PanelArt.icon(p,-1,25,32,29);
        p.caption(p.t("trust"),42,5,Panel.NAV-42,54,18,white,false);
        for(int i=0;i<TABS.length;i++){
            int index=i,y=69+46*i;
            p.nav(i,y,44,i==tab,title(i));
            hits.add(new Hit(0,y,184,44,()->select(index)));
        }
        button(16,443,152,39,detail>=0||confirm?t("back","返回"):t("exit","返回控制台"),false,this::back);
        p.text(title(tab),204,34,310,24,dark,false);
        if(book==null){
            line(108,t("broken","无法读取档案，原件已保留。请检查日志。"));
            button(204,155,170,42,t("retry","重新读取"),true,TrustPanel::load);return;
        }
        if(dirty)button(522,15,178,39,t("dirty","未保存 · 重试"),true,TrustPanel::save);
        switch(tab){
            case 0 -> overview();
            case 1 -> stats(book.sum(-1));
            case 2 -> catalog();
            case 3 -> badges();
            case 4 -> reports();
            case 5 -> files();
            case 6 -> storage();
        }
    }
    private void overview(){
        p.box(204,74,496,132,0xffeaf2ff);
        p.text(t("local","本机身份记录"),222,101,310,18,blue,false);
        p.text(book.discovered()+" / "+COUNT+"   "+t("found","已发现"),222,141,447,25,dark,false);
        p.box(222,178,458,6,0xffcfdef2);
        if(book.discovered()>0)p.box(222,178,458f*book.discovered()/COUNT,6,blue);
        row(4,t("mastered","已通过题目"),book.mastered()+" / "+COUNT);
        row(5,t("checks","验证次数"),""+book.sum(-1).seen());
        p.prose(210,356,484,434-HvTokens.LAYOUT_GAP,17,dark,false,t("hint","完成或退出实际验证后收录。练习不计入档案。"));
        button(204,434,240,44,title(2),true,()->select(2));
        button(460,434,240,44,title(5),false,()->select(5));
    }
    private void stats(Stats s){
        row(0,t("checks","验证次数"),""+s.seen());
        row(1,t("passed","通过"),""+s.passed());
        row(2,t("clean","无误通过"),""+s.clean());
        row(3,t("quit","主动退出"),""+s.quit());
        row(4,t("hurt","受伤中断"),""+s.hurt());
        row(5,t("other","其他中断"),""+(s.seen()-s.passed()-s.quit()-s.hurt()));
        row(6,t("duration","总耗时"),s.millis()/1000+" s");
        row(7,t("avg","平均耗时"),s.seen()==0?"—":s.millis()/s.seen()+" ms");
    }
    private void catalog(){
        if(detail>=0){
            int k=detail;
            if(!book.known(k)){detail=-1;return;}
            var s=book.get(k);
            int b=brand(k);
            PanelArt.icon(p,BRANDS[b],230,98,34);
            p.text(brandName(b),262,98,410,21,blue,false);
            String play=switch(k){
                case 7 -> t("grid","点选九宫格");
                case 13 -> t("counter","双向核验");
                case 8,9 -> t("sequence","顺序点选");
                case 10,11,12 -> t("drag","拖放匹配");
                case 14 -> book.restored()?t("letter","通知与申诉"):p.t("service14");
                default -> p.t("service"+k);
            };
            row(1,t("play","玩法"),play);
            row(2,t("topic","题目"),p.t((k==15||k==27||k==35?"topic":"service")+k));
            row(3,t("checks","验证次数"),""+s.seen());
            row(4,t("passed","通过"),""+s.passed());
            row(5,t("clean","无误通过"),""+s.clean());
            if(k==13||k==14){
                String event=k==13?(book.countered()?t("swap","身份互换"):unknown()):t("lock","账号暂停");
                row(6,t("event","特殊事件"),event);
                row(7,t("ending","隐藏结局"),k==13&&book.countered()?p.t("counterWin"):
                        k==14&&book.restored()?p.t("restored"):unknown());
            }
            button(204,444,136,40,title(4),false,()->follow(4,b));
            button(348,444,136,40,title(5),false,()->follow(5,b));
            button(492,444,208,40,t("replay","重玩 · 不计入记录"),true,()->{
                if(p.host.action<0 && book.known(k))p.start(k);
            });
            return;
        }
        for(int i=0;i<8;i++){
            int k=page*8+i,y=76+44*i;
            if(k>=COUNT)break;
            if(!book.known(k)){row(i,"#"+k,unknown());continue;}
            button(204,y,496,41,"#"+k+"  "+brandName(brand(k))+"  ·  "+p.t("service"+k)+"    "+
                    (book.get(k).passed()>0?t("passed","通过"):t("found","已发现"))+"  →",false,()->detail=k);
        }
        button(204,440,496,42,(page+1)+" / "+((COUNT+7)/8)+"    →",true,()->page=(page+1)%((COUNT+7)/8));
    }
    private void badges(){
        String[] names={"首次留档","一次无误","半本图鉴","四方会签","反向验证","找回身份","全题通过"};
        int providers=0;
        for(int i=0;i<4;i++)if(book.sum(i).seen()>0)providers++;
        long[] progress={book.discovered(),book.sum(-1).clean(),book.discovered(),providers,book.countered()?1:0,book.restored()?1:0,book.mastered()};
        int[] targets={1,1,COUNT/2,4,1,1,COUNT};
        for(int i=0;i<names.length;i++){
            boolean done=progress[i]>=targets[i];
            row(i,(i==4||i==5)&&!done?unknown():t("badge"+i,names[i]),done?t("earned","已达成"):progress[i]+" / "+targets[i]);
        }
    }
    private void reports(){
        if(detail<0){
            for(int i=0;i<4;i++){
                int b=i;
                if(book.sum(b).seen()==0)row(i,"#0"+(b+1),unknown());
                else button(204,76+i*44,496,41,brandName(b)+"     →",false,()->detail=b);
            }
            line(350,t("policy","不会调整难度、题目或触发概率。"));return;
        }
        int b=detail;
        var s=book.sum(b);
        line(90,brandName(b));
        row(1,t("checks","验证次数"),""+s.seen());
        row(2,t("passed","通过"),""+s.passed());
        row(3,t("risk","风险提示"),s.passed()<s.seen()?t("incomplete","存在中断"):s.clean()<s.passed()?t("miss","曾有答错"):t("clear","未见异常"));
        String[] replies={"经核对，您与自己的相似度过高。维持原判。","已检查影子。影子拒绝单独作证。","经人工确认，您不是客服。工单关闭。","身份已归还。请提醒上一位使用者退出。"};
        if(book.reviewed(b)){
            p.prose(210,300,484,432-HvTokens.LAYOUT_GAP,17,dark,false,t("reviewed","人工复核回执 · 本地模拟"),t("reply"+b,replies[b]));
        }else button(204,310,496,44,t("review","申请人工复核 · 本地模拟"),true,()->{book.review(b);save();});
        button(204,432,496,44,title(5),false,()->follow(5,b));
    }
    private record FileNote(String name,String source,String time,String reliability,String integrity,String a,String b){}
    private static final FileNote[] NOTES={
        new FileNote("服务商档案 · 留名计划","身份登记处","03:06","中","完整","我们只保管公开姓名，从不改写好友列表。","03:06  矿工名下两份「唯一身份证明」均已续费。"),
        new FileNote("服务器日志 · 影子测试","模型实验室","03:07","高","缺第 8 行","脚本模仿矿工七天。步幅吻合，随机转身失败。","03:08  矿工记录已合并。保留对象：影子。"),
        new FileNote("客服工单 · 同名转接","验证客服","03:09","低","附件丢失","客户要求找回名字。我们将电话转给了名字的主人。","两边都接通了。按席位收费，两边都算客户。"),
        new FileNote("公告 · 零误判","边缘防护组","03:10","中","修订两次","系统从未移除任何真人。消失的账号均为重复项。","如需证明您并非重复项，请由另一位您签字。"),
        new FileNote("玩家报告 · 空床","匿名队友","03:11","待核实","末页缺失","矿工每天走同一条路，床却一直空着。","他就站在我旁边，好友列表却说我们从未相识。")};
    private void files(){
        if(detail<0){
            for(int i=0;i<NOTES.length+1;i++){
                if(i==NOTES.length){button(204,76+i*44,496,41,t("candidate","候选服务商 · Redstone Authority  →"),false,()->detail=NOTES.length);continue;}
                int index=i;
                if(book.sum(i==4?-1:i).seen()==0)row(i,"#0"+(i+1),unknown());
                else button(204,76+i*44,496,41,t("file"+i,NOTES[i].name)+"    →",false,()->detail=index);
            }
            p.prose(210,350,484,480,17,dark,false,t("reliability","可信度只衡量来源，不保证正文属实。"));return;
        }
        if(detail==NOTES.length){
            PanelArt.icon(p,4,230,98,34);
            int titleX=230+17+HvTokens.LAYOUT_GAP;
            p.text(t("candidateTitle","Redstone Authority · 红石审计局"),titleX,98,694-titleX,17,dark,false);
            row(1,t("status","状态"),t("candidateStatus","候选档案 · 未参与正式抽题"));
            row(2,t("specialty","专长"),t("candidateSpecialty","红石逻辑与方块状态"));
            p.prose(210,205+HvTokens.LAYOUT_GAP,484,480,17,dark,false,
                t("candidateBody","审计员坚持先测中继器，再讨论因果。"),
                t("candidateJoke","其 SLA：灯亮之前，责任归上一位审计员。"),
                t("candidateDecision","档案提案不改变当前权重或玩家开关。"));
            return;
        }
        var note=NOTES[detail];
        String key="file"+detail;
        line(94,t(key,note.name));
        row(1,t("source","来源"),t(key+".source",note.source));
        row(2,t("time","记录时间 · 服务器时钟"),note.time);
        row(3,t("confidence","可信度"),t(key+".confidence",note.reliability));
        row(4,t("integrity","完整性"),t(key+".integrity",note.integrity));
        row(5,t("subject","关联对象"),detail==4?t("miner","失踪矿工"):brandName(detail));
        var body=new ArrayList<String>();
        body.add(t(key+".a",note.a));body.add(t(key+".b",note.b));
        if(detail<4 && book.reviewed(detail)){
            body.add(t("stamp","复核签名：矿工。签署时间：03:05。"));
        }else if(detail==4){
            if(book.countered())body.add(t("trace","反制后，申请人那一栏写着我的名字。"));
            if(book.restored())body.add(t("echo","申诉通过后，床上方出现了两个相同的名字。"));
        }
        p.prose(210,337+HvTokens.LAYOUT_GAP,484,490,16,dark,false,body.toArray(String[]::new));
    }
    private boolean failed;
    private void storage(){
        if(confirm){
            p.prose(210,94,484,260,17,dark,false,t("confirm","清除本机信任中心的全部资料？此操作无法撤销。"),
                t("scope","包括图鉴、成就、档案进度、报告和旧统计快照。"),t("retain","控制台原有统计与设置保留。"));
            if(failed)line(276,t("failed","清除失败，已保留原记录。请检查日志。"));
            button(204,396,236,44,t("cancel","取消"),true,this::back);
            button(460,396,240,44,t("erase","确认清除"),false,()->{
                try{book=TrustBook.clear(FILE);dirty=false;failed=false;select(0);}
                catch(Exception e){failed=true;error(e);}
            });return;
        }
        line(89,t("snapshot","旧版统计快照 · 不计入题目与成就"));
        int[] metrics={0,1,3,4,5,7,8};
        for(int i=0;i<7;i++)row(i+1,i==1?t("clean","无误通过"):p.t("metric"+metrics[i]),
                i==2?book.legacy(i)/1000+" s":""+book.legacy(i));
        button(204,444,496,40,t("delete","清除信任中心资料…"),false,()->{confirm=true;failed=false;});
    }
}
