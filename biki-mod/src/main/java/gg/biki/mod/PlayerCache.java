package gg.biki.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Which nearby players use BIKI, what they wear, own and dance. */
public final class PlayerCache {
    public record Item(String id, String category, String assetUrl) {}
    public record Badge(String nickname, String role) { public boolean owner() { return "owner".equalsIgnoreCase(role); } }
    private final Map<UUID, List<Item>> equipped = new ConcurrentHashMap<>();
    private final Map<UUID, Badge> badges = new ConcurrentHashMap<>();
    private final Map<UUID, Long> seenEmotes = new ConcurrentHashMap<>();
    private final Set<String> owned = ConcurrentHashMap.newKeySet();
    private final BikiApi api; private int ticks; private UUID announced;
    public PlayerCache(BikiApi api) { this.api = api; }

    /** Used by the automated test run, so screenshots show the cosmetics. */
    void debugWear(UUID u, String... idAndCategory) {
        List<Item> items = new ArrayList<>();
        for (int i = 0; i + 1 < idAndCategory.length; i += 2) items.add(new Item(idAndCategory[i], idAndCategory[i + 1], ""));
        equipped.put(u, items);
        owned.addAll(BikiCatalog.EMOTES.keySet());
    }

    public boolean isBiki(UUID u) { return badge(u) != null; }
    public Badge badge(UUID u) {
        Badge b = badges.get(u);
        if (b != null) return b;
        // You run BIKI yourself, so you always get the logo even before the server knows you.
        var player = MinecraftClient.getInstance().player;
        return player != null && player.getUuid().equals(u) ? new Badge(player.getGameProfile().getName(), "user") : null;
    }
    public List<Item> items(UUID u) {
        List<Item> known = equipped.get(u);
        var player = MinecraftClient.getInstance().player;
        var config = BikiModClient.config;
        if (player == null || config == null || config.worn == null || !player.getUuid().equals(u)) return known == null ? List.of() : known;
        // The server only links cosmetics to your account nick: on any other nick it answers with an empty
        // list. Then what the launcher says you wear counts. Masks are only ever known to the launcher.
        boolean server = known != null && !known.isEmpty();
        List<Item> mine = new ArrayList<>(server ? known : List.of());
        for (BikiConfig.Worn w : config.worn) {
            if (w == null || w.id == null || w.category == null || server && !w.id.startsWith("bk-mask-")) continue;
            mine.add(new Item(w.id, w.category, ""));
        }
        return mine;
    }
    public Item first(UUID u, String category) { for (Item i : items(u)) if (i.category().equals(category)) return i; return null; }
    public boolean owns(String id) { return owned.contains(id); }

    private static String hex(UUID u) { return u.toString().replace("-", ""); }
    private static UUID fromHex(String h) { return UUID.fromString(h.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")); }

    public void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || ++ticks % 40 != 0) return; // every two seconds
        UUID self = mc.player.getUuid();
        if (!self.equals(announced)) { // also after switching accounts in game
            announced = self; owned.clear();
            JsonObject me = new JsonObject();
            me.addProperty("uuid", hex(self));
            me.addProperty("nickname", mc.player.getGameProfile().getName());
            api.request("POST", "/api/mod/announce", me);
        }
        JsonArray list = new JsonArray();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("uuid", hex(p.getUuid()));
            entry.addProperty("nickname", p.getGameProfile().getName());
            list.add(entry);
            if (list.size() >= 50) break;
        }
        JsonObject body = new JsonObject(); body.add("players", list);
        api.request("POST", "/api/mod/badges", body).thenAccept(r -> mc.execute(() -> read(r, self)));
    }

    private void read(JsonObject r, UUID self) {
        if (!r.has("badges") || !r.get("badges").isJsonArray()) return;
        Map<UUID, Badge> found = new HashMap<>();
        for (JsonElement e : r.getAsJsonArray("badges")) {
            try {
                JsonObject b = e.getAsJsonObject();
                found.put(fromHex(b.get("uuid").getAsString()), new Badge(b.get("nickname").getAsString(), b.get("role").getAsString()));
            } catch (Exception ignored) {}
        }
        badges.clear(); badges.putAll(found); equipped.clear();
        if (!r.has("cosmetics") || !r.get("cosmetics").isJsonArray()) return;
        for (JsonElement e : r.getAsJsonArray("cosmetics")) {
            try {
                JsonObject c = e.getAsJsonObject();
                UUID u = fromHex(c.get("uuid").getAsString());
                List<Item> items = new ArrayList<>();
                for (JsonElement i : c.getAsJsonArray("items")) {
                    JsonObject item = i.getAsJsonObject();
                    items.add(new Item(item.get("id").getAsString(), item.get("category").getAsString(),
                            item.has("assetUrl") ? item.get("assetUrl").getAsString() : ""));
                }
                equipped.put(u, List.copyOf(items));
                if (u.equals(self) && c.has("owned")) {
                    owned.clear();
                    for (JsonElement id : c.getAsJsonArray("owned")) owned.add(id.getAsString());
                }
                if (!u.equals(self) && c.has("emote") && c.get("emote").isJsonObject()) {
                    JsonObject emote = c.getAsJsonObject("emote");
                    long at = emote.get("at").getAsLong();
                    Long last = seenEmotes.put(u, at);
                    if (last == null || last != at) BikiEmote.play(u, emote.get("id").getAsString());
                }
            } catch (Exception ignored) {}
        }
    }
}
