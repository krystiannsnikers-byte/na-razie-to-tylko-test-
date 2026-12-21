package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Responsive BIKI HUB dashboard: dark obsidian, violet glow and compact cards. */
public final class BikiHubScreen extends Screen {
    private float intro;
    private static final String[] PAGES={"HUD","WYDAJNOŚĆ","STEROWANIE","DŹWIĘKI","WALKA","WIZUALNE","SPOTIFY","ANIMACJE"};
    private static final String[] SUB={"FPS, ping, XYZ i układ HUD","Lżejsze ustawienia dla słabszego PC","Reakcje klawiatury i myszy","Style, głośność i efekty","Hitboxy i informacje walki","Logo BIKI przy nickach","Sterowanie muzyką na Windows","Ukłon i zdjęcie czapki"};
    private static final int[] COLORS={0xFFB88AFF,0xFF65C7E8,0xFF9A83E8,0xFFE18BBE,0xFFE28B70,0xFF9C85E8,0xFF62D6A5,0xFFC77DFF};
    public BikiHubScreen(){super(Text.literal("BIKI HUB"));}
    @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.10f);}
    private int panelW(){return Math.min(570,Math.max(300,width-24));}
    private int panelX(){return (width-panelW())/2;}
    private int columns(){return panelW()<470?1:2;}
    private int cardW(){return columns()==1?panelW()-34:(panelW()-48)/2;}
    private int rows(){return (PAGES.length+columns()-1)/columns();}
    private int rowH(){return Math.min(62,Math.max(30,(height-145)/rows()));}
    private int cardsY(){return Math.max(100,(height-(rows()*rowH()+104))/2+42);}
    private ButtonWidget closeButton;
    private int closeY(){return Math.min(height-35,cardsY()+rows()*rowH()+6);}
    @Override protected void init(){
        int sx=panelX()+17,sy=cardsY(),cw=cardW(),cols=columns();
        for(int i=0;i<PAGES.length;i++){
            final String page=PAGES[i];int col=i%cols,row=i/cols;
            addDrawableChild(ButtonWidget.builder(Text.literal("✦  "+page+"   ›"),b->{
                BikiClientFeatures.click(client);if(client!=null)client.setScreen(new CategoryScreen(page));
            }).dimensions(sx+col*(cw+14),sy+row*rowH(),cw,rowH()-8).build());
        }
        closeButton=addDrawableChild(ButtonWidget.builder(Text.literal("ZAMKNIJ  ✕"),b->{BikiClientFeatures.click(client);close();})
            .dimensions(width/2-76,closeY(),152,22).build());
    }
    @Override public void renderBackground(DrawContext c,int mx,int my,float delta){}
    @Override public void render(DrawContext c,int mx,int my,float delta){
        float t=1f-(float)Math.pow(1f-intro,3);int px=panelX(),pw=panelW();
        int top=Math.max(12,cardsY()-84)+(int)((1-t)*12),bottom=closeY()+31;
        c.fill(0,0,width,height,0xC9070412);
        c.fill(px-6,top-6,px+pw+6,bottom+6,0x704D2C7C);
        c.fill(px-2,top-2,px+pw+2,bottom+2,0xAA25163B);
        c.fill(px,top,px+pw,bottom,0xF20D0A18);
        c.fill(px,top,px+pw,top+3,0xFFB88AFF);c.fill(px,top+4,px+pw,top+5,0x6647D9E8);
        c.fill(px+15,top+13,px+53,top+51,0xFF39234F);
        c.drawCenteredTextWithShadow(textRenderer,Text.literal("B"),px+34,top+25,0xFFFFD8FF);
        c.drawTextWithShadow(textRenderer,Text.literal("BIKI HUB"),px+65,top+14,0xFFF7EFFF);
        c.drawTextWithShadow(textRenderer,Text.literal("TWÓJ PANEL  •  RIGHT SHIFT"),px+65,top+31,0xFFBBA6D8);
        MinecraftClient mc=MinecraftClient.getInstance();String live="FPS "+mc.getCurrentFps();
        if(mc.player!=null&&mc.getNetworkHandler()!=null){var e=mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());if(e!=null)live+="   •   "+e.getLatency()+" ms";}
        c.drawTextWithShadow(textRenderer,Text.literal(live),px+pw-textRenderer.getWidth(live)-16,top+18,0xFFBFA7E9);
        c.drawTextWithShadow(textRenderer,Text.literal("WYBIERZ MODUŁ"),px+17,top+62,0xFFE9D9FF);
        c.drawTextWithShadow(textRenderer,Text.literal("Ustaw wygląd, sterowanie i wydajność BIKI MOD"),px+17,top+77,0xFF9F8AB9);
        int sx=panelX()+17,cw=cardW(),cols=columns();
        for(int i=0;i<PAGES.length;i++){
            int col=i%cols,row=i/cols,cx=sx+col*(cw+14),cy=cardsY()+row*rowH(),ch=rowH()-8;
            boolean hover=mx>=cx&&mx<cx+cw&&my>=cy&&my<cy+ch;
            c.fill(cx,cy,cx+cw,cy+ch,hover?0xFF3A2757:0xF021172F);c.fill(cx,cy,cx+(hover?6:3),cy+ch,COLORS[i]);
            c.drawTextWithShadow(textRenderer,Text.literal(PAGES[i]),cx+14,cy+(ch>=30?5:(ch-8)/2),0xFFF5ECFF);
            if(ch>=30)c.drawTextWithShadow(textRenderer,Text.literal(textRenderer.trimToWidth(SUB[i],cw-22)),cx+14,cy+ch-13,0xFFB9A8CC);
        }
        c.drawTextWithShadow(textRenderer,Text.literal("BIKI MOD  •  USTAWIENIA ZAPISUJĄ SIĘ AUTOMATYCZNIE"),px+17,bottom-17,0xFF8F7BA8);
        closeButton.render(c,mx,my,delta);
    }
    @Override public boolean shouldPause(){return false;}

    private static final class CategoryScreen extends Screen{
        private final String page;private float intro;
        CategoryScreen(String page){super(Text.literal("BIKI / "+page));this.page=page;}
        @Override public void tick(){super.tick();intro=Math.min(1f,intro+0.12f);}
        @Override protected void init(){
            int x=width/2-132,y=height/2-74;
            switch(page){
                case "HUD"->{
                    toggle("GŁÓWNY HUD",()->BikiModClient.hudEnabled,BikiModClient::setHudEnabled,x,y);
                    toggle("LICZNIK CPS",()->BikiModClient.cpsEnabled,BikiModClient::setCpsEnabled,x,y+34);
                    toggle("KLAWISZE WASD + MYSZ",()->BikiModClient.keystrokesEnabled,BikiModClient::setKeystrokesEnabled,x,y+68);
                    toggle("WŁASNY CELOWNIK",()->BikiModClient.customCrosshairEnabled,BikiModClient::setCustomCrosshairEnabled,x,y+102);
                    action("EDYTUJ I PRZESUWAJ HUD",()->{if(client!=null)client.setScreen(new BikiHudEditorScreen());},x,y+136);
                }
                case "WYDAJNOŚĆ"->{
                    toggle("OPTYMALIZACJA BIKI",()->BikiModClient.performanceEnabled,BikiModClient::setPerformanceEnabled,x,y);
                }
                case "STEROWANIE"->{
                    toggle("DŹWIĘKI KLAWISZY",()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+34);
                }
                case "DŹWIĘKI"->{
                    soundRow("BICIE",BikiClientFeatures.HIT,()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    soundRow("BLOKI",BikiClientFeatures.PLACE,()->BikiClientFeatures.placeSounds,v->BikiClientFeatures.placeSounds=v,x,y+34);
                    soundRow("KLAWISZE",BikiClientFeatures.KEY,()->BikiClientFeatures.keyboardSounds,v->BikiClientFeatures.keyboardSounds=v,x,y+68);
                    toggle("DŹWIĘKI MYSZY",()->BikiClientFeatures.mouseSounds,v->BikiClientFeatures.mouseSounds=v,x,y+102);
                }
                case "WALKA"->{
                    toggle("DŹWIĘKI UDERZENIA",()->BikiClientFeatures.hitSounds,v->BikiClientFeatures.hitSounds=v,x,y);
                    toggle("HITBOXY",()->BikiClientFeatures.hitboxes,v->BikiClientFeatures.hitboxes=v,x,y+34);
                }
                case "WIZUALNE"->toggle("LOGO BIKI PRZY NICKACH",()->BikiModClient.showLogo,BikiModClient::setShowLogo,x,y);
                case "ANIMACJE"->action("UKŁON Z CZAPKĄ (klawisz B)",()->{if(client!=null){client.setScreen(null);BikiEmote.start(client);}},x,y);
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
        private void soundRow(String name,int kind,BooleanSupplier get,Consumer<Boolean> set,int x,int y){
            addDrawableChild(ButtonWidget.builder(shortLabel(name,get.getAsBoolean()),b->{
                boolean v=!get.getAsBoolean();set.accept(v);BikiClientFeatures.save();b.setMessage(shortLabel(name,v));
            }).dimensions(x,y,116,27).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(BikiClientFeatures.styleName(kind)),b->{
                BikiClientFeatures.nextStyle(kind);b.setMessage(Text.literal(BikiClientFeatures.styleName(kind)));
            }).dimensions(x+120,y,92,27).build());
            addDrawableChild(ButtonWidget.builder(Text.literal(BikiClientFeatures.volumePercent(kind)+"%"),b->{
                BikiClientFeatures.nextVolume(kind);b.setMessage(Text.literal(BikiClientFeatures.volumePercent(kind)+"%"));
            }).dimensions(x+216,y,48,27).build());
        }
        private Text shortLabel(String n,boolean v){return Text.literal(n+" "+(v?"●":"○"));}
        private Text label(String n,boolean v){return Text.literal(n+"      "+(v?"● WŁ.":"○ WYŁ."));}
        private void action(String name,Runnable run,int x,int y){
            addDrawableChild(ButtonWidget.builder(Text.literal(name+"   ›"),b->{BikiClientFeatures.click(client);run.run();})
                .dimensions(x,y,264,27).build());
        }
        @Override public void renderBackground(DrawContext c,int mx,int my,float d){}
        @Override public void render(DrawContext c,int mx,int my,float d){
            float t=1f-(float)Math.pow(1f-intro,3);int x=width/2-158,y=height/2-111+(int)((1f-t)*12);
            c.fill(0,0,width,height,0xC9070412);c.fill(x-6,y-6,x+322,y+276,0x704D2C7C);
            c.fill(x,y,x+310,y+264,0xF20D0A18);c.fill(x,y,x+310,y+3,0xFFB88AFF);c.fill(x+1,y+4,x+309,y+5,0x5547D9E8);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal("BIKI  /  "+page),width/2,y+14,0xFFF7EFFF);
            c.drawCenteredTextWithShadow(textRenderer,Text.literal(page.equals("SPOTIFY")?"STEROWANIE APLIKACJĄ SPOTIFY":"USTAWIENIA MODUŁU"),width/2,y+31,0xFFBBA6D8);
            if(page.equals("SPOTIFY"))c.drawCenteredTextWithShadow(textRenderer,Text.literal("Spotify desktop musi być uruchomiony • Windows"),width/2,y+42,0xFF9F8AB9);
            if(page.equals("WYDAJNOŚĆ"))c.drawCenteredTextWithShadow(textRenderer,Text.literal("Optymalizacja nie zmienia pingu serwera"),width/2,y+42,0xFF9F8AB9);
            if(page.equals("WIZUALNE"))c.drawCenteredTextWithShadow(textRenderer,Text.literal("Odznaka własnego gracza; inni wymagają API"),width/2,y+42,0xFF9F8AB9);
            c.fill(x+15,y+50,x+295,y+51,0x553F3150);
            c.drawTextWithShadow(textRenderer,Text.literal("BIKI MOD  •  ZMIANY ZAPISUJĄ SIĘ AUTOMATYCZNIE"),x+14,y+245,0xFF8F7BA8);
            super.render(c,mx,my,d);
        }
        @Override public boolean shouldPause(){return false;}
    }
}