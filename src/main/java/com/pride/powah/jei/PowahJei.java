package com.pride.powah.jei;

import com.pride.powah.Content;
import com.pride.powah.EnergizingRecipes;
import com.pride.powah.PowahConfig;
import com.pride.powah.Tier;
import com.pride.powah.block.Kind;
import com.pride.powah.gui.GuiPowah;
import com.pride.powah.item.Fmt;
import mezz.jei.api.*;
import mezz.jei.api.gui.IAdvancedGuiHandler;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import javax.annotation.Nullable;
import java.awt.Rectangle;
import java.util.*;

/** JEI: energizing + Powah's info categories (magmatic fluids, coolants, solid coolants, heat sources, reactor fuels). */
@JEIPlugin
public class PowahJei implements IModPlugin {
    static final String ENERGIZING = "powah.energizing", MAGMATIC = "powah.magmatic", COOLANT = "powah.coolant", SOLID = "powah.solid_coolant",
            HEAT = "powah.heat", FUEL = "powah.reactor_fuel";
    private IDrawable slot;

    @Override
    public void registerCategories(IRecipeCategoryRegistration r) {
        IGuiHelper g = r.getJeiHelpers().getGuiHelper();
        slot = g.getSlotDrawable();
        r.addRecipeCategories(new Energizing(g),
                new Info(g, MAGMATIC, "gui.powah.jei.category.magmatic", true),
                new Info(g, COOLANT, "gui.powah.jei.category.coolant", true),
                new Info(g, SOLID, "gui.powah.jei.category.solid.coolant", false),
                new Info(g, HEAT, "gui.powah.jei.category.heat.sources", false),
                new Info(g, FUEL, "gui.powah.jei.category.reactor.fuels", false));
    }

    @Override
    public void register(IModRegistry reg) {
        List<IRecipeWrapper> en = new ArrayList<>();
        for (EnergizingRecipes.Recipe r : EnergizingRecipes.RECIPES.values()) en.add(new EnergizingW(r));
        reg.addRecipes(en, ENERGIZING);
        reg.addRecipeCatalyst(new ItemStack(Content.ORB), ENERGIZING);
        for (Tier t : Tier.NORMAL) reg.addRecipeCatalyst(new ItemStack(Content.machine(Kind.ENERGIZING_ROD, t)), ENERGIZING);

        List<IRecipeWrapper> mag = new ArrayList<>(), cool = new ArrayList<>(), solid = new ArrayList<>(), heat = new ArrayList<>(), fuel = new ArrayList<>();
        PowahConfig.MAGMATIC.forEach((f, v) -> { if (FluidRegistry.getFluid(f) != null) mag.add(new InfoW(null, new FluidStack(FluidRegistry.getFluid(f), 100), I18n.format("info.lollipop.fe.per.mb", v, 100))); });
        PowahConfig.COOLANTS.forEach((f, v) -> { if (FluidRegistry.getFluid(f) != null) cool.add(new InfoW(null, new FluidStack(FluidRegistry.getFluid(f), 1000), v + " C")); });
        PowahConfig.SOLID_COOLANTS.forEach((i, v) -> { ItemStack s = stack(i); if (!s.isEmpty()) solid.add(new InfoW(s, null, v[1] + " C, " + v[0] + " ticks")); });
        PowahConfig.REACTOR_FUELS.forEach((i, v) -> { ItemStack s = stack(i); if (!s.isEmpty()) fuel.add(new InfoW(s, null, v[0] + " fuel, " + v[1] + " C")); });
        PowahConfig.HEAT.forEach((i, v) -> {
            ItemStack s = stack(i);
            if (!s.isEmpty()) heat.add(new InfoW(s, null, v + " C"));
            else if (FluidRegistry.getFluid(i) != null) heat.add(new InfoW(null, new FluidStack(FluidRegistry.getFluid(i), 1000), v + " C"));
        });
        reg.addRecipes(mag, MAGMATIC);
        reg.addRecipes(cool, COOLANT);
        reg.addRecipes(solid, SOLID);
        reg.addRecipes(heat, HEAT);
        reg.addRecipes(fuel, FUEL);
        for (Tier t : Tier.NORMAL) {
            reg.addRecipeCatalyst(new ItemStack(Content.machine(Kind.MAGMATOR, t)), MAGMATIC);
            reg.addRecipeCatalyst(new ItemStack(Content.machine(Kind.THERMO_GENERATOR, t)), COOLANT, HEAT);
            reg.addRecipeCatalyst(new ItemStack(Content.machine(Kind.REACTOR, t)), COOLANT, SOLID, FUEL);
        }
        reg.addIngredientInfo(new ItemStack(Content.PLAYER_AERIAL_PEARL), VanillaTypes.ITEM, I18n.format("jei.powah.player_aerial_pearl"));
        reg.addIngredientInfo(new ItemStack(Content.BINDING_CARD_DIM), VanillaTypes.ITEM, I18n.format("jei.powah.binding_card_dim"));
        reg.addIngredientInfo(new ItemStack(Content.LENS_OF_ENDER), VanillaTypes.ITEM, I18n.format("jei.powah.lens_of_ender"));
        reg.addAdvancedGuiHandlers(new IAdvancedGuiHandler<GuiPowah>() {
            @Override public Class<GuiPowah> getGuiContainerClass() { return GuiPowah.class; }
            @Nullable @Override public List<Rectangle> getGuiExtraAreas(GuiPowah gui) { return gui.extraAreas(); }
        });
    }

    static ItemStack stack(String id) {
        String name = id;
        int meta = 0;
        if (id.contains("@")) { name = id.substring(0, id.indexOf('@')); meta = Integer.parseInt(id.substring(id.indexOf('@') + 1)); }
        Item i = Item.getByNameOrId(name);
        if (i == null || i == net.minecraft.init.Items.AIR) {
            Block b = Block.getBlockFromName(name);
            i = b == null ? null : Item.getItemFromBlock(b);
        }
        return i == null || i == net.minecraft.init.Items.AIR ? ItemStack.EMPTY : new ItemStack(i, 1, meta);
    }

    // ------------------------------------------------------------------ energizing
    static class EnergizingW implements IRecipeWrapper {
        final EnergizingRecipes.Recipe r;

        EnergizingW(EnergizingRecipes.Recipe r) { this.r = r; }

        @Override
        public void getIngredients(IIngredients ing) {
            ing.setInputLists(VanillaTypes.ITEM, r.ingredients);
            ing.setOutput(VanillaTypes.ITEM, r.result);
        }

        @Override
        public void drawInfo(Minecraft mc, int w, int h, int mx, int my) {
            String s = Fmt.commas(r.scaledEnergy()) + " FE";
            mc.fontRenderer.drawString(s, w / 2 - mc.fontRenderer.getStringWidth(s) / 2, 44, 0x444444);
        }
    }

    class Energizing implements IRecipeCategory<EnergizingW> {
        final IDrawable bg, icon, arrow;

        Energizing(IGuiHelper g) {
            bg = g.createBlankDrawable(150, 56);
            icon = g.createDrawableIngredient(new ItemStack(Content.ORB));
            arrow = g.getSlotDrawable();
        }

        @Override public String getUid() { return ENERGIZING; }
        @Override public String getTitle() { return I18n.format("gui.powah.jei.category.energizing"); }
        @Override public String getModName() { return "Powah Legacy"; }
        @Override public IDrawable getBackground() { return bg; }
        @Nullable @Override public IDrawable getIcon() { return icon; }

        @Override
        public void drawExtras(Minecraft mc) {
            for (int i = 0; i < 6; i++) slot.draw(mc, 4 + (i % 3) * 18, 4 + (i / 3) * 18);
            // arrow (shaft + head): the font has no '→' glyph, it drew as a dot
            net.minecraft.client.gui.Gui.drawRect(62, 17, 80, 20, 0xFF8B8B8B);
            for (int i = 0; i < 6; i++) net.minecraft.client.gui.Gui.drawRect(80 + i, 13 + i, 81 + i, 24 - i, 0xFF8B8B8B);
            slot.draw(mc, 90, 9);
        }

        @Override
        public void setRecipe(IRecipeLayout l, EnergizingW w, IIngredients ing) {
            List<List<ItemStack>> in = ing.getInputs(VanillaTypes.ITEM);
            for (int i = 0; i < in.size() && i < 6; i++) {
                l.getItemStacks().init(i, true, 4 + (i % 3) * 18, 4 + (i / 3) * 18);
                l.getItemStacks().set(i, in.get(i));
            }
            l.getItemStacks().init(6, false, 90, 9);
            l.getItemStacks().set(6, ing.getOutputs(VanillaTypes.ITEM).get(0));
        }
    }

    // ------------------------------------------------------------------ info lists
    static class InfoW implements IRecipeWrapper {
        final ItemStack item;
        final FluidStack fluid;
        final String text;

        InfoW(ItemStack item, FluidStack fluid, String text) {
            this.item = item;
            this.fluid = fluid;
            this.text = text;
        }

        @Override
        public void getIngredients(IIngredients ing) {
            if (item != null) ing.setInput(VanillaTypes.ITEM, item);
            if (fluid != null) ing.setInput(VanillaTypes.FLUID, fluid);
        }

        @Override
        public void drawInfo(Minecraft mc, int w, int h, int mx, int my) {
            mc.fontRenderer.drawString(text, 24, 5, 0x444444);
        }
    }

    class Info implements IRecipeCategory<InfoW> {
        final String uid, title;
        final boolean fluid;
        final IDrawable bg;

        Info(IGuiHelper g, String uid, String title, boolean fluid) {
            this.uid = uid;
            this.title = title;
            this.fluid = fluid;
            bg = g.createBlankDrawable(150, 18);
        }

        @Override public String getUid() { return uid; }
        @Override public String getTitle() { return I18n.format(title); }
        @Override public String getModName() { return "Powah Legacy"; }
        @Override public IDrawable getBackground() { return bg; }

        @Override
        public void drawExtras(Minecraft mc) {
            slot.draw(mc, 0, 0);
        }

        @Override
        public void setRecipe(IRecipeLayout l, InfoW w, IIngredients ing) {
            if (w.item != null) {
                l.getItemStacks().init(0, true, 0, 0);
                l.getItemStacks().set(0, w.item);
            } else {
                l.getFluidStacks().init(0, true, 1, 1, 16, 16, w.fluid.amount, false, null);
                l.getFluidStacks().set(0, w.fluid);
            }
        }
    }
}
