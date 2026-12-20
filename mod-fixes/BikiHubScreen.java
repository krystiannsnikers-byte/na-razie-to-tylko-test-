package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Modern compact BIKI HUB with category cards and clear toggle states. */
public final class BikiHubScreen extends Screen {
    private float intro;
    private static final String[] PAGES={"HUD","WYDAJNOŚĆ","STEROWANIE","DŹWIĘKI","WALKA","WIZUALNE"};
    private static final String[] DESC={"Keystrokes, CPS, pozycja i wygląd HUD","Płynność i stabilniejsze klatki","Kliknięcia klawiatury i myszy","Presety i efekty dźwiękowe","Hitboxy i dźwięki trafień","Elementy widoczne w grze"};
    public BikiHubScreen(){super(Text.literal("BIKI HUB"));}
    @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.08f);}
    @Override protected void init(){
        int cardW=Math.min(238,(width-48)/2),cardH=48,gap=10;
        int totalW=cardW*2+gap, startX=(width-totalW)/2, startY=Math.max(58,height/2-104);
        for(int i=0;i<PAGES.length;i++){
            final String page=PAGES[i];int col=i%2,row=i/2;
            addDrawableChild(ButtonWidget.builder(Text.literal("✦  "+page+"  ›"),b->{
                BikiClientFeatures.click(client);if(client!=null)client.setScreen(new CategoryScreen(page));
            }).dimensions(startX+col*(cardW+gap),startY+row*(cardH+gap),cardW,cardH).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("ZAMKNIJ HUB"),b->{BikiClientFeatures.click(client);close();})
            .dimensions(width/2-82,startY+3*(cardH+gap)+4,164,22).build());
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        float t=1f-(float)Math.pow(1f-intro,3);int a=(int)(190*t);
        c.fill(0,0,width,height,(a<<24)|0x070410);
        int x=width/2-268,y=height/2-132+(int)((1-t)*16);
        c.fill(x-5,y-5,x+541,y+274,0x554B2B78);
        c.fill(x,y,x+531,y+264,0xF00D0A18);c.fill(x,y,x+531,y+3,0xFFD0A8FF);
        c.fill(x+1,y+4,x+530,y+5,0x5546D9E8);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal("BIKI  /  HUB"),width/2,y+15,0xFFF2E9FF);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal("TWÓJ PANEL FUNKCJI • RIGHT SHIFT"),width/2,y+31,0xFFC6A8F5);
        c.drawTextWithShadow(textRenderer,Text.literal("SZYBKI DOSTĘP"),x+18,y+54,0xFFE5D4FF);
        c.drawTextWithShadow(textRenderer,Text.literal("Wybierz kategorię, aby dostosować grę"),x+18,y+67,0xFFB6A4D0);
        super.render(c,mx,my,delta);
    }
    @Override public boolean shouldPause(){return false;}

    private static final class CategoryScreen extends Screen{
        private final String page;private float intro;
        CategoryScreen(String page){super(Text.literal("BIKI / "+page));this.page=page;}
        @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.12f);}
        @Override protected void init(){
            int x=width/2-132,y=height/2-65;
            switch(page){
                case "HUD"->{
                    toggle("HUD",()->BikiModClient.hudEnabled,BikiModClient::setHudEnabled,x,y);
                    toggle("CPS",()->BikiModClient.cpsEnabled,BikiModClient::setCpsEnabled,x,y+31);
                    toggle("KEYSTROKES",()->BikiModClient.keystrokesEnabled,BikiModClient::setKeystrokesEnabled,x,y+62);
                    toggle("CUSTOM CROSSHAIR",()->BikiModClient.customCrosshairEnabled,BikiModClient::setCustomCrosshairEnabled,x,y+93);
                    action("EDYTUJ POZYCJE HUD",()->{if(client!=null)client.setScreen(new BikiHudEditorScreen());},x,y+124);
                }
                case "WYDAJNOŚĆ"->toggle("FPS BOOST",()->BikiModClient.performanceEnabled,BikiModClient::setPerformanceEnabled,x,y);
                case "STEROWANIE"->{
                    toggle("DŹWIĘKI KLAWISZY",()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+31);
                }
                case "DŹWIĘKI"->{
                    toggle("DŹWIĘK UDERZENIA",()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    toggle("DŹWIĘK STAWIANIA BLOKÓW",()->BikiClientFeatures.placeSounds,v->BikiClientFeatures.placeSounds=v,x,y+31);
                    toggle("DŹWIĘKI KLAWISZY",()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y+62);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+93);\n                    action("STYL: "+BikiClientFeatures.styleName(),()->{BikiClientFeatures.nextStyle();if(client!=null)client.setScreen(new CategoryScreen(page));},x,y+124);\n                    action("GŁOŚNOŚĆ  −",()->BikiClientFeatures.changeVolume(-0.05f),x,y+155);\n                    action("GŁOŚNOŚĆ  +",()->BikiClientFeatures.changeVolume(0.05f),x,y+186);
                }
                case "WALKA"->{
                    toggle("DŹWIĘK UDERZENIA",()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    toggle("HITBOXY",()->BikiClientFeatures.hitboxes,v->{BikiClientFeatures.hitboxes=v;if(client!=null)client.getEntityRenderDispatcher().setRenderHitboxes(v);},x,y+31);
                }
                case "WIZUALNE"->{
                    toggle("BIKI BADGE",()->BikiModClient.showLogo,BikiModClient::setShowLogo,x,y);
                    toggle("HITBOXY",()->BikiClientFeatures.hitboxes,v->{BikiClientFeatures.hitboxes=v;if(client!=null)client.getEntityRenderDispatcher().setRenderHitboxes(v);},x,y+31);
                }
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("‹  WRÓĆ DO HUBA"),b->{BikiClientFeatures.click(client);if(client!=null)client.setScreen(new BikiHubScreen());})
                .dimensions(width/2-105,height/2+105,210,23).build());
        }
        private void toggle(String name,BooleanSupplier get,Consumer<Boolean> set,int x,int y){
            addDrawableChild(ButtonWidget.builder(label(name,get.getAsBoolean()),b->{
                boolean v=!get.getAsBoolean();set.accept(v);b.setMessage(label(name,v));BikiClientFeatures.click(client);
            }).dimensions(x,y,264,25).build());
        }
        private Text label(String n,boolean v){return Text.literal(n+"     "+(v?"● WŁ.":"○ WYŁ."));}
        private void action(String name,Runnable run,int x,int y){
            addDrawableChild(ButtonWidget.builder(Text.literal(name+"  ›"),b->{BikiClientFeatures.click(client);run.run();})
                .dimensions(x,y,264,25).build());
        }
        @Override public void render(DrawContext c,int mx,int my,float d){
            float t=1f-(float)Math.pow(1f-intro,3);int x=width/2-158,y=height/2-100+(int)((1-t)*15);
            c.fill(0,0,width,height,0xB8060410);c.fill(x-5,y-5,x+316,y+220,0x503B1B70);
            c.fill(x,y,x+306,y+210,0xEF0D0A18);c.fill(x,y,x+306,y+3,0xFFD0A8FF);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("BIKI  /  "+page),width/2,y+13,0xFFF2E9FF);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("USTAWIENIA TEJ KATEGORII"),width/2,y+29,0xFFC6A8F5);\n            c.drawTextWithShadow(textRenderer,Text.literal("BIKI  •  PERSONALIZACJA"),x+14,y+194,0xFF806C9D);
            super.render(c,mx,my,d);
        }
        @Override public boolean shouldPause(){return false;}
    }
}
