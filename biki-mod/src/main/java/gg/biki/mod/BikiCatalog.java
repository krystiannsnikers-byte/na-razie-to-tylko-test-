package gg.biki.mod;

import java.util.LinkedHashMap;
import java.util.Map;

/** Cosmetics built into the mod. Ids match the products on the BIKI website. */
public final class BikiCatalog {
    public record Emote(String name, long duration, int color) {}
    public static final Map<String, Emote> EMOTES = new LinkedHashMap<>();
    static {
        EMOTES.put("bow", new Emote("Ukłon z czapką", 2600, 0xFFC77DFF));
        EMOTES.put("bk-moonwalk", new Emote("Moonwalk", 7000, 0xFF8FA8FF));
        EMOTES.put("biki-dance", new Emote("Pochył MJ", 5000, 0xFFFF6FAE));
        EMOTES.put("bk-breakdance", new Emote("Breakdance", 6400, 0xFFFFB45E));
        EMOTES.put("biki-walk", new Emote("Funky Groove", 6000, 0xFF5BE0C0));
        EMOTES.put("bk-robot", new Emote("Robot", 6000, 0xFF6FB6FF));
        EMOTES.put("bk-takel", new Emote("Elka", 6000, 0xFF7DF45A));
        EMOTES.put("bk-floss", new Emote("Floss", 6000, 0xFFFFD166));
    }
    /** Built into the mod for everyone. */
    public static boolean free(String id) {
        return id.equals("bow") || id.equals("bk-takel") || id.equals("bk-floss");
    }
    public static boolean owned(String id) {
        if (free(id)) return true;
        String[] account = BikiModClient.config == null ? null : BikiModClient.config.owned;
        if (account != null) for (String a : account) if (id.equals(a)) return true;
        return BikiModClient.players != null && BikiModClient.players.owns(id);
    }
    private BikiCatalog() {}
}
