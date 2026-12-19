package gg.biki.mod;
import net.minecraft.client.gui.DrawContext;import net.minecraft.client.gui.screen.Screen;import net.minecraft.client.gui.widget.ButtonWidget;import net.minecraft.text.Text;import java.util.*;
/** Movable, non-pausing in-game BIKI control panel. */
public final class BikiHubScreen extends Screen{
 private int px=-1,py=-1,ox,oy;private boolean dragging;private final List<ButtonWidget> controls=new ArrayList<>();
 public BikiHubScreen(){super(Text.literal("BIKI HUB"));}
 @Override protected void init(){if(px<0){px=width/2-128;py=height/2-118;}rebuild();}
 private void rebuild(){clearChildren();controls.clear();int x=px+16,y=py+36;toggle("HUD",BikiModClient.hudEnabled,x,y,BikiModClient::setHudEnabled);y+=24;toggle("FPS BOOST",BikiModClient.performanceEnabled,x,y,BikiModClient::setPerformanceEnabled);y+=24;toggle("KEYSTROKES",BikiModClient.keystrokesEnabled,x,y,BikiModClient::setKeystrokesEnabled);y+=24;toggle("CPS",BikiModClient.cpsEnabled,x,y,BikiModClient::setCpsEnabled);y+=24;toggle("CUSTOM CROSSHAIR",BikiModClient.customCrosshairEnabled,x,y,BikiModClient::setCustomCrosshairEnabled);y+=24;toggle("BIKI PLAYER BADGES",BikiModClient.showLogo,x,y,BikiModClient::setShowLogo);y+=25;button("EDYTUJ / PRZESUŃ HUD",x,y,()->{if(client!=null)client.setScreen(new BikiHudEditorScreen());});y+=24;button("ZAMKNIJ",x,y,this::close);}
 private void toggle(String s,boolean initial,int x,int y,java.util.function.Consumer<Boolean> action){ButtonWidget b=ButtonWidget.builder(state(s,initial),w->{boolean n=!current(s);action.accept(n);w.setMessage(state(s,n));}).dimensions(x,y,224,20).build();controls.add(b);addDrawableChild(b);}
 private void button(String s,int x,int y,Runnable r){ButtonWidget b=ButtonWidget.builder(Text.literal(s),w->r.run()).dimensions(x,y,224,20).build();controls.add(b);addDrawableChild(b);}
 private boolean current(String s){return switch(s){case "HUD"->BikiModClient.hudEnabled;case "FPS BOOST"->BikiModClient.performanceEnabled;case "KEYSTROKES"->BikiModClient.keystrokesEnabled;case "CPS"->BikiModClient.cpsEnabled;case "CUSTOM CROSSHAIR"->BikiModClient.customCrosshairEnabled;default->BikiModClient.showLogo;};}
 private Text state(String s,boolean on){return Text.literal(s+": "+(on?"ON":"OFF"));}
 @Override public void render(DrawContext c,int mx,int my,float d){c.fill(px,py,px+256,py+236,0xE80A0712);c.fill(px,py,px+256,py+3,0xFF8B3DFF);c.drawCenteredTextWithShadow(textRenderer,Text.literal("BIKI HUB  •  PRZECIĄGNIJ TEN PASEK"),px+128,py+10,0xFFE9D9FF);c.drawCenteredTextWithShadow(textRenderer,Text.literal("RIGHT SHIFT / CLIENT SETTINGS"),px+128,py+23,0xFFB999FF);super.render(c,mx,my,d);}
 @Override public boolean mouseClicked(double x,double y,int b){if(b==0&&x>=px&&x<=px+256&&y>=py&&y<=py+31){dragging=true;ox=(int)x-px;oy=(int)y-py;return true;}return super.mouseClicked(x,y,b);}
 @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){if(dragging&&b==0){px=Math.max(0,Math.min(width-256,(int)x-ox));py=Math.max(0,Math.min(height-236,(int)y-oy));rebuild();return true;}return super.mouseDragged(x,y,b,dx,dy);}
 @Override public boolean mouseReleased(double x,double y,int b){if(b==0&&dragging){dragging=false;return true;}return super.mouseReleased(x,y,b);}
 @Override public boolean shouldPause(){return false;}
}