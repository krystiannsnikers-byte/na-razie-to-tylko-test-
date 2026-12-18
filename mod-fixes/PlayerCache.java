package gg.biki.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Which nearby players use BIKI, what they wear, and which animations they just started. */
public final class PlayerCache {
    public record Item(String id, String category, String assetUrl) {}
    public record Badge(String nickname, String role) { public boolean owner() { return "owner".equalsIgnoreCase(role); } }
    private final Map<UUID, List<Item>> equipped = new ConcurrentHashMap<>();
    private final Map<UUID, Badge> badges = new ConcurrentHashMap<>();
    private final BikiApi api; private int ticks;
    public PlayerCache(BikiApi api, AnimationManager anims) { this.api = api; }

    public boolean isBiki(UUID u) { return badges.containsKey(u); }
    public Badge badge(UUID u) { return badges.get(u); }
    public List<Item> items(UUID u) { return equipped.getOrDefault(u, List.of()); }
    public Item first(UUID u, String category) { for (Item i : items(u)) if (i.category().equals(category)) return i; return null; }

    private static String hex(UUID u) { return u.toString().replace("-", ""); }
    private static UUID fromHex(String h) { return UUID.fromString(h.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")); }

    public void tick(MinecraftClient mc) {
        if (mc.world == null || ++ticks % 100 != 0) return;
        JsonArray badgePlayers = new JsonArray();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("uuid", hex(p.getUuid()));
            entry.addProperty("nickname", p.getGameProfile().getName());
            badgePlayers.add(entry);
        }
        JsonObject badgeBody = new JsonObject(); badgeBody.add("players", badgePlayers);
        api.request("POST", "/api/mod/badges", badgeBody).thenAccept((r) -> {
            if (!r.has("badges") || !r.get("badges").isJsonArray()) return;
            Set<UUID> found = new HashSet<>();
            for (JsonElement e : r.getAsJsonArray("badges")) {
                JsonObject b = e.getAsJsonObject();
                try {
                    UUID u = fromHex(b.get("uuid").getAsString());
                    badges.put(u, new Badge(b.get("nickname").getAsString(), b.get("role").getAsString()));
                    found.add(u);
                } catch (Exception ignored) {}
            }
            for (AbstractClientPlayerEntity p : mc.world.getPlayers()) if (!found.contains(p.getUuid())) { badges.remove(p.getUuid()); equipped.remove(p.getUuid()); }
            if (r.has("cosmetics") && r.get("cosmetics").isJsonArray()) {
                for (JsonElement e : r.getAsJsonArray("cosmetics")) {
                    try {
                        JsonObject c = e.getAsJsonObject();
                        UUID u = fromHex(c.get("uuid").getAsString());
                        List<Item> items = new ArrayList<>();
                        JsonArray arr = c.getAsJsonArray("items");
                        if (arr != null) for (JsonElement itemElement : arr) {
                            JsonObject item = itemElement.getAsJsonObject();
                            String asset = item.has("assetUrl") ? item.get("assetUrl").getAsString() : "";
                            if (!asset.isBlank()) items.add(new Item(item.get("id").getAsString(), item.get("category").getAsString(), asset));
                        }
                        equipped.put(u, List.copyOf(items));
                    } catch (Exception ignored) {}
                }
            }
        });
    }
}
