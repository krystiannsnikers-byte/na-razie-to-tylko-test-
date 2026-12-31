package gg.biki.mod;

import com.google.gson.JsonObject;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Emotes of every visible player, the V wheel key and aura particles. */
public final class BikiEmote {
    public record Playing(String id, long start, long frozen) {
        public Playing(String id, long start) { this(id, start, -1); }
        public long time() { return frozen >= 0 ? frozen : System.currentTimeMillis() - start; }
        public long duration() { return BikiCatalog.EMOTES.get(id).duration(); }
        /** 0 to 1 with smooth ease in and out. */
        public float strength() {
            long t = time();
            float f = Math.max(0f, Math.min(1f, Math.min(t / 450f, (duration() - t) / 500f)));
            return f * f * (3f - 2f * f);
        }
    }
    private static final Map<UUID, Playing> PLAYING = new ConcurrentHashMap<>();
    private static Perspective previous;
    /** Set only while a menu draws a posed preview of your skin. */
    public static String preview;
    private static UUID previewPlayer;
    private static boolean keyWasDown;
    private static int ticks;
    private BikiEmote() {}

    public static void preview(UUID player, String id) { previewPlayer = player; preview = id; }

    /** The cape cannot follow moves that tip or flip the whole body, so it is put away for them. */
    public static boolean hidesCape(UUID player) {
        Playing p = get(player);
        return p != null && (p.id().equals("biki-dance") || p.id().equals("bk-breakdance") || p.id().equals("bow"));
    }

    public static Playing get(UUID player) {
        if (preview != null && player.equals(previewPlayer)) {
            long at = (System.currentTimeMillis() % BikiCatalog.EMOTES.get(preview).duration());
            return new Playing(preview, 0, at);
        }
        Playing p = PLAYING.get(player);
        if (p != null && p.time() >= p.duration()) { PLAYING.remove(player, p); return null; }
        return p;
    }
    /** Used for emotes of other players received from the server. */
    public static void play(UUID player, String id) {
        if (BikiCatalog.EMOTES.containsKey(id)) PLAYING.put(player, new Playing(id, System.currentTimeMillis()));
    }

    public static void start(MinecraftClient mc, String id) {
        if (mc.player == null || !BikiCatalog.EMOTES.containsKey(id)) return;
        play(mc.player.getUuid(), id);
        if (previous == null) previous = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
        if (BikiModClient.online() && (!BikiCatalog.free(id) || id.equals("bow"))) { // the server does not know the new free ones
            JsonObject body = new JsonObject();
            body.addProperty("uuid", mc.player.getUuid().toString().replace("-", ""));
            body.addProperty("emote", id);
            BikiModClient.api.request("POST", "/api/mod/emote", body);
        }
    }

    public static void tick(MinecraftClient mc) {
        boolean down = mc.currentScreen == null && mc.player != null
                && InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_V);
        if (down && !keyWasDown) mc.setScreen(new BikiWheelScreen());
        keyWasDown = down;
        if (mc.player != null && previous != null) {
            // Moving or attacking ends your own emote at once, so it never gets in the way of a fight.
            if (mc.currentScreen == null && (mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
                    || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed()
                    || mc.options.jumpKey.isPressed() || mc.options.attackKey.isPressed())) PLAYING.remove(mc.player.getUuid());
            if (get(mc.player.getUuid()) == null) { mc.options.setPerspective(previous); previous = null; }
        }
        if (++ticks % 3 == 0) auras(mc);
    }

    private static void auras(MinecraftClient mc) {
        ClientWorld world = mc.world;
        if (world == null || BikiModClient.players == null) return;
        for (PlayerEntity p : world.getPlayers()) {
            PlayerCache.Item aura = BikiModClient.players.first(p.getUuid(), "auras");
            if (aura == null || p.isInvisible()) continue;
            // Your own aura would cover the screen in first person.
            if (p == mc.player && mc.options.getPerspective().isFirstPerson()) continue;
            Vector3f color = aura.id().equals("bk-aura-frost") ? new Vector3f(0.55f, 0.9f, 1f) : new Vector3f(0.7f, 0.35f, 1f);
            double angle = ticks * 0.18;
            for (int i = 0; i < 2; i++) {
                double a = angle + i * Math.PI, y = p.getY() + 0.15 + ((ticks / 3 + i * 7) % 14) * 0.13;
                world.addImportantParticle(new DustParticleEffect(color, 0.8f), true,
                        p.getX() + Math.cos(a) * 0.7, y, p.getZ() + Math.sin(a) * 0.7, 0, 0, 0);
            }
        }
    }
}
