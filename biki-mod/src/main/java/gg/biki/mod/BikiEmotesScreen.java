package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.List;
import java.util.Locale;

/** Emote window: the wheel on the left, every emote on the right. Click a card to put it on the wheel. */
public final class BikiEmotesScreen extends Screen {
    private TextFieldWidget search;
    private int px, py, pw, ph, cardW, cardH, columns, gridX;

    public BikiEmotesScreen() { super(Text.literal("Emotki")); }

    @Override protected void init() {
        pw = Math.min(width - 20, 440);
        ph = Math.min(height - 20, 270);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        search = new TextFieldWidget(textRenderer, px + pw / 2 - 52, py + 13, 140, 12, Text.literal("Szukaj"));
        search.setDrawsBackground(false);
        search.setPlaceholder(Text.literal("Szukaj emotek"));
        addDrawableChild(search);
        gridX = px + 166;
        columns = 3;
        cardW = (pw - 176 - 12) / columns;
        cardH = Math.min(96, (ph - 46 - 6) / 2);
    }

    private List<String> ids() {
        String q = search.getText().toLowerCase(Locale.ROOT).trim();
        return BikiCatalog.EMOTES.keySet().stream().filter(id -> BikiCatalog.EMOTES.get(id).name().toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    private static int slotOf(String id) {
        String[] slots = BikiModClient.config.wheel();
        for (int i = 0; i < slots.length; i++) if (slots[i].equals(id)) return i;
        return -1;
    }
    private int ringX() { return px + 84; }
    private int ringY() { return py + 116; }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {}
    @Override public void render(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x77000000);
        Ui.round(c, px, py, pw, ph, 8, Ui.BG);
        c.drawText(textRenderer, Text.literal("Emotki"), px + 14, py + 14, Ui.TEXT, false);
        Ui.round(c, px + pw / 2 - 70, py + 8, 168, 20, 6, Ui.CARD);
        Ui.icon(c, Ui.SEARCH, px + pw / 2 - 63, py + 15, 1, Ui.MUTED);
        Ui.round(c, px + pw - 28, py + 8, 20, 20, 5, Ui.inside(mx, my, px + pw - 28, py + 8, 20, 20) ? 0xFF8A2E4A : Ui.CARD);
        Ui.icon(c, Ui.CLOSE, px + pw - 21, py + 15, 1, Ui.TEXT);

        BikiRing.draw(c, ringX(), ringY(), 34, 76, BikiRing.slotAt(mx, my, ringX(), ringY(), 34, 76));
        c.drawCenteredTextWithShadow(textRenderer, Text.literal("PPM = usuń"), ringX(), py + 200, Ui.MUTED);

        List<String> ids = ids();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            BikiCatalog.Emote emote = BikiCatalog.EMOTES.get(id);
            int x = gridX + (i % columns) * (cardW + 6), y = py + 36 + (i / columns) * (cardH + 6);
            boolean owned = BikiCatalog.owned(id), hover = Ui.inside(mx, my, x, y, cardW, cardH);
            Ui.round(c, x, y, cardW, cardH, 6, hover ? Ui.CARD_HOVER : Ui.CARD);
            BikiRing.figure(c, id, x + 6, y + 4, cardW - 12, cardH - 20);
            c.drawCenteredTextWithShadow(textRenderer, Text.literal(textRenderer.trimToWidth(emote.name(), cardW - 4)), x + cardW / 2, y + cardH - 13,
                    owned ? Ui.TEXT : Ui.MUTED);
            int slot = slotOf(id);
            if (slot >= 0 && owned) {
                Ui.round(c, x + 5, y + 5, 11, 11, 5, 0xFFFFFFFF);
                c.drawText(textRenderer, Text.literal(String.valueOf(slot + 1)), x + 8, y + 7, 0xFF17131F, false);
            }
            if (!owned) c.drawText(textRenderer, Text.literal("SKLEP"), x + 5, y + 6, Ui.ACCENT_2, false);
        }
        super.render(c, mx, my, delta);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (Ui.inside(mx, my, px + pw - 28, py + 8, 20, 20)) { close(); return true; }
        String[] slots = BikiModClient.config.wheel();
        int ring = BikiRing.slotAt(mx, my, ringX(), ringY(), 34, 76);
        if (ring >= 0) {
            if (button == 1) { slots[ring] = ""; BikiModClient.config.save(); }
            return true;
        }
        List<String> ids = ids();
        for (int i = 0; i < ids.size(); i++) {
            int x = gridX + (i % columns) * (cardW + 6), y = py + 36 + (i / columns) * (cardH + 6);
            if (!Ui.inside(mx, my, x, y, cardW, cardH)) continue;
            String id = ids.get(i);
            if (!BikiCatalog.owned(id)) { BikiTitleScreen.openShop(); return true; }
            int slot = slotOf(id);
            if (slot >= 0) slots[slot] = "";
            else for (int s = 0; s < slots.length; s++) if (slots[s].isEmpty()) { slots[s] = id; break; }
            BikiModClient.config.save();
            BikiClientFeatures.click(client);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean shouldPause() { return false; }
}
