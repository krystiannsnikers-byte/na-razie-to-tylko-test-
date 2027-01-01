package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

/** Small single-value HUDs. Each one is switched on by itself and can be dragged anywhere. */
public final class BikiHuds {
    public static final class Chip {
        public final String id, name, group, label;
        public final ItemStack icon;
        private final Function<MinecraftClient, String> reader;
        private boolean on;
        private int x = -1, y = -1;
        private String value;
        /** How full the thing is (0..1), drawn as a bar; null when the value has no limit. */
        private Function<MinecraftClient, Float> meter;
        private boolean calm; // progress such as XP: never shown as a warning
        private float level = -1;
        /** Where it was drawn last, for the editor. */
        int bx, by, bw, bh;
        private Chip(String id, String name, String group, String label, Item icon, Function<MinecraftClient, String> reader) {
            this.id = id; this.name = name; this.group = group; this.label = label; this.icon = new ItemStack(icon); this.reader = reader;
        }
        public boolean on() { return on; }
    }

    private static final Map<String, Chip> CHIPS = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("biki-huds.properties");
    private static int ticks;
    private static double reach = -1;
    private static boolean wasDead, loaded;
    private static BlockPos deathPos;
    private BikiHuds() {}

    private static void add(String id, String name, String group, String label, Item icon, Function<MinecraftClient, String> reader) {
        CHIPS.put(id, new Chip(id, name, group, label, icon, reader));
    }
    private static void counter(String id, String name, String group, Item item) {
        add(id, name, group, name, item, mc -> String.valueOf(mc.player.getInventory().count(item)));
    }
    private static void meter(String id, Function<MinecraftClient, Float> reader) { CHIPS.get(id).meter = reader; }
    private static String one(double v) { return String.format(Locale.ROOT, "%.1f", v); }
    private static final long START = System.currentTimeMillis();
    private static float lastHealth, lastDamage;
    private static String cooldown(MinecraftClient mc, Item item) {
        float left = mc.player.getItemCooldownManager().getCooldownProgress(item, 0f);
        return left <= 0 ? "gotowe" : Math.round(left * 100) + "%";
    }
    /** Durability of the most worn armour piece, -1 without armour. */
    static int lowestArmor(MinecraftClient mc) {
        int low = -1;
        for (ItemStack s : mc.player.getInventory().armor) if (s.isDamageable()) {
            int left = (s.getMaxDamage() - s.getDamage()) * 100 / s.getMaxDamage();
            if (low < 0 || left < low) low = left;
        }
        return low;
    }
    static {
        // ---- PvP
        add("cpsl", "CPS lewy", "PvP", "LPM", Items.IRON_SWORD, mc -> BikiHud.leftCps() + " CPS");
        add("cpsr", "CPS prawy", "PvP", "PPM", Items.BOW, mc -> BikiHud.rightCps() + " CPS");
        add("reach", "Zasięg ciosu", "PvP", "Zasięg", Items.STICK, mc -> reach < 0 ? null : one(reach) + " m");
        counter("totems", "Totemy", "PvP", Items.TOTEM_OF_UNDYING);
        counter("gapples", "Złote jabłka", "PvP", Items.GOLDEN_APPLE);
        counter("pearls", "Perły", "PvP", Items.ENDER_PEARL);
        add("server", "Serwer", "Gra", "Serwer", Items.ENDER_EYE, mc -> mc.getCurrentServerEntry() == null ? "singleplayer" : mc.getCurrentServerEntry().address);
        add("deathpos", "Zgon", "Gra", "Zgon", Items.BONE, mc -> deathPos == null ? null : deathPos.getX() + " " + deathPos.getY() + " " + deathPos.getZ());
        add("memory", "Pamięć RAM", "Gra", "RAM", Items.REPEATER, mc -> { Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / 1048576 + " MB"; });
        // ---- more PvP
        add("hp", "Twoje serca", "PvP", "Serca", Items.APPLE, mc -> one((mc.player.getHealth() + mc.player.getAbsorptionAmount()) / 2));
        add("armorpct", "Zbroja %", "PvP", "Zbroja", Items.IRON_CHESTPLATE, mc -> { int low = lowestArmor(mc); return low < 0 ? null : low + "%"; });
        add("tool", "Broń", "PvP", "Broń", Items.NETHERITE_SWORD, mc -> { var s = mc.player.getMainHandStack(); return s.isDamageable() ? String.valueOf(s.getMaxDamage() - s.getDamage()) : null; });
        add("bow", "Naciąg łuku", "PvP", "Łuk", Items.BOW, mc -> mc.player.isUsingItem() && mc.player.getActiveItem().isOf(Items.BOW) ? Math.min(100, mc.player.getItemUseTime() * 5) + "%" : null);
        add("power", "Siła ciosu", "PvP", "Cios", Items.DIAMOND_SWORD, mc -> Math.round(mc.player.getAttackCooldownProgress(0f) * 100) + "%");
        add("pearlcd", "Perła", "PvP", "Perła", Items.ENDER_PEARL, mc -> cooldown(mc, Items.ENDER_PEARL));
        add("shieldcd", "Tarcza", "PvP", "Tarcza", Items.SHIELD, mc -> cooldown(mc, Items.SHIELD));
        add("lastdmg", "Obrażenia", "PvP", "Dostałeś", Items.REDSTONE, mc -> lastDamage <= 0 ? null : one(lastDamage / 2) + " ❤");
        add("bestcombo", "Rekord combo", "PvP", "Rekord", Items.BLAZE_ROD, mc -> "x" + BikiWidgets.best);
        counter("arrows", "Strzały", "PvP", Items.ARROW);
        // ---- more normal play
        add("session", "Czas gry", "Gra", "Grasz", Items.CLOCK, mc -> { long m = (System.currentTimeMillis() - START) / 60000; return m / 60 + ":" + String.format(Locale.ROOT, "%02d", m % 60); });
        add("day", "Dzień świata", "Gra", "Dzień", Items.SUNFLOWER, mc -> String.valueOf(mc.world.getTimeOfDay() / 24000 + 1));
        add("xp", "XP do poziomu", "Gra", "Do lvl", Items.EXPERIENCE_BOTTLE, mc -> String.valueOf(Math.round((1 - mc.player.experienceProgress) * mc.player.getNextLevelExperience())));
        // ---- bars: green when fine, yellow when low, red when it needs attention
        meter("memory", mc -> { Runtime r = Runtime.getRuntime(); return 1f - (r.totalMemory() - r.freeMemory()) / (float) r.maxMemory(); });
    }

    public static List<Chip> all() { load(); return new ArrayList<>(CHIPS.values()); }

    private static void load() {
        if (loaded) return;
        loaded = true;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) { p.load(in); } catch (Exception ignored) { return; }
        for (Chip c : CHIPS.values()) {
            String[] s = p.getProperty(c.id, "").split(",");
            try { if (s.length == 3) { c.on = s[0].equals("1"); c.x = Integer.parseInt(s[1]); c.y = Integer.parseInt(s[2]); } } catch (NumberFormatException ignored) {}
        }
    }
    public static void save() {
        load();
        Properties p = new Properties();
        for (Chip c : CHIPS.values()) p.setProperty(c.id, (c.on ? "1" : "0") + "," + c.x + "," + c.y);
        try { Files.createDirectories(FILE.getParent()); try (OutputStream o = Files.newOutputStream(FILE)) { p.store(o, "Ziple HUDs"); } } catch (Exception ignored) {}
    }
    public static void set(Chip chip, boolean on) { load(); chip.on = on; chip.value = null; save(); }
    static void move(Chip chip, int x, int y) { chip.x = Math.max(0, x); chip.y = Math.max(0, y); }
    static void resetPositions() { for (Chip c : all()) { c.x = -1; c.y = -1; } save(); }

    public static void preset(String... ids) {
        for (Chip c : all()) { c.on = List.of(ids).contains(c.id); c.value = null; c.x = -1; c.y = -1; }
        save();
    }
    public static void presetPvp() { preset("cpsl", "cpsr", "reach", "totems", "gapples", "pearls"); }
    public static void presetAll() { preset(CHIPS.keySet().toArray(String[]::new)); }

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity) {
                var eye = player.getEyePos();
                var box = entity.getBoundingBox();
                double dx = Math.max(0, Math.max(box.minX - eye.x, eye.x - box.maxX));
                double dy = Math.max(0, Math.max(box.minY - eye.y, eye.y - box.maxY));
                double dz = Math.max(0, Math.max(box.minZ - eye.z, eye.z - box.maxZ));
                reach = Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            return ActionResult.PASS;
        });
    }

    /** Values are read a few times a second, not every frame, so even 50 HUDs cost next to nothing. */
    static void tick(MinecraftClient mc) {
        load();
        PlayerEntity p = mc.player;
        if (p == null || mc.world == null) { wasDead = false; return; }
        boolean dead = p.getHealth() <= 0;
        if (dead && !wasDead) deathPos = p.getBlockPos();
        wasDead = dead;
        float health = p.getHealth() + p.getAbsorptionAmount();
        if (health < lastHealth) lastDamage = lastHealth - health;
        lastHealth = health;
        if (++ticks % 4 != 0) return;
        for (Chip c : CHIPS.values()) if (c.on) {
            c.value = c.reader.apply(mc);
            c.level = c.meter == null || c.value == null ? -1 : Math.min(1f, c.meter.apply(mc));
        }
    }

    static void render(DrawContext ctx, MinecraftClient mc, boolean editing) {
        load();
        float card = BikiHud.scale("info");
        int screenW = mc.getWindow().getScaledWidth(), screenH = mc.getWindow().getScaledHeight();
        // HUDs you have not dragged stack in columns from the right edge, all of one width.
        int wide = 84;
        for (Chip c : CHIPS.values()) {
            if (c.on && (c.value != null || editing)) wide = Math.max(wide, 34 + mc.textRenderer.getWidth(c.label) + mc.textRenderer.getWidth(c.value == null ? "—" : c.value));
        }
        // Next to the scoreboard rather than over it.
        int column = screenW - 4 - (System.currentTimeMillis() - BikiHud.sidebarSeen < 500 ? 96 : 0), y = 34;
        for (Chip c : CHIPS.values()) {
            if (!c.on) continue;
            if (c.id.startsWith("cps")) c.value = c.reader.apply(mc);
            String value = c.value == null && editing ? "—" : c.value;
            if (value == null) { c.bw = 0; continue; }
            float scale = BikiHud.scale(c.id);
            int w = wide, sw = Math.round(w * scale), x = c.x, cy = c.y, step = Math.round(19 * scale);
            if (x < 0) {
                // Next free spot: under the info card, above the equipment panel, otherwise a column further left.
                for (int tries = 0; tries < 12 && x < 0; tries++) {
                    int left = column - sw;
                    int top = left < BikiHud.infoX() + BikiWidgets.cardW * card + 3 ? Math.max(y, BikiHud.infoY() + Math.round(BikiWidgets.cardH * card) + 3) : y;
                    int bottom = screenH - 48;
                    for (int[] panel : new int[][]{BikiPanels.eq, BikiPanels.inv}) {
                        if (panel[2] > 0 && column > panel[0] && left < panel[0] + panel[2] && panel[1] > screenH / 3) bottom = Math.min(bottom, panel[1] - 3);
                    }
                    if (top + step <= bottom) { x = left; cy = top; y = top + step; }
                    else { column -= sw + 3; y = 34; }
                }
                // The screen is full: rather skip a HUD than draw it on top of another one.
                if (x < 0) { c.bw = 0; continue; }
            }
            x = Math.max(0, Math.min(x, screenW - sw));
            cy = Math.max(0, Math.min(cy, screenH - step));
            c.bx = x; c.by = cy; c.bw = sw; c.bh = Math.round(17 * scale);
            boolean low = !c.calm && c.level >= 0 && c.level <= 0.25f;
            int state = c.calm || c.level > 0.5f ? BikiTheme.accent(255) : low ? 0xFFFF5C5C : 0xFFFFD166;
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x, cy, 0);
            ctx.getMatrices().scale(scale, scale, 1);
            BikiHud.panel(ctx, 0, 0, w, 17);
            Ui.round(ctx, 2, 2, 13, 13, 4, BikiTheme.accent(60));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(2.5f, 2.5f, 0);
            ctx.getMatrices().scale(0.75f, 0.75f, 1);
            ctx.drawItem(c.icon, 0, 0);
            ctx.getMatrices().pop();
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(c.label), 19, 5, Ui.MUTED);
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(value), w - 5 - mc.textRenderer.getWidth(value), 5,
                    low || value.equals("0") && c.name.equals(c.label) ? 0xFFFF7B7B : 0xFFFFFFFF);
            if (c.level >= 0) {
                ctx.fill(19, 14, w - 5, 16, 0x40FFFFFF);
                ctx.fill(19, 14, 19 + Math.round((w - 24) * c.level), 16, state);
            }
            ctx.getMatrices().pop();
        }
    }
}
