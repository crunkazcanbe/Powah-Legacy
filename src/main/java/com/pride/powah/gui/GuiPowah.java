package com.pride.powah.gui;

import com.pride.powah.Powah;
import com.pride.powah.block.Kind;
import com.pride.powah.energy.Energy;
import com.pride.powah.energy.Transfer;
import com.pride.powah.item.Fmt;
import com.pride.powah.item.IEnderExtender;
import com.pride.powah.net.PacketAction;
import com.pride.powah.tile.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fluids.FluidStack;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** All Powah machine screens (Powah's *Screen classes), drawn with the original textures and positions. */
public class GuiPowah extends GuiContainer {
    private static final ResourceLocation BTN = new ResourceLocation("lollipop", "textures/gui/container/button_ov.png");
    private static final ResourceLocation MISC = new ResourceLocation("lollipop", "textures/gui/container/misc.png");
    private static final int[][] SIDE_OFF = {{0, 6}, {0, -6}, {0, 0}, {6, 6}, {-6, 0}, {6, 0}}; // down up north south west east
    private final TilePowah te;
    private final Kind kind;
    private final ResourceLocation bg;
    private final EnumFacing cableSide;
    private float heat;

    public GuiPowah(ContainerPowah c, EnumFacing cableSide) {
        super(c);
        this.te = c.te;
        this.kind = c.kind;
        this.cableSide = cableSide;
        String tex;
        switch (kind) {
            case ENERGY_CELL: tex = "energy_cell"; xSize = 176; ySize = 141; break;
            case ENDER_CELL: case ENDER_GATE: tex = "ender_cell"; xSize = 176; ySize = 164; break;
            case FURNATOR: tex = "furnator"; xSize = 176; ySize = 166; break;
            case MAGMATOR: tex = "magmator"; xSize = 176; ySize = 166; break;
            case THERMO_GENERATOR: tex = "thermo"; xSize = 176; ySize = 166; break;
            case REACTOR: tex = "reactor"; xSize = 176; ySize = 166; break;
            case ENERGY_DISCHARGER: tex = "discharger"; xSize = 176; ySize = 166; break;
            case PLAYER_TRANSMITTER: tex = "player_transmitter"; xSize = 176; ySize = 141; break;
            case ENERGY_CABLE: tex = "cable"; xSize = 153; ySize = 29; break;
            default: tex = "wide_energy"; xSize = 176; ySize = 141; break;
        }
        bg = new ResourceLocation("powah", "textures/gui/container/" + tex + ".png");
    }

    private ResourceLocation tex(String n) { return new ResourceLocation("powah", "textures/gui/container/" + n + ".png"); }

    private void send(int action, int arg) { Powah.NET.sendToServer(new PacketAction(te.getPos(), action, arg)); }

    private boolean energyScreen() { return te instanceof TileEnergy && kind != Kind.ENERGY_CABLE; }

    @Override
    public void updateScreen() {
        super.updateScreen();
        boolean burning = te instanceof TileFurnator ? ((TileFurnator) te).burning : te instanceof TileMagmator && ((TileMagmator) te).burning;
        heat = Math.max(0, Math.min(20, heat + (burning ? 1 : -1)));
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        super.drawScreen(mx, my, pt);
        renderHoveredToolTip(mx, my);
        List<String> tip = tooltip(mx - guiLeft, my - guiTop);
        if (!tip.isEmpty()) drawHoveringText(tip, mx, my);
    }

    // ------------------------------------------------------------------ drawing helpers
    private void bind(ResourceLocation r) { mc.getTextureManager().bindTexture(r); }

    private void blit(int x, int y, int u, int v, int w, int h) { drawTexturedModalRect(guiLeft + x, guiTop + y, u, v, w, h); }

    /** Powah Texture.drawScalableW */
    private void gaugeW(int x, int y, int u, int v, int w, int h, float f) { blit(x, y, u, v, (int) (f * w), h); }

    /** Powah Texture.drawScalableH: fills from the bottom */
    private void gaugeH(int x, int y, int u, int v, int w, int h, float f) {
        int i = (int) (f * h);
        blit(x, y + h - i, u, v + h - i, w, i);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) { return mx >= x && my >= y && mx < x + w && my < y + h; }

    private int sideX(int i) { return xSize + 8 + SIDE_OFF[i][0]; }
    private int sideY(int i) { return 14 + SIDE_OFF[i][1]; }

    @Override
    protected void drawGuiContainerBackgroundLayer(float pt, int mx, int my) {
        GlStateManager.color(1, 1, 1, 1);
        bind(bg);
        blit(0, 0, 0, 0, xSize, ySize);
        Energy e = te instanceof TileEnergy ? ((TileEnergy) te).getEnergy() : null;
        switch (kind) {
            case ENERGY_CELL: case PLAYER_TRANSMITTER: gaugeW(31, 6, 0, 141, 139, 37, e.subSized());
                if (te instanceof TileTransmitter && ((TileTransmitter) te).active()) blit(9, 5, 176, 0, 6, 6);
                break;
            case ENDER_CELL: case ENDER_GATE: {
                gaugeW(31, 6, 0, 164, 139, 37, e.subSized());
                int max = ((TileEnder) te).maxChannels();
                for (int i = 0; i < max; i++) blit(5 + i * 14, 55, i == ((TileEnder) te).channel ? 176 : 188, 0, 12, 12);
                break;
            }
            case SOLAR_PANEL: case ENERGY_HOPPER: gaugeW(6, 6, 0, 141, 164, 37, e.subSized()); break;
            case ENERGY_DISCHARGER: gaugeW(6, 6, 0, 166, 164, 37, e.subSized()); break;
            case FURNATOR:
                gaugeH(5, 5, 176, 0, 14, 39, e.subSized());
                gaugeH(110, 18, 190, 0, 4, 16, ((TileFurnator) te).carbon.subSized());
                GlStateManager.enableBlend();
                GlStateManager.color(1, 1, 1, heat / 20F);
                blit(94, 43, 176, 39, 11, 18);
                GlStateManager.color(1, 1, 1, 1);
                break;
            case MAGMATOR:
                bind(tex("furnator"));
                gaugeH(5, 5, 176, 0, 14, 39, e.subSized());
                bind(bg);
                GlStateManager.enableBlend();
                GlStateManager.color(1, 1, 1, heat / 20F);
                blit(83, 29, 176, 39, 11, 18);
                GlStateManager.color(1, 1, 1, 1);
                break;
            case THERMO_GENERATOR: gaugeH(5, 5, 176, 0, 14, 39, e.subSized()); break;
            case REACTOR: {
                TileReactor r = (TileReactor) te;
                gaugeH(5, 5, 176, 0, 14, 39, e.subSized());
                gaugeH(103, 13, 190, 16, 5, 48, r.fuel.subSized());
                gaugeH(51, 6, 190, 0, 5, 16, r.carbon.subSized());
                gaugeH(51, 52, 195, 0, 5, 16, r.redstoneT.subSized());
                gaugeH(140, 52, 200, 0, 5, 16, r.solidCoolant.subSized());
                gaugeH(114, 28, 205, 0, 4, 18, r.temp.subSized());
                blit(-15, 6, 209, 0, 15, 16);
                blit(-11, 10, 224, r.genModeOn ? 8 : 0, 8, 8);
                break;
            }
            case ENERGY_CABLE: {
                Transfer t = ((TileEnergy) te).side(cableSide);
                blit(5, 5, 153 + 18 * (t == Transfer.ALL ? 0 : t == Transfer.EXTRACT ? 1 : t == Transfer.RECEIVE ? 2 : 3), 0, 18, 19);
                break;
            }
            default:
        }
        if (te.tank != null) drawTank(157, 5, 14, 65);
        // side config + redstone buttons (lollipop button_ov.png), outside the right edge
        bind(BTN);
        if (energyScreen()) {
            blit(sideX(1) - 8, sideY(1) - 4, 0, 0, 23, 25);
            for (int i = 0; i < 6; i++) {
                Transfer t = ((TileEnergy) te).side(EnumFacing.getFront(i));
                blit(sideX(i), sideY(i), t == Transfer.ALL ? 28 : t == Transfer.EXTRACT ? 33 : t == Transfer.RECEIVE ? 38 : 43, 16, 5, 5);
            }
            blit(xSize + 14, 4, 23, 16, 5, 5);
        }
        int rx = kind == Kind.ENERGY_CABLE ? -21 + 2 : xSize + 2, ry = kind == Kind.ENERGY_CABLE ? 7 + 3 : 31 + 3;
        if (te instanceof TileEnergy) {
            blit(rx - 2, ry - 4, 23, 0, 15, 16);
            blit(rx, ry, te.redstone == 0 ? 38 : te.redstone == 2 ? 47 : 38, te.redstone == 1 ? 8 : 0, 9, 8);
        }
        // Ender extender highlight (shift held)
        if (te instanceof TileEnder && isShiftKeyDown()) {
            bind(MISC);
            for (Slot s : inventorySlots.inventorySlots) {
                ItemStack st = s.getStack();
                if (st.getItem() instanceof IEnderExtender && ((IEnderExtender) st.getItem()).extendedCapacity(st) > 0 && !((TileEnder) te).isGate())
                    blit(s.xPos, s.yPos, 0, 0, 16, 16);
            }
        }
    }

    private void drawTank(int x, int y, int w, int h) {
        FluidStack fs = te.tank.getFluid();
        if (fs == null || fs.amount <= 0) return;
        TextureAtlasSprite sp = mc.getTextureMapBlocks().getAtlasSprite(fs.getFluid().getStill(fs).toString());
        int col = fs.getFluid().getColor(fs);
        bind(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.color((col >> 16 & 255) / 255F, (col >> 8 & 255) / 255F, (col & 255) / 255F, 1);
        int fill = (int) ((long) h * fs.amount / te.tank.getCapacity());
        for (int dy = 0; dy < fill; dy += 16) {
            int seg = Math.min(16, fill - dy);
            for (int dx = 0; dx < w; dx += 16) {
                int sw = Math.min(16, w - dx);
                drawTexturedModalRect(guiLeft + x + dx, guiTop + y + h - dy - seg, sp, sw, seg);
            }
        }
        GlStateManager.color(1, 1, 1, 1);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mx, int my) {
        GlStateManager.enableBlend();
        Energy e = te instanceof TileEnergy ? ((TileEnergy) te).getEnergy() : null;
        int dim = 0x66000000;
        String fe = e == null ? "" : Fmt.commas(e.getStored()) + "/" + Fmt.num(e.getCapacity()) + " FE";
        switch (kind) {
            case ENERGY_CELL:
                fontRenderer.drawString(((TileEnergyCell) te).isCreative() ? I18n.format("info.powah.unlimited") : fe, 38, 13, dim);
                fontRenderer.drawString(Fmt.num(e.getMaxExtract()) + " FE/t", 38, 27, dim);
                break;
            case PLAYER_TRANSMITTER:
                fontRenderer.drawString(fe, 38, 13, dim);
                fontRenderer.drawString(Fmt.num(e.getMaxExtract()) + " FE/t", 38, 27, dim);
                break;
            case SOLAR_PANEL: case ENERGY_HOPPER: case ENERGY_DISCHARGER:
                fontRenderer.drawString(fe, 12, 13, dim);
                fontRenderer.drawString(Fmt.num(e.getMaxExtract()) + " FE/t", 12, 27, dim);
                if (te instanceof TileSolar && !((TileSolar) te).canSeeSky && !((TileSolar) te).hasLensOfEnder)
                    fontRenderer.drawString(TextFormatting.DARK_RED + "No sky", 120, 27, 0xFF000000);
                break;
            case ENDER_CELL: case ENDER_GATE: {
                fontRenderer.drawString(fe, 38, 13, 0x664affde);
                fontRenderer.drawString(Fmt.num(((TileEnergy) te).energyTransfer()) + " FE/t", 38, 27, 0x664affde);
                int max = ((TileEnder) te).maxChannels();
                GlStateManager.pushMatrix();
                GlStateManager.scale(0.5F, 0.5F, 1);
                for (int i = 1; i < 13; i++) {
                    String s = "" + i;
                    int x = 2 * (5 + (i - 1) * 14) + 12 - fontRenderer.getStringWidth(s) / 2;
                    fontRenderer.drawString(s, x, 119, i <= max ? 0xFF3E8087 : 0x663E8087);
                }
                GlStateManager.popMatrix();
                break;
            }
            case THERMO_GENERATOR: {
                TileThermo t = (TileThermo) te;
                long gen = t.energyGeneration();
                long pct = gen > 0 ? 100 * t.generating / gen : 0;
                fontRenderer.drawString(pct + "% (" + t.generating + " FE/t)", 34, 10, 0x555555);
                break;
            }
            case ENERGY_CABLE: {
                String s = I18n.format("info.lollipop.side." + cableSide.getName());
                fontRenderer.drawString(s, xSize / 2 - fontRenderer.getStringWidth(s) / 2, 10, 0x555555);
                break;
            }
            default:
        }
    }

    private List<String> tooltip(int x, int y) {
        List<String> l = new ArrayList<>();
        Energy e = te instanceof TileEnergy ? ((TileEnergy) te).getEnergy() : null;
        if (energyScreen()) {
            for (int i = 0; i < 6; i++) {
                if (in(x, y, sideX(i), sideY(i), 5, 5)) {
                    EnumFacing f = EnumFacing.getFront(i);
                    l.add(TextFormatting.GRAY + I18n.format("info.lollipop.facing") + ": " + TextFormatting.DARK_GRAY + I18n.format("info.lollipop.side." + f.getName()));
                    l.add(I18n.format(((TileEnergy) te).side(f).key()));
                }
            }
            if (in(x, y, xSize + 14, 4, 5, 5)) {
                l.add(TextFormatting.GRAY + I18n.format("info.lollipop.facing") + ": " + TextFormatting.DARK_GRAY + I18n.format("info.lollipop.all"));
                l.add(I18n.format(((TileEnergy) te).side(EnumFacing.UP).key()));
            }
        }
        int rx = kind == Kind.ENERGY_CABLE ? -19 : xSize + 2, ry = kind == Kind.ENERGY_CABLE ? 10 : 34;
        if (te instanceof TileEnergy && in(x, y, rx, ry, 9, 8))
            l.add(TextFormatting.GRAY + I18n.format("info.lollipop.redstone") + ": " + TextFormatting.DARK_GRAY
                    + I18n.format(te.redstone == 0 ? "info.lollipop.ignore" : te.redstone == 1 ? "info.lollipop.on" : "info.lollipop.off"));
        boolean bigGauge = kind == Kind.FURNATOR || kind == Kind.MAGMATOR || kind == Kind.THERMO_GENERATOR || kind == Kind.REACTOR;
        if (bigGauge && in(x, y, 5, 5, 14, 39)) {
            Fmt.line(l, "info.lollipop.stored", "info.lollipop.fe.stored", Fmt.commas(e.getStored()), Fmt.num(e.getCapacity()));
            if (kind == Kind.REACTOR) {
                Fmt.line(l, "info.powah.production", "info.lollipop.fe.pet.tick", Fmt.num((long) ((TileReactor) te).calcProduction()));
            } else Fmt.line(l, "info.lollipop.generates", "info.lollipop.fe.pet.tick", Fmt.num(((TileEnergy) te).energyGeneration()));
            Fmt.line(l, "info.lollipop.max.extract", "info.lollipop.fe.pet.tick", Fmt.num(e.getMaxExtract()));
        }
        if (kind == Kind.FURNATOR && in(x, y, 110, 18, 4, 16)) l.add(TextFormatting.DARK_GRAY + I18n.format("info.powah.carbon"));
        if (kind == Kind.REACTOR) {
            TileReactor r = (TileReactor) te;
            if (in(x, y, 114, 28, 4, 18)) l.add(TextFormatting.GRAY + I18n.format("info.lollipop.temperature") + ": " + TextFormatting.RED + (int) r.temp.ticks + " C");
            if (in(x, y, 103, 13, 5, 48)) {
                l.add(TextFormatting.GRAY + I18n.format("item.powah.uraninite.name") + ": " + TextFormatting.DARK_GRAY + (int) r.fuel.ticks + "/1000");
                l.add(TextFormatting.GRAY + I18n.format("info.powah.fuel.consumption") + ": " + TextFormatting.DARK_GRAY + String.format("%.4f", r.calcConsumption()));
            }
            if (in(x, y, 51, 6, 5, 16)) l.add(TextFormatting.GRAY + I18n.format("info.powah.carbon") + ": " + TextFormatting.DARK_GRAY + (int) r.carbon.ticks);
            if (in(x, y, 51, 52, 5, 16)) l.add(TextFormatting.GRAY + I18n.format("info.powah.redstone") + ": " + TextFormatting.DARK_GRAY + (int) r.redstoneT.ticks);
            if (in(x, y, 140, 52, 5, 16)) l.add(TextFormatting.GRAY + I18n.format("info.powah.solid.coolant") + ": " + TextFormatting.DARK_GRAY
                    + (int) r.solidCoolant.ticks + " (" + r.solidCoolantTemp + " C)");
            if (in(x, y, -11, 10, 8, 8)) {
                l.add(I18n.format("info.powah.gen.mode") + ": " + (r.genModeOn ? TextFormatting.GREEN + I18n.format("info.lollipop.on") : TextFormatting.RED + I18n.format("info.lollipop.off")));
                l.add(TextFormatting.DARK_GRAY + I18n.format("info.powah.gen.mode.desc"));
            }
        }
        if (kind == Kind.ENERGY_CABLE && in(x, y, 5, 5, 18, 19)) {
            l.add(TextFormatting.GRAY + I18n.format("info.lollipop.side." + cableSide.getName()));
            l.add(I18n.format(((TileEnergy) te).side(cableSide).key()));
        }
        if (te.tank != null && in(x, y, 157, 5, 14, 65)) {
            FluidStack fs = te.tank.getFluid();
            String purpose = kind == Kind.MAGMATOR ? "info.lollipop.fluid" : "info.lollipop.coolant";
            if (fs == null) l.add(TextFormatting.GRAY + I18n.format(purpose) + ": " + TextFormatting.DARK_GRAY + I18n.format("info.lollipop.empty"));
            else {
                l.add(TextFormatting.GRAY + I18n.format(purpose) + ": " + TextFormatting.AQUA + fs.getLocalizedName());
                l.add(TextFormatting.DARK_GRAY + I18n.format("info.lollipop.mb.stored", Fmt.commas(fs.amount), Fmt.commas(te.tank.getCapacity())));
                if (kind == Kind.MAGMATOR) Fmt.line(l, "info.lollipop.Gain", "info.lollipop.fe.per.mb", Generators.magmatic(fs), "100");
                else {
                    Integer c = Generators.coolant(fs);
                    if (c != null) l.add(TextFormatting.GRAY + I18n.format("info.lollipop.temperature") + ": " + TextFormatting.AQUA + c + " C");
                }
            }
            l.add(TextFormatting.DARK_GRAY + "Click with a bucket to fill");
        }
        return l;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws java.io.IOException {
        int x = mx - guiLeft, y = my - guiTop;
        if (button == 0) {
            if (energyScreen()) {
                for (int i = 0; i < 6; i++) if (in(x, y, sideX(i) - 1, sideY(i) - 1, 7, 7)) { click(); send(PacketAction.SIDE, i); return; }
                if (in(x, y, xSize + 13, 3, 7, 7)) { click(); send(PacketAction.SIDE, 6); return; }
            }
            int rx = kind == Kind.ENERGY_CABLE ? -19 : xSize + 2, ry = kind == Kind.ENERGY_CABLE ? 10 : 34;
            if (te instanceof TileEnergy && in(x, y, rx, ry, 9, 8)) { click(); send(PacketAction.REDSTONE, 0); return; }
            if (te instanceof TileEnder) {
                int max = ((TileEnder) te).maxChannels();
                for (int i = 0; i < max; i++) if (in(x, y, 5 + i * 14, 55, 12, 12)) { click(); send(PacketAction.CHANNEL, i); return; }
            }
            if (kind == Kind.REACTOR && in(x, y, -11, 10, 8, 8)) { click(); send(PacketAction.GEN_MODE, 0); return; }
            if (kind == Kind.ENERGY_CABLE && in(x, y, 5, 5, 18, 19)) { click(); send(PacketAction.SIDE, cableSide.getIndex()); return; }
        }
        if (te.tank != null && in(x, y, 157, 5, 14, 65) && !mc.player.inventory.getItemStack().isEmpty()) {
            send(PacketAction.TANK, button);
            return;
        }
        super.mouseClicked(mx, my, button);
    }

    private void click() {
        mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(net.minecraft.init.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    /** JEI exclusion zones (side config + redstone buttons) */
    public List<Rectangle> extraAreas() {
        List<Rectangle> r = new ArrayList<>();
        if (energyScreen()) r.add(new Rectangle(guiLeft + sideX(1) - 8, guiTop + sideY(1) - 4, 23, 25));
        if (te instanceof TileEnergy) r.add(new Rectangle(guiLeft + xSize, guiTop + 30, 15, 16));
        if (kind == Kind.REACTOR) r.add(new Rectangle(guiLeft - 15, guiTop + 6, 15, 16));
        return r;
    }
}
