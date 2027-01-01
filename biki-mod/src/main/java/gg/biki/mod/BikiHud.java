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
import gg.biki.mod.ui.Ui;

/** Lightweight PvP HUD: compact glass panels, CPS/keystrokes, coordinates and combat status. */
public final class BikiHud {
 private static final ArrayDeque<Long> left=new ArrayDeque<>(),right=new ArrayDeque<>();
 private static boolean loaded;
 private static int infoX=8,infoY=8,keysX=8,keysY=-1,crossX=-1,crossY=-1,effX=-1,effY=-1,eqX=-1,eqY=-1,invX=-1,invY=-1;
 /** Own size of one element (1 = the size chosen for the whole HUD). */
 private static final java.util.Map<String,Float> sizes=new java.util.HashMap<>();
 private static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("biki-hud.properties");
 private BikiHud(){}
 public static void load(){if(loaded)return;loaded=true;Properties p=new Properties();try(InputStream in=Files.newInputStream(CONFIG)){p.load(in);infoX=n(p,"infoX",8);infoY=n(p,"infoY",8);keysX=n(p,"keysX",8);keysY=n(p,"keysY",-1);crossX=n(p,"crossX",-1);crossY=n(p,"crossY",-1);effX=n(p,"effX",-1);effY=n(p,"effY",-1);eqX=n(p,"eqX",-1);eqY=n(p,"eqY",-1);invX=n(p,"invX",-1);invY=n(p,"invY",-1);for(String k:p.stringPropertyNames())if(k.startsWith("size."))try{sizes.put(k.substring(5),clampSize(Float.parseFloat(p.getProperty(k))));}catch(NumberFormatException ignored){}}catch(IOException ignored){}}
 private static int n(Properties p,String k,int d){try{return Integer.parseInt(p.getProperty(k,""+d));}catch(Exception e){return d;}}
 public static void ensurePositions(int w,int h){load();if(keysY<0)keysY=Math.max(8,h-82);if(crossX<0)crossX=w/2-6;if(crossY<0)crossY=h/2-6;}
 public static void save(){load();Properties p=new Properties();p.setProperty("infoX",""+infoX);p.setProperty("infoY",""+infoY);p.setProperty("keysX",""+keysX);p.setProperty("keysY",""+keysY);p.setProperty("crossX",""+crossX);p.setProperty("crossY",""+crossY);p.setProperty("effX",""+effX);p.setProperty("effY",""+effY);p.setProperty("eqX",""+eqX);p.setProperty("eqY",""+eqY);p.setProperty("invX",""+invX);p.setProperty("invY",""+invY);sizes.forEach((k,v)->p.setProperty("size."+k,""+v));try{Files.createDirectories(CONFIG.getParent());try(OutputStream o=Files.newOutputStream(CONFIG)){p.store(o,"BIKI HUD layout");}}catch(IOException ignored){}}
 public static int infoX(){load();return infoX;}public static int infoY(){load();return infoY;}public static int keysX(){load();return keysX;}public static int keysY(){load();return keysY;}public static int crossX(){load();return crossX;}public static int crossY(){load();return crossY;}static int effX(){load();return effX;}static int effY(){load();return effY;}static int eqX(){load();return eqX;}static int eqY(){load();return eqY;}
 static int invX(){load();return invX;}static int invY(){load();return invY;}
 private static float clampSize(float v){return Math.max(0.5f,Math.min(2.5f,Math.round(v*20)/20f));}
 static float size(String id){load();return sizes.getOrDefault(id,1f);}
 static void setSize(String id,float v){load();sizes.put(id,clampSize(v));save();}
 /** The size an element is drawn at: the whole HUD's size times its own. */
 static float scale(String id){return BikiTheme.scale()*size(id);}
 /** Menu button: 50, 75, 100, 125, 150, 200 percent and round again. */
 static void nextSize(String id){float now=size(id);for(float v:new float[]{0.5f,0.75f,1f,1.25f,1.5f,2f})if(v>now+0.01f){setSize(id,v);return;}setSize(id,0.5f);}
 public static void move(String id,int x,int y,int w,int h){ensurePositions(w,h);switch(id){case "info"->{infoX=Math.max(0,Math.min(x,w-128));infoY=Math.max(0,Math.min(y,h-90));}case "keys"->{keysX=Math.max(0,Math.min(x,w-104));keysY=Math.max(0,Math.min(y,h-72));}case "effects"->{effX=Math.max(0,Math.min(x,w-20));effY=Math.max(0,Math.min(y,h-20));}case "eq"->{eqX=Math.max(0,Math.min(x,w-20));eqY=Math.max(0,Math.min(y,h-20));}case "inv"->{invX=Math.max(0,Math.min(x,w-20));invY=Math.max(0,Math.min(y,h-20));}case "cross"->{crossX=Math.max(0,Math.min(x,w-13));crossY=Math.max(0,Math.min(y,h-13));}}}
 public static void reset(int w,int h){infoX=8;infoY=8;keysX=8;keysY=Math.max(8,h-82);crossX=w/2-6;crossY=h/2-6;effX=effY=eqX=eqY=invX=invY=-1;sizes.clear();save();}
 public static void tick(MinecraftClient mc){if(mc.player==null){left.clear();right.clear();return;}prune(System.currentTimeMillis());}
 private static void prune(long now){while(!left.isEmpty()&&now-left.peekFirst()>1000)left.removeFirst();while(!right.isEmpty()&&now-right.peekFirst()>1000)right.removeFirst();}
 /** Every mouse press reaches this, however fast you click. */
 public static void mouse(MinecraftClient mc,int button){
  if(mc.player==null||mc.currentScreen!=null)return;long now=System.currentTimeMillis();prune(now);
  if(mc.options.attackKey.matchesMouse(button)){left.addLast(now);BikiClientFeatures.hit();}
  if(mc.options.useKey.matchesMouse(button))right.addLast(now);
 }
 /** Smoke test: switches batching off to compare, and adds up the time the HUD takes. */
 public static long sidebarSeen;
 static boolean batched=true;static long spent;static int frames;
 @SuppressWarnings("deprecation")
 public static void render(DrawContext ctx){
  if(MinecraftClient.getInstance().currentScreen instanceof BikiHubScreen)return;
  long start=System.nanoTime();
  if(batched)ctx.draw(()->renderAll(ctx));else renderAll(ctx);
  spent+=System.nanoTime()-start;frames++;
 }
 private static void renderAll(DrawContext ctx){
  MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null||mc.options.hudHidden||!BikiModClient.hudEnabled)return;
  int w=mc.getWindow().getScaledWidth(),h=mc.getWindow().getScaledHeight();ensurePositions(w,h);
  long now=System.currentTimeMillis();int latency=-1;if(mc.getNetworkHandler()!=null){var e=mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());if(e!=null)latency=e.getLatency();}
  final int ping=latency;
  BikiConfig cfg=BikiModClient.config;if(BikiModClient.keystrokesEnabled)scaled(ctx,"keys",keysX,keysY+80,()->drawKeys(ctx,mc,now));
  scaled(ctx,"info",infoX,infoY,()->BikiWidgets.card(ctx,mc,infoX,infoY,ping));
  boolean editing=mc.currentScreen instanceof BikiHudEditorScreen;
  if(cfg.armorShown)BikiPanels.eq(ctx,mc);else BikiPanels.eq[2]=0;
  if(cfg.invShown)BikiPanels.inventory(ctx,mc);else BikiPanels.inv[2]=0;
  if(cfg.effectsShown)BikiPanels.effects(ctx,mc,editing);else BikiPanels.effects[2]=0;
  BikiHuds.render(ctx,mc,mc.currentScreen instanceof BikiHudEditorScreen);
  if(mc.currentScreen==null)BikiExtras.cornerLogo(ctx,mc);
  BikiExtras.pulse(ctx,mc);
  if(BikiModClient.customCrosshairEnabled&&mc.options.getPerspective().isFirstPerson())BikiCrosshair.draw(ctx,crossX+6,crossY+6);
 }
 static void panel(DrawContext c,int x,int y,int w,int h){BikiTheme.panel(c,x,y,w,h);}
 static int leftCps(){return left.size();}static int rightCps(){return right.size();}
 /** Draws at the chosen HUD size, keeping the point (x, y) where it is. */
 private static void scaled(DrawContext c,String id,int x,int y,Runnable draw){float s=scale(id);c.getMatrices().push();c.getMatrices().translate(x,y,0);c.getMatrices().scale(s,s,1);c.getMatrices().translate(-x,-y,0);draw.run();c.getMatrices().pop();}
 private static void drawKeys(DrawContext c,MinecraftClient m,long now){
  int x=keysX,y=keysY;var o=m.options;
  key(c,m,"W",o.forwardKey.isPressed(),x+41,y+2,22);key(c,m,"A",o.leftKey.isPressed(),x+17,y+25,22);key(c,m,"S",o.backKey.isPressed(),x+41,y+25,22);key(c,m,"D",o.rightKey.isPressed(),x+65,y+25,22);
  key(c,m,BikiModClient.cpsEnabled?"LMB "+left.size():"LMB",o.attackKey.isPressed(),x+4,y+48,47);key(c,m,BikiModClient.cpsEnabled?"RMB "+right.size():"RMB",o.useKey.isPressed(),x+53,y+48,47);
  boolean jump=o.jumpKey.isPressed();Ui.round(c,x+4,y+71,96,9,4,jump?Ui.ACCENT:BikiTheme.panel());c.fill(x+36,y+75,x+68,y+76,jump?0xFFFFFFFF:0x80FFFFFF);
 }
 private static void key(DrawContext c,MinecraftClient m,String s,boolean on,int x,int y,int width){Ui.round(c,x,y,width,21,6,on?Ui.ACCENT:BikiTheme.panel());if(!on)c.fill(x+5,y+19,x+width-5,y+20,BikiTheme.accent(144));c.drawText(m.textRenderer,Text.literal(s),x+(width-m.textRenderer.getWidth(s))/2,y+7,0xFFCFEBD8,false);}

}
