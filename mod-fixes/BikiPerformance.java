package gg.biki.mod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.ParticlesMode;

/** Applies safe client-side quality presets; no game files or server settings are changed. */
public final class BikiPerformance {
    public enum Preset { LOW, BALANCED, QUALITY }
    private BikiPerformance() {}

    public static boolean apply(MinecraftClient client, Preset preset) {
        if (client == null || client.options == null || preset == null) return false;
        int view = switch (preset) { case LOW -> 4; case BALANCED -> 8; case QUALITY -> 12; };
        int simulation = switch (preset) { case LOW -> 4; case BALANCED -> 6; case QUALITY -> 8; };
        boolean shadows = preset == Preset.QUALITY;
        double entityDistance = switch (preset) { case LOW -> 0.5; case BALANCED -> 0.75; case QUALITY -> 1.0; };
        client.options.getViewDistance().setValue(view);
        client.options.getSimulationDistance().setValue(simulation);
        client.options.getEntityShadows().setValue(shadows);
        client.options.getEntityDistanceScaling().setValue(entityDistance);
        client.options.getParticles().setValue(preset == Preset.LOW ? ParticlesMode.MINIMAL : preset == Preset.BALANCED ? ParticlesMode.DECREASED : ParticlesMode.ALL);
        client.options.getCloudRenderMode().setValue(preset == Preset.LOW ? CloudRenderMode.OFF : preset == Preset.BALANCED ? CloudRenderMode.FAST : CloudRenderMode.FANCY);
        client.options.write();
        return true;
    }
}
