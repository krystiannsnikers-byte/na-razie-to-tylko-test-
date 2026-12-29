package gg.biki.mod;

import gg.biki.mod.ui.Ui;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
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
    private static int ticks, hits, deaths, minFps = 999, minFpsAge;
    private static long sinceDeath = System.currentTimeMillis();
    private static double reach = -1, damage = -1;
    private static float lastHealth = -1;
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
    private static void progress(String id, Function<MinecraftClient, Float> reader) { meter(id, reader); CHIPS.get(id).calm = true; }
    private static float wear(ItemStack s) { return s.isEmpty() || s.getMaxDamage() <= 0 ? -1f : (s.getMaxDamage() - s.getDamage()) / (float) s.getMaxDamage(); }
    private static String one(double v) { return String.format(Locale.ROOT, "%.1f", v); }
    private static String durability(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxDamage() <= 0) return null;
        int left = stack.getMaxDamage() - stack.getDamage();
        return left + " (" + left * 100 / stack.getMaxDamage() + "%)";
    }
    private static LivingEntity target(MinecraftClient mc) {
        return mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living && !living.isInvisible() ? living : null;
    }

    static {
        // ---- PvP
        add("cpsl", "CPS lewy", "PvP", "LPM", Items.IRON_SWORD, mc -> BikiHud.leftCps() + " CPS");
        add("cpsr", "CPS prawy", "PvP", "PPM", Items.BOW, mc -> BikiHud.rightCps() + " CPS");
        add("power", "Siła ciosu", "PvP", "Cios", Items.DIAMOND_SWORD, mc -> Math.round(mc.player.getAttackCooldownProgress(0f) * 100) + "%");
        add("reach", "Zasięg ciosu", "PvP", "Zasięg", Items.STICK, mc -> reach < 0 ? null : one(reach) + " m");
        add("hits", "Trafienia", "PvP", "Trafienia", Items.TARGET, mc -> String.valueOf(hits));
        add("damage", "Ostatnie obrażenia", "PvP", "Oberwałeś", Items.REDSTONE, mc -> damage < 0 ? null : "-" + one(damage / 2) + " ❤");
        add("target", "Cel", "PvP", "Cel", Items.PLAYER_HEAD, mc -> { var t = target(mc); return t == null ? null : t.getName().getString() + " " + one(t.getHealth() / 2) + " ❤"; });
        add("targetdist", "Odległość do celu", "PvP", "Do celu", Items.SPYGLASS, mc -> { var t = target(mc); return t == null ? null : one(mc.player.distanceTo(t)) + " m"; });
        add("health", "Życie", "PvP", "Życie", Items.GOLDEN_APPLE, mc -> one((mc.player.getHealth() + mc.player.getAbsorptionAmount()) / 2) + " ❤");
        add("armorpts", "Pancerz", "PvP", "Pancerz", Items.DIAMOND_CHESTPLATE, mc -> mc.player.getArmor() + "/20");
        add("held", "Trzymany item", "PvP", "W ręce", Items.DIAMOND_PICKAXE, mc -> durability(mc.player.getMainHandStack()));
        add("shield", "Tarcza", "PvP", "Tarcza", Items.SHIELD, mc -> durability(mc.player.getOffHandStack()));
        add("deaths", "Śmierci", "PvP", "Śmierci", Items.SKELETON_SKULL, mc -> String.valueOf(deaths));
        add("alive", "Czas od śmierci", "PvP", "Żyjesz", Items.CLOCK, mc -> { long s = (System.currentTimeMillis() - sinceDeath) / 1000; return s / 60 + ":" + String.format("%02d", s % 60); });
        counter("totems", "Totemy", "PvP", Items.TOTEM_OF_UNDYING);
        counter("gapples", "Złote jabłka", "PvP", Items.GOLDEN_APPLE);
        counter("egapples", "Zaklęte jabłka", "PvP", Items.ENCHANTED_GOLDEN_APPLE);
        counter("pearls", "Perły", "PvP", Items.ENDER_PEARL);
        counter("arrows", "Strzały", "PvP", Items.ARROW);
        counter("crystals", "Kryształy", "PvP", Items.END_CRYSTAL);
        counter("obsidian", "Obsydian", "PvP", Items.OBSIDIAN);
        counter("anchors", "Kotwice", "PvP", Items.RESPAWN_ANCHOR);
        counter("xpbottles", "Butelki XP", "PvP", Items.EXPERIENCE_BOTTLE);
        add("potions", "Mikstury rzucane", "PvP", "Mikstury", Items.SPLASH_POTION, mc -> String.valueOf(mc.player.getInventory().count(Items.SPLASH_POTION)));
        // ---- normal play
        add("hunger", "Głód", "Gra", "Głód", Items.COOKED_BEEF, mc -> mc.player.getHungerManager().getFoodLevel() + "/20");
        add("saturation", "Nasycenie", "Gra", "Nasycenie", Items.BREAD, mc -> one(mc.player.getHungerManager().getSaturationLevel()));
        add("xp", "Poziom XP", "Gra", "Poziom", Items.EMERALD, mc -> mc.player.experienceLevel + " (" + Math.round(mc.player.experienceProgress * 100) + "%)");
        add("slots", "Wolne miejsca", "Gra", "Wolne", Items.CHEST, mc -> String.valueOf(mc.player.getInventory().main.stream().filter(ItemStack::isEmpty).count()));
        add("blocks", "Bloki w ręce", "Gra", "Bloki", Items.BRICKS, mc -> { var s = mc.player.getMainHandStack(); return s.getItem() instanceof BlockItem ? String.valueOf(mc.player.getInventory().count(s.getItem())) : null; });
        counter("torches", "Pochodnie", "Gra", Items.TORCH);
        counter("steaks", "Steki", "Gra", Items.COOKED_BEEF);
        add("elytra", "Elytra", "Gra", "Elytra", Items.ELYTRA, mc -> { for (ItemStack s : mc.player.getArmorItems()) if (s.isOf(Items.ELYTRA)) return durability(s); return null; });
        add("day", "Dzień", "Gra", "Dzień", Items.SUNFLOWER, mc -> String.valueOf(mc.world.getTimeOfDay() / 24000));
        add("gametime", "Godzina w grze", "Gra", "W grze", Items.CLOCK, mc -> { long t = (mc.world.getTimeOfDay() + 6000) % 24000; return String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000); });
        add("moon", "Faza księżyca", "Gra", "Księżyc", Items.END_STONE, mc -> new String[]{"pełnia", "ubywa", "kwadra", "sierp", "nów", "sierp +", "kwadra +", "przybywa"}[mc.world.getMoonPhase() & 7]);
        add("weather", "Pogoda", "Gra", "Pogoda", Items.WATER_BUCKET, mc -> mc.world.isThundering() ? "burza" : mc.world.isRaining() ? "deszcz" : "ładna");
        add("light", "Światło", "Gra", "Światło", Items.LANTERN, mc -> String.valueOf(mc.world.getLightLevel(net.minecraft.world.LightType.BLOCK, mc.player.getBlockPos())));
        add("facing", "Kierunek", "Gra", "Patrzysz na", Items.COMPASS, mc -> switch (mc.player.getHorizontalFacing()) { case NORTH -> "północ"; case SOUTH -> "południe"; case WEST -> "zachód"; default -> "wschód"; });
        add("height", "Wysokość", "Gra", "Y", Items.LADDER, mc -> String.valueOf(mc.player.getBlockPos().getY()));
        add("chunk", "Chunk", "Gra", "Chunk", Items.GRASS_BLOCK, mc -> { BlockPos p = mc.player.getBlockPos(); return (p.getX() >> 4) + " " + (p.getZ() >> 4); });
        add("nether", "Kordy Netheru", "Gra", "Portal", Items.NETHERRACK, mc -> {
            BlockPos p = mc.player.getBlockPos(); boolean nether = mc.world.getRegistryKey() == net.minecraft.world.World.NETHER;
            return (nether ? "świat " : "nether ") + (nether ? p.getX() * 8 : Math.floorDiv(p.getX(), 8)) + " " + (nether ? p.getZ() * 8 : Math.floorDiv(p.getZ(), 8)); });
        add("dimension", "Wymiar", "Gra", "Wymiar", Items.ENDER_EYE, mc -> mc.world.getRegistryKey() == net.minecraft.world.World.NETHER ? "Nether" : mc.world.getRegistryKey() == net.minecraft.world.World.END ? "End" : "Świat");
        add("look", "Patrzysz na blok", "Gra", "Blok", Items.STONE, mc -> mc.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? mc.world.getBlockState(hit.getBlockPos()).getBlock().getName().getString() : null);
        add("spawn", "Odległość od spawnu", "Gra", "Spawn", Items.RED_BED, mc -> Math.round(Math.sqrt(mc.world.getSpawnPos().getSquaredDistance(mc.player.getBlockPos()))) + " m");
        add("deathpos", "Miejsce śmierci", "Gra", "Zgon", Items.BONE, mc -> deathPos == null ? null : deathPos.getX() + " " + deathPos.getY() + " " + deathPos.getZ());
        add("air", "Powietrze", "Gra", "Tlen", Items.TURTLE_HELMET, mc -> mc.player.getAir() >= mc.player.getMaxAir() ? null : Math.max(0, mc.player.getAir() / 20) + " s");
        add("online", "Gracze online", "Gra", "Online", Items.PAINTING, mc -> mc.getNetworkHandler() == null ? null : String.valueOf(mc.getNetworkHandler().getPlayerList().size()));
        add("server", "Adres serwera", "Gra", "Serwer", Items.BEACON, mc -> mc.getCurrentServerEntry() == null ? "singleplayer" : mc.getCurrentServerEntry().address);
        add("memory", "Pamięć RAM", "Gra", "RAM", Items.REPEATER, mc -> { Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / 1048576 + "/" + r.maxMemory() / 1048576 + " MB"; });
        add("minfps", "Najniższe FPS", "Gra", "Min FPS", Items.GUNPOWDER, mc -> minFps == 999 ? null : String.valueOf(minFps));
        // ---- bars: green when fine, yellow when low, red when it needs attention
        meter("health", mc -> mc.player.getHealth() / Math.max(1f, mc.player.getMaxHealth()));
        meter("target", mc -> { var t = target(mc); return t == null ? -1f : t.getHealth() / Math.max(1f, t.getMaxHealth()); });
        meter("hunger", mc -> mc.player.getHungerManager().getFoodLevel() / 20f);
        meter("held", mc -> wear(mc.player.getMainHandStack()));
        meter("shield", mc -> wear(mc.player.getOffHandStack()));
        meter("elytra", mc -> { for (ItemStack s : mc.player.getArmorItems()) if (s.isOf(Items.ELYTRA)) return wear(s); return -1f; });
        meter("air", mc -> mc.player.getAir() / (float) Math.max(1, mc.player.getMaxAir()));
        meter("minfps", mc -> Math.min(1f, minFps / 60f));
        meter("memory", mc -> { Runtime r = Runtime.getRuntime(); return 1f - (r.totalMemory() - r.freeMemory()) / (float) r.maxMemory(); });
        progress("power", mc -> mc.player.getAttackCooldownProgress(0f));
        progress("xp", mc -> mc.player.experienceProgress);
        progress("armorpts", mc -> mc.player.getArmor() / 20f);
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
    public static void presetPvp() { preset("cpsl", "cpsr", "power", "reach", "target", "health", "totems", "gapples", "pearls", "held"); }
    public static void presetSurvival() { preset("day", "gametime", "facing", "light", "slots", "hunger", "xp", "nether", "deathpos", "held"); }
    public static void presetAll() { preset(CHIPS.keySet().toArray(String[]::new)); }

    static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && player == MinecraftClient.getInstance().player && entity instanceof LivingEntity) {
                hits++;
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
        if (p == null || mc.world == null) { lastHealth = -1; minFps = 999; minFpsAge = 0; return; }
        float health = p.getHealth() + p.getAbsorptionAmount();
        if (lastHealth >= 0 && health < lastHealth - 0.01f) damage = lastHealth - health;
        lastHealth = health;
        boolean dead = p.getHealth() <= 0;
        if (dead && !wasDead) { deaths++; deathPos = p.getBlockPos(); }
        if (!dead && wasDead) sinceDeath = System.currentTimeMillis();
        wasDead = dead;
        if (++minFpsAge > 200) { // lowest frame rate of the last 30 seconds or so
            if (mc.getCurrentFps() > 0) minFps = Math.min(minFps, mc.getCurrentFps());
            if (minFpsAge > 800) { minFpsAge = 200; minFps = mc.getCurrentFps(); }
        }
        if (++ticks % 4 != 0) return;
        for (Chip c : CHIPS.values()) if (c.on) {
            c.value = c.reader.apply(mc);
            c.level = c.meter == null || c.value == null ? -1 : Math.min(1f, c.meter.apply(mc));
        }
    }

    static void render(DrawContext ctx, MinecraftClient mc, boolean editing) {
        load();
        float scale = BikiTheme.scale();
        int screenW = mc.getWindow().getScaledWidth(), screenH = mc.getWindow().getScaledHeight();
        // HUDs you have not dragged stack in columns from the right edge.
        int column = screenW - 4, y = 34, widest = 0, step = Math.round(17 * scale);
        for (Chip c : CHIPS.values()) {
            if (!c.on) continue;
            String value = c.value == null && editing ? "—" : c.value;
            if (value == null) { c.bw = 0; continue; }
            int labelW = mc.textRenderer.getWidth(c.label), w = 27 + labelW + mc.textRenderer.getWidth(value);
            int sw = Math.round(w * scale), x = c.x, cy = c.y;
            if (x < 0) {
                // Next free spot: under the info card if the column reaches it, otherwise a new column further left.
                for (int tries = 0; tries < 12 && x < 0; tries++) {
                    int top = column - sw < BikiHud.infoX() + BikiWidgets.cardW * scale + 3 ? Math.max(y, BikiHud.infoY() + Math.round(BikiWidgets.cardH * scale) + 3) : y;
                    if (top + step <= screenH - 48) { x = column - sw; cy = top; y = top + step; widest = Math.max(widest, sw); }
                    else { column -= Math.max(widest, sw) + 3; y = 34; widest = 0; }
                }
                // The screen is full: rather skip a HUD than draw it on top of another one.
                if (x < 0) { c.bw = 0; continue; }
            }
            x = Math.max(0, Math.min(x, screenW - sw));
            cy = Math.max(0, Math.min(cy, screenH - step));
            c.bx = x; c.by = cy; c.bw = sw; c.bh = Math.round(16 * scale);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(x, cy, 0);
            ctx.getMatrices().scale(scale, scale, 1);
            BikiHud.panel(ctx, 0, 0, w, 16);
            Ui.round(ctx, 3, 2, 14, 12, 3, BikiTheme.accent(90));
            boolean low = !c.calm && c.level >= 0 && c.level <= 0.25f;
            int state = c.calm || c.level > 0.5f ? BikiTheme.accent(255) : low ? 0xFFFF5C5C : 0xFFFFD166;
            if (c.level >= 0) {
                ctx.fill(19, 13, w - 4, 15, 0x55000000);
                ctx.fill(19, 13, 19 + Math.round((w - 23) * c.level), 15, state);
            } else ctx.fill(19, 14, w - 4, 15, BikiTheme.accent(130));
            ctx.getMatrices().push();
            ctx.getMatrices().translate(5, 2, 0);
            ctx.getMatrices().scale(0.75f, 0.75f, 1);
            ctx.drawItem(c.icon, 0, 0);
            ctx.getMatrices().pop();
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(c.label), 20, 4, BikiTheme.light());
            ctx.drawTextWithShadow(mc.textRenderer, Text.literal(value), 23 + labelW, 4, low || value.equals("0") && c.name.equals(c.label) ? 0xFFFF7B7B : Ui.TEXT);
            ctx.getMatrices().pop();
        }
    }
}
