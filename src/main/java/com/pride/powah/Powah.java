package com.pride.powah;

import com.pride.powah.gui.GuiHandler;
import com.pride.powah.net.PacketAction;
import com.pride.powah.world.WorldGen;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

/**
 * Powah Legacy - unofficial Forge 1.12.2 port of Powah! (owmii, Technici4n; LGPL-3.0). See NOTICE.md.
 */
@Mod(modid = Powah.MODID, name = "Powah Legacy", version = Powah.VERSION, dependencies = "after:jei", acceptedMinecraftVersions = "[1.12.2]")
@Mod.EventBusSubscriber(modid = Powah.MODID)
public class Powah {
    public static final String MODID = "powah", VERSION = "0.2.0";
    public static final Logger LOG = LogManager.getLogger("Powah");

    @Mod.Instance(MODID)
    public static Powah INSTANCE;

    @SidedProxy(clientSide = "com.pride.powah.client.ClientProxy", serverSide = "com.pride.powah.CommonProxy")
    public static CommonProxy PROXY;

    public static SimpleNetworkWrapper NET;
    public static File configDir;

    public static final CreativeTabs TAB = new CreativeTabs("powah.tab") {
        @Override
        public ItemStack getTabIconItem() {
            return new ItemStack(Content.machine(com.pride.powah.block.Kind.ENERGY_CELL, Tier.BLAZING));
        }
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        configDir = e.getModConfigurationDirectory();
        PowahConfig.load(new File(configDir, "powah.cfg"));
        Content.create();
        NET = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        NET.registerMessage(PacketAction.Handler.class, PacketAction.class, 0, Side.SERVER);
        PROXY.preInit();
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        for (Block b : Content.BLOCKS) e.getRegistry().register(b);
        Content.tiles();
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        for (Item i : Content.blockItems()) e.getRegistry().register(i);
        for (Item i : Content.ITEMS) e.getRegistry().register(i);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        Content.oredict();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        GameRegistry.registerWorldGenerator(new WorldGen(), 0);
        PROXY.init();
    }

    @Mod.EventHandler
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerStartingEvent e) {
        e.registerServerCommand(new CommandPowah());
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        EnergizingRecipes.load(configDir);
    }
}
