package com.pride.powah.client;

import com.pride.powah.EnergizingRecipes;
import com.pride.powah.item.Fmt;
import com.pride.powah.tile.TileEnergy;
import com.pride.powah.tile.TileOrb;
import com.pride.powah.tile.TileReactorPart;
import com.pride.powah.tile.TileRod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Powah's look-at HUD (EnergizingOrbHudRenderer / EnergizingRodHudRenderer) + energy of any Powah block. */
public class HudOverlay {
    @SubscribeEvent
    public void render(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (mc.world == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || mc.currentScreen != null) return;
        TileEntity te = mc.world.getTileEntity(hit.getBlockPos());
        List<String> l = new ArrayList<>();
        if (te instanceof TileOrb) {
            TileOrb o = (TileOrb) te;
            if (o.containRecipe) {
                EnergizingRecipes.Recipe r = EnergizingRecipes.RECIPES.get(o.recipeId);
                if (r != null) l.add(TextFormatting.YELLOW + r.result.getDisplayName() + (r.result.getCount() > 1 ? " x" + r.result.getCount() : ""));
                l.add(TextFormatting.GRAY + Fmt.commas(o.buffer.getStored()) + "/" + Fmt.num(o.buffer.getCapacity()) + " FE  " + TextFormatting.AQUA + o.buffer.getPercent() + "%");
            }
        } else if (te instanceof TileRod) {
            TileRod r = (TileRod) te;
            l.add(TextFormatting.GRAY + Fmt.commas(r.getEnergy().getStored()) + "/" + Fmt.num(r.getEnergy().getCapacity()) + " FE");
            l.add(r.hasOrb() ? TextFormatting.GREEN + "Linked to orb" : TextFormatting.RED + "No orb in range");
        } else if (te instanceof TileEnergy && !(te instanceof com.pride.powah.tile.TileCable)) {
            TileEnergy t = (TileEnergy) te;
            l.add(TextFormatting.GRAY + I18n.format("info.lollipop.stored") + ": " + TextFormatting.WHITE + Fmt.num(t.getEnergy().getStored()) + "/" + Fmt.num(t.getEnergy().getCapacity()) + " FE");
        } else if (te instanceof TileReactorPart && ((TileReactorPart) te).built) {
            TileEntity c = mc.world.getTileEntity(((TileReactorPart) te).corePos);
            if (c instanceof TileEnergy) l.add(TextFormatting.GRAY + I18n.format("info.lollipop.stored") + ": " + TextFormatting.WHITE
                    + Fmt.num(((TileEnergy) c).getEnergy().getStored()) + "/" + Fmt.num(((TileEnergy) c).getEnergy().getCapacity()) + " FE");
        }
        if (l.isEmpty()) return;
        ScaledResolution sr = e.getResolution();
        FontRenderer f = mc.fontRenderer;
        int y = sr.getScaledHeight() / 2 + 12;
        for (String s : l) {
            f.drawStringWithShadow(s, sr.getScaledWidth() / 2F - f.getStringWidth(s) / 2F, y, 0xFFFFFF);
            y += 10;
        }
    }
}
