package com.pride.powah.world;

import com.pride.powah.Content;
import com.pride.powah.PowahConfig;
import net.minecraft.block.Block;
import net.minecraft.block.state.pattern.BlockMatcher;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/**
 * Powah ore gen (1.18+ heights rescaled to a 1.12 world): poor y5-64 (8 veins x5), normal y5-30 (6 x4), dense y5-16 (3 x3),
 * dry ice y5-64 (9 x17) in snowy/cold biomes. Overworld only.
 */
public class WorldGen implements IWorldGenerator {
    @Override
    public void generate(Random r, int cx, int cz, World w, IChunkGenerator gen, IChunkProvider prov) {
        if (w.provider.getDimension() != 0) return;
        if (PowahConfig.genUraninite) {
            ore(w, r, cx, cz, Content.URANINITE_ORE_POOR, 5, PowahConfig.poorVeins, 64);
            ore(w, r, cx, cz, Content.URANINITE_ORE, 4, PowahConfig.normalVeins, 30);
            ore(w, r, cx, cz, Content.URANINITE_ORE_DENSE, 3, PowahConfig.denseVeins, 16);
        }
        if (PowahConfig.genDryIce) {
            Biome b = w.getBiome(new BlockPos(cx * 16 + 8, 64, cz * 16 + 8));
            if (BiomeDictionary.hasType(b, BiomeDictionary.Type.SNOWY) || BiomeDictionary.hasType(b, BiomeDictionary.Type.COLD))
                ore(w, r, cx, cz, Content.DRY_ICE, 17, PowahConfig.dryIceVeins, 64);
        }
    }

    private static void ore(World w, Random r, int cx, int cz, Block b, int size, int veins, int maxY) {
        WorldGenMinable g = new WorldGenMinable(b.getDefaultState(), size, BlockMatcher.forBlock(Blocks.STONE));
        for (int i = 0; i < veins; i++)
            g.generate(w, r, new BlockPos(cx * 16 + r.nextInt(16), 5 + r.nextInt(Math.max(1, maxY - 5)), cz * 16 + r.nextInt(16))); // WorldGenMinable adds +8 itself
    }
}
