package com.pride.powah.tile;

import com.pride.powah.PowahConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

/** PowahAPI: magmatic fuels, coolants, heat sources, solid coolants, reactor fuels (from config). */
public final class Generators {
    private Generators() {}

    public static int magmatic(FluidStack f) {
        Integer v = f == null ? null : PowahConfig.MAGMATIC.get(f.getFluid().getName());
        return v == null ? 0 : v;
    }

    public static Integer coolant(FluidStack f) {
        return f == null ? null : PowahConfig.COOLANTS.get(f.getFluid().getName());
    }

    public static int heat(IBlockState s) {
        Block b = s.getBlock();
        Integer h = PowahConfig.HEAT.get(String.valueOf(b.getRegistryName()));
        int fromBlock = h == null ? 0 : h, fromFluid = 0;
        Fluid fluid = b instanceof IFluidBlock ? ((IFluidBlock) b).getFluid() : FluidRegistry.lookupFluidForBlock(b);
        if (fluid != null) {
            Integer fh = PowahConfig.HEAT.get(fluid.getName());
            if (fh != null) {
                int level = b instanceof BlockLiquid ? s.getValue(BlockLiquid.LEVEL) : 0;
                int amount = level >= 8 ? 8 : 8 - level; // source = full (Powah: heat * amount / 8)
                fromFluid = fh * amount / 8;
            }
            if (h != null && b instanceof BlockLiquid) fromBlock = fromFluid; // flowing lava counts by level
        }
        return Math.max(fromBlock, fromFluid);
    }

    private static int[] lookup(java.util.Map<String, int[]> m, ItemStack s) {
        if (s.isEmpty()) return null;
        String id = String.valueOf(s.getItem().getRegistryName());
        int[] v = m.get(id + "@" + s.getMetadata());
        return v != null ? v : m.get(id);
    }

    /** {amount, temperature} or null */
    public static int[] solidCoolant(ItemStack s) {
        return lookup(PowahConfig.SOLID_COOLANTS, s);
    }

    /** {fuel, temperature} or null */
    public static int[] reactorFuel(ItemStack s) {
        return lookup(PowahConfig.REACTOR_FUELS, s);
    }
}
