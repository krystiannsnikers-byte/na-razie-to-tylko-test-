package gg.biki.mod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import java.io.*;import java.nio.file.*;import java.util.ArrayDeque;import java.util.Properties;
/** Lightweight HUD with independently draggable, persistent widgets. */
public final class BikiHud {
 private static final ArrayDeque<Long> left=new ArrayDeque<>(),right=new ArrayDeque<>();
 private static boolean wasLeft,wasRight,loaded;
 private static int infoX=8,infoY=8,keysX=8,keysY=-1,crossX=-1,crossY=-1;
 private static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("biki-hud.properties");
 private BikiHud(){}
 public static void load(){if(loaded)return;loaded=true;Properties p=new Properties();try(InputStream in=Files.newInputStream(CONFIG)){p.load(in);infoX=n(p,"infoX",8);infoY=n(p,"infoY",8);keysX=n(p,"keysX",8);keysY=n(p,"keysY",-1);crossX=n(p,"crossX",-1);crossY=n(p,"crossY",-1);}catch(IOException ignored){}}
 private static int n(Properties p,String k,int d){try{return Integer.parseInt(p.getProperty(k,""+d));}catch(Exception e){return d;}}
 public static void ensurePositions(int w,int h){load();if(keysY<0)keysY=Math.max(8,h-62);if(crossX<0)crossX=w/2-6;if(crossY<0)crossY=h/2-6;}
 public static void save(){load();Properties p=new Properties();p.setProperty("infoX",""+infoX);p.setProperty("infoY",""+infoY);p.setProperty("keysX",""+keysX);p.setProperty("keysY",""+keysY);p.setProperty("crossX",""+crossX);p.setProperty("crossY",""+crossY);try{Files.createDirectories(CONFIG.getParent());try(OutputStream o=Files.newOutputStream(CONFIG)){p.store(o,"BIKI HUD layout");}}catch(IOException ignored){}}
 public static int infoX(){load();return infoX;}public static int infoY(){load();return infoY;}public static int keysX(){load();return keysX;}public static int keysY(){load();return keysY;}public static int crossX(){load();return crossX;}public static int crossY(){load();return crossY;}
 public static void move(String id,int x,int y,int w,int h){ensurePositions(w,h);switch(id){case "info"->{infoX=Math.max(0,Math.min(x,w-192));infoY=Math.max(0,Math.min(y,h-58));}case "keys"->{keysX=Math.max(0,Math.min(x,w-58));keysY=Math.max(0,Math.min(y,h-58));}case "cross"->{crossX=Math.max(0,Math.min(x,w-13));crossY=Math.max(0,Math.min(y,h-13));}}}
 public static void reset(int w,int h){infoX=8;infoY=8;keysX=8;keysY=Math.max(8,h-62);crossX=w/2-6;crossY=h/2-6;save();}
 public static void tick(MinecraftClient mc){if(mc.player==null){wasLeft=false;wasRight=false;left.clear();right.clear();return;}long now=System.currentTimeMillis();boolean l=mc.options.attackKey.isPressed(),r=mc.options.useKey.isPressed();if(l&&!wasLeft)left.addLast(now);if(r&&!wasRight)right.addLast(now);wasLeft=l;wasRight=r;while(!left.isEmpty()&&now-left.peekFirst()>1000)left.removeFirst();while(!right.isEmpty()&&now-right.peekFirst()>1000)right.removeFirst();}
 public static void render(DrawContext ctx){MinecraftClient mc=MinecraftClient.getInstance();if(mc.player==null||!BikiModClient.hudEnabled)return;int w=mc.getWindow().getScaledWidth(),h=mc.getWindow().getScaledHeight();ensurePositions(w,h);int x=infoX,y=infoY;ctx.fill(x,y,x+192,y+58,0xB90A0712);ctx.fill(x,y,x+192,y+2,0xFF8B3DFF);ctx.drawTextWithShadow(mc.textRenderer,Text.literal("BIKI / PERFORMANCE"),x+7,y+6,0xFFE9D9FF);int ping=-1;if(mc.getNetworkHandler()!=null){var e=mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());if(e!=null)ping=e.getLatency();}ctx.drawTextWithShadow(mc.textRenderer,Text.literal("FPS "+mc.getCurrentFps()+"   PING "+(ping<0?"--":ping+" ms")),x+7,y+20,0xFFFFFFFF);var pos=mc.player.getBlockPos();ctx.drawTextWithShadow(mc.textRenderer,Text.literal("XYZ "+pos.getX()+" / "+pos.getY()+" / "+pos.getZ()),x+7,y+35,0xFFD8C9F0);if(BikiModClient.cpsEnabled)ctx.drawTextWithShadow(mc.textRenderer,Text.literal("LMB "+left.size()+" CPS   RMB "+right.size()+" CPS"),x+7,y+47,0xFFC9B2FF);
 if(BikiModClient.keystrokesEnabled){int kx=keysX,ky=keysY;key(ctx,mc,"W",mc.options.forwardKey.isPressed(),kx+20,ky);key(ctx,mc,"A",mc.options.leftKey.isPressed(),kx,ky+20);key(ctx,mc,"S",mc.options.backKey.isPressed(),kx+20,ky+20);key(ctx,mc,"D",mc.options.rightKey.isPressed(),kx+40,ky+20);}
 if(BikiModClient.customCrosshairEnabled){ctx.fill(crossX+5,crossY+6,crossX+8,crossY+7,0xFFB999FF);ctx.fill(crossX+6,crossY+5,crossX+7,crossY+8,0xFFB999FF);}}
 private static void key(DrawContext c,MinecraftClient m,String s,boolean on,int x,int y){c.fill(x,y,x+18,y+18,on?0xFF8B3DFF:0xB91A1227);c.drawCenteredTextWithShadow(m.textRenderer,Text.literal(s),x+9,y+5,0xFFFFFFFF);}
}