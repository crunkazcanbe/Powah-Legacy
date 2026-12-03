package com.pride.powah;

import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.*;

/** Same numbers as Powah's DefaultEnergies / PowahConfig; fuels, coolants and heat sources replace Powah's data maps. */
public final class PowahConfig {
    private PowahConfig() {}

    public static Configuration cfg;
    public static boolean playerAerialPearl = true, dimensionalBindingCard = true, lensOfEnder = true;
    public static long energyPerFuelTick = 30;
    public static int energizingRange = 4;
    public static double energizingRatio = 1.0;
    public static boolean genUraninite = true, genDryIce = true;
    public static int poorVeins = 8, normalVeins = 6, denseVeins = 3, dryIceVeins = 9;

    /** key -> per tier values (7 normal tiers) */
    public static final Map<String, long[]> V = new HashMap<>();
    public static final Map<String, Integer> MAGMATIC = new LinkedHashMap<>();   // fluid -> FE per 1000 mB
    public static final Map<String, Integer> COOLANTS = new LinkedHashMap<>();   // fluid -> temperature C
    public static final Map<String, Integer> HEAT = new LinkedHashMap<>();       // block or fluid -> heat
    public static final Map<String, int[]> SOLID_COOLANTS = new LinkedHashMap<>(); // item[@meta] -> {amount, temperature}
    public static final Map<String, int[]> REACTOR_FUELS = new LinkedHashMap<>();  // item[@meta] -> {fuel, temperature}
    public static int[] channels = {1, 2, 3, 5, 7, 9, 12};

    private static long[] t(long f, long... base) {
        long[] r = new long[7];
        for (int i = 0; i < 7; i++) r[i] = base[i] * f;
        return r;
    }

    private static final long[] SCALE = {1, 4, 10, 40, 100, 400, 2000}, SLOW = {1, 3, 5, 10, 20, 40, 100};

    public static void load(File file) {
        cfg = new Configuration(file);
        long[] passive = t(20, SLOW), active = t(20, SCALE), reactor = t(250, SCALE), energizing = t(100, SCALE);
        long[] genCap = mul(active, 1000), reactorCap = mul(reactor, 1000), genTr = mul(active, 4), reactorTr = mul(reactor, 4);
        long[] cable = mul(reactor, 2), battery = mul(reactor, 4000), batteryTr = mul(cable, 2), energizingCap = mul(energizing, 100);
        gen("furnators", genCap, genTr, active);
        gen("magmators", genCap, genTr, active);
        gen("reactors", reactorCap, reactorTr, reactor);
        gen("solar_panels", genCap, genTr, passive);
        gen("thermo_generators", genCap, genTr, passive);
        tier("devices.batteries", "capacity", battery);
        tier("devices.batteries", "transfer", batteryTr);
        tier("devices.cables", "transfer", cable);
        tier("devices.dischargers", "capacity", battery);
        tier("devices.dischargers", "transfer", batteryTr);
        tier("devices.ender_cells", "transfer", batteryTr);
        tier("devices.ender_gates", "transfer", cable);
        tier("devices.energy_cells", "capacity", battery);
        tier("devices.energy_cells", "transfer", batteryTr);
        tier("devices.energizing_rods", "capacity", energizingCap);
        tier("devices.energizing_rods", "transfer", energizing);
        for (String d : new String[]{"devices.hoppers", "devices.player_transmitters"}) {
            tier(d, "capacity", battery);
            tier(d, "transfer", batteryTr);
            tier(d, "charging", cable);
        }
        String g = "general";
        playerAerialPearl = cfg.getBoolean("player_aerial_pearl", g, true, "Right click a Zombie or Husk with an Aerial Pearl to get a Player Aerial Pearl.");
        dimensionalBindingCard = cfg.getBoolean("dimensional_binding_card", g, true, "Right click an Enderman or Endermite with a Binding Card to get a Dimensional Binding Card.");
        lensOfEnder = cfg.getBoolean("lens_of_ender", g, true, "Right click an Enderman or Endermite with a Photoelectric Pane to get a Lens of Ender.");
        energyPerFuelTick = Long.parseLong(cfg.getString("energy_per_fuel_tick", g, "30", "Energy produced per fuel tick in the Furnator."));
        energizingRange = cfg.getInt("energizing_range", g, 4, 1, 32, "Range (blocks) between Energizing Rods and the Orb.");
        energizingRatio = cfg.get(g, "energizing_energy_ratio", 1.0, "Multiplier for the energy of ALL energizing recipes.", 0.001, 1000).getDouble();
        String w = "worldgen";
        genUraninite = cfg.getBoolean("uraninite", w, true, "Generate uraninite ores (poor/normal/dense) in the overworld.");
        genDryIce = cfg.getBoolean("dry_ice", w, true, "Generate dry ice in cold (snowy) biomes.");
        poorVeins = cfg.getInt("poor_uraninite_veins_per_chunk", w, 8, 0, 64, "y 5..64");
        normalVeins = cfg.getInt("uraninite_veins_per_chunk", w, 6, 0, 64, "y 5..30");
        denseVeins = cfg.getInt("dense_uraninite_veins_per_chunk", w, 3, 0, 64, "y 5..16");
        dryIceVeins = cfg.getInt("dry_ice_veins_per_chunk", w, 9, 0, 64, "y 5..64, cold biomes only");
        String[] ch = cfg.getStringList("channels", "devices.ender", new String[]{"1", "2", "3", "5", "7", "9", "12"},
                "Ender channels per tier (starter..nitro), 1..12.");
        for (int i = 0; i < 7 && i < ch.length; i++) channels[i] = Math.max(1, Math.min(12, Integer.parseInt(ch[i].trim())));
        map("fuels", "magmatic_fluids", new String[]{"lava=10000"}, "Magmator fuels: fluid=FE per 100 mB", MAGMATIC);
        map("fuels", "coolant_fluids", new String[]{"water=0"}, "Coolant fluids: fluid=temperature (C), lower = better", COOLANTS);
        map("fuels", "heat_sources", new String[]{"minecraft:magma=800", "lava=1000", "minecraft:lava=1000", "minecraft:flowing_lava=1000",
                "powah:blazing_crystal_block=2800"}, "Thermo generator heat sources below it: block or fluid=heat", HEAT);
        map2("fuels", "solid_coolants", new String[]{"minecraft:snow=48,-3", "minecraft:snowball=12,-3", "minecraft:ice=48,-5",
                "minecraft:packed_ice=192,-8", "powah:dry_ice=712,-32"}, "Reactor solid coolants: item[@meta]=amount,temperature", SOLID_COOLANTS);
        map2("fuels", "reactor_fuels", new String[]{"powah:uraninite=100,700"}, "Reactor fuels: item[@meta]=fuel,temperature", REACTOR_FUELS);
        if (cfg.hasChanged()) cfg.save();
    }

    private static long[] mul(long[] a, long f) {
        long[] r = a.clone();
        for (int i = 0; i < r.length; i++) r[i] *= f;
        return r;
    }

    private static void gen(String name, long[] cap, long[] tr, long[] gen) {
        tier("generators." + name, "capacity", cap);
        tier("generators." + name, "transfer", tr);
        tier("generators." + name, "generation", gen);
    }

    private static void tier(String cat, String key, long[] def) {
        long[] r = new long[7];
        for (int i = 0; i < 7; i++) {
            String s = cfg.getString(key + "_" + Tier.NORMAL[i].id, cat, String.valueOf(def[i]), "");
            try { r[i] = Math.max(0, Long.parseLong(s.trim())); } catch (NumberFormatException e) { r[i] = def[i]; }
        }
        V.put(cat.substring(cat.indexOf('.') + 1) + "." + key, r);
    }

    private static void map(String cat, String key, String[] def, String c, Map<String, Integer> out) {
        for (String s : cfg.getStringList(key, cat, def, c)) {
            int i = s.lastIndexOf('=');
            if (i > 0) try { out.put(s.substring(0, i).trim(), Integer.parseInt(s.substring(i + 1).trim())); } catch (NumberFormatException ignored) {}
        }
    }

    private static void map2(String cat, String key, String[] def, String c, Map<String, int[]> out) {
        for (String s : cfg.getStringList(key, cat, def, c)) {
            int i = s.lastIndexOf('=');
            if (i <= 0) continue;
            String[] v = s.substring(i + 1).split(",");
            try { out.put(s.substring(0, i).trim(), new int[]{Integer.parseInt(v[0].trim()), Integer.parseInt(v[1].trim())}); } catch (Exception ignored) {}
        }
    }

    /** e.g. get("furnators.generation", tier). Creative tier = unlimited. */
    public static long get(String key, Tier tier) {
        if (tier == Tier.CREATIVE) return Long.MAX_VALUE / 4;
        long[] a = V.get(key);
        return a == null ? 0 : a[tier.ordinal()];
    }
}
