package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.util.Identifier;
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

/**
 * Ziple look for the singleplayer and multiplayer screens (side panel like the main menu) and the pause screen,
 * without the buttons nobody needs. Runs after other mods so our layout wins.
 */
public final class BikiMenus {
    private static final Set<String> UNNEEDED = Set.of("selectWorld.recreate", "selectServer.direct",
            "menu.sendFeedback", "menu.reportBugs", "menu.feedback", "menu.playerReporting", "menu.server_links");
    private BikiMenus() {}

    /** Side panel buttons in the order they are stacked; the first two are the big ones. */
    private static final List<String> SIDE = List.of("selectWorld.select", "selectServer.select", "selectWorld.create", "selectServer.add",
            "selectWorld.edit", "selectServer.edit", "selectWorld.delete", "selectServer.delete", "selectServer.refresh", "gui.back", "gui.cancel");

    /** True when some other main menu is up, vanilla or from another mod. */
    static boolean isForeignTitle(MinecraftClient mc) {
        Screen s = mc.currentScreen;
        if (s == null || s instanceof BikiTitleScreen) return false;
        return s instanceof TitleScreen || (mc.world == null && s.getClass().getSimpleName().matches("(?i).*(titlescreen|mainmenu).*"));
    }

    private static int side(Screen screen) { return Math.max(134, Math.min(170, screen.width / 4)); }

    static void register() {
        Identifier last = Identifier.of("biki_mod", "last");
        ScreenEvents.AFTER_INIT.addPhaseOrdering(Event.DEFAULT_PHASE, last);
        ScreenEvents.AFTER_INIT.register(last, (client, screen, width, height) -> {
            boolean list = screen instanceof SelectWorldScreen || screen instanceof MultiplayerScreen;
            if (!list && !(screen instanceof GameMenuScreen)) return;
            tidy(screen, list);
            if (list) arrange(screen);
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
        if (list) return;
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

    private static void arrange(Screen screen) {
        int side = side(screen), y = 46, placed = 0;
        List<ClickableWidget> ours = new ArrayList<>();
        for (ClickableWidget w : Screens.getButtons(screen)) {
            if (w instanceof ButtonWidget && SIDE.contains(key(w))) ours.add(w);
            else if (w instanceof TextFieldWidget) w.setX(side + (screen.width - side - w.getWidth()) / 2);
        }
        ours.sort((a, b) -> Integer.compare(SIDE.indexOf(key(a)), SIDE.indexOf(key(b))));
        for (ClickableWidget w : ours) {
            boolean big = placed++ < 2;
            w.setX(10);
            w.setY(y);
            w.setWidth(side - 20);
            ((gg.biki.mod.mixin.ClickableHeight) w).biki$height(big ? 24 : 19);
            y += big ? 28 : 23;
        }
        for (var child : screen.children()) if (child instanceof EntryListWidget<?> entries) moveList(screen, entries, side);
    }

    private static void moveList(Screen screen, EntryListWidget<?> entries, int side) {
        entries.setX(side);
        entries.setWidth(screen.width - side);
    }

    private static void paint(MinecraftClient mc, Screen screen, DrawContext c) {
        boolean list = screen instanceof SelectWorldScreen || screen instanceof MultiplayerScreen;
        if (list) {
            int side = side(screen);
            c.fill(0, 0, side, screen.height, 0xE60D1B12);
            c.fill(side, 0, side + 1, screen.height, 0xFF36804F);
        }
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
        if (list) c.drawText(mc.textRenderer, Text.literal("CLIENT"), 30, 29, 0xFF7DF4A5, false);
    }
}
