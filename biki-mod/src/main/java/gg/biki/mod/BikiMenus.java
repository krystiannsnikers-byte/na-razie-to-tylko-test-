package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Ziple look for the singleplayer, multiplayer and pause screens, without the buttons nobody needs. */
public final class BikiMenus {
    private static final Set<String> UNNEEDED = Set.of("selectWorld.recreate", "selectServer.direct",
            "menu.sendFeedback", "menu.reportBugs", "menu.feedback", "menu.playerReporting", "menu.server_links");
    private BikiMenus() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            boolean list = screen instanceof SelectWorldScreen || screen instanceof MultiplayerScreen;
            if (!list && !(screen instanceof GameMenuScreen)) return;
            tidy(screen, list);
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) -> paint(client, s, context));
        });
    }

    private static String key(ClickableWidget w) {
        return w.getMessage().getContent() instanceof TranslatableTextContent t ? t.getKey() : "";
    }

    private static void tidy(Screen screen, boolean list) {
        List<ClickableWidget> widgets = Screens.getButtons(screen);
        List<ClickableWidget> removed = new ArrayList<>();
        for (ClickableWidget w : widgets) if (w instanceof ButtonWidget && UNNEEDED.contains(key(w))) removed.add(w);
        if (removed.isEmpty()) return;
        widgets.removeAll(removed);
        if (list) {
            // Spread what is left of each bottom row evenly over the same 308 pixels.
            Map<Integer, List<ClickableWidget>> rows = new LinkedHashMap<>();
            for (ClickableWidget w : widgets) if (w instanceof ButtonWidget) rows.computeIfAbsent(w.getY(), y -> new ArrayList<>()).add(w);
            for (ClickableWidget gone : removed) {
                List<ClickableWidget> row = rows.get(gone.getY());
                if (row == null) continue;
                row.sort((a, b) -> Integer.compare(a.getX(), b.getX()));
                int width = (308 - 4 * (row.size() - 1)) / row.size(), x = screen.width / 2 - 154;
                for (ClickableWidget w : row) { w.setX(x); w.setWidth(width); x += width + 4; }
            }
        } else {
            // Close the gap when a whole row of the pause menu disappeared.
            List<Integer> gaps = new ArrayList<>();
            for (ClickableWidget gone : removed) {
                int y = gone.getY();
                if (!gaps.contains(y) && widgets.stream().noneMatch(w -> w.getY() == y)) gaps.add(y);
            }
            for (ClickableWidget w : widgets) {
                int above = 0;
                for (int y : gaps) if (y < w.getY()) above++;
                if (above > 0) w.setY(w.getY() - 24 * above);
            }
        }
    }

    private static void paint(MinecraftClient mc, Screen screen, DrawContext c) {
        for (ClickableWidget w : Screens.getButtons(screen)) {
            if (!(w instanceof ButtonWidget) || !w.visible) continue;
            int x = w.getX(), y = w.getY(), bw = w.getWidth(), bh = w.getHeight();
            boolean on = w.active && w.isSelected();
            String key = key(w);
            boolean main = key.equals("selectWorld.select") || key.equals("selectServer.select") || key.equals("menu.returnToGame");
            int fill = !w.active ? 0xFF1A211D : main ? (on ? 0xFF6BEE9A : Ui.ACCENT) : on ? 0xFF35553F : 0xFF1F2E25;
            Ui.round(c, x, y, bw, bh, 5, on ? 0xFFB8F7CE : 0xFF35664A);
            Ui.round(c, x + 1, y + 1, bw - 2, bh - 2, 4, fill);
            int color = !w.active ? 0xFF6C7A71 : main ? 0xFF06220F : 0xFFFFFFFF;
            String label = mc.textRenderer.trimToWidth(w.getMessage().getString(), bw - 6);
            c.drawText(mc.textRenderer, Text.literal(label), x + (bw - mc.textRenderer.getWidth(label)) / 2, y + (bh - 8) / 2, color, false);
        }
        Ui.logo(c, 16, 15, 9, 1f);
        Ui.word(c, "ZIPLE", 29, 8, 2, Ui.TEXT);
    }
}
