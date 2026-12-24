package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;

/** 360 camera: while the key is held the mouse turns only the camera, the player keeps looking where they were. */
public final class BikiFreeLook {
    private static boolean active;
    private static float yaw, pitch;
    private static Perspective previous;
    private BikiFreeLook() {}

    public static boolean active() { return active; }
    public static float yaw() { return yaw; }
    public static float pitch() { return pitch; }

    static void set(MinecraftClient mc, boolean on) {
        if (on == active || mc.player == null) { if (mc.player == null) active = false; return; }
        if (on) {
            yaw = mc.player.getYaw();
            pitch = mc.player.getPitch();
            previous = mc.options.getPerspective();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        } else {
            mc.options.setPerspective(previous);
        }
        active = on;
    }

    /** Mouse movement, in the same units vanilla uses for turning the player. */
    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }
}
