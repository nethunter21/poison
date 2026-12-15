package gg.poison.client.cosmetics;

import java.util.ArrayList;
import java.util.List;

/** Every cosmetic in the locker. All free. Ids are stable (saved in the config + launcher). */
public final class Catalog {
    public enum Slot {
        CAPE("Capes"), HAT("Hats"), FACE("Face"), HALO("Halos"), WINGS("Wings"), BACK("Back"), AURA("Auras"), PET("Pets");
        public final String label;
        Slot(String l) { label = l; }
        public String key() { return name().toLowerCase(); }
    }

    public static final class Item {
        public final String id, name, theme, rarity;
        public final Slot slot;
        Item(String id, String name, Slot slot, String theme, String rarity) { this.id = id; this.name = name; this.slot = slot; this.theme = theme; this.rarity = rarity; }
        public int rarityColor() {
            switch (rarity) {
                case "Mythic": return 0xFFFF3DF0;
                case "Legendary": return 0xFFFFB020;
                case "Epic": return 0xFFB45CFF;
                case "Rare": return 0xFF2EC5FF;
                default: return 0xFF9AA3AD;
            }
        }
    }

    public static final List<Item> ALL = new ArrayList<Item>();
    private static void c(String id, String name, Slot s, String theme, String rarity) { ALL.add(new Item(id, name, s, theme, rarity)); }

    static {
        // capes (HD procedural, see CapeArt)
        c("xx", "XX Signature", Slot.CAPE, "Client", "Mythic");
        c("btc", "Bitcoin", Slot.CAPE, "Crypto", "Legendary");
        c("satoshi", "Satoshi Gold", Slot.CAPE, "Crypto", "Mythic");
        c("eth", "Ethereum", Slot.CAPE, "Crypto", "Legendary");
        c("sol", "Solana", Slot.CAPE, "Crypto", "Epic");
        c("hodl", "HODL", Slot.CAPE, "Crypto", "Epic");
        c("diamondhands", "Diamond Hands", Slot.CAPE, "Crypto", "Legendary");
        c("moon", "To The Moon", Slot.CAPE, "Crypto", "Legendary");
        c("bull", "Bull Run", Slot.CAPE, "Crypto", "Epic");
        c("bear", "Bear Market", Slot.CAPE, "Crypto", "Rare");
        c("blockchain", "Blockchain", Slot.CAPE, "Crypto", "Epic");
        c("galaxy", "Galaxy", Slot.CAPE, "Cosmic", "Legendary");
        c("aurora", "Aurora", Slot.CAPE, "Nature", "Epic");
        c("synthwave", "Synthwave", Slot.CAPE, "Retro", "Legendary");
        c("matrix", "Matrix", Slot.CAPE, "Tech", "Epic");
        c("lava", "Lava Core", Slot.CAPE, "Elemental", "Epic");
        c("ocean", "Deep Ocean", Slot.CAPE, "Nature", "Rare");
        c("sakura", "Sakura Night", Slot.CAPE, "Nature", "Epic");
        c("toxic", "Toxic", Slot.CAPE, "Neon", "Rare");
        c("inferno", "Inferno", Slot.CAPE, "Elemental", "Legendary");
        c("frost", "Frostbite", Slot.CAPE, "Elemental", "Rare");
        c("neongrid", "Neon Grid", Slot.CAPE, "Neon", "Epic");
        c("carbon", "Carbon Fiber", Slot.CAPE, "Street", "Rare");
        c("dragon", "Dragon Scale", Slot.CAPE, "Fantasy", "Legendary");
        c("void", "Void Walker", Slot.CAPE, "Cosmic", "Mythic");
        c("rainbow", "Prism", Slot.CAPE, "Neon", "Rare");
        c("lightning", "Thunderstorm", Slot.CAPE, "Elemental", "Epic");
        c("racing", "Pit Lane", Slot.CAPE, "Street", "Rare");
        // hats
        c("crown", "Royal Crown", Slot.HAT, "Royal", "Legendary");
        c("tophat", "Top Hat", Slot.HAT, "Classy", "Rare");
        c("wizard", "Archmage Hat", Slot.HAT, "Fantasy", "Epic");
        c("catears", "Cat Ears", Slot.HAT, "Cute", "Rare");
        c("bunny", "Bunny Ears", Slot.HAT, "Cute", "Rare");
        c("horns", "Demon Horns", Slot.HAT, "Fantasy", "Epic");
        c("headphones", "Studio Headphones", Slot.HAT, "Music", "Epic");
        c("viking", "Viking Helm", Slot.HAT, "Fantasy", "Epic");
        c("party", "Party Hat", Slot.HAT, "Seasonal", "Common");
        c("santa", "Santa Hat", Slot.HAT, "Seasonal", "Rare");
        c("cowboy", "Cowboy Hat", Slot.HAT, "Street", "Rare");
        c("minerhelmet", "Mining Rig Helmet", Slot.HAT, "Crypto", "Epic");
        c("beanie", "Beanie", Slot.HAT, "Street", "Common");
        // face
        c("shades", "Pixel Shades", Slot.FACE, "Meme", "Rare");
        c("visor", "Neon Visor", Slot.FACE, "Neon", "Epic");
        c("ninjamask", "Shinobi Mask", Slot.FACE, "Street", "Rare");
        c("monocle", "Gold Monocle", Slot.FACE, "Classy", "Rare");
        c("lasereyes", "Laser Eyes", Slot.FACE, "Crypto", "Legendary");
        // halos
        c("goldhalo", "Golden Halo", Slot.HALO, "Divine", "Epic");
        c("neonhalo", "Neon Halo", Slot.HALO, "Neon", "Epic");
        c("coinring", "Coin Orbit", Slot.HALO, "Crypto", "Legendary");
        c("thorns", "Crown of Thorns", Slot.HALO, "Dark", "Rare");
        c("rainbowhalo", "Prism Halo", Slot.HALO, "Neon", "Legendary");
        // wings
        c("angel", "Seraph Wings", Slot.WINGS, "Divine", "Legendary");
        c("demon", "Demon Wings", Slot.WINGS, "Dark", "Legendary");
        c("butterfly", "Butterfly Wings", Slot.WINGS, "Nature", "Epic");
        c("dragonwings", "Wyvern Wings", Slot.WINGS, "Fantasy", "Mythic");
        c("neonwings", "Neon Wings", Slot.WINGS, "Neon", "Epic");
        c("crystal", "Crystal Wings", Slot.WINGS, "Elemental", "Mythic");
        c("phoenix", "Phoenix Wings", Slot.WINGS, "Elemental", "Mythic");
        // back
        c("katana", "Twin Katanas", Slot.BACK, "Street", "Epic");
        c("jetpack", "Jetpack", Slot.BACK, "Tech", "Legendary");
        c("guitar", "Electric Guitar", Slot.BACK, "Music", "Epic");
        c("backpack", "Explorer Pack", Slot.BACK, "Street", "Common");
        c("quiver", "Elven Quiver", Slot.BACK, "Fantasy", "Rare");
        c("miningrig", "GPU Mining Rig", Slot.BACK, "Crypto", "Legendary");
        // auras
        c("flame", "Flame Aura", Slot.AURA, "Elemental", "Legendary");
        c("frostaura", "Frost Aura", Slot.AURA, "Elemental", "Epic");
        c("coinrain", "Coin Rain", Slot.AURA, "Crypto", "Legendary");
        c("storm", "Storm Aura", Slot.AURA, "Elemental", "Mythic");
        c("hearts", "Lovestruck", Slot.AURA, "Cute", "Rare");
        c("orbit", "Orbitals", Slot.AURA, "Neon", "Epic");
        // pets
        c("btcpet", "Coin Buddy", Slot.PET, "Crypto", "Legendary");
        c("ghost", "Boo", Slot.PET, "Cute", "Rare");
        c("slime", "Jelly Cube", Slot.PET, "Cute", "Rare");
        c("fairy", "Fairy", Slot.PET, "Fantasy", "Epic");
        c("ufo", "Mini UFO", Slot.PET, "Cosmic", "Epic");
        c("bee", "Bumble", Slot.PET, "Nature", "Common");
        c("drone", "Mining Drone", Slot.PET, "Crypto", "Legendary");
    }

    public static Item get(String id) {
        for (Item i : ALL) if (i.id.equals(id)) return i;
        return null;
    }

    public static List<Item> of(Slot s) {
        List<Item> l = new ArrayList<Item>();
        for (Item i : ALL) if (i.slot == s) l.add(i);
        return l;
    }

    /** "none" + every id in the slot (used for the module's Mode setting). */
    public static String[] options(Slot s) {
        List<Item> l = of(s);
        String[] o = new String[l.size() + 1];
        o[0] = "none";
        for (int i = 0; i < l.size(); i++) o[i + 1] = l.get(i).id;
        return o;
    }

    private Catalog() {}
}
