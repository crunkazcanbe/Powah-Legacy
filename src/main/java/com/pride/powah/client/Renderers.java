package com.pride.powah.client;

import com.pride.powah.Tier;
import com.pride.powah.block.BlockPowah;
import com.pride.powah.energy.Transfer;
import com.pride.powah.item.ItemWrench;
import com.pride.powah.tile.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Ports of Powah's block entity renderers. */
public final class Renderers {
    private Renderers() {}

    static ResourceLocation rl(String p) { return new ResourceLocation("powah", p); }

    static void fullBright() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
    }

    // ------------------------------------------------------------------ reactor
    public static class Reactor extends TileEntitySpecialRenderer<TileReactor> {
        private final Models.Reactor model = new Models.Reactor();

        @Override
        public void render(TileReactor te, double x, double y, double z, float pt, int destroy, float alpha) {
            if (!te.isBuilt()) return;
            Tier tier = te.tier();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.scale(1.0F, -1.0F, -1.0F);
            GlStateManager.translate(0.0, -1.0, 0.0);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.color(1, 1, 1, 1);
            bindTexture(rl("textures/model/tile/reactor.png"));
            model.body.render(0.0625F);
            if (te.running) {
                bindTexture(rl("textures/model/tile/reactor_on.png"));
                model.body.render(0.0625F);
            }
            if (!te.fuel.isEmpty()) {
                float pulse = 0.5F + 0.5F * MathHelper.sin((te.getWorld().getTotalWorldTime() + pt) / 10F);
                float b = te.bright.subSized();
                GlStateManager.disableLighting();
                fullBright();
                GlStateManager.color(1, 1, 1, 0.35F + 0.65F * Math.max(b, pulse * 0.6F));
                bindTexture(rl("textures/model/tile/reactor_filled.png"));
                model.body.render(0.0625F);
                GlStateManager.enableLighting();
                GlStateManager.color(1, 1, 1, 1);
                int l = te.getWorld().getCombinedLight(te.getPos().up(), 0);
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, l % 65536, l / 65536);
            }
            if (tier != Tier.STARTER) {
                bindTexture(rl("textures/model/tile/reactor_" + tier.id + ".png"));
                model.body.render(0.0625F);
            }
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }

        @Override
        public boolean isGlobalRenderer(TileReactor te) { return true; }
    }

    // ------------------------------------------------------------------ cable side plates
    public static class Cable extends TileEntitySpecialRenderer<TileCable> {
        private final Models.Cable model = new Models.Cable();

        @Override
        public void render(TileCable te, double x, double y, double z, float pt, int destroy, float alpha) {
            Tier tier = te.tier();
            boolean any = false;
            for (EnumFacing f : EnumFacing.VALUES) if (te.plate(f) != Transfer.NONE) any = true;
            if (!any) return;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 1.5 - 0.125, z + 0.5);
            GlStateManager.scale(1.0F, -1.0F, -1.0F);
            GlStateManager.color(1, 1, 1, 1);
            for (EnumFacing f : EnumFacing.VALUES) {
                Transfer t = te.plate(f);
                if (t == Transfer.NONE) continue;
                String v = t == Transfer.ALL ? "all" : t == Transfer.RECEIVE ? "out" : "in";
                bindTexture(rl("textures/model/tile/energy_cable_" + tier.id + "_" + v + ".png"));
                model.arm[f.getIndex()].render(0.0625F);
                model.plate[f.getIndex()].render(0.0625F);
            }
            GlStateManager.popMatrix();
        }
    }

    // ------------------------------------------------------------------ energizing orb: items + glowing core
    public static class Orb extends TileEntitySpecialRenderer<TileOrb> {
        private final Models.Orb model = new Models.Orb();

        @Override
        public void render(TileOrb te, double x, double y, double z, float pt, int destroy, float alpha) {
            EnumFacing up = te.orbUp();
            float ticks = (te.ticks + pt) / 200.0F;
            double cx = 0.5 + up.getFrontOffsetX() * 0.1, cy = 0.5 + up.getFrontOffsetY() * 0.1, cz = 0.5 + up.getFrontOffsetZ() * 0.1;
            ItemStack out = te.inv.getStackInSlot(0);
            List<ItemStack> ins = new ArrayList<>();
            for (int i = 1; i < 7; i++) if (!te.inv.getStackInSlot(i).isEmpty()) ins.add(te.inv.getStackInSlot(i));
            RenderItem ri = Minecraft.getMinecraft().getRenderItem();
            if (!out.isEmpty()) item(ri, out, x + cx, y + cy, z + cz, ticks);
            else for (int i = 0; i < ins.size(); i++) {
                double a = 2 * Math.PI * i / ins.size();
                double r = ins.size() == 1 ? 0 : 0.1;
                item(ri, ins.get(i), x + cx + Math.cos(a) * r, y + cy, z + cz + Math.sin(a) * r, ticks);
            }
            // core
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            rotateUp(up);
            GlStateManager.translate(0, 0.1, 0);
            GlStateManager.scale(1.8F, 1.8F, 1.8F);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE); // glow, like entityBlendedNoDepthWrite
            GlStateManager.depthMask(false);
            GlStateManager.disableLighting();
            fullBright();
            GlStateManager.color(1, 1, 1, te.containRecipe ? 0.9F : 0.5F);
            bindTexture(rl("textures/model/tile/energy_charge.png"));
            model.cube.render(0.0625F);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.enableLighting();
            GlStateManager.depthMask(true);
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }

        private static void item(RenderItem ri, ItemStack s, double x, double y, double z, float ticks) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.scale(0.35F, 0.35F, 0.35F);
            GlStateManager.rotate(-ticks * 360.0F, 0, 1, 0);
            RenderHelper.enableStandardItemLighting();
            ri.renderItem(s, ItemCameraTransforms.TransformType.FIXED);
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
        }
    }

    static void rotateUp(EnumFacing up) {
        switch (up) {
            case DOWN: GlStateManager.rotate(180, 1, 0, 0); break;
            case NORTH: GlStateManager.rotate(-90, 1, 0, 0); break;
            case SOUTH: GlStateManager.rotate(90, 1, 0, 0); break;
            case WEST: GlStateManager.rotate(90, 0, 0, 1); break;
            case EAST: GlStateManager.rotate(-90, 0, 0, 1); break;
            default:
        }
    }

    // ------------------------------------------------------------------ energizing rod beam
    public static class Rod extends TileEntitySpecialRenderer<TileRod> {
        @Override
        public void render(TileRod te, double x, double y, double z, float pt, int destroy, float alpha) {
            TileOrb orb = te.orb();
            if (orb == null) return;
            boolean link = false;
            EntityPlayer p = Minecraft.getMinecraft().player;
            for (EnumHand h : EnumHand.values()) {
                ItemStack s = p.getHeldItem(h);
                if (s.getItem() instanceof ItemWrench && ItemWrench.mode(s) == 2) link = true;
            }
            if (!te.coolDown.ended() && !link) return;
            Vec3d pos = new Vec3d(te.getPos()).addVector(0.5, 0.5, 0.5);
            Vec3d d = pos.subtract(orb.center());
            double len = d.lengthVector();
            d = d.normalize();
            float f5 = (float) Math.acos(MathHelper.clamp(d.y, -1, 1));
            float f6 = (float) MathHelper.atan2(d.z, d.x);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.rotate((((float) Math.PI / 2F) - f6) * (180F / (float) Math.PI), 0, 1, 0);
            GlStateManager.rotate(f5 * (180F / (float) Math.PI), 1, 0, 0);
            bindTexture(Renderers.rl("textures/model/tile/beam.png"));
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            GlStateManager.depthMask(false);
            GlStateManager.disableCull();
            GlStateManager.disableLighting();
            fullBright();
            int c = te.tier().color;
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            float time = (te.getWorld().getTotalWorldTime() + pt) * 0.05F;
            float v0 = -time % 1F, v1 = (float) (len * 5.05) + v0;
            float w = 0.12F;
            Tessellator t = Tessellator.getInstance();
            BufferBuilder bb = t.getBuffer();
            bb.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
            for (int k = 0; k < 2; k++) {
                double a = k * Math.PI / 2;
                float ax = (float) Math.cos(a + Math.PI) * w, az = (float) Math.sin(a + Math.PI) * w, bx = (float) Math.cos(a) * w, bz = (float) Math.sin(a) * w;
                bb.pos(ax, 0, az).tex(1, v1).color(r, g, b, 255).endVertex();
                bb.pos(ax, -len, az).tex(1, v0).color(r, g, b, 255).endVertex();
                bb.pos(bx, -len, bz).tex(0, v0).color(r, g, b, 255).endVertex();
                bb.pos(bx, 0, bz).tex(0, v1).color(r, g, b, 255).endVertex();
            }
            t.draw();
            GlStateManager.enableLighting();
            GlStateManager.enableCull();
            GlStateManager.depthMask(true);
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            GlStateManager.disableBlend();
            GlStateManager.popMatrix();
        }

        @Override
        public boolean isGlobalRenderer(TileRod te) { return true; }
    }

    // ------------------------------------------------------------------ furnator: glowing animated front while burning
    public static class Furnator extends TileEntitySpecialRenderer<TileFurnator> {
        public static TextureAtlasSprite LIT;

        @Override
        public void render(TileFurnator te, double x, double y, double z, float pt, int destroy, float alpha) {
            if (!te.burning || LIT == null) return;
            EnumFacing f = te.getWorld().getBlockState(te.getPos()).getValue(BlockPowah.HFACING);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y + 0.5, z + 0.5);
            GlStateManager.rotate(-f.getHorizontalAngle() + 180, 0, 1, 0);
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.disableLighting();
            fullBright();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            double s = 0.485, zf = -0.5005;
            Tessellator t = Tessellator.getInstance();
            BufferBuilder bb = t.getBuffer();
            bb.begin(7, DefaultVertexFormats.POSITION_TEX);
            bb.pos(-s, -s, zf).tex(LIT.getMaxU(), LIT.getMaxV()).endVertex();
            bb.pos(-s, s, zf).tex(LIT.getMaxU(), LIT.getMinV()).endVertex();
            bb.pos(s, s, zf).tex(LIT.getMinU(), LIT.getMinV()).endVertex();
            bb.pos(s, -s, zf).tex(LIT.getMinU(), LIT.getMaxV()).endVertex();
            t.draw();
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.popMatrix();
        }
    }
}
