package gg.biki.mod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import java.io.*;
import java.nio.file.*;
import java.util.ArrayDeque;
import java.util.Properties;

/** Lightweight PvP HUD: compact glass panels, CPS/keystrokes, coordinates and combat status. */
public final class BikiHud {
 private static final ArrayDeque<Long> left=new ArrayDeque<>(),right=new ArrayDeque<>();
 private static boolean wasLeft,wasRight,loaded;
 private static int infoX=8,infoY=8,keysX=8,keysY=-1,crossX=-1,crossY=-1;
 private static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("biki-hud.properties");
 private BikiHud(){}
 public static void load(){if(loaded)return;loaded=true;Properties p=new Properties();try(InputStream in=Files.newInputStream(CONFIG)){p.load(in);infoX=n(p,"infoX",8);infoY=n(p,"infoY",8);keysX=n(p,"keysX",8);keysY=n(p,"keysY",-1);crossX=n(p,"crossX",-1);crossY=n(p,"crossY",-1);}catch(IOException ignored){}}
 private static int n(Properties p,String k,int d){try{return Integer.parseInt(p.getProperty(k,""+d));}catch(Exception e){return d;}}
 public static void ensurePositions(int w,int h){load();if(keysY<0)keysY=Math.max(8,h-82);if(crossX<0)crossX=w/2-6;if(crossY<0)crossY=h/2-6;}
 public static void save(){load();Properties p=new Properties();p.setProperty("infoX",""+infoX);p.setProperty("infoY",""+infoY);p.setProperty("keysX",""+keysX);p.setProperty("keysY",""+keysY);p.setProperty("crossX",""+crossX);p.setProperty("crossY",""+crossY);try{Files.createDirectories(CONFIG.getParent());try(OutputStream o=Files.newOutputStream(CONFIG)){p.store(o,"BIKI HUD layout");}}catch(IOException ignored){}}
 public static int infoX(){load();return infoX;}public static int infoY(){load();return infoY;}public static int keysX(){load();return keysX;}public static int keysY(){load();return keysY;}public static int crossX(){load();return crossX;}public static int crossY(){load();return crossY;}
 public static void move(String id,int x,int y,int w,int h){ensurePositions(w,h);switch(id){case "info"->{infoX=Math.max(0,Math.min(x,w-192));infoY=Math.max(0,Math.min(y,h-58));}case "keys"->{keysX=Math.max(0,Math.min(x,w-104));keysY=Math.max(0,Math.min(y,h-72));}case "cross"->{crossX=Math.max(0,Math.min(x,w-13));crossY=Math.max(0,Math.min(y,h-13));}}}
 public static void reset(int w,int h){infoX=8;infoY=8;keysX=8;keysY=Math.max(8,h-82);crossX=w/2-6;crossY=h/2-6;save();}
 public static void tick(MinecraftClient mc){if(mc.player==null){wasLeft=false;wasRight=false;left.clear();right.clear();return;}long now=System.currentTimeMillis();boolean l=mc.options.attackKey.isPressed(),r=mc.options.useKey.isPressed();if(l&&!wasLeft)left.addLast(now);if(r&&!wasRight)right.addLast(now);wasLeft=l;wasRight=r;while(!left.isEmpty()&&now-left.peekFirst()>1000)left.removeFirst();while(!right.isEmpty()&&now-right.peekFirst()>1000)right.removeFirst();}
 public static void render(DrawContext ctx){
  MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null||mc.options.hudHidden||!BikiModClient.hudEnabled)return;
  int w=mc.getWindow().getScaledWidth(),h=mc.getWindow().getScaledHeight();ensurePositions(w,h);
  long now=System.currentTimeMillis();int ping=-1;if(mc.getNetworkHandler()!=null){var e=mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());if(e!=null)ping=e.getLatency();}
  BikiConfig cfg=BikiModClient.config;if(BikiModClient.keystrokesEnabled)drawKeys(ctx,mc,now);
  {int x=infoX,y=infoY;String fps=mc.getCurrentFps()+" FPS",ms=(ping<0?"--":ping)+" ms";int fw=mc.textRenderer.getWidth(fps)+14,mw=mc.textRenderer.getWidth(ms)+14;
   if(cfg.fpsShown){panel(ctx,x,y,fw,18);ctx.drawTextWithShadow(mc.textRenderer,Text.literal(fps),x+7,y+5,0xFFF4F1FA);x+=fw+3;}if(cfg.pingShown){panel(ctx,x,y,mw,18);ctx.drawTextWithShadow(mc.textRenderer,Text.literal(ms),x+7,y+5,ping<0?0xFF8E8A99:ping<80?0xFF6FE3A5:ping<160?0xFFFFC857:0xFFFF5C72);}}
  var pos=mc.player.getBlockPos();String facing=switch(mc.player.getHorizontalFacing()){case NORTH->"N";case SOUTH->"S";case WEST->"W";default->"E";};
  String xyz=pos.getX()+"  "+pos.getY()+"  "+pos.getZ();int cw=mc.textRenderer.getWidth(xyz)+38;
  int ex=infoX,ey=infoY+21;if(cfg.coordsShown){panel(ctx,ex,ey,cw,20);gg.biki.mod.ui.Ui.round(ctx,ex+4,ey+4,12,12,6,0xFF9B6BFF);ctx.drawText(mc.textRenderer,Text.literal(facing),ex+8,ey+6,0xFFFFFFFF,false);ctx.drawTextWithShadow(mc.textRenderer,Text.literal(xyz),ex+22,ey+6,0xFFF4F1FA);}
  BikiWidgets.render(ctx,mc,infoX,cfg.coordsShown?infoY+44:infoY+21);if(cfg.armorShown)drawArmor(ctx,mc,w,h);if(cfg.effectsShown)drawEffects(ctx,mc,w,h);
  if(BikiModClient.customCrosshairEnabled){int cx=crossX,cy=crossY;ctx.fill(cx+5,cy+6,cx+8,cy+7,0xFFB999FF);ctx.fill(cx+6,cy+5,cx+7,cy+8,0xFFB999FF);}
 }
 static void panel(DrawContext c,int x,int y,int w,int h){gg.biki.mod.ui.Ui.round(c,x,y,w,h,5,0xB4141120);c.fill(x,y+4,x+2,y+h-4,0xFF9B6BFF);}
 private static void drawKeys(DrawContext c,MinecraftClient m,long now){
  int x=keysX,y=keysY;boolean f=m.options.forwardKey.isPressed(),l=m.options.leftKey.isPressed(),b=m.options.backKey.isPressed(),r=m.options.rightKey.isPressed();
  key(c,m,"W",f,x+42,y+4,now,20);key(c,m,"A",l,x+20,y+26,now,20);key(c,m,"S",b,x+42,y+26,now,20);key(c,m,"D",r,x+64,y+26,now,20);
  key(c,m,BikiModClient.cpsEnabled?"LMB "+left.size():"LMB",m.options.attackKey.isPressed(),x+4,y+49,now,45);key(c,m,BikiModClient.cpsEnabled?"RMB "+right.size():"RMB",m.options.useKey.isPressed(),x+55,y+49,now,45);
 }
 private static void key(DrawContext c,MinecraftClient m,String s,boolean on,int x,int y,long now,int width){gg.biki.mod.ui.Ui.round(c,x,y,width,19,4,on?0xF2F4F1FA:0xB4121316);c.drawText(m.textRenderer,Text.literal(s),x+(width-m.textRenderer.getWidth(s))/2,y+6,on?0xFF17131F:0xFFF4F1FA,false);}
 private static void drawArmor(DrawContext c,MinecraftClient m,int w,int h){int x=w-86,y=h-88;int i=0;for(ItemStack stack:m.player.getArmorItems()){if(stack.isEmpty()){i++;continue;}int yy=y+(3-i)*20;c.fill(x-3,yy-2,x+19,yy+18,0x99110D1B);c.drawItem(stack,x,yy);int max=stack.getMaxDamage(),remaining=max<=0?100:Math.max(0,(max-stack.getDamage())*100/max);int color=remaining>60?0xFF53D68A:remaining>25?0xFFFFC857:0xFFFF5C72;c.fill(x+19,yy+7,x+22,yy+17,0x88333333);c.fill(x+19,yy+17-(remaining/10),x+22,yy+17,color);i++;}}
 private static void drawEffects(DrawContext c,MinecraftClient m,int w,int h){int y=24;for(var effect:m.player.getStatusEffects()){if(y>h-110)break;int ticks=effect.getDuration();int seconds=Math.max(0,ticks/20);String time=(seconds/60)+":"+String.format(java.util.Locale.ROOT,"%02d",seconds%60);String name=Text.translatable(effect.getTranslationKey()).getString();if(name.length()>3)name=name.substring(0,3).toUpperCase();panel(c,w-82,y,74,18);c.drawTextWithShadow(m.textRenderer,Text.literal(name+"  "+time),w-77,y+5,0xFFE9D9FF);y+=21;}}
}
