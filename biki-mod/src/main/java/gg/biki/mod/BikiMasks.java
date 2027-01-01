package gg.biki.mod;

/** Free masks built into the mod. You see yours; the website store does not know them yet. */
public final class BikiMasks {
    private static final String[] IDS = {"", "ninja", "gas", "devil", "ghost", "neon", "halo", "cat"};
    private static final String[] NAMES = {"brak", "Ninja", "Gazowa", "Diabeł", "Duch", "Gogle neon", "Aureola", "Kocie uszy"};
    private BikiMasks() {}
    private static int index() {
        String id = BikiModClient.config.mask;
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return 0;
    }
    public static String name() { return NAMES[index()]; }
    public static void next() { BikiModClient.config.mask = IDS[(index() + 1) % IDS.length]; BikiModClient.config.save(); }
}
