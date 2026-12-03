package com.pride.powah;

import com.pride.powah.block.BlockOrb;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.block.BlockSimple;
import com.pride.powah.block.Kind;
import com.pride.powah.item.*;
import com.pride.powah.tile.*;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

import java.util.*;

/** Every block/item of Powah, in Powah's registration (= creative tab) order. */
public final class Content {
    private Content() {}

    public static final List<Block> BLOCKS = new ArrayList<>();
    public static final List<Item> ITEMS = new ArrayList<>();
    public static final Map<Kind, Map<Tier, BlockPowah>> MACHINES = new EnumMap<>(Kind.class);
    public static final Map<Tier, ItemBattery> BATTERIES = new EnumMap<>(Tier.class);
    public static Block ORB, URANINITE_ORE_POOR, URANINITE_ORE, URANINITE_ORE_DENSE, DRY_ICE, BLAZING_CRYSTAL_BLOCK, URANINITE_BLOCK;
    public static Item BOOK, WRENCH, URANINITE_RAW, URANINITE, LENS_OF_ENDER, PLAYER_AERIAL_PEARL, BINDING_CARD, BINDING_CARD_DIM, CHARGED_SNOWBALL,
            DIELECTRIC_PASTE, ENERGIZED_STEEL;

    private static <T extends Block> T block(String name, T b) {
        b.setRegistryName(Powah.MODID, name);
        b.setUnlocalizedName(Powah.MODID + "." + name);
        b.setCreativeTab(Powah.TAB);
        BLOCKS.add(b);
        return b;
    }

    private static <T extends Item> T item(String name, T i) {
        i.setRegistryName(Powah.MODID, name);
        i.setUnlocalizedName(Powah.MODID + "." + name);
        i.setCreativeTab(Powah.TAB);
        ITEMS.add(i);
        return i;
    }

    public static BlockPowah machine(Kind k, Tier t) {
        return MACHINES.get(k).get(t);
    }

    static void create() {
        // blocks (Blcks order)
        Kind[] order = {Kind.ENERGY_CELL, Kind.ENDER_CELL, Kind.ENERGY_CABLE, Kind.ENDER_GATE};
        for (Kind k : order) tiers(k);
        ORB = block("energizing_orb", new BlockOrb());
        for (Kind k : new Kind[]{Kind.ENERGIZING_ROD, Kind.FURNATOR, Kind.MAGMATOR, Kind.THERMO_GENERATOR, Kind.SOLAR_PANEL, Kind.REACTOR,
                Kind.PLAYER_TRANSMITTER, Kind.ENERGY_HOPPER, Kind.ENERGY_DISCHARGER}) tiers(k);
        block("energized_steel_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        BLAZING_CRYSTAL_BLOCK = block("blazing_crystal_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        block("niotic_crystal_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        block("spirited_crystal_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        block("nitro_crystal_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        URANINITE_BLOCK = block("uraninite_block", new BlockSimple(Material.IRON, SoundType.METAL, 2, 20, 0));
        URANINITE_ORE_POOR = block("uraninite_ore_poor", new BlockSimple(Material.ROCK, SoundType.STONE, 3.0F, 8, 1));
        URANINITE_ORE = block("uraninite_ore", new BlockSimple(Material.ROCK, SoundType.STONE, 3.2F, 8, 2));
        URANINITE_ORE_DENSE = block("uraninite_ore_dense", new BlockSimple(Material.ROCK, SoundType.STONE, 4.0F, 8, 4));
        DRY_ICE = block("dry_ice", new BlockSimple(Material.ROCK, SoundType.STONE, 2, 8, 0));
        // items (Itms order)
        BOOK = item("book", new ItemPowah("book"));
        WRENCH = item("wrench", new ItemWrench());
        for (String c : new String[]{"capacitor_basic_tiny", "capacitor_basic", "capacitor_basic_large", "capacitor_hardened", "capacitor_blazing",
                "capacitor_niotic", "capacitor_spirited", "capacitor_nitro"}) item(c, new ItemPowah(c));
        for (Tier t : Tier.NORMAL) BATTERIES.put(t, item("battery_" + t.id, new ItemBattery(t)));
        item("aerial_pearl", new ItemPowah("aerial_pearl"));
        PLAYER_AERIAL_PEARL = item("player_aerial_pearl", new ItemPowah("player_aerial_pearl"));
        item("blank_card", new ItemPowah("blank_card"));
        BINDING_CARD = item("binding_card", new ItemBindingCard(false));
        BINDING_CARD_DIM = item("binding_card_dim", new ItemBindingCard(true));
        LENS_OF_ENDER = item("lens_of_ender", new ItemPowah("lens_of_ender"));
        item("photoelectric_pane", new ItemPowah("photoelectric_pane"));
        for (String c : new String[]{"thermoelectric_plate", "dielectric_paste", "dielectric_rod", "dielectric_rod_horizontal", "dielectric_casing",
                "steel_energized", "crystal_blazing", "crystal_niotic", "crystal_spirited", "crystal_nitro", "ender_core"}) {
            Item i = item(c, new ItemPowah(c));
            if (c.equals("dielectric_paste")) DIELECTRIC_PASTE = i;
            if (c.equals("steel_energized")) ENERGIZED_STEEL = i;
        }
        CHARGED_SNOWBALL = item("charged_snowball", new ItemPowah("charged_snowball"));
        URANINITE_RAW = item("uraninite_raw", new ItemPowah("uraninite_raw"));
        URANINITE = item("uraninite", new ItemPowah("uraninite"));
    }

    private static void tiers(Kind k) {
        Map<Tier, BlockPowah> m = new EnumMap<>(Tier.class);
        for (Tier t : k.tiers()) m.put(t, block(k.id + "_" + t.id, BlockPowah.make(k, t)));
        MACHINES.put(k, m);
    }

    /** item forms of the blocks, in block order, placed before the plain items (Powah registers block items first) */
    static List<Item> blockItems() {
        List<Item> l = new ArrayList<>();
        for (Block b : BLOCKS) {
            ItemBlock ib = b instanceof BlockPowah ? new ItemBlockPowah((BlockPowah) b) : new ItemBlock(b);
            if (!(b instanceof BlockPowah)) ib.setRegistryName(b.getRegistryName());
            l.add(ib);
        }
        return l;
    }

    static void tiles() {
        Class<?>[] cls = {TileEnergyCell.class, TileEnder.class, TileCable.class, TileRod.class, TileOrb.class, TileFurnator.class, TileMagmator.class,
                TileThermo.class, TileSolar.class, TileReactor.class, TileReactorPart.class, TileTransmitter.class, TileHopper.class, TileDischarger.class};
        String[] ids = {"energy_cell", "ender_cell", "energy_cable", "energizing_rod", "energizing_orb", "furnator", "magmator", "thermo_generator",
                "solar_panel", "reactor", "reactor_part", "player_transmitter", "energy_hopper", "energy_discharger"};
        for (int i = 0; i < cls.length; i++) {
            @SuppressWarnings("unchecked") Class<? extends net.minecraft.tileentity.TileEntity> c = (Class<? extends net.minecraft.tileentity.TileEntity>) cls[i];
            GameRegistry.registerTileEntity(c, new ResourceLocation(Powah.MODID, ids[i]));
        }
        EntityRegistry.registerModEntity(new ResourceLocation(Powah.MODID, "charged_snowball"), EntityChargedSnowball.class, "powah.charged_snowball", 0,
                Powah.INSTANCE, 64, 10, true);
    }

    static void oredict() {
        OreDictionary.registerOre("oreUraninitePoor", URANINITE_ORE_POOR);
        OreDictionary.registerOre("oreUraninite", URANINITE_ORE);
        OreDictionary.registerOre("oreUraniniteDense", URANINITE_ORE_DENSE);
        for (Block b : new Block[]{URANINITE_ORE_POOR, URANINITE_ORE_DENSE}) OreDictionary.registerOre("oreUraniniteAny", b);
        OreDictionary.registerOre("blockUraninite", URANINITE_BLOCK);
        OreDictionary.registerOre("rawUraninite", URANINITE_RAW);
        OreDictionary.registerOre("gemUraninite", URANINITE);
        OreDictionary.registerOre("ingotEnergizedSteel", ENERGIZED_STEEL);
        OreDictionary.registerOre("iceDry", DRY_ICE);
        OreDictionary.registerOre("toolWrench", WRENCH);
        OreDictionary.registerOre("wrench", WRENCH);
        GameRegistry.addSmelting(URANINITE_RAW, new ItemStack(URANINITE), 0.5F);
    }
}
