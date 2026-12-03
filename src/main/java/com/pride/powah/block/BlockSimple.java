package com.pride.powah.block;

import com.pride.powah.Content;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;

import java.util.Random;

/** Crystal/steel/uraninite storage blocks, dry ice and the uraninite ores (ore drops raw uraninite like Powah's loot tables). */
public class BlockSimple extends Block {
    private final int rawDrops;

    public BlockSimple(Material m, SoundType sound, float hardness, float resistance, int rawDrops) {
        super(m);
        setHardness(hardness);
        setResistance(resistance);
        setSoundType(sound);
        this.rawDrops = rawDrops;
        setHarvestLevel("pickaxe", rawDrops > 0 ? 2 : 0);
    }

    @Override
    public Item getItemDropped(IBlockState s, Random r, int fortune) {
        return rawDrops > 0 ? Content.URANINITE_RAW : super.getItemDropped(s, r, fortune);
    }

    @Override
    public int quantityDropped(Random r) {
        return rawDrops > 0 ? rawDrops : 1;
    }

    /** vanilla ore_drops formula (same as minecraft:apply_bonus ore_drops) */
    @Override
    public int quantityDroppedWithBonus(int fortune, Random r) {
        if (rawDrops <= 0 || fortune <= 0) return quantityDropped(r);
        int i = r.nextInt(fortune + 2) - 1;
        return quantityDropped(r) * (Math.max(i, 0) + 1);
    }

    @Override
    public int getExpDrop(IBlockState s, IBlockAccess w, BlockPos pos, int fortune) {
        return rawDrops > 0 ? MathHelper.getInt(new Random(), 0, 2) : 0;
    }
}
