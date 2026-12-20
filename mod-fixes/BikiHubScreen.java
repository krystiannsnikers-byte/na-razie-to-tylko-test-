package gg.biki.mod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** BIKI HUB - polished dark violet dashboard and compact settings pages. */
public final class BikiHubScreen extends Screen {
    private float intro;
    private static final String[] PAGES={"HUD","WYDAJNOŚĆ","STEROWANIE","DŹWIĘKI","WALKA","WIZUALNE","SPOTIFY"};
    private static final String[] SUB={"HUD, FPS, ping i układ ekranowy","Płynność i lekkie ustawienia","Reakcje klawiatury i myszy","Style, głośność i efekty","Hitboxy i informacje walki","Dodatkowe elementy wizualne","Sterowanie Spotify na PC"};
    private static final int[] COLORS={0xFF9C72E8,0xFF58B9D2,0xFF9A83E8,0xFFE18BBE,0xFFE28B70,0xFF75B9A5,0xFF54C99A};
    public BikiHubScreen(){super(Text.literal("BIKI HUB"));}
    @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.09f);}
    private int cardWidth(){return Math.min(244,Math.max(150,(width-54)/2));}
    private int gridStartX(){return (width-(cardWidth()*2+12))/2;}
    private int gridRows(){return (PAGES.length+1)/2;}
    private int gridStartY(){int content=gridRows()*55+(gridRows()-1)*12+26;return Math.max(54,(height-content)/2+48);}
    private int closeY(){return gridStartY()+gridRows()*67+3;}

    @Override protected void init(){
        int cardW=cardWidth(),cardH=55,gap=12,sx=gridStartX(),sy=gridStartY();
        for(int i=0;i<PAGES.length;i++){
            final String page=PAGES[i];int row=i/2;
            int x=(i==PAGES.length-1&&PAGES.length%2==1)?width/2-cardW/2:sx+(i%2)*(cardW+gap);
            addDrawableChild(ButtonWidget.builder(Text.literal("✦  "+page+"   ›"),b->{
                BikiClientFeatures.click(client);if(client!=null)client.setScreen(new CategoryScreen(page));
            }).dimensions(x,sy+row*(cardH+gap),cardW,cardH).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("ZAMKNIJ  ✕"),b->{BikiClientFeatures.click(client);close();})
            .dimensions(width/2-76,closeY(),152,22).build());
    }
    @Override public void render(DrawContext c,int mx,int my,float delta){
        float t=1f-(float)Math.pow(1f-intro,3);
        int x=width/2-270,y=Math.max(12,gridStartY()-96)+(int)((1-t)*15);
        int bottom=closeY()+34;
        c.fill(0,0,width,height,0xC9070412);
        c.fill(x-7,y-7,x+547,bottom+7,0x704D2C7C);
        c.fill(x-2,y-2,x+542,bottom+2,0xAA25163B);
        c.fill(x,y,x+538,bottom,0xF20D0A18);
        c.fill(x,y,x+538,y+3,0xFFB88AFF);c.fill(x,y+4,x+538,y+5,0x6647D9E8);
        c.fill(x+16,y+14,x+49,y+47,0xFF39234F);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal("B"),x+32,y+25,0xFFFFD8FF);
        c.drawTextWithShadow(textRenderer,Text.literal("BIKI HUB"),x+60,y+16,0xFFF7EFFF);
        c.drawTextWithShadow(textRenderer,Text.literal("TWÓJ PANEL • RIGHT SHIFT"),x+60,y+32,0xFFBBA6D8);
        c.drawTextWithShadow(textRenderer,Text.literal("WYBIERZ MODUŁ"),x+18,y+61,0xFFE9D9FF);
        c.drawTextWithShadow(textRenderer,Text.literal("Personalizuj wygląd i działanie gry"),x+18,y+75,0xFF9F8AB9);
        int cardW=cardWidth(),sx=gridStartX(),sy=gridStartY();
        for(int i=0;i<PAGES.length;i++){
            int row=i/2;
            int cx=(i==PAGES.length-1&&PAGES.length%2==1)?width/2-cardW/2:sx+(i%2)* (cardW+12);
            int cy=sy+row*67;
            c.fill(cx,cy,cx+cardW,cy+55,0xAA21172F);
            c.fill(cx,cy,cx+3,cy+55,COLORS[i]);
            c.fill(cx+10,cy+9,cx+39,cy+38,0xFF382449);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal(String.valueOf(i+1)),cx+24,cy+20,COLORS[i]);
            c.drawTextWithShadow(textRenderer,Text.literal(PAGES[i]),cx+48,cy+10,0xFFF5ECFF);
            c.drawTextWithShadow(textRenderer,Text.literal(SUB[i]),cx+48,cy+27,0xFFB9A8CC);
        }
        c.drawTextWithShadow(textRenderer,Text.literal("BIKI MOD  •  PERSONALIZACJA"),x+18,bottom-18,0xFF78668E);
        super.render(c,mx,my,delta);
    }
    @Override public boolean shouldPause(){return false;}

    private static final class CategoryScreen extends Screen{
        private final String page;private float intro;
        CategoryScreen(String page){super(Text.literal("BIKI / "+page));this.page=page;}
        @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.12f);}
        @Override protected void init(){
            int x=width/2-132,y=page.equals("SPOTIFY")?height/2-35:height/2-75;
            switch(page){
                case "HUD"->{
                    toggle("HUD",()->BikiModClient.hudEnabled,BikiModClient::setHudEnabled,x,y);
                    toggle("LICZNIK CPS",()->BikiModClient.cpsEnabled,BikiModClient::setCpsEnabled,x,y+34);
                    toggle("KLAWISZE WASD + MYSZ",()->BikiModClient.keystrokesEnabled,BikiModClient::setKeystrokesEnabled,x,y+68);
                    toggle("WŁASNY CELOWNIK",()->BikiModClient.customCrosshairEnabled,BikiModClient::setCustomCrosshairEnabled,x,y+102);
                    action("EDYTUJ UKŁAD HUD",()->{if(client!=null)client.setScreen(new BikiHudEditorScreen());},x,y+136);
                }
                case "WYDAJNOŚĆ"->toggle("OPTYMALIZACJA BIKI",()->BikiModClient.performanceEnabled,BikiModClient::setPerformanceEnabled,x,y);
                case "STEROWANIE"->{
                    toggle("DŹWIĘKI KLAWISZY",()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+34);
                }
                case "DŹWIĘKI"->{
                    toggle("DŹWIĘK UDERZENIA",()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    toggle("DŹWIĘK STAWIANIA BLOKÓW",()->BikiClientFeatures.placeSounds,v->BikiClientFeatures.placeSounds=v,x,y+34);
                    toggle("DŹWIĘKI KLAWISZY",()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y+68);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+102);
                    action("STYL: "+BikiClientFeatures.styleName(),()->{BikiClientFeatures.nextStyle();if(client!=null)client.setScreen(new CategoryScreen(page));},x,y+112);
                    action("GŁOŚNOŚĆ  −  (5%)",()->BikiClientFeatures.changeVolume(-0.05f),x,y+140);
                    action("GŁOŚNOŚĆ  +  (5%)",()->BikiClientFeatures.changeVolume(0.05f),x,y+168);
                }
                case "WALKA"->{
                    toggle("DŹWIĘKI UDERZENIA",()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    toggle("HITBOXY",()->BikiClientFeatures.hitboxes,v->{BikiClientFeatures.hitboxes=v;if(client!=null)client.getEntityRenderDispatcher().setRenderHitboxes(v);},x,y+34);
                }
                case "WIZUALNE"->{
                    toggle("LOGO BIKI",()->BikiModClient.showLogo,BikiModClient::setShowLogo,x,y);
                    toggle("HITBOXY",()->BikiClientFeatures.hitboxes,v->{BikiClientFeatures.hitboxes=v;if(client!=null)client.getEntityRenderDispatcher().setRenderHitboxes(v);},x,y+34);
                }
                case "SPOTIFY"->{
                    action("POPRZEDNI UTWÓR",BikiClientFeatures::spotifyPrevious,x,y);
                    action("ODTWÓRZ / PAUZA",BikiClientFeatures::spotifyPlayPause,x,y+34);
                    action("NASTĘPNY UTWÓR",BikiClientFeatures::spotifyNext,x,y+68);
                }
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("‹  WRÓĆ DO HUBA"),b->{BikiClientFeatures.click(client);if(client!=null)client.setScreen(new BikiHubScreen());})
                .dimensions(width/2-105,height/2+142,210,23).build());
        }
        private void toggle(String name,BooleanSupplier get,Consumer<Boolean> set,int x,int y){
            addDrawableChild(ButtonWidget.builder(label(name,get.getAsBoolean()),b->{
                boolean v=!get.getAsBoolean();set.accept(v);BikiClientFeatures.save();b.setMessage(label(name,v));BikiClientFeatures.click(client);
            }).dimensions(x,y,264,27).build());
        }
        private Text label(String n,boolean v){return Text.literal(n+"      "+(v?"● WŁ.":"○ WYŁ."));}
        private void action(String name,Runnable run,int x,int y){
            addDrawableChild(ButtonWidget.builder(Text.literal(name+"   ›"),b->{BikiClientFeatures.click(client);run.run();})
                .dimensions(x,y,264,27).build());
        }
        @Override public void render(DrawContext c,int mx,int my,float d){
            int x=width/2-158,y=height/2-111+(int)((1f-intro)*12);
            c.fill(0,0,width,height,0xC9070412);
            c.fill(x-6,y-6,x+322,y+276,0x704D2C7C);
            c.fill(x,y,x+310,y+264,0xF20D0A18);
            c.fill(x,y,x+310,y+3,0xFFB88AFF);c.fill(x+1,y+4,x+309,y+5,0x5547D9E8);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("BIKI  /  "+page),width/2,y+14,0xFFF7EFFF);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal(page.equals("SPOTIFY")?"STEROWANIE APLIKACJĄ SPOTIFY":"USTAWIENIA MODUŁU"),width/2,y+31,0xFFBBA6D8);
            if(page.equals("SPOTIFY")) c.drawCenteredTextWithShadow(textRenderer,Text.literal("Uruchom Spotify na komputerze, aby sterować muzyką"),width/2,y+42,0xFF9F8AB9);
            c.fill(x+15,y+50,x+295,y+51,0x553F3150);
            c.drawTextWithShadow(textRenderer,Text.literal("BIKI MOD  •  ZMIANY ZAPISUJĄ SIĘ W USTAWIENIACH"),x+14,y+245,0xFF8F7BA8);
            super.render(c,mx,my,d);
        }
        @Override public boolean shouldPause(){return false;}
    }
}