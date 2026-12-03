package com.pride.powah.client;

import com.pride.powah.CommonProxy;
import com.pride.powah.Content;
import com.pride.powah.Powah;
import com.pride.powah.item.EntityChargedSnowball;
import com.pride.powah.tile.*;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = Powah.MODID, value = Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @Override
    public void preInit() {
        RenderingRegistry.registerEntityRenderingHandler(EntityChargedSnowball.class,
                m -> new RenderSnowball<>(m, Content.CHARGED_SNOWBALL, Minecraft.getMinecraft().getRenderItem()));
    }

    @Override
    public void init() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileReactor.class, new Renderers.Reactor());
        ClientRegistry.bindTileEntitySpecialRenderer(TileCable.class, new Renderers.Cable());
        ClientRegistry.bindTileEntitySpecialRenderer(TileOrb.class, new Renderers.Orb());
        ClientRegistry.bindTileEntitySpecialRenderer(TileRod.class, new Renderers.Rod());
        ClientRegistry.bindTileEntitySpecialRenderer(TileFurnator.class, new Renderers.Furnator());
        MinecraftForge.EVENT_BUS.register(new HudOverlay());
    }

    @Override
    public void openBook() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiBook());
    }

    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        for (Block b : Content.BLOCKS) {
            Item i = Item.getItemFromBlock(b);
            ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(b.getRegistryName(), "inventory"));
        }
        for (Item i : Content.ITEMS) ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre e) {
        Renderers.Furnator.LIT = e.getMap().registerSprite(new ResourceLocation("powah", "block/furnator_lit"));
    }
}
