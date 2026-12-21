package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** "Bow and tip your cap" emote. Local only: other players do not see it yet. */
public final class BikiEmote {
    public static final long DURATION = 2600;
    private static long startMs = -1;
    private static Perspective previous;
    private static boolean keyWasDown;
    private BikiEmote() {}

    public static void start(MinecraftClient mc) {
        if (mc.player == null || active()) return;
        startMs = System.currentTimeMillis();
        previous = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
    }
    public static boolean active() { return startMs >= 0 && System.currentTimeMillis() - startMs < DURATION; }
    public static long time() { return System.currentTimeMillis() - startMs; }
    /** 0 to 1: eases in during the first 0.45 s and out during the last 0.5 s. */
    public static float strength() {
        long t = time();
        float f = Math.max(0f, Math.min(1f, Math.min(t / 450f, (DURATION - t) / 500f)));
        return f * f * (3f - 2f * f);
    }
    public static boolean capInHand() { long t = time(); return t > 700 && t < DURATION - 500; }

    public static void tick(MinecraftClient mc) {
        boolean down = mc.currentScreen == null && mc.player != null
                && InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_B);
        if (down && !keyWasDown) start(mc);
        keyWasDown = down;
        if (previous != null && !active()) {
            mc.options.setPerspective(previous);
            previous = null;
            startMs = -1;
        }
    }
}
