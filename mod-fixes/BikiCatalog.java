package gg.biki.mod;

import java.util.LinkedHashMap;
import java.util.Map;

/** Cosmetics built into the mod. Ids match the products on the BIKI website. */
public final class BikiCatalog {
    public record Emote(String name, long duration, int color) {}
    public static final Map<String, Emote> EMOTES = new LinkedHashMap<>();
    static {
        EMOTES.put("bow", new Emote("Ukłon z czapką", 2600, 0xFFC77DFF));
        EMOTES.put("biki-dance", new Emote("Pochył MJ", 5000, 0xFFFF6FAE));
        EMOTES.put("biki-walk", new Emote("Funky Groove", 6000, 0xFF5BE0C0));
        EMOTES.put("bk-robot", new Emote("Robot", 6000, 0xFF6FB6FF));
    }
    private BikiCatalog() {}
}
