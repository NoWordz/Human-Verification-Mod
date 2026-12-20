package com.niuqu.humanverification;
import com.atom.lib.client.render.MinecraftRenderBridge;
import io.github.humbleui.skija.*;
import io.github.humbleui.types.Rect;
import java.util.*;
import net.minecraft.client.resources.language.I18n;
import static com.niuqu.humanverification.VerificationScreen.*;
import static com.niuqu.humanverification.Challenge.*;

final class Panel {
 final VerificationScreen host;
 final VariantPanel variant;
 private final Map<Hit,EntityPreview> previews=new LinkedHashMap<>();
 EntityPreview preview(Hit bounds,EntityPreview.View view,int resolution){
    if(bounds.w()<=0||bounds.h()<=0||bounds.x()<0||bounds.y()<0||bounds.right()>panelWidth()||bounds.bottom()>500)
        throw new IllegalArgumentException("Preview outside card: "+bounds);
    var next=new EntityPreview(view,resolution);
    var old=previews.put(bounds,next);
    if(old!=null)old.close();
    return next;
 }
 PigPreview pigs;
 EntityPreview enderman;
 void clearPreviews(){
    previews.values().forEach(EntityPreview::close);previews.clear();
    if(pigs!=null){pigs.close();pigs=null;}
    if(enderman!=null){enderman.close();enderman=null;}
 }
 Panel(VerificationScreen host){this.host=host;variant=new VariantPanel(this);}
 static final String[] files={null,null,"chelsea.png","coffee.png","rocket.jpg","clock_motion.png","grass.png","gravel.png","brick.png","hubble_deep_field.jpg"};
 final Map<Integer,Image> photos=new HashMap<>();
 static final SceneDeck scenes=new SceneDeck(), trialScenes=new SceneDeck();
 SceneDeck deck(){return host.action<0?trialScenes:scenes;}
 int target;
 final int[] cells=new int[9];
 final Set<Integer> roundHistory=new HashSet<>();
 int fade=-1; long fadeAt; int kind,round,total,selected,required,optional,remaining,rotation,hole,holeY,shift,phase,photo;
 boolean bad,dragging,manual;
 long due,last;
 double anchor;
 float scale=1;
 final PanelMotion ui=new PanelMotion();
 final long[] arrivals=new long[9];
 float previousAngle;
 long turned;
 int panelWidth(){return kind<0?HvTokens.LAYOUT_CONSOLE_WIDTH:HvTokens.LAYOUT_PANEL_WIDTH;}
 int localX(double mx){return (int)Math.floor((mx-host.width/2f)/(scale*visual.scale())+panelWidth()/2);}
 int localY(double my){return (int)Math.floor(((my-host.height/2f)/scale-page.frame.dy())/visual.scale()+250);}
 float angle(long time){return rotation*30f+(previousAngle-rotation*30f)*(1-PanelMotion.ease(time-turned,150));}
 boolean real;
 RotationItems.Item item;
 Image sprite, outgoing;
 float outgoingAngle;
 long slideAt;
 boolean sliding(){return outgoing!=null;}
 void retire(){if(outgoing!=null){outgoing.close();outgoing=null;}}
 void drawItem(Image image,float x,float degrees){
    c.save();c.translate(x,214);c.rotate(degrees);
    float fit=186f/Math.max(image.getWidth(),image.getHeight());
    float w=image.getWidth()*fit,h=image.getHeight()*fit;
    c.drawImageRect(image,Rect.makeXYWH(-w/2,-h/2,w,h));c.restore();
 }
 void carousel(){
    float u=outgoing==null?1:Math.clamp((ui.time-slideAt)/(float)HvTokens.MOTION_DURATION,0,1);
    u=HvShell.Frame.travel(u);
    c.save();c.clipRect(Rect.makeXYWH(10,80,340,268));
    if(u<1)drawItem(outgoing,180-310*u,outgoingAngle);else retire();
    drawItem(sprite,180+310*(1-u),item.correctionDegrees()+(ui.enabled?angle(ui.time):rotation*30));
    c.restore();
 }
 static final RotationItems.Deck playItems=new RotationItems.Deck(),testItems=new RotationItems.Deck();
 void chooseItem(){
    RotationItems.Deck items=host.action<0?testItems:playItems;
    for(var candidate:items.candidates(real,rng)){
        try{
            Image next=candidate.load();
            if(sprite!=null)sprite.close();
            sprite=next;item=candidate;items.accept(item);return;
        }catch(java.io.IOException e){System.getLogger("humanverification").log(System.Logger.Level.WARNING,"Skipping rotation item "+candidate.id(),e);}
    }
    throw new IllegalStateException("No readable rotation items");
 }
 private Practice choice;
 void start(int k){start(k,null);}
 private void start(int k,Practice practice){
    retire();choice=practice;kind=k;rendered=false;
    if(k>0&&k<=5||k==LIGHTS||k==23)real=rng.nextInt(100)<p.realPercent;
    round=1;total=switch(host.action<0?k:Challenge.service(k)){case 1,3,4,5->p.rounds(Challenge.service(k)-1,rng);default->1;};reset();
 }
 PuzzlePanel game;
 void reset(){
    clearPreviews();
    if(kind==37)pigs=new PigPreview();
    if(kind==32)enderman=MemeCard.endermanPreview();
    ui.clear();Arrays.fill(arrivals,0);turned=now()-150;
    fade=-1;selected=required=optional=shift=phase=0;bad=dragging=manual=false;
    last=now();remaining=p.rounds(1,rng);rotation=1+rng.nextInt(11);hole=120+rng.nextInt(139);holeY=105+rng.nextInt(171);if(kind==4)chooseItem();if(kind==5)photo=deck().single(rng,real);
    variant.reset();mail.reset();game=kind>=15?new PuzzlePanel(this,choice):null;
    if(kind==3){
        var split=deck().split(rng,real);photo=split.id();target=split.target();required=split.mask();optional=split.optional();
    }
    boolean signals=kind==LIGHTS&&real&&rng.nextInt(3)==0;
    if(signals){
        target=-1;
        var ids=new ArrayList<>(List.of(-1,-2,-3));
        while(ids.size()<9){int next=deck().signalDistractor(rng);if(!ids.contains(next))ids.add(next);}
        Collections.shuffle(ids,rng);
        for(int i=0;i<9;i++){cells[i]=ids.get(i);if(cells[i]<0)required|=1<<i;}
    }
    if(kind==1||kind==2||kind==LIGHTS&&!signals){
        target=deck().nextTarget(rng,kind==2,remaining,real);
        Arrays.fill(cells,-1);roundHistory.clear();
        int count=kind!=LIGHTS&&rng.nextInt(100)<p.settings[4]?0:1+rng.nextInt(deck().maxMatches(target));
        while(Integer.bitCount(required)<count)required|=1<<rng.nextInt(9);
        for(int i=0;i<9;i++){cells[i]=deck().draw(rng,target,(required&(1<<i))!=0,cells);roundHistory.add(cells[i]);}
    }

    if(kind==6)waitFor(p.rounds(5,rng)*1000);
 }
 void waitFor(int ms){phase=1;due=now()+ms;}
 void update(){
    if(kind<0||legal!=0)return;if(fade>=0&&now()-fadeAt>=300){replace(fade);arrivals[fade]=now();fade=-1;}
    if(phase==0&&p.settings[5]>0&&now()-(game==null?last:game.q.idleSince(last))>=p.settings[5]*1000L){reset();return;}
    if(phase==0||now()<due)return;
    if(phase==3){if(host.action<0)start(-1);else host.finish();return;}
    if(phase==2){reset();return;}
    if(kind==MAIL){phase=0;mail.question();return;}
    if(kind==0&&rng.nextInt(100)<p.settings[0]){int sub=p.pick(p.extra,1,rng);if(sub>0){start(host.action<0?sub:data.draws.draw(sub,rng));return;}}
    if(kind==6&&!manual&&rng.nextInt(100)>=p.settings[3]){manual=true;phase=0;return;}
    result(true);
 }
 void result(boolean ok){host.answer(ok);
    if(ok&&round<total){
        if(kind==4&&mode()==HvShell.Mode.FULL){outgoing=sprite;outgoingAngle=item.correctionDegrees();sprite=null;slideAt=now();}
        round++;reset();return;
    }
    if(!ok&&kind==4)round=1;
    phase=ok?3:2;due=now()+750;
 }
 void submit(){if(outgoing!=null)return;if(legal!=0||phase!=0||fade>=0)return;if(game!=null){game.submit();return;}switch(kind){case WORDS,NUMBERS,COOKIE,COPPER,CAT,TROLL->variant.submit();case 1,3,LIGHTS->result(new GridAnswer(required,optional).accepts(selected));case 2->result(!bad&&required==0);case 4->result(rotation%12==0);}}
 void turn(int d){if(outgoing!=null)return;if(phase==0&&kind==4){last=now();previousAngle=angle(last);turned=last;rotation+=d;}}
 boolean rendered;
 void click(double mx,double my){
    if(!rendered||outgoing!=null)return;
    if(legal!=0){if(new Hit(14,430,86,48).has(localX(mx),localY(my)))back();return;}
    if(phase!=0||fade>=0)return;
    last=now();int x=localX(mx),y=localY(my);
    if(kind<0){finishNumber(true);y=page.hitY(x,y);}
    if(x<0||x>=panelWidth()||y<0||y>=500)return;
    if(kind<0){if(trust.active())trust.click(x,y);else config(x,y);return;}
    if(smallCard()){
        legal=Hit.link(x,y);
        if(legal!=0){readAt=now();return;}
        if(Hit.CHECK.has(x,y))waitFor(kind==6?p.rounds(5,rng)*1000:650);
        return;
    }
    if(kind==MAIL){mail.click(x,y);return;}
    if(game!=null){game.click(x,y);return;}
    if(kind>=WORDS){variant.click(x,y);return;}
    if(Hit.SEND.has(x,y)){submit();return;}
    if(kind==4&&Hit.turn(x,y)!=0)turn(Hit.turn(x,y));
    if(kind==5&&Hit.HANDLE.has(x,y)){dragging=true;anchor=mx;}
    if(kind<1||kind>3&&kind!=LIGHTS||x<18||x>=342||y<101||y>=425)return;
    int n=kind==3?4:3,i=(y-101)/(324/n)*n+(x-18)/(324/n),bit=1<<i;
    if(kind!=2){selected^=bit;return;}
    fade=i;fadeAt=now();
 }
 void replace(int i){int bit=1<<i;bad|=(required&bit)==0;selected|=bit;
    if(remaining>0&&(required&bit)!=0){cells[i]=deck().draw(rng,target,true,cells,roundHistory);remaining--;roundHistory.add(cells[i]);}
    else{cells[i]=deck().draw(rng,target,false,cells,roundHistory);roundHistory.add(cells[i]);required&=~bit;}
 }
 void drag(double x,double y,boolean release){
    if(!rendered||outgoing!=null)return;
    if(game!=null){if(phase==0)game.drag(localX(x),localY(y),release);return;}
    if(kind>=WORDS){variant.drag(localX(x),localY(y),release);return;}
    if(!dragging)return;last=now();shift=Math.clamp((int)((x-anchor)/(scale*visual.scale())),0,258);if(release){dragging=false;result(Math.abs(shift-hole)<=5);}}

 Canvas c; Paint ink,ambient,contact,primary; com.atom.lib.RuntimeHandle runtime; com.atom.lib.font.FontRegistry fonts; Typeface system; Font font,os;
 void initFont(){
    runtime=com.atom.lib.AtomLibRuntime.open("humanverification");
    fonts=new com.atom.lib.font.FontRegistry(runtime);
    fonts.registerDefaults();
    font=fonts.openFont(com.atom.lib.font.FontRegistry.DEFAULT_REGULAR,HvTokens.TYPE_SIZE,"验");
    system=FontMgr.getDefault().matchFamilyStyleCharacter(null,FontStyle.NORMAL,new String[]{"zh"},'验');
    if(system!=null)os=new Font(system,16);
    ink=new Paint().setAntiAlias(true);
    ambient=shadow(10,36);contact=shadow(4.4f,64);
    try(var gradient=Shader.makeLinearGradient(0,0,0,1,new int[]{HvTokens.MATERIAL_TOP,HvTokens.MATERIAL_BOTTOM})){
       primary=new Paint().setShader(gradient);
    }
 }
 void line(float x,float y,float X,float Y,float w,int color){c.drawLine(x,y,X,Y,ink.setColor(color).setStrokeWidth(w));}
 void check(float x,float y,float r,int color){line(x-r,y,x-r*.24f,y+r*.7f,r*.32f,color);line(x-r*.35f,y+r*.7f,x+r,y-r*.75f,r*.32f,color);}
 void arrow(float x,float y,float r,int color){line(x-r,y,x+r,y,2,color);line(x+r,y,x+r*.25f,y-7,2,color);line(x+r,y,x+r*.25f,y+7,2,color);}
 static final int blue=HvTokens.COLOR_ACCENT,dark=HvTokens.COLOR_TEXT,white=HvTokens.COLOR_SURFACE,grey=HvTokens.COLOR_MUTED;
 Image img(int id){return photos.computeIfAbsent(id,i->{try(var stream=Panel.class.getResourceAsStream("/assets/humanverification/photos/"+(i<0?"signals/"+(-i-1)+".jpg":i<10?files[i]:SceneDeck.scene(i).file()))){return Image.makeDeferredFromEncodedBytes(Objects.requireNonNull(stream,"photo "+i).readAllBytes());}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}});}
 void box(float x,float y,float w,float h,int color){c.drawRect(Rect.makeXYWH(x,y,w,h),ink.setColor(color));}
 Paint shadow(float sigma,int alpha){
    try(var filter=MaskFilter.makeBlur(FilterBlurMode.NORMAL,sigma)){
        return new Paint().setColor(alpha<<24).setMaskFilter(filter);
    }
 }
 final PageMotion page=new PageMotion(this);
 void nav(int i,int y,int h,boolean active,String title){
    page.begin(HvShell.Group.NAV,i,0,y,NAV,h);
    float hover=ui.interaction(i,ui.inside(0,y,NAV,h));
    if(active)box(0,y,NAV,h,HvTokens.TAB_ACTIVE);
    box(0,y,NAV,h,(int)(hover*52)<<24|0xffffff);
    caption(title,0,y,NAV,h,17,white,true);
    page.end();
 }
 void listRow(int i,int x,int y,int w,int h){
    page.begin(HvShell.Group.CONTENT,i,x,y,w,h);
    box(x,y,w,h,i%2==0?0xffcfdef1:white);
 }
 void button(int id,int x,int y,int w,int h,String title,boolean primaryAction){
    page.begin(y>=430?HvShell.Group.FOOTER:HvShell.Group.CONTROLS,x/120+y/80,x,y,w,h);
    try{buttonBody(id,x,y,w,h,title,primaryAction);}finally{page.end();}
 }
 void button(int id,Hit hit,String title,boolean primaryAction){
    button(id,hit.x(),hit.y(),hit.w(),hit.h(),title,primaryAction);
 }
 void buttonBody(int id,int x,int y,int w,int h,String title,boolean primaryAction){
    float active=ui.interaction(id,phase==0&&fade<0&&ui.inside(x,y,w,h));
    if(primaryAction){
        c.save();c.translate(x,y);c.scale(w,h);c.drawRect(Rect.makeXYWH(0,0,1,1),primary);c.restore();
        box(x,y,w,h,(int)(active*86)<<24|0x002050);
        if(visual.highlight()&&active>0){
            float center=Math.clamp(ui.x,x+10,x+w-10);
            line(center-10,y+1,center+10,y+1,2,(int)(active*115)<<24|0xffffff);
        }
    }else{
        box(x,y,w,h,HvTokens.BUTTON_HOVER);box(x,y,w,h,(int)(active*54)<<24|0x2475cf);
    }
    if(!title.isEmpty())caption(title,x,y,w,h,kind<0?16:h>40?20:17,primaryAction?white:dark,true);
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
 private Layout layout(String s,float size){
    var key=new TextKey(s,size,kind<0?draft.systemFont:p.systemFont);
    var layout=layouts.get(key);
    if(layout==null){if(layouts.size()>=512)layouts.clear();layout=measure(key);layouts.put(key,layout);}
    return layout;
 }
 private record Region(List<String> copy,int w,int h,int size,int gap,int leading,boolean system){}
 private final Map<Region,TextFlow.Block> blocks=new HashMap<>();
 void prose(int x,int top,int width,int bottom,int size,int color,boolean center,String... copy){
    flow(x,top,width,bottom,size,color,center,HvTokens.TYPE_LINE,copy);
 }
 void flow(int x,int top,int width,int bottom,int size,int color,boolean center,int leading,String... copy){
    region(x,top,width,bottom,size,color,center,center,leading,copy);
 }
 void caption(String label,int x,int y,int w,int h,int size,int color,boolean center){
    int inset=HvTokens.LAYOUT_CONTROL_INSET;
    region(x+inset,y+1,w-2*inset,y+h-1,size,color,center,true,HvTokens.TYPE_COMPACT_LINE,label);
 }
 void taskTitle(String text){
    region(24,47,312,95-HvTokens.LAYOUT_GAP,19,dark,false,true,HvTokens.TYPE_COMPACT_LINE,text);
 }
 void gridTitle(String prompt,String target){
    box(12,10,336,84,blue);
    region(26,13,308,39,17,white,false,true,HvTokens.TYPE_COMPACT_LINE,prompt);
    region(26,39+HvTokens.LAYOUT_CONTROL_GAP,308,91,23,white,false,true,HvTokens.TYPE_COMPACT_LINE,target);
 }
 void region(int x,int top,int width,int bottom,int size,int color,boolean center,boolean middle,int leading,String... copy){
    int gap=HvTokens.LAYOUT_GAP;
    var key=new Region(List.of(copy),width,bottom-top,size,gap,leading,kind<0?draft.systemFont:p.systemFont);
    var block=blocks.get(key);
    if(block==null){
        block=TextFlow.fit(key.copy,width,key.h,size,gap,leading,(s,pt)->{
            if(s.isEmpty())return 0;
            var l=layout(s,pt);return l.right-l.left;
        });
        if(blocks.size()>=128)blocks.clear();
        blocks.put(key,block);
    }
    float origin=middle?top+(bottom-top-block.height())/2:top;
    for(var line:block.lines())text(line.text(),center?x+width/2f:x,origin+line.center(),width,block.size(),color,center);
 }
 void text(String s,float x,float cy,float width,float size,int color,boolean center){
    if(s.isEmpty())return;
    var layout=layout(s,size);
    float fit=Math.min(1,width/Math.max(1,layout.right-layout.left));
    if(!page.inside && page.frame.progress()<1 && visual.full()){
        var group=cy<60?HvShell.Group.TITLE:cy>=430?HvShell.Group.FOOTER:
            kind<0&&x<NAV?HvShell.Group.NAV:size<=17?HvShell.Group.CONTROLS:HvShell.Group.CONTENT;
        float show=page.frame.group(group);
        if(show<=0)return;
        color=(color&0xffffff)|((int)((color>>>24)*show)<<24);
        fit*=page.frame.groupScale(group);
    }
    c.save();try{
        c.translate(x,cy);c.scale(fit,fit);c.translate(center?-(layout.left+layout.right)/2:-layout.left,-layout.middle);
        for(var run:layout.runs){run.face.setSize(size);c.drawString(run.value,run.advance,0,run.face,ink.setColor(color));}
    }finally{c.restore();}
 }
 String t(String key){return I18n.get("screen.humanverification."+key);}
 void draw(int width,int height,double mx,double my,boolean held){
    if(width<=0||height<=0)return;
    scale=Math.min(Math.min(width/(panelWidth()+10f),height/514f),height/665f*(kind<0?draft:p).settings[6]/100f);
    ui.time=now();
    Policy look=kind<0?draft:p;
    visual=shell.frame(ui.time,mode());
    page.update();
    ui.x=localX(mx);ui.y=localY(my);ui.held=held;
    shell.protect(look.performanceGuard);
    ui.enabled=visual.mode()!=HvShell.Mode.OFF;
    long began=System.nanoTime();
    if(legal==0)for(var preview:previews.values())preview.prepare();
    if(enderman!=null){
        boolean ready=enderman.ready();
        enderman.prepare();
        if(!ready||!enderman.ready())last=ui.time;
    }
    if(pigs!=null){
        boolean ready=pigs.ready();
        pigs.prepare();
        if(!ready||!pigs.ready())last=ui.time;
    }
    if(look.settings[7]>0)blur.draw(visual,host.world!=null&&host.isPauseScreen()?0:HvKawase.DYNAMIC,look.settings[7]);
    MinecraftRenderBridge.get().drawFrame((canvas,frame)->{
       c=canvas;c.save();try{
        if(font==null)initFont();
        c.scale(frame.surface().getWidth()/(float)width,frame.surface().getHeight()/(float)height);
        box(0,0,width,height,((int)(look.settings[8]*2.55f*visual.alpha()))<<24);
        page.paint(width/2f,height/2f);
       }finally{c.restore();c=null;}
    });
    rendered=true;
    int pixels=net.minecraft.client.Minecraft.getInstance().getWindow().getWidth()*net.minecraft.client.Minecraft.getInstance().getWindow().getHeight();
    shell.sample((System.nanoTime()-began)/1e6,pixels<=1280*720?1:pixels<=1920*1080?1.5:pixels<=2560*1440?2.5:4);
 }
 final HvShell shell=new HvShell();
 final HvKawase blur=new HvKawase();
 HvShell.Frame visual;
 HvShell.Mode mode(){return switch((kind<0?draft:p).settings[9]){case 0->HvShell.Mode.OFF;case 2->HvShell.Mode.REDUCED;default->HvShell.Mode.FULL;};}
 // Original pixel coordinates in photos/signals/SOURCES.txt.
 Rect signalCrop(int id,Image image){
    int w=image.getWidth(),h=image.getHeight(),s=Math.min(w,h);
    return switch(id){
       case -1 -> Rect.makeXYWH(100,25,1250,1250);
       case -2 -> Rect.makeXYWH(0,176,951,951);
       case -3 -> Rect.makeXYWH(0,50,849,849);
       default -> Rect.makeXYWH((w-s)/2f,(h-s)/2f,s,s);
    };
 }
 final TrustPanel trust=new TrustPanel(this);
 final Suspension mail=new Suspension(this);
 boolean smallCard(){return kind==0||kind==6||kind==MAIL&&mail.initial();}
 void link(Hit hit,int index){
    float hot=ui.interaction(index,phase==0&&hit.has(ui.x,ui.y));
    text(t("legal"+index+"0"),hit.x()+27,278,52,13,hot>.05f?blue:grey,true);
    if(hot>0)line(hit.x()+27-24*hot,287,hit.x()+27+24*hot,287,1,blue);
 }
 void paint(){
    paintCard();
    if(legal==0&&phase==0)for(var entry:previews.entrySet())entry.getValue().draw(this,entry.getKey());
 }
 private void paintCard(){
    boolean small=legal==0&&(smallCard());
    int top=small?205:kind==TROLL?166:0,h=small?90:kind==TROLL?174:500;
    c.drawRect(Rect.makeXYWH(0,top+4,panelWidth(),h),ambient);
    c.drawRect(Rect.makeXYWH(0,top+2.6f,panelWidth(),h),contact);
    box(0,top,panelWidth(),h,small||kind==TROLL?0xfffafafa:white);
    if(kind<0){if(trust.active())trust.draw();else dashboard();PanelArt.rim(this,top,h);return;}
    PanelArt.rim(this,top,h);
    if(legal!=0){
        // Legal pages use one document hierarchy: title, metadata, then body.
        text(t("legal"+legal+"0"),16,42,328,20,dark,false);
        prose(16,70,328,430-HvTokens.LAYOUT_GAP,16,dark,false,
            t("legal"+legal+1),t("legal"+legal+2),t("legal"+legal+3),t("legal"+legal+4));
        button(18,14,430,86,48,"",false);arrow(30,454,-9,blue);text("Esc",50,454,80,17,blue,false);return;
    }
    if(small){
        if(phase==1){double a=ui.enabled?ui.time*.009:0;for(int i=0;i<10;i++,a+=.5)c.drawCircle(36+(float)Math.cos(a)*14,250+(float)Math.sin(a)*14,3,ink.setColor(blue).setAlpha(45+20*i));}
        else if(phase==3)check(36,250,14*ui.tween(112,true,170),0xff189556);
        else{float hot=ui.interaction(0,phase==0&&Hit.CHECK.has(ui.x,ui.y));box(20,234,32,32,0xffbfc3c7);box(20,234,32,32,(int)(hot*255)<<24|0x1268d4);box(23,237,26,26,white);}
        int start=Hit.CHECK.right()+HvTokens.LAYOUT_GAP;
        region(start,222,Hit.PRIVACY.x()-start-HvTokens.LAYOUT_GAP,278,18,dark,false,true,HvTokens.TYPE_COMPACT_LINE,
            t(phase==3?"success":phase==1?"checking":kind==0?"robot":"human"));
        PanelArt.icon(this,kind==MAIL?6:kind,299,227,32);
        text(PanelArt.brand(kind==MAIL?6:kind),299,254,112,14,grey,true);
        link(Hit.PRIVACY,1);link(Hit.TERMS,2);
        text("·",290,278,10,14,grey,true);return;
    }
    if(kind==TROLL)variant.trap();
    else if(kind==MAIL)mail.draw();
    else if(game!=null)game.draw();
    else if(kind>=WORDS)variant.draw();
    else if(kind<=3||kind==LIGHTS){
        gridTitle(t(kind==2?"replace":"select"),t(target==-1?"signals":kind==3&&(target==40||target==41)?"split"+target:"target"+target));
        int n=kind==3?4:3,d=324/n;
        if(n==4)c.drawImageRect(img(photo),Rect.makeXYWH(18,101,324,324));
        for(int i=0;i<n*n;i++){
           int x=18+i%n*d,y=101+i/n*d;boolean on=kind!=2&&(selected&(1<<i))!=0;
           float hot=ui.interaction(i,phase==0&&fade<0&&ui.inside(x,y,d,d));
           float pick=ui.tween(96+i,on,155);
           if(n==3){
              float m=1+9*pick;
              Rect dest=Rect.makeXYWH(x+m,y+m,d-2*m,d-2*m);
              Image src=img(cells[i]);
              if(cells[i]<0)c.drawImageRect(src,signalCrop(cells[i],src),dest);
              else c.drawImageRect(src,dest);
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
        text(PanelArt.brand(kind),64,30,272,19,0xff49399c,false);taskTitle(t("upright"));
        carousel();
        for(int i=0;i<2;i++){
            Hit r=i==0?Hit.LEFT:Hit.RIGHT;
            float hot=ui.interaction(i,phase==0&&r.has(ui.x,ui.y));
            box(r.x(),r.y(),r.w(),r.h(),0xffedf2fe);box(r.x(),r.y(),r.w(),r.h(),(int)(hot*86)<<24|0x2878df);
            arrow(r.x()+r.w()/2f+(i==0?-3:3)*hot,r.midY(),i==0?-12:12,dark);
        }
        text(round+" / "+total,26,460.5f,180,18,dark,false);
    }else{
        PanelArt.icon(this,kind,39,30,30);
        text(PanelArt.brand(kind),64,30,272,19,0xff007d75,false);taskTitle(t("drag"));
        c.drawImageRect(img(photo),Rect.makeXYWH(24,95,312,234));
        int y=holeY;box(24+hole,y,44,44,0xaa000000);
        c.drawRect(Rect.makeXYWH(24+shift,y+3,44,44),contact);box(23+shift,y-1,46,46,white);
        c.save();c.clipRect(Rect.makeXYWH(24+shift,y,44,44));c.drawImageRect(img(photo),Rect.makeXYWH(24+shift-hole,95,312,234));c.restore();
        box(24,350,312,54,0xffe9eff6);box(24,350,shift,54,0xffb9defc);button(0,24+shift,350,54,54,"",true);if(dragging)box(24+shift,350,54,54,0x33002f69);arrow(51+shift,377,11,white);
    }
    if(kind!=5&&kind!=TROLL&&kind!=MAIL)button(20,Hit.SEND,t((kind<=3||kind==LIGHTS)&&selected==0?"skip":"verify"),true);
    if(phase>=2){
        float enter=ui.enabled?PanelMotion.ease(ui.time-due+750,175):1;
        float offset=phase==3?0:(float)Math.sin(enter*10)*8*(1-enter);
        box(0,250-33*enter,360,66*enter,phase==3?0xff178553:0xffbb352a);
        if(enter>.4f){
            c.save();c.translate(offset,0);c.clipRect(Rect.makeXYWH(0,250-33*enter,360,66*enter));
            region(15,220,330,280,20,white,true,true,HvTokens.TYPE_COMPACT_LINE,t(phase==3?(kind==TROLL?"counterWin":kind==MAIL&&mail.appealed()?"restored":"success"):"retry"));
            c.restore();
        }
    }
 }
 void close(){page.close();clearPreviews();retire();blur.close();variant.close();if(sprite!=null){sprite.close();sprite=null;}layouts.clear();blocks.clear();photos.values().forEach(Image::close);photos.clear();if(font!=null){font.close();font=null;if(os!=null){os.close();os=null;}if(system!=null)system.close();ink.close();ambient.close();contact.close();primary.close();fonts.close();runtime.close();}}
 int tab,actionIndex,span,legal;long readAt;String status="";
 Policy draft=LocalData.copy(p);
 boolean back(){
   if(trust.back())return true;
   if(legal!=0){long elapsed=now()-readAt;last+=elapsed;due+=elapsed;legal=0;return true;}
   if(host.action<0&&kind>=0){start(-1);return true;}return false;
 }
 static final int NAV=184,LEFT=ConsoleLayout.LEFT,RIGHT=ConsoleLayout.RIGHT,MINUS=548,FIELD=586,PLUS=666;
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
 int brand;
 static final Practice[][] PRACTICE=new Practice[TrustBook.BRANDS.length][];
 static {
    for(int i=0;i<PRACTICE.length;i++)PRACTICE[i]=Practice.entries(i).toArray(Practice[]::new);
 }
 Hit practiceCell(int slot){
    return ConsoleLayout.practice(slot,PRACTICE[brand].length);
 }
 void practice(){
    actionTabs();
    Practice[] kinds=PRACTICE[brand];
    for(int i=0;i<kinds.length;i++){
        Hit r=practiceCell(i);
        listRow(i,r.x(),r.y(),r.w(),r.h());
        // Reserve 23 for Restore; practice tabs start at 38.
        float hot=ui.interaction(i<15?8+i:9+i,r.has(ui.x,ui.y));
        box(r.x(),r.y(),r.w(),r.h(),(int)(hot*55)<<24|0x2473df);
        PanelArt.icon(this,TrustBook.BRANDS[brand],r.x()+18,r.y()+r.h()/2,21);
        int start=r.x()+29+HvTokens.LAYOUT_GAP,arrowX=r.right()-23;
        region(start,r.y(),arrowX-8-HvTokens.LAYOUT_GAP-start,r.bottom(),16,dark,false,true,HvTokens.TYPE_COMPACT_LINE,t(kinds[i].label()));
        arrow(arrowX+hot*4,r.midY(),8,blue);
        page.end();
    }
 }
 void actionTabs(){
    for(int i=0;i<(tab==3?4:10);i++){
        Hit bounds=ConsoleLayout.tab(tab==3,i);
        int x=bounds.x(),y=bounds.y(),w=bounds.w(),h=bounds.h();
        page.begin(HvShell.Group.NAV,i,x,y,w,h);
        float hot=ui.interaction((tab==3?38:24)+i,ui.inside(x,y,w,h));
        boolean selectedTab=(tab==3?brand:actionIndex)==i;
        box(x,y,w,h,selectedTab?0xff1864cf:0xffe3ecf9);
        box(x,y,w,h,(int)(hot*86)<<24|0x398cff);
        caption(tab==3?PanelArt.brand(TrustBook.BRANDS[i]):t("action"+i),x,y,w,h,15,selectedTab?white:0xff173864,true);page.end();
    }
 }
 void config(int x,int y){
   status="";
   if(uiTrust.has(x,y)){ui.clear();trust.open();return;}
   if(x<NAV){for(int i=0;i<7;i++)if(ConsoleLayout.navigation(i).has(x,y)){tab=i;ui.clear();break;}return;}
   if(y>=ConsoleLayout.BOTTOM){if(Hit.RESTORE.has(x,y))draft=new Policy();else if(Hit.SAVE.has(x,y)){long cd=p.cooldown,guard=p.protection;Policy prev=LocalData.copy(p);p.apply(LocalData.copy(draft));if(data.save())status="saved";else{p.apply(prev);p.cooldown=cd;p.protection=guard;status="error";}}return;}
   if(x<LEFT||x>=RIGHT)return;
   if(tab==2&&y<ConsoleLayout.WEIGHTS_TOP){
       int hit=ConsoleLayout.tabAt(false,x,y);
       if(hit>=0)actionIndex=hit;
       return;
   }
   if(tab==3){
       int hit=ConsoleLayout.tabAt(true,x,y);
       if(hit>=0){brand=hit;return;}
       for(int i=0;i<PRACTICE[brand].length;i++)if(practiceCell(i).has(x,y)){
           Practice entry=PRACTICE[brand][i];start(entry.kind(),entry);break;
       }
       return;
   }
   int i=ConsoleLayout.rowAt(tab==2,y),d=x<(FIELD+PLUS)/2?-1:1;
   if(i<0)return;
   if(tab==0&&i==0)span=(span+1)%3;

   if(tab==6&&i<5){
      if(i<3){draft=new Policy();for(int a=4;a<10;a++)draft.chance[a]=Math.min(100,draft.chance[a]*(i==2?5:1)/(i==0?2:1));}
      if(i==3){var old=data.custom;data.custom=LocalData.copy(draft);if(data.save())status="saved";else{data.custom=old;status="error";}}
      if(i==4&&data.custom!=null)draft=LocalData.copy(data.custom);return;
   }
   if(tab==2&&i<=7&&x<MINUS){draft.enabled[i-1]^=1;return;}
   if(tab==5&&i==3){draft.settings[9]=(draft.settings[9]+1)%3;return;}
   if(tab==5&&i==5){draft.performanceGuard=!draft.performanceGuard;return;}
   if(tab==5&&i==4){draft.systemFont=!draft.systemFont;return;}

   Numeric field=numberAt(i);
   if(field==null)return;
   if(x>=MINUS&&x<FIELD||x>=PLUS)field.set(field.get()+d);
   else{
       editor=field;editRow=i;digits=Integer.toString(field.get());replaceDigits=true;
   }
 }
 void row(int i,String name,String value,boolean edit){
   Hit bounds=ConsoleLayout.row(tab==2,i);
   listRow(i,bounds.x(),bounds.y(),bounds.w(),bounds.h());
   try{rowBody(i,name,value,edit,bounds);}finally{page.end();}
 }
 void rowBody(int i,String name,String value,boolean edit,Hit bounds){
   int pitch=bounds.h(),y=bounds.y(),cy=bounds.midY();
   boolean action=value.equals("→")||tab==5&&i>=3&&i<=5;
   boolean toggle=tab==2&&i>0&&i<=7;
   int service=toggle?i-1:tab==2&&i>=9&&i<REAL_PERCENT_ROW?i-8:-1;
   float hot=ui.interaction(8+i,ui.inside(LEFT,y,RIGHT-LEFT,pitch)&&(action||toggle&&ui.x<MINUS));

   box(LEFT,y,RIGHT-LEFT,pitch,(int)(hot*55)<<24|0x2473df);
   int tx=LEFT+12,end=MINUS-HvTokens.LAYOUT_GAP;
   if(toggle){
       boolean on=draft.enabled[i-1]!=0;
       box(tx,cy-8,16,16,on?blue:0xff647894);
       if(on)check(tx+8,cy,5,white);else box(tx+2,cy-6,12,12,white);
       tx+=16+HvTokens.LAYOUT_GAP;
   }
   if(service>=0){
       PanelArt.icon(this,service,tx+10,cy,21);tx+=21+HvTokens.LAYOUT_GAP;
       name=PanelArt.brand(service)+"  ·  "+name;
   }
   if(tab==1&&i<10){
       int weight=0;
       for(int j=0;j<7;j++)weight+=draft.weights[i][j]*draft.enabled[j];
       if(weight==0){end=442;text(t("none"),494,cy,86,14,0xff854300,true);}
   }
   region(tx,y,end-tx,bounds.bottom(),16,0xff10233f,false,true,HvTokens.TYPE_COMPACT_LINE,name);
   if(action&&value.equals("→")){arrow(680+hot*4,cy,9,blue);return;}
   if(!edit){caption(value,MINUS,y,RIGHT-MINUS,pitch,16,0xff124f9c,true);return;}
   int sign=ui.x<FIELD?567:685;
   if(ui.inside(MINUS,y,RIGHT-MINUS,pitch)&&(ui.x<FIELD||ui.x>=PLUS))c.drawCircle(sign,cy,12,ink.setColor(0x352878df));
   line(561,cy,573,cy,2,blue);line(679,cy,691,cy,2,blue);line(685,cy-6,685,cy+6,2,blue);
   boolean active=i==editRow&&editor!=null;
   boolean invalid=active&&!digits.isEmpty()&&(Integer.parseInt(digits)<editor.min()||Integer.parseInt(digits)>editor.max());
   int edge=invalid?0xffb82626:active||ui.inside(FIELD,y,PLUS-FIELD,pitch)?HvTokens.NUMBER_FOCUS:0xff96aec9;
   box(FIELD,y+2,PLUS-FIELD,23,edge);
   box(FIELD+1,y+3,PLUS-FIELD-2,21,active&&replaceDigits?0xffc4deff:white);
   text(active?digits:value,626,cy,68,16,invalid?edge:dark,true);
   if(active&&!replaceDigits&&(!ui.enabled||ui.time%1000<550))box(655,cy-8,1.5f,16,edge);
 }
 void option(int i,String name,int value){row(i,name,Integer.toString(value),true);}
 String ratio(long a,long b){return b==0?"—":String.format(Locale.ROOT,"%.1f%%",a*100.0/b);}
 private static final Hit uiTrust=new Hit(14,437,156,43);
 void dashboard(){
    box(0,0,NAV,500,0xff15243d);
    PanelArt.icon(this,-1,26,32,31);
    caption(t("title"),44,5,NAV-44,54,18,white,false);
    page.begin(HvShell.Group.TITLE,0,LEFT,18,480,32);
    text(t("tab"+tab),LEFT,33,480,24,dark,false);
    page.end();
    for(int i=0;i<7;i++){
        Hit rect=ConsoleLayout.navigation(i);
        nav(i,rect.y(),rect.h(),tab==i,t("tab"+i));
    }
    switch(tab){
       case 0->{data.midnight();long[] s=span==0?data.session:span==1?data.today:data.history;
           row(0,t("span"+span),"→",false);String[] values={""+s[0],ratio(s[1],s[0]),(s[0]==0?"—":s[2]/s[0]/1000+"s"),s[2]/1000+"s",""+s[3],""+s[4],ratio(s[3]-s[4],s[3]),""+s[5],""+s[6]};
           for(int i=0;i<9;i++)row(i+1,t("metric"+i),values[i],false);}
       case 1->{for(int i=0;i<10;i++)option(i,t("action"+i)+" %",draft.chance[i]);
          for(int i=0;i<3;i++)option(10+i,t("set"+i),draft.settings[i]);}
       case 2->{actionTabs();for(int i=0;i<7;i++)option(i+1,t("service"+i),draft.weights[actionIndex][i]);
          option(8,t("set3"),draft.settings[3]);for(int i=0;i<3;i++)option(i+9,t("extra")+t("service"+(i+1)),draft.extra[i]);option(REAL_PERCENT_ROW,t("realPercent"),draft.realPercent);}
       case 3->practice();
       case 4->{for(int i=0;i<6;i++){option(i*2,t("range"+i)+" min",draft.low[i]);option(i*2+1,t("range"+i)+" max",draft.high[i]);}for(int i=4;i<6;i++)option(i+8,t("set"+i),draft.settings[i]);}
       case 5->{for(int i=6;i<9;i++)option(i-6,t("set"+i),draft.settings[i]);row(3,t("set9"),t("motion"+draft.settings[9]),false);row(5,t("protect"),t(draft.performanceGuard?"on":"off"),false);row(4,t("font"),draft.systemFont?t("system"):"Noto Sans SC",false);}
       case 6->{for(int i=0;i<5;i++)row(i,t("preset"+i),"→",false);}
    }
    button(37,uiTrust,t("trust"),true);
    button(23,Hit.RESTORE,t("reset"),false);
    button(36,Hit.SAVE,t(status.isEmpty()?"save":status),true);
 }
}
