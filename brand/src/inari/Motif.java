package inari;

/** What a contact can be dressed in. Each motif is a banner behind the chat's row and a frame around the photo, chosen apart. */
enum Motif {
    THREAD("Fio vermelho", "Red thread", 0xFF150A0D, 0xFF300E17, 0xFFD2485C),
    HEARTS("Corações", "Hearts", 0xFF160A10, 0xFF33111E, 0xFFE8788A),
    ROSES("Rosas", "Roses", 0xFF13090C, 0xFF290E16, 0xFFC93F5C),
    SWANS("Cisnes", "Swans", 0xFF120D14, 0xFF2A1A2B, 0xFFE3B5C7),
    STARS("Constelação", "Constellation", 0xFF0D0A16, 0xFF21162F, 0xFFC99BD0),
    RINGS("Alianças", "Rings", 0xFF120E0C, 0xFF261A14, 0xFFE2B783),
    SAKURA("Cerejeira", "Cherry tree", 0xFF150D11, 0xFF2E1721, 0xFFE79DB1),
    CAMELLIA("Camélia", "Camellia", 0xFF120B0C, 0xFF26100F, 0xFFC4404A),
    MOON("Luar", "Moonlight", 0xFF0B0D14, 0xFF171D33, 0xFFC3CDE6),
    GOLD("Kintsugi", "Kintsugi", 0xFF0E0D0B, 0xFF1C1812, 0xFFDDB46A),
    TORII("Torii", "Torii", 0xFF140C09, 0xFF2D140B, 0xFFE0603A),
    FIREWORKS("Fogos", "Fireworks", 0xFF0D0B13, 0xFF1F1629, 0xFFE9A35E),
    WAVES("Ondas", "Waves", 0xFF091012, 0xFF0D252B, 0xFF63B3BE),
    LEAVES("Asanoha", "Asanoha", 0xFF0B100D, 0xFF14261C, 0xFF7FB894),
    LATTICE("Treliça", "Lattice", 0xFF0E0F11, 0xFF1D2126, 0xFFA9B4C2);

    /** Ground of the banner, from its start to its end, and the colour that stands for the motif. */
    final int from, to, accent;
    private final String pt, en;

    Motif(String pt, String en, int from, int to, int accent) {
        this.pt = pt;
        this.en = en;
        this.from = from;
        this.to = to;
        this.accent = accent;
    }

    String title() {
        return Look.say(pt, en);
    }

    /** Whether it is among those made for a couple, which come first. */
    boolean romantic() {
        return ordinal() <= CAMELLIA.ordinal();
    }

    /** The motif saved under this name, or null: none was chosen, or this version does not have it. */
    static Motif named(String name) {
        for (Motif motif : values()) {
            if (motif.name().equals(name)) {
                return motif;
            }
        }
        return null;
    }
}
