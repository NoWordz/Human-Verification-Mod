package com.niuqu.humanverification;
import com.atom.lib.client.render.MinecraftRenderBridge;
import io.github.humbleui.skija.*;
import io.github.humbleui.types.Rect;
import java.util.*;
import net.minecraft.client.resources.language.I18n;
import static com.niuqu.humanverification.VerificationScreen.*;

final class Panel {
 final VerificationScreen host;
 Panel(VerificationScreen host){this.host=host;}
 static final String[] files={"camera.png","astronaut.png","chelsea.png","coffee.png","rocket.jpg","clock_motion.png","grass.png","gravel.png","brick.png","hubble_deep_field.jpg"};
 final Map<Integer,Image> photos=new HashMap<>();
 static final SceneDeck scenes=new SceneDeck(), trialScenes=new SceneDeck();
 SceneDeck deck(){return host.action<0?trialScenes:scenes;}
 int target;
 final int[] cells=new int[9];
 final Set<Integer> roundHistory=new HashSet<>();
 int fade=-1; long fadeAt; int kind,round,total,selected,required,remaining,rotation,hole,holeY,shift,phase,photo;
 boolean bad,dragging,manual;
 long due,last;
 double anchor;
 float scale=1;
 final PanelMotion ui=new PanelMotion();
 final long[] arrivals=new long[9];
 float previousAngle;
 long turned;
 int panelWidth(){return kind<0?720:360;}
 int localX(double mx){return (int)((mx-host.width/2f)/scale+panelWidth()/2);}
 int localY(double my){return (int)((my-host.height/2f)/scale+250);}
 float angle(long time){return rotation*30f+(previousAngle-rotation*30f)*(1-PanelMotion.ease(time-turned,150));}
 boolean real;
 RotationItems.Item item;
 Image sprite;
 void chooseItem(){
    var pool=new ArrayList<>(real?RotationItems.REAL:RotationItems.MC);
    Collections.shuffle(pool,rng);
    if(pool.remove(item))pool.add(item);
    for(var candidate:pool){
        try{
            Image next=candidate.load();
            if(sprite!=null)sprite.close();
            sprite=next;item=candidate;return;
        }catch(java.io.IOException e){System.getLogger("humanverification").log(System.Logger.Level.WARNING,"Skipping rotation item "+candidate.id(),e);}
    }
    throw new IllegalStateException("No readable rotation items");
 }
 void start(int k){kind=k;if(k>0&&k<=5)real=rng.nextInt(100)<p.realPercent;round=1;total=switch(k){case 1,3,4,5->p.rounds(k-1,rng);default->1;};reset();}
 void reset(){
    ui.clear();Arrays.fill(arrivals,0);turned=now()-150;
    fade=-1;selected=required=shift=phase=0;bad=dragging=manual=false;
    last=now();remaining=p.rounds(1,rng);rotation=1+rng.nextInt(11);hole=120+rng.nextInt(139);holeY=105+rng.nextInt(171);if(kind==4)chooseItem();if(kind==5)photo=deck().single(rng);
    if(kind==1||kind==2){
        target=deck().nextTarget(rng,kind==2,remaining);
        Arrays.fill(cells,-1);roundHistory.clear();
        int count=rng.nextInt(100)<p.settings[4]?0:1+rng.nextInt(deck().maxMatches(target));
        while(Integer.bitCount(required)<count)required|=1<<rng.nextInt(9);
        for(int i=0;i<9;i++){cells[i]=deck().draw(rng,target,(required&(1<<i))!=0,cells);roundHistory.add(cells[i]);}
    }

    if(kind==6)waitFor(p.rounds(5,rng)*1000);
 }
 void waitFor(int ms){phase=1;due=now()+ms;}
 void update(){
    if(kind<0||legal!=0)return;if(fade>=0&&now()-fadeAt>=300){replace(fade);arrivals[fade]=now();fade=-1;}
    if(phase==0&&p.settings[5]>0&&now()-last>=p.settings[5]*1000L){reset();return;}
    if(phase==0||now()<due)return;
    if(phase==3){if(host.action<0)start(-1);else host.finish();return;}
    if(phase==2){reset();return;}
    if(kind==0&&rng.nextInt(100)<p.settings[0]){int sub=p.pick(p.extra,1,rng);if(sub>0){start(sub);return;}}
    if(kind==6&&!manual&&rng.nextInt(100)>=p.settings[3]){manual=true;phase=0;return;}
    result(true);
 }
 void result(boolean ok){host.answer(ok);
    if(ok&&round<total){round++;reset();return;}
    if(!ok&&kind==4)round=1;
    phase=ok?3:2;due=now()+750;
 }
 void submit(){if(phase!=0||fade>=0)return;switch(kind){case 1->result(new GridAnswer(required,0).accepts(selected));case 2->result(!bad&&required==0);case 3->result(GridAnswer.SHUTTLE.accepts(selected));case 4->result(rotation%12==0);}}
 void turn(int d){if(phase==0&&kind==4){last=now();previousAngle=angle(last);turned=last;rotation+=d;}}
 void click(double mx,double my){
    if(legal!=0){back();return;}
    if(phase!=0||fade>=0)return;
    last=now();int x=localX(mx),y=localY(my);
    if(kind<0)finishNumber(true);
    if(x<0||x>=panelWidth()||y<0||y>=500)return;
    if(kind<0){config(x,y);return;}
    if(kind==0||kind==6){if(y>=265&&y<295&&x>225){legal=x<292?1:2;readAt=now();return;}if(y>=205&&y<295)waitFor(kind==0?650:p.rounds(5,rng)*1000);return;}
    if(y>=437&&y<484&&x>237){submit();return;}
    if(kind==4&&y>351&&y<416)turn(x<180?-1:1);
    if(kind==5&&y>=350&&y<404&&x>=24&&x<=78){dragging=true;anchor=mx;}
    if(kind<1||kind>3||x<18||x>=342||y<101||y>=425)return;
    int n=kind==3?4:3,i=(y-101)/(324/n)*n+(x-18)/(324/n),bit=1<<i;
    if(kind!=2){selected^=bit;return;}
    fade=i;fadeAt=now();
 }
 void replace(int i){int bit=1<<i;bad|=(required&bit)==0;selected|=bit;
    if(remaining>0&&(required&bit)!=0){cells[i]=deck().draw(rng,target,true,cells,roundHistory);remaining--;roundHistory.add(cells[i]);}
    else{cells[i]=deck().draw(rng,target,false,cells,roundHistory);roundHistory.add(cells[i]);required&=~bit;}
 }
 void drag(double x,boolean release){if(!dragging)return;last=now();shift=Math.clamp((int)((x-anchor)/scale),0,258);if(release){dragging=false;result(Math.abs(shift-hole)<=5);}}

 Canvas c; Paint ink,ambient,contact,primary; com.atom.lib.RuntimeHandle runtime; com.atom.lib.font.FontRegistry fonts; Typeface system; Font font,os;
 void initFont(){
    runtime=com.atom.lib.AtomLibRuntime.open("humanverification");
    fonts=new com.atom.lib.font.FontRegistry(runtime);
    fonts.registerDefaults();
    font=fonts.openFont(com.atom.lib.font.FontRegistry.DEFAULT_REGULAR,16,"验");
    system=FontMgr.getDefault().matchFamilyStyleCharacter(null,FontStyle.NORMAL,new String[]{"zh"},'验');
    if(system!=null)os=new Font(system,16);
    ink=new Paint().setAntiAlias(true);
    ambient=shadow(10,36);contact=shadow(4.4f,64);
    try(var gradient=Shader.makeLinearGradient(0,0,0,1,new int[]{0xff3386ed,0xff1864cf})){
       primary=new Paint().setShader(gradient);
    }
 }
 void line(float x,float y,float X,float Y,float w,int color){c.drawLine(x,y,X,Y,ink.setColor(color).setStrokeWidth(w));}
 void check(float x,float y,float r,int color){line(x-r,y,x-r*.24f,y+r*.7f,r*.32f,color);line(x-r*.35f,y+r*.7f,x+r,y-r*.75f,r*.32f,color);}
 void arrow(float x,float y,float r,int color){line(x-r,y,x+r,y,2,color);line(x+r,y,x+r*.25f,y-7,2,color);line(x+r,y,x+r*.25f,y+7,2,color);}
 static final int blue=0xff2878df,dark=0xff202631,white=0xffffffff,grey=0xff626973;
 Image img(int id){return photos.computeIfAbsent(id,i->{try(var stream=Panel.class.getResourceAsStream("/assets/humanverification/photos/"+(i<10?files[i]:SceneDeck.scene(i).file()))){return Image.makeDeferredFromEncodedBytes(Objects.requireNonNull(stream,"photo "+i).readAllBytes());}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}});}
 void box(float x,float y,float w,float h,int color){c.drawRect(Rect.makeXYWH(x,y,w,h),ink.setColor(color));}
 Paint shadow(float sigma,int alpha){
    try(var filter=MaskFilter.makeBlur(FilterBlurMode.NORMAL,sigma)){
        return new Paint().setColor(alpha<<24).setMaskFilter(filter);
    }
 }
 void button(int id,int x,int y,int w,int h,String title,boolean primaryAction){
    float active=ui.interaction(id,phase==0&&fade<0&&ui.inside(x,y,w,h));
    if(primaryAction){
        c.save();c.translate(x,y);c.scale(w,h);c.drawRect(Rect.makeXYWH(0,0,1,1),primary);c.restore();
        box(x,y,w,h,(int)(active*86)<<24|0x002050);
    }else{
        box(x,y,w,h,0xffedf2fa);box(x,y,w,h,(int)(active*54)<<24|0x2475cf);
    }
    text(title,x+w*.5f,y+h*.5f,w-16,h>40?20:17,primaryAction?white:dark,true);
 }
 // Use the same glyph runs for ink bounds and painting, including system fallback.
 record TextKey(String value,float size,boolean system) {}
 record Run(Font face,String value,float advance) {}
 record Layout(Run[] runs,float left,float right,float middle) {}
 final Map<TextKey,Layout> layouts=new HashMap<>();
 Layout measure(TextKey key){
    String s=key.value();
    Font main=key.system()&&os!=null?os:font,alt=main==font?os:font;
    main.setSize(key.size());if(alt!=null)alt.setSize(key.size());
    float left=Float.MAX_VALUE,right=-Float.MAX_VALUE,top=Float.MAX_VALUE,bottom=-Float.MAX_VALUE,advance=0;
    var runs=new ArrayList<Run>();
    for(int i=0;i<s.length();){
        int start=i;
        Font current=main.getUTF32Glyph(s.codePointAt(i))==0&&alt!=null?alt:main;
        do{i+=Character.charCount(s.codePointAt(i));}
        while(i<s.length()&&(main.getUTF32Glyph(s.codePointAt(i))==0&&alt!=null?alt:main)==current);
        String run=s.substring(start,i);
        Rect bounds=current.measureText(run);
        left=Math.min(left,advance+bounds.getLeft());right=Math.max(right,advance+bounds.getRight());
        top=Math.min(top,bounds.getTop());bottom=Math.max(bottom,bounds.getBottom());
        runs.add(new Run(current,run,advance));
        if(i<s.length())advance+=current.measureTextWidth(run);
    }
    return new Layout(runs.toArray(Run[]::new),left,right,(top+bottom)/2);
 }
 void text(String s,float x,float cy,float width,float size,int color,boolean center){
    if(s.isEmpty())return;
    var key=new TextKey(s,size,kind<0?draft.systemFont:p.systemFont);
    var layout=layouts.get(key);
    if(layout==null){if(layouts.size()>=512)layouts.clear();layout=measure(key);layouts.put(key,layout);}
    float fit=Math.min(1,width/Math.max(1,layout.right-layout.left));
    c.save();try{
        c.translate(x,cy);c.scale(fit,fit);c.translate(center?-(layout.left+layout.right)/2:-layout.left,-layout.middle);
        for(var run:layout.runs){run.face.setSize(size);c.drawString(run.value,run.advance,0,run.face,ink.setColor(color));}
    }finally{c.restore();}
 }
 String t(String key){return I18n.get("screen.humanverification."+key);}
 void draw(int width,int height,double mx,double my,boolean held){
    if(width<=0||height<=0)return;
    scale=Math.min(Math.min(width/(panelWidth()+10f),height/514f),height/665f*p.settings[6]/100f);
    ui.x=localX(mx);ui.y=localY(my);ui.held=held;ui.time=now();
    ui.enabled=(kind<0?draft:p).settings[9]!=0;
    MinecraftRenderBridge.get().drawFrame((canvas,frame)->{
       c=canvas;c.save();try{
        if(font==null)initFont();
        c.scale(frame.surface().getWidth()/(float)width,frame.surface().getHeight()/(float)height);
        box(0,0,width,height,(p.settings[8]*255/100)<<24);
        c.translate(width/2f,height/2f);c.scale(scale,scale);c.translate(-panelWidth()/2f,-250);
        paint();
       }finally{c.restore();c=null;}
    });
 }
 void paint(){
    boolean small=legal==0&&(kind==0||kind==6);int top=small?205:0,h=small?90:500;
    c.drawRect(Rect.makeXYWH(0,top+4,panelWidth(),h),ambient);
    c.drawRect(Rect.makeXYWH(0,top+2.6f,panelWidth(),h),contact);
    box(0,top,panelWidth(),h,small?0xfffafafa:white);
    if(kind<0){dashboard();PanelArt.rim(this,top,h);return;}
    PanelArt.rim(this,top,h);
    if(legal!=0){
        for(int i=0;i<5;i++)text(t("legal"+legal+i),16,44+42*i,328,i==0?22:16,dark,false);
        arrow(30,454,-9,blue);text("Esc",50,454,80,17,blue,false);return;
    }
    if(small){
        if(phase==1){double a=ui.enabled?ui.time*.009:0;for(int i=0;i<10;i++,a+=.5)c.drawCircle(36+(float)Math.cos(a)*14,250+(float)Math.sin(a)*14,3,ink.setColor(blue).setAlpha(45+20*i));}
        else if(phase==3)check(36,250,14*ui.tween(112,true,170),0xff189556);
        else{float hot=ui.interaction(0,ui.inside(0,205,360,90)&&!ui.inside(226,265,134,30));box(20,234,32,32,0xffbfc3c7);box(20,234,32,32,(int)(hot*255)<<24|0x1268d4);box(23,237,26,26,white);}
        text(t(phase==3?"success":phase==1?"checking":kind==0?"robot":"human"),66,250,169,18,dark,false);
        PanelArt.icon(this,kind,299,227,32);
        text(PanelArt.brand(kind),299,254,112,14,grey,true);
        text(t("legal"),292,278,124,13,phase==0&&ui.inside(226,265,134,30)?blue:grey,true);return;
    }
    if(kind<=3){
        box(12,10,336,84,blue);text(t(kind==2?"replace":"select"),26,31,308,17,white,false);text(t(kind==3?"shuttle":"target"+target),26,66,308,29,white,false);
        int n=kind==3?4:3,d=324/n;
        if(n==4)c.drawImageRect(img(1),Rect.makeXYWH(18,101,324,324));
        for(int i=0;i<n*n;i++){
           int x=18+i%n*d,y=101+i/n*d;boolean on=kind!=2&&(selected&(1<<i))!=0;
           float hot=ui.interaction(i,phase==0&&fade<0&&ui.inside(x,y,d,d));
           float pick=ui.tween(96+i,on,155);
           if(n==3){
              float m=1+9*pick;
              c.drawImageRect(img(cells[i]),Rect.makeXYWH(x+m,y+m,d-2*m,d-2*m));
              if(ui.enabled&&(i==fade||arrivals[i]!=0)){
                  float veil=i==fade?PanelMotion.ease(ui.time-fadeAt,300):1-PanelMotion.ease(ui.time-arrivals[i],200);
                  if(veil>0)box(x,y,d,d,(int)(255*veil)<<24|0xffffff);
              }
           }else{
              box(x,y,d,2,white);box(x,y,2,d,white);box(x,y,d,d,(int)(80*pick)<<24|0x2679ff);
           }
           if(hot>0)box(x+1,y+1,d-2,d-2,(int)(hot*53)<<24|0xffffff);
           if(pick>.01f){c.drawCircle(x+14,y+14,12*pick,ink.setColor(blue));check(x+14,y+14,6*pick,white);}
        }
        PanelArt.icon(this,kind,33,460.5f,29);
        text(PanelArt.brand(kind),56,460.5f,169,16,grey,false);
    }else if(kind==4){
        PanelArt.icon(this,kind,39,30,30);
        text(PanelArt.brand(kind),62,30,274,19,0xff49399c,false);text(t("upright"),24,66,312,21,dark,false);
        c.save();c.translate(180,214);c.rotate(item.correctionDegrees()+(ui.enabled?angle(ui.time):rotation*30));float fit=186f/Math.max(sprite.getWidth(),sprite.getHeight());float w=sprite.getWidth()*fit,hItem=sprite.getHeight()*fit;c.drawImageRect(sprite,Rect.makeXYWH(-w/2,-hItem/2,w,hItem));c.restore();
        for(int i=0;i<2;i++){
            float hot=ui.interaction(i,phase==0&&ui.inside(180*i,352,180,64));
            box(22+170*i,351,146,65,0xffedf2fe);box(22+170*i,351,146,65,(int)(hot*86)<<24|0x2878df);
            arrow(95+170*i+(i==0?-3:3)*hot,383,i==0?-12:12,dark);
        }
        text(round+" / "+total,26,460.5f,180,18,dark,false);
    }else{
        PanelArt.icon(this,kind,39,30,30);
        text(PanelArt.brand(kind),62,30,274,20,0xff007d75,false);text(t("drag"),24,66,312,20,dark,false);
        c.drawImageRect(img(photo),Rect.makeXYWH(24,95,312,234));
        int y=holeY;box(24+hole,y,44,44,0xaa000000);
        c.drawRect(Rect.makeXYWH(24+shift,y+3,44,44),contact);box(23+shift,y-1,46,46,white);
        c.save();c.clipRect(Rect.makeXYWH(24+shift,y,44,44));c.drawImageRect(img(photo),Rect.makeXYWH(24+shift-hole,95,312,234));c.restore();
        box(24,350,312,54,0xffe9eff6);box(24,350,shift,54,0xffb9defc);button(0,24+shift,350,54,54,"",true);if(dragging)box(24+shift,350,54,54,0x33002f69);arrow(51+shift,377,11,white);
    }
    if(kind!=5)button(20,238,437,104,47,t(kind<=3&&selected==0?"skip":"verify"),true);
    if(phase>=2){
        float enter=ui.enabled?PanelMotion.ease(ui.time-due+750,175):1;
        float offset=phase==3?0:(float)Math.sin(enter*10)*8*(1-enter);
        box(0,250-33*enter,360,66*enter,phase==3?0xff178553:0xffbb352a);
        if(enter>.4f)text(t(phase==3?"success":"retry"),180+offset,250,330,21,white,true);
    }
 }
 void close(){if(sprite!=null){sprite.close();sprite=null;}layouts.clear();photos.values().forEach(Image::close);photos.clear();if(font!=null){font.close();font=null;if(os!=null){os.close();os=null;}if(system!=null)system.close();ink.close();ambient.close();contact.close();primary.close();fonts.close();runtime.close();}}
 int tab,actionIndex,span,legal;long readAt;String status="";
 Policy draft=LocalData.copy(p);
 boolean back(){
   if(legal!=0){long elapsed=now()-readAt;last+=elapsed;due+=elapsed;legal=0;return true;}
   if(host.action<0&&kind>=0){start(-1);return true;}return false;
 }
 static final int NAV=184,LEFT=200,RIGHT=704,MINUS=548,FIELD=586,PLUS=666;
 static final int REAL_PERCENT_ROW=12; // tab 2, immediately after extra weights
 private record Numeric(int[] values,int index,int min,int max,Policy source){
    Numeric(int[] values,int index,int min,int max){this(values,index,min,max,null);}
    int get(){return source!=null?source.realPercent:values[index];}
    void set(int value){int v=Math.clamp(value,min,max);if(source!=null)source.realPercent=v;else values[index]=v;}
 }
 private Numeric numberAt(int i){
    if(tab==2&&i==REAL_PERCENT_ROW)return new Numeric(null,0,0,100,draft);
    if(tab==1&&i<10)return new Numeric(draft.chance,i,0,100);
    if(tab==2&&i>=1&&i<=7)return new Numeric(draft.weights[actionIndex],i-1,0,100);
    if(tab==2&&i>=9&&i<REAL_PERCENT_ROW)return new Numeric(draft.extra,i-9,0,100);
    if(tab==4&&i<12){
        int k=i/2;
        return i%2==0?new Numeric(draft.low,k,k==1?0:1,draft.high[k]):new Numeric(draft.high,k,draft.low[k],100);
    }
    int k=tab==1&&i>=10&&i<13?i-10:tab==2&&i==8?3:tab==4&&i>=12&&i<=13?i-8:tab==5&&i<4?i+6:-1;
    return k<0?null:new Numeric(draft.settings,k,k==6?50:0,Policy.limit[k]);
 }
 private Numeric editor;
 private int editRow=-1;
 private String digits="";
 private boolean replaceDigits;
 boolean editingNumber(){return kind<0&&editor!=null;}
 void typeDigit(int cp){
    if(cp<'0'||cp>'9')return;
    if(replaceDigits||digits.equals("0"))digits="";
    replaceDigits=false;
    if(digits.length()<4)digits+=(char)cp;
 }
 void eraseNumber(boolean clear){
    digits=clear||replaceDigits||digits.isEmpty()?"":digits.substring(0,digits.length()-1);
    replaceDigits=false;
 }
 void finishNumber(boolean commit){
    if(editor==null)return;
    if(commit&&!digits.isEmpty())editor.set(Integer.parseInt(digits));
    editor=null;editRow=-1;
 }
 static final int TAB_TOP=57,TAB_PITCH=29,TAB_WIDTH=101,WEIGHTS_TOP=119;
 int actionTabAt(int x,int y){
    if(x<LEFT||x>=RIGHT||y<TAB_TOP||y>=TAB_TOP+2*TAB_PITCH)return -1;
    int dx=x-LEFT,dy=y-TAB_TOP;
    if(dx%TAB_WIDTH>=TAB_WIDTH-3||dy%TAB_PITCH>=TAB_PITCH-3)return -1;
    return dy/TAB_PITCH*5+dx/TAB_WIDTH;
 }
 void actionTabs(){
    int hover=actionTabAt(ui.x,ui.y);
    for(int i=0;i<10;i++){
        int x=LEFT+i%5*TAB_WIDTH,y=TAB_TOP+i/5*TAB_PITCH,w=TAB_WIDTH-3,h=TAB_PITCH-3;
        float hot=ui.interaction(24+i,hover==i);
        boolean selectedTab=actionIndex==i;
        box(x,y,w,h,selectedTab?0xff1864cf:0xffe3ecf9);
        box(x,y,w,h,(int)(hot*86)<<24|0x398cff);
        text(t("action"+i),x+w/2f,y+h/2f,w-8,15,selectedTab?white:0xff173864,true);
    }
 }
 void config(int x,int y){
   status="";
   if(x<NAV){if(y>=65&&y<359)tab=(y-65)/42;return;}
   if(y>=450){if(y<453||y>=492||x<396||x>=704||x>=540&&x<552)return;if(x<540)draft=new Policy();else{long cd=p.cooldown,guard=p.protection;Policy prev=LocalData.copy(p);p.apply(LocalData.copy(draft));if(data.save())status="saved";else{p.apply(prev);p.cooldown=cd;p.protection=guard;status="error";}}return;}
   if(x<LEFT||x>=RIGHT)return;
   if(tab==2&&y<WEIGHTS_TOP){
       int hit=actionTabAt(x,y);
       if(hit>=0)actionIndex=hit;
       return;
   }
   if(y<65||y>=443)return;
   int i=tab==2?1+(y-WEIGHTS_TOP)/27:(y-65)/27,d=x<(FIELD+PLUS)/2?-1:1;
   if(tab==0&&i==0)span=(span+1)%3;
   if(tab==3&&i<7)start(i);
   if(tab==6&&i<5){
      if(i<3){draft=new Policy();for(int a=4;a<10;a++)draft.chance[a]=Math.min(100,draft.chance[a]*(i==2?5:1)/(i==0?2:1));}
      if(i==3){var old=data.custom;data.custom=LocalData.copy(draft);if(data.save())status="saved";else{data.custom=old;status="error";}}
      if(i==4&&data.custom!=null)draft=LocalData.copy(data.custom);return;
   }
   if(tab==2&&i<=7&&x<MINUS){draft.enabled[i-1]^=1;return;}
   if(tab==5&&i==4){draft.systemFont=!draft.systemFont;return;}

   Numeric field=numberAt(i);
   if(field==null)return;
   if(x>=MINUS&&x<FIELD||x>=PLUS)field.set(field.get()+d);
   else{
       editor=field;editRow=i;digits=Integer.toString(field.get());replaceDigits=true;
   }
 }
 void row(int i,String name,String value,boolean edit){
   int y=tab==2?WEIGHTS_TOP+(i-1)*27:65+i*27,cy=y+13;
   boolean action=value.equals("→")||tab==5&&i==4;
   boolean toggle=tab==2&&i>0&&i<=7;
   int service=tab==3?i:toggle?i-1:tab==2&&i>=9&&i<REAL_PERCENT_ROW?i-8:-1;
   float hot=ui.interaction(8+i,ui.inside(LEFT,y,RIGHT-LEFT,27)&&(action||toggle||edit));
   box(LEFT,y,RIGHT-LEFT,27,i%2==0?0xffcfdef1:white);
   box(LEFT,y,RIGHT-LEFT,27,(int)(hot*55)<<24|0x2473df);
   int tx=LEFT+12,end=MINUS-10;
   if(toggle){
       boolean on=draft.enabled[i-1]!=0;
       box(tx,cy-8,16,16,on?blue:0xff647894);
       if(on)check(tx+8,cy,5,white);else box(tx+2,cy-6,12,12,white);
       tx+=26;
   }
   if(service>=0){
       PanelArt.icon(this,service,tx+10,cy,21);tx+=29;
       name=PanelArt.brand(service)+"  ·  "+name;
   }
   if(tab==1&&i<10){
       int weight=0;
       for(int j=0;j<7;j++)weight+=draft.weights[i][j]*draft.enabled[j];
       if(weight==0){end=442;text(t("none"),494,cy,86,14,0xff854300,true);}
   }
   text(name,tx,cy,end-tx,16,0xff10233f,false);
   if(action&&value.equals("→")){arrow(680+hot*4,cy,9,blue);return;}
   if(!edit){text(value,626,cy,146,16,0xff124f9c,true);return;}
   int sign=ui.x<FIELD?567:685;
   if(ui.x>=MINUS&&(ui.x<FIELD||ui.x>=PLUS))c.drawCircle(sign,cy,12,ink.setColor((int)(hot*85)<<24|0x2878df));
   line(561,cy,573,cy,2,blue);line(679,cy,691,cy,2,blue);line(685,cy-6,685,cy+6,2,blue);
   boolean active=i==editRow&&editor!=null;
   boolean invalid=active&&!digits.isEmpty()&&(Integer.parseInt(digits)<editor.min()||Integer.parseInt(digits)>editor.max());
   int edge=invalid?0xffb82626:active?blue:0xff96aec9;
   box(FIELD,y+2,PLUS-FIELD,23,edge);
   box(FIELD+1,y+3,PLUS-FIELD-2,21,active&&replaceDigits?0xffc4deff:white);
   text(active?digits:value,626,cy,68,16,invalid?edge:dark,true);
   if(active&&!replaceDigits&&(!ui.enabled||ui.time%1000<550))box(655,cy-8,1.5f,16,edge);
 }
 void option(int i,String name,int value){row(i,name,Integer.toString(value),true);}
 String ratio(long a,long b){return b==0?"—":String.format(Locale.ROOT,"%.1f%%",a*100.0/b);}
 void dashboard(){
    box(0,0,NAV,500,0xff15243d);
    PanelArt.icon(this,-1,26,32,31);
    text(t("title"),50,32,NAV-58,19,white,false);
    text(t("tab"+tab),LEFT,33,480,24,dark,false);
    for(int i=0;i<7;i++){
        int y=65+i*42;
        float hover=ui.interaction(i,ui.inside(0,y,NAV,42));
        if(tab==i)box(0,y,NAV,42,blue);
        box(0,y,NAV,42,(int)(hover*52)<<24|0xffffff);
        text(t("tab"+i),NAV/2f,y+21,NAV-22,17,white,true);
    }
    switch(tab){
       case 0->{data.midnight();long[] s=span==0?data.session:span==1?data.today:data.history;
           row(0,t("span"+span),"→",false);String[] values={""+s[0],ratio(s[1],s[0]),(s[0]==0?"—":s[2]/s[0]/1000+"s"),s[2]/1000+"s",""+s[3],""+s[4],ratio(s[3]-s[4],s[3]),""+s[5],""+s[6]};
           for(int i=0;i<9;i++)row(i+1,t("metric"+i),values[i],false);}
       case 1->{for(int i=0;i<10;i++)option(i,t("action"+i)+" %",draft.chance[i]);
          for(int i=0;i<3;i++)option(10+i,t("set"+i),draft.settings[i]);}
       case 2->{actionTabs();for(int i=0;i<7;i++)option(i+1,t("service"+i),draft.weights[actionIndex][i]);
          option(8,t("set3"),draft.settings[3]);for(int i=0;i<3;i++)option(i+9,t("extra")+t("service"+(i+1)),draft.extra[i]);option(REAL_PERCENT_ROW,t("realPercent"),draft.realPercent);}
       case 3->{for(int i=0;i<7;i++)row(i,t("service"+i),"→",false);}
       case 4->{for(int i=0;i<6;i++){option(i*2,t("range"+i)+" min",draft.low[i]);option(i*2+1,t("range"+i)+" max",draft.high[i]);}for(int i=4;i<6;i++)option(i+8,t("set"+i),draft.settings[i]);}
       case 5->{for(int i=6;i<10;i++)option(i-6,t("set"+i),draft.settings[i]);row(4,t("font"),draft.systemFont?t("system"):"Noto Sans SC",false);}
       case 6->{for(int i=0;i<5;i++)row(i,t("preset"+i),"→",false);}
    }
    button(23,396,453,144,39,t("reset"),false);
    button(24,552,453,152,39,t(status.isEmpty()?"save":status),true);
 }
}
