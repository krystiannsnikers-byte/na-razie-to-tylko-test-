package gg.biki.mod;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Local BIKI MOD preferences plus optional short-lived account connection data. */
public final class BikiConfig {
    public String apiUrl, token, uuid, nickname;
    public boolean hudEnabled = true;
    public boolean showLogo = true;
    public boolean performanceEnabled = true;
    public boolean keystrokesEnabled = true;
    public boolean cpsEnabled = true;
    public boolean customCrosshairEnabled = false;
    public boolean fpsShown = true, pingShown = true, coordsShown = true, armorShown = true, effectsShown = true;
    public boolean autoSprint = false, zoomEnabled = true;
    public boolean potato() { return performanceEnabled && "POTATO".equals(performancePreset); }
    public int hudStyle = 0;
    /** The 27 backpack slots under your equipment. */
    public boolean eqBackpack = false;
    public boolean blockOverlay = true;
    public boolean tntTimer = true, freeLook = true, noParticles = false, hideFarItems = false;
    public int theme = 0, hudBackground = 2, hudSize = 2, crossShape = 0, crossColor = 0, crossSize = 2, zoomLevel = 4;
    public boolean clockShown = true, comboShown = true, countsShown = true;
    public boolean speedShown = false, biomeShown = false, sessionShown = false, noRain = false, lowFire = true;
    public String performancePreset = "LOW";
    /** Emotes on the eight places of the wheel; empty text means a free place. */
    public String[] slots;
    /** Written by the launcher from your account at every start, so bought things work on any no-premium nick. */
    public String[] owned;
    public java.util.List<Worn> worn;
    public static final class Worn { public String id, category; }

    public String[] wheel() {
        if (slots == null || slots.length != 8) {
            slots = new String[]{"bow", "bk-moonwalk", "biki-dance", "bk-breakdance", "biki-walk", "bk-robot", "", ""};
        }
        if (!newEmotes) { // the free dances take the empty places once
            newEmotes = true;
            for (String id : new String[]{"bk-takel", "bk-floss"}) {
                if (java.util.Arrays.asList(slots).contains(id)) continue;
                for (int i = 0; i < slots.length; i++) if (slots[i].isEmpty()) { slots[i] = id; break; }
            }
        }
        return slots;
    }
    public boolean newEmotes = false;
    /** Chosen mask (see BikiMasks), empty for none. */
    public String mask = "";

    public boolean cornerLogo = true, waypoints = true, fullbright = false, itemPhysics = false, hideBossbar = false, chatStack = true;
    /** See BikiExtras; 0 is the normal game. */
    public int hitColor = 0, timeMode = 0, scoreboard = 0;

    public boolean ownNick = true, nickHearts = true, rainbow = false, lowHpPulse = false, armorAlarm = false;
    public int trail = 0, outlineColor = 0;

    public boolean connected() { return apiUrl != null && !apiUrl.isBlank(); }

    public static BikiConfig load() {
        try {
            Path p = FabricLoader.getInstance().getConfigDir().resolve("biki-mod.json");
            if (!Files.exists(p)) return new BikiConfig();
            Gson gson = new Gson();
            BikiConfig c = gson.fromJson(Files.readString(p), BikiConfig.class);
            if (c == null) c = new BikiConfig();
            Path session = FabricLoader.getInstance().getConfigDir().resolve("biki-mod.json");
            if (Files.exists(session)) {
                BikiConfig auth = gson.fromJson(Files.readString(session), BikiConfig.class);
                if (auth != null) { c.apiUrl = auth.apiUrl; c.token = auth.token; c.uuid = auth.uuid; c.owned = auth.owned; c.worn = auth.worn; }
            }
            return c;
        } catch (Exception e) { return new BikiConfig(); }
    }

    public void save() {
        try {
            Path p = FabricLoader.getInstance().getConfigDir().resolve("biki-mod.json");
            Files.createDirectories(p.getParent());
            Files.writeString(p, new Gson().toJson(this));
        } catch (Exception ignored) {}
    }
}
