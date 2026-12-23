package com.niuqu.humanverification;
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
 SheepPreview sheep;
 EntityPreview enderman;
 void clearPreviews(){
    previews.values().forEach(EntityPreview::close);previews.clear();
    if(sheep!=null){sheep.close();sheep=null;}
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
 Welcome.Notice welcome;
 int panelWidth(){return kind<0&&welcome==null?HvTokens.LAYOUT_CONSOLE_WIDTH:HvTokens.LAYOUT_PANEL_WIDTH;}
 int localX(double mx){return (int)Math.floor((mx-host.width/2f)/(scale*visual.scale())+panelWidth()/2);}
 int localY(double my){return (int)Math.floor(((my-host.height/2f)/scale-page.frame.dy())/visual.scale()+250);}
 float angle(long time){return rotation*30f+(previousAngle-rotation*30f)*(1-PanelMotion.ease(time-turned,150));}
 boolean real;
 RotationItems.Item item;
 Image sprite, outgoing;
 float outgoingAngle;
 long slideAt;
 boolean sliding(){return outgoing!=null||page.sliding();}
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
    retire();page.endRound();choice=practice;kind=k;rendered=false;
    variant.beginVerification();
    real=(k>0&&k<=5||k==LIGHTS)&&rng.nextInt(100)<p.realPercent;
    round=1;total=switch(host.action<0||k>=38?k:Challenge.service(k)){case 1,3,4,5->p.rounds(Challenge.service(k)-1,rng);default->1;};reset();
 }
 PuzzlePanel game;
 void reset(){
    clearPreviews();
    if(kind==50)sheep=new SheepPreview();
    if(kind==37)pigs=new PigPreview();
    if(kind==32)enderman=MemeCard.endermanPreview();
    ui.clear();Arrays.fill(arrivals,0);turned=now()-150;
    fade=-1;selected=required=optional=shift=phase=0;bad=dragging=manual=false;
    last=now();remaining=p.rounds(1,rng);rotation=1+rng.nextInt(11);hole=120+rng.nextInt(139);holeY=10+rng.nextInt(171);if(kind==4)chooseItem();if(kind==5)photo=deck().single(rng,real);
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
    if(!host.deliveredMail&&phase==0&&p.settings[5]>0&&now()-(game==null?last:game.q.idleSince(last))>=p.settings[5]*1000L){reset();return;}
    if(phase==0||now()<due)return;
    if(phase==3){if(host.action<0)start(-1);else host.finish();return;}
    if(phase==2){reset();return;}
    if(kind==MAIL){phase=0;mail.question();return;}
    if(kind==0&&rng.nextInt(100)<p.settings[0]){int sub=p.pick(p.extra,1,rng);if(sub>0){start(sub);return;}}
    if(kind==6&&!manual&&rng.nextInt(100)>=p.settings[3]){manual=true;phase=0;return;}
    result(true);
 }
 void result(boolean ok){host.answer(ok);
    if(ok&&round<total){
        if(mode()==HvShell.Mode.FULL){
            if(kind==4){outgoing=sprite;outgoingAngle=item.correctionDegrees();sprite=null;}
            else page.nextRound();
            slideAt=now();
        }
        round++;
        if(kind==1||kind==2)real=rng.nextInt(100)<p.realPercent;
        reset();return;
    }
    if(!ok&&kind==4)round=1;
    phase=ok?3:2;due=now()+750;
 }
 void submit(){if(sliding())return;if(legal!=0||phase!=0||fade>=0)return;if(game!=null){game.submit();return;}switch(kind){case WORDS,NUMBERS,COOKIE,COPPER,CAT,TROLL->variant.submit();case 1,3,LIGHTS->result(new GridAnswer(required,optional).accepts(selected));case 2->result(!bad&&required==0);case 4->result(rotation%12==0);}}
 private final RowScroll[] lists=Arrays.stream(Panel.PRACTICE).map(entries->new RowScroll(RIGHT,ConsoleLayout.PRACTICE_TOP,
     ConsoleLayout.LIST_HEIGHT,Math.ceilDiv(entries.length,2),ConsoleLayout.VISIBLE)).toArray(RowScroll[]::new);
 private boolean testing(){return kind<0&&tab==3&&!confirm&&welcome==null&&legal==0&&!trust.active();}
 void turn(int d){if(testing()){lists[brand].wheel(d,now(),ui.enabled);return;}if(trust.active()){trust.wheel(d);return;}if(sliding())return;if(phase==0&&kind==4){last=now();previousAngle=angle(last);turned=last;rotation+=d;}}
 boolean rendered;
 void click(double mx,double my){
    if(!rendered||sliding()||Math.round(255*page.frame.alpha())==0)return;
    if(legal!=0){if(new Hit(14,430,86,48).has(page.hitX(localX(mx),localY(my)),page.hitY(localX(mx),localY(my))))back();return;}
    if(phase!=0||fade>=0)return;
    int x=localX(mx),y=localY(my);
    int rawX=x;x=page.hitX(x,y);y=page.hitY(rawX,y);
    if(x<0||x>=panelWidth()||y<0||y>=500)return;
    last=now();
    if(kind<0)finishNumber(true);
    if(welcome!=null){if(Welcome.OK.has(x,y))host.onClose();return;}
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
    if(!rendered||sliding())return;
    int px=localX(x),py=localY(y);
    int hitX=page.hitX(px,py),hitY=page.hitY(px,py);
    if(testing()&&lists[brand].drag(py,release,now()))return;
    if(trust.active()){trust.drag(hitX,hitY,release);return;}
    if(kind<0&&slider!=null){slide(page.dragX(sliderBounds,px));if(release)slider=null;return;}
    if(game!=null){if(phase==0)game.drag(hitX,hitY,release);return;}
    if(kind>=WORDS){variant.drag(hitX,hitY,release);return;}
    if(!dragging)return;last=now();shift=Math.clamp((int)((x-anchor)/(scale*visual.scale())),0,258);if(release){dragging=false;result(Math.abs(shift-hole)<=5);}}

 Canvas c; Paint ink,ambient,contact,primary; Typeface system; Font font,os;
 void initFont(){
    font=PanelFonts.open();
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
 void surface(int x,int y,int w,int h,int fill){
    box(x,y+2,w,h,0x10203958);box(x,y,w,h,0xffd0dbe8);
    box(x+1,y+1,w-2,h-2,fill);box(x+1,y+1,w-2,1,0xaaffffff);
    box(x+1,y+h-2,w-2,1,0x0d15243d);
 }
 void frame(String title,String section){
    box(0,0,720,500,white);box(0,0,NAV,500,0xff15243d);
    PanelArt.icon(this,0,26,32,31);
    caption(title,44,5,NAV-44,54,18,white,false);
    page.begin(HvShell.Group.TITLE,0,LEFT,18,400,32);
    text(section,LEFT,33,400,24,dark,false);page.end();
    int color=ui.inside(662,4,50,46)?0xffc42c39:grey;
    line(679,20,693,34,2,color);line(693,20,679,34,2,color);
    box(NAV,445,720-NAV,1,0xffdae2ec);
 }
 void nav(int i,int y,int h,boolean active,String title){
    page.begin(HvShell.Group.NAV,0,0,y,NAV,h);
    float hover=ui.interaction(i,ui.inside(0,y,NAV,h));
    if(active)box(0,y,NAV,h,HvTokens.TAB_ACTIVE);
    box(0,y,NAV,h,(int)(hover*52)<<24|0xffffff);
    trust.icons.svg((trust.active()?"archive":"nav")+i,24,y+h/2,19);
    caption(title,40,y,NAV-46,h,17,white,false);page.end();
 }
 void listRow(int i,int x,int y,int w,int h){
    page.begin(HvShell.Group.CONTENT,i,x,y,w,h);
    box(x,y,w,h,i%2==0?0xffcfdef1:white);
 }
 void button(int id,int x,int y,int w,int h,String title,boolean primaryAction){
    page.begin(kind<0?HvShell.Group.FOOTER:y>=430?HvShell.Group.FOOTER:HvShell.Group.CONTROLS,kind<0?0:x/120+y/80,x,y,w,h);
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
    box(x,y,w,1,0x66ffffff);box(x,y+h-1,w,1,0x33182f53);box(x,y+h,w,1,0x15182f53);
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
 void banner(int service,String instruction){
    page.begin(HvShell.Group.TITLE,0,12,10,336,84);
    int bg=switch(service){case 4->0xfff1edfc;case 5->0xffe5f5f2;case 6->0xffedf0f4;default->0xffeaf2ff;};
    int color=switch(service){case 4->0xff49399c;case 5->0xff007d75;case 6->0xff394351;default->blue;};
    surface(12,10,336,82,bg);
    PanelArt.icon(this,service,39,30,30);
    boolean headerCount=total>1&&footerReset()==null;
    text(PanelArt.brand(service),62,30,headerCount?194:274,20,color,false);
    if(headerCount)roundLabel(color);
    taskTitle(instruction);page.end();
 }
 void roundLabel(int color){
    if(total>1)text(round+"/"+total,300,27,68,17,color,true);
 }
 private Hit footerReset(){
    if(game!=null)return kind==19&&game.q.rang?null:PuzzlePanel.RESET;
    return kind>=COOKIE&&kind<=CAT?VariantPanel.RESET:null;
 }
 void footerCount(Hit left,int value,int limit){
    int gap=Hit.SEND.x()-left.right();
    text(value+"/"+limit,left.right()+gap/2f,Hit.SEND.midY(),gap-8,17,grey,true);
 }
 void gridTitle(String prompt,String target){
    box(12,10,336,84,blue);
    region(26,13,total>1?232:308,39,17,white,false,true,HvTokens.TYPE_COMPACT_LINE,prompt);
    roundLabel(white);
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
    scale=Math.min(Math.min(width/(panelWidth()+10f),height/514f),height/665f);
    ui.time=now();
    Policy look=kind<0?draft:p;
    visual=shell.frame(ui.time,mode());
    page.update();
    ui.x=localX(mx);ui.y=localY(my);ui.held=held;
    ui.enabled=visual.mode()!=HvShell.Mode.OFF;
    if(sheep!=null){sheep.prepare();if(!sheep.ready())last=ui.time;}
    if(legal==0)for(var preview:previews.values()){
        preview.prepare();if(kind==28&&!preview.ready())last=ui.time;
    }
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
    if(!layer.enabled()&&look.settings[7]>0)blur.draw(visual,host.world!=null&&host.isPauseScreen()?0:HvKawase.DYNAMIC,look.settings[7]);
    layer.paint(visual,look.settings[7],(canvas,frame)->{
       c=canvas;c.save();try{
        if(font==null)initFont();
        c.scale(frame.surface().getWidth()/(float)width,frame.surface().getHeight()/(float)height);
        page.paint(width/2f,height/2f);
       }finally{c.restore();c=null;}
    });
    if(welcome!=null&&visual.progress()==1)welcome.visible();
    rendered=true;
 }
 final HvShell shell=new HvShell();
 final PanelLayer layer=new PanelLayer();
 final HvKawase blur=new HvKawase();
 HvShell.Frame visual;
 HvShell.Mode mode(){return switch((kind<0?draft:p).settings[9]){case 0->HvShell.Mode.OFF;default->HvShell.Mode.FULL;};}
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
    if(kind!=28&&legal==0&&phase==0)for(var entry:previews.entrySet())entry.getValue().draw(this,entry.getKey());
 }
 private void paintCard(){
    boolean small=legal==0&&(smallCard());
    int top=small?205:kind==TROLL?166:0,h=small?90:kind==TROLL?174:500;
    c.drawRect(Rect.makeXYWH(0,top+4,panelWidth(),h),ambient);
    c.drawRect(Rect.makeXYWH(0,top+2.6f,panelWidth(),h),contact);
    box(0,top,panelWidth(),h,small||kind==TROLL?0xfffafafa:white);
    if(welcome!=null){welcome.draw(this);PanelArt.rim(this,top,h);return;}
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
           page.begin(HvShell.Group.CONTENT,i/n,x,y,d,d);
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
           page.end();
        }
    }else if(kind==4){
        banner(kind,t("upright"));
        carousel();
        for(int i=0;i<2;i++){
            Hit r=i==0?Hit.LEFT:Hit.RIGHT;
            float hot=ui.interaction(i,phase==0&&r.has(ui.x,ui.y));
            box(r.x(),r.y(),r.w(),r.h(),0xffedf2fe);box(r.x(),r.y(),r.w(),r.h(),(int)(hot*86)<<24|0x2878df);
            arrow(r.x()+r.w()/2f+(i==0?-3:3)*hot,r.midY(),i==0?-12:12,dark);
        }
    }else{
        Hit handle=Hit.HANDLE;
        int gap=16, imageY=handle.y()-gap-234, headerY=imageY-gap-84;
        box(24,headerY,312,84,0xff007d75);
        region(38,headerY,total>1?220:284,headerY+84,23,white,false,true,HvTokens.TYPE_COMPACT_LINE,t("drag"));
        if(total>1)text(round+"/"+total,292,headerY+42,64,17,white,true);
        c.drawImageRect(img(photo),Rect.makeXYWH(24,imageY,312,234));
        int y=imageY+holeY;box(24+hole,y,44,44,0xaa000000);
        c.drawRect(Rect.makeXYWH(24+shift,y+3,44,44),contact);box(23+shift,y-1,46,46,white);
        c.save();c.clipRect(Rect.makeXYWH(24+shift,y,44,44));c.drawImageRect(img(photo),Rect.makeXYWH(24+shift-hole,imageY,312,234));c.restore();
        box(handle.x(),handle.y(),312,handle.h(),0xffe9eff6);
        box(handle.x(),handle.y(),shift,handle.h(),0xffb9defc);
        button(0,handle.x()+shift,handle.y(),handle.w(),handle.h(),"",true);
        if(dragging)box(handle.x()+shift,handle.y(),handle.w(),handle.h(),0x33002f69);
        arrow(handle.x()+handle.w()/2+shift,handle.midY(),11,white);
        PanelArt.icon(this,kind,38,handle.bottom()+gap+14,29);
        text(PanelArt.brand(kind),61,handle.bottom()+gap+14,169,16,grey,false);
    }
    if(kind>=1&&kind<=3||kind==LIGHTS){
        PanelArt.icon(this,kind,33,460.5f,29);
        text(PanelArt.brand(kind),56,460.5f,169,16,grey,false);
    }
    Hit reset=footerReset();
    if(total>1&&reset!=null)footerCount(reset,round,total);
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
 void close(){page.close();trust.close();clearPreviews();retire();blur.close();layer.close();variant.close();if(sprite!=null){sprite.close();sprite=null;}layouts.clear();blocks.clear();photos.values().forEach(Image::close);photos.clear();if(font!=null){font.close();font=null;if(os!=null){os.close();os=null;}if(system!=null)system.close();ink.close();ambient.close();contact.close();primary.close();}}
 int tab=1,legal;long readAt;String status="";
 Policy draft=LocalData.copy(p);
 boolean back(){
   if(trust.active())return trust.back();
   if(confirm){confirm=false;return true;}
   if(kind<0&&welcome==null&&changed()){confirm=true;return true;}
   if(legal!=0){long elapsed=now()-readAt;last+=elapsed;due+=elapsed;legal=0;return true;}
   if(host.action<0&&kind>=0){start(-1);return true;}return false;
 }
 static final int NAV=184,LEFT=ConsoleLayout.LEFT,RIGHT=ConsoleLayout.RIGHT,MINUS=548,FIELD=586,PLUS=666;
 private record Numeric(java.util.function.IntSupplier read,java.util.function.IntConsumer write,int min,int max){
    Numeric(int[] values,int index,int min,int max){this(()->values[index],v->values[index]=v,min,max);}
    int get(){return read.getAsInt();}
    void set(int value){write.accept(Math.clamp(value,min,max));}
 }
 private Numeric numberAt(int i){
    if(tab==1&&i<10)return new Numeric(draft.chance,i,0,100);
    if(tab==2&&i==8)return new Numeric(()->draft.realPercent,v->draft.realPercent=v,0,100);
    int k=tab==1&&i==10?1:tab==2&&i>=4&&i<=7?new int[]{0,3,4,5}[i-4]:-1;
    return k<0?null:new Numeric(draft.settings,k,0,Policy.limit[k]);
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
    if(!commit)focusedSlider=-1;
    editor=null;editRow=-1;
 }
 int brand;
 static final Practice[][] PRACTICE=new Practice[TrustBook.BRANDS.length][];
 static {
    for(int i=0;i<PRACTICE.length;i++)PRACTICE[i]=Practice.entries(i).toArray(Practice[]::new);
 }
 Hit practiceCell(int slot){
    return ConsoleLayout.practice(slot,PRACTICE[brand].length,lists[brand].offset(ConsoleLayout.PITCH));
 }
 void practice(){
    actionTabs();
    Practice[] kinds=PRACTICE[brand];
    RowScroll list=lists[brand];list.update(ui.time,ui.enabled);
    int top=ConsoleLayout.PRACTICE_TOP,bottom=top+ConsoleLayout.LIST_HEIGHT;
    page.viewport(LEFT,top,ConsoleLayout.WIDTH,ConsoleLayout.LIST_HEIGHT);
    for(int i=0;i<kinds.length;i++){
        Hit r=practiceCell(i);
        if(r.bottom()<=top||r.y()>=bottom)continue;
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
    page.endViewport();list.draw(this);
 }
 void actionTabs(){
    for(int i=0;i<4;i++){
        Hit bounds=ConsoleLayout.tab(true,i);
        int x=bounds.x(),y=bounds.y(),w=bounds.w(),h=bounds.h();
        page.begin(HvShell.Group.NAV,0,x,y,w,h);
        float hot=ui.interaction(38+i,ui.inside(x,y,w,h));
        boolean selectedTab=brand==i;
        box(x,y,w,h,selectedTab?0xff1864cf:0xffe3ecf9);
        box(x,y,w,h,(int)(hot*86)<<24|0x398cff);
        caption(PanelArt.brand(TrustBook.BRANDS[i]),x,y,w,h,15,selectedTab?white:0xff173864,true);page.end();
    }
 }
 static final int[] TABS={1,2,5,3};
 boolean confirm;
 private static final Hit CANCEL=new Hit(396,453,144,39);
 private Numeric slider;
 private int focusedSlider=-1;
 boolean adjustSlider(int delta){
    if(kind>=0||confirm||focusedSlider<0||slider!=null)return false;
    var field=numberAt(focusedSlider);
    int current=editor!=null&&!digits.isEmpty()?Integer.parseInt(digits):field.get();
    int next=delta<=-100?field.min():delta>=100?field.max():Math.clamp(current+delta,field.min(),field.max());
    if(editor!=null){digits=Integer.toString(next);replaceDigits=true;}
    else field.set(next);
    status="";return true;
 }
 private Hit sliderBounds;
 private void slide(int x){slider.set(Math.round(Math.clamp((x-411)/155f,0,1)*100));}
 private boolean changed(){return !draft.same(p);}
 private boolean saveChanges(){
    Policy old=data.config;
    data.config=draft;

    boolean ok=data.save();data.config=old;
    if(!ok){status="error";return false;}
    old.apply(LocalData.copy(draft));status="saved";return true;
 }
 void config(int x,int y){
   slider=null;focusedSlider=-1;status="";
   if(confirm){
       if(y>=268&&y<314){
           if(x>=142&&x<282){draft=LocalData.copy(p);confirm=false;host.onClose();}
           else if(x>=290&&x<430)confirm=false;
           else if(x>=438&&x<578&&saveChanges()){confirm=false;host.onClose();}
       }
       return;
   }
   if(x>=662&&y<52){host.onClose();return;}
   if(x<NAV){
       for(int i=0;i<TABS.length;i++)if(ConsoleLayout.navigation(i).has(x,y)){
           if(tab!=TABS[i])rendered=false;
           tab=TABS[i];ui.clear();break;
       }
       return;
   }
   if(y>=ConsoleLayout.BOTTOM){
       if(Hit.RESTORE.has(x,y))draft=new Policy();
       else if(CANCEL.has(x,y))draft=LocalData.copy(p); else if(Hit.SAVE.has(x,y)&&changed())saveChanges();
       return;
   }
   if(x<LEFT||x>=RIGHT)return;
   if(tab==3){
       int hit=ConsoleLayout.tabAt(true,x,y);
       if(hit>=0){if(hit!=brand)rendered=false;brand=hit;return;}
       if(lists[brand].press(x,y))return;
       if(y<ConsoleLayout.PRACTICE_TOP||y>=ConsoleLayout.PRACTICE_TOP+ConsoleLayout.LIST_HEIGHT)return;
       for(int i=0;i<PRACTICE[brand].length;i++)if(practiceCell(i).has(x,y)){
           Practice entry=PRACTICE[brand][i];start(entry.kind(),entry);break;
       }
       return;
   }
   int i=ConsoleLayout.rowAt(false,y),d=x<(FIELD+PLUS)/2?-1:1;
   if(i<0)return;
   if(tab==2&&i<4){draft.enabled[i]^=1;return;}
   if(tab==5){
       if(i==0)draft.settings[7]=draft.settings[7]==0?5:0;
       if(i==1)draft.settings[9]^=1;
       if(i==2&&x>=500)draft.systemFont=x>=599;
       return;
   }
   Numeric field=numberAt(i);
   if(field==null)return;
   if(isSlider(i)){
       if(x>=405&&x<580){focusedSlider=i;slider=field;sliderBounds=ConsoleLayout.row(false,i);slide(x);return;}
       if(x<FIELD||x>=PLUS)return;
   }else if(x>=MINUS&&x<FIELD||x>=PLUS){field.set(field.get()+d);return;}
   if(x<FIELD||x>=PLUS)return;
   if(isSlider(i))focusedSlider=i;editor=field;editRow=i;digits=Integer.toString(field.get());replaceDigits=true;
 }
 void row(int i,String name,String value,boolean edit){
   Hit bounds=ConsoleLayout.row(false,i);
   listRow(i,bounds.x(),bounds.y(),bounds.w(),bounds.h());
   try{rowBody(i,name,value,edit,bounds);}finally{page.end();}
 }
 void rowBody(int i,String name,String value,boolean edit,Hit bounds){
   int pitch=bounds.h(),y=bounds.y(),cy=bounds.midY();
   boolean provider=tab==2&&i<4;
   float hot=ui.interaction(8+i,ui.inside(LEFT,y,RIGHT-LEFT,pitch));
   box(LEFT,y,RIGHT-LEFT,pitch,(int)(hot*55)<<24|0x2473df);
   int tx=LEFT+12;
   if(provider){
       PanelArt.icon(this,TrustBook.BRANDS[i],tx+9,cy,19);tx+=30;
   }
   region(tx,y,(edit&&isSlider(i)?399:530)-tx,bounds.bottom(),16,dark,false,true,HvTokens.TYPE_COMPACT_LINE,name);
   if(tab==5&&i==2){
       for(int j=0;j<2;j++){
           int x=500+99*j;boolean chosen=draft.systemFont==(j==1);
           box(x,y+2,98,pitch-4,chosen?blue:0xffe3ecf9);
           caption(j==0?"Noto Sans":t("system"),x,y,98,pitch,15,chosen?white:dark,true);
       }
       return;
   }
   if(!edit){toggle(i,646,cy,provider?draft.enabled[i]!=0:draft.settings[i==0?7:9]!=0);return;}
   boolean active=i==editRow&&editor!=null;
   if(isSlider(i)){
       int v=active&&!digits.isEmpty()?Math.clamp(Integer.parseInt(digits),0,100):numberAt(i).get();float length=v*1.55f;
       box(411,cy-2,155,4,0xff9db4d0);box(411,cy-2,length,4,blue);
       knob(411+length,cy);
       if(!provider)text("%",682,cy,30,15,grey,true);
   }else{
       line(561,cy,573,cy,2,blue);line(679,cy,691,cy,2,blue);line(685,cy-6,685,cy+6,2,blue);
   }
   boolean invalid=active&&!digits.isEmpty()&&(Integer.parseInt(digits)<editor.min()||Integer.parseInt(digits)>editor.max());
   int edge=invalid?0xffb82626:active||i==focusedSlider||ui.inside(FIELD,y,PLUS-FIELD,pitch)?HvTokens.NUMBER_FOCUS:0xff96aec9;
   int fieldWidth=provider?62:PLUS-FIELD;
   box(FIELD,y+2,fieldWidth,23,edge);
   box(FIELD+1,y+3,fieldWidth-2,21,active&&replaceDigits?0xffc4deff:white);
   text(active?digits:value,FIELD+fieldWidth/2,cy,fieldWidth-10,16,invalid?edge:dark,true);
   if(active&&!replaceDigits&&(!ui.enabled||ui.time%1000<550))box(FIELD+fieldWidth-9,cy-8,1.5f,16,edge);
 }
 private boolean isSlider(int i){return tab==1&&i<10||tab==2&&(i>=4&&i<=6||i==8);}
 private void knob(float x,float y){
    c.drawCircle(x,y+1,7.5f,ink.setColor(0x30223a58));
    c.drawCircle(x,y,7,ink.setColor(ui.inside((int)x-9,(int)y-9,18,18)?blue:0xff9aacc2));
    c.drawCircle(x,y,6,ink.setColor(0xffe6edf6));
    c.drawCircle(x,y-1,5,ink.setColor(white));
 }
 private void toggle(int id,int x,int y,boolean on){
    float u=ui.tween(96+id,on,150);int color=on?blue:0xff7e96b4;
    box(x+9,y-9,22,18,color);
    for(int offset:new int[]{9,31})c.drawCircle(x+offset,y,9,ink.setColor(color));
    knob(x+9+22*u,y);
 }
 void option(int i,String name,int value){row(i,name,Integer.toString(value),true);}
 String ratio(long a,long b){return b==0?"—":String.format(Locale.ROOT,"%.1f%%",a*100.0/b);}
 void dashboard(){
    frame(t("title"),t("tab"+tab));
    for(int i=0;i<TABS.length;i++){
        Hit rect=ConsoleLayout.navigation(i);
        nav(i,rect.y(),rect.h(),tab==TABS[i],t("tab"+TABS[i]));
    }
    switch(tab){
       case 1->{for(int i=0;i<10;i++)option(i,t("action"+i),draft.chance[i]);
          option(10,t("set1"),draft.settings[1]);}
       case 2->{for(int i=0;i<4;i++)row(i,PanelArt.brand(TrustBook.BRANDS[i]),"",false);
          option(4,t("set0"),draft.settings[0]);
          for(int i=3;i<=5;i++)option(i+2,t("set"+i),draft.settings[i]);
          option(8,t("realPercent"),draft.realPercent);
          int y=ConsoleLayout.row(false,8).bottom()+HvTokens.LAYOUT_GAP;
          page.begin(HvShell.Group.CONTENT,9,LEFT,y,ConsoleLayout.WIDTH,54);
          prose(LEFT+12,y,ConsoleLayout.WIDTH-24,y+54,15,grey,false,t("realPercentHint"));
          page.end();}
       case 3->practice();
       case 5->{row(0,t("set7"),"",false);row(1,t("set9"),"",false);row(2,t("font"),"",false);}
    }
    button(23,Hit.RESTORE,t("reset"),false);
    button(24,CANCEL,t("cancelChanges"),false);
    boolean dirty=changed();
    button(36,Hit.SAVE,t(status.isEmpty()?"save":status),dirty);

    if(confirm){
        page.begin(HvShell.Group.SHELL,0,120,168,480,168);
        c.drawRect(Rect.makeXYWH(120,168,480,168),ambient);box(120,168,480,168,white);
        caption(t(status.equals("error")?"error":"unsaved"),130,188,460,60,21,dark,true);
        buttonBody(38,142,268,140,46,t("discard"),false);
        buttonBody(39,290,268,140,46,t("cancelChanges"),false);
        buttonBody(40,438,268,140,46,t("saveExit"),true);page.end();
    }
 }
}
