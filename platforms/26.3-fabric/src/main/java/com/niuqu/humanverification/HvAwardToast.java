package com.niuqu.humanverification;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Draw one local notice, independent of server advancement support. */
final class HvAwardToast implements Toast {
    private static final Item[] ICONS={Items.NAME_TAG,Items.QUARTZ,Items.NETHER_STAR,Items.NAME_TAG,Items.TOTEM_OF_UNDYING,Items.IRON_INGOT,Items.GOLD_INGOT,Items.DIAMOND,Items.CLOCK,Items.SPYGLASS,Items.MAP,Items.FILLED_MAP,Items.ENDER_PEARL,Items.FEATHER,Items.WRITABLE_BOOK,Items.REDSTONE,Items.PORKCHOP,Items.EMERALD,Items.REPEATER,Items.COMPARATOR,Items.LEVER,Items.OBSERVER,Items.TRIPWIRE_HOOK,Items.RABBIT_FOOT,Items.SHIELD,Items.BARRIER,Items.CHEST,Items.BED.pick(net.minecraft.world.item.DyeColor.RED)};
    private static final int[] COLORS={0xff2269ca,0xff2269ca,0xff8549af,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff8549af,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff8549af,0xff2269ca,0xff2269ca,0xff2269ca,0xff8549af,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff2269ca,0xff8549af};
    private final int id;
    private final ItemStack icon;
    private Visibility visibility=Visibility.SHOW;
    HvAwardToast(int id){this.id=id;icon=new ItemStack(ICONS[id]);}
    public Visibility getWantedVisibility(){return visibility;}
    public void update(ToastManager manager,long elapsed){
        if(elapsed>=3500*manager.getNotificationDisplayTimeMultiplier())visibility=Visibility.HIDE;
    }
    public void extractRenderState(GuiGraphicsExtractor g,Font font,long elapsed){
        int color=COLORS[id];
        g.fill(0,0,width(),31,0xffc2cfe0);g.fill(1,1,width()-1,30,0xfff6f9ff);
        g.fill(0,0,3,31,color);g.fill(3,1,width()-1,2,0xffffffff);
        g.item(icon,8,7);
        g.text(font,I18n.get("advancements.toast.task"),30,5,color,false);
        String title=I18n.get("screen.humanverification.award"+id);
        g.text(font,font.plainSubstrByWidth(title,width()-34),30,17,0xff15243d,false);
    }
}
