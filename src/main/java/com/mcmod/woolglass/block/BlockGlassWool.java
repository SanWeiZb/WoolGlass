package com.mcmod.woolglass.block;

import net.minecraft.block.BlockColored;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumWorldBlockLayer;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Runtime replacement for the vanilla wool block. It is still a normal,
 * full-collision wool block gameplay-wise, but the client renders it in the
 * translucent block layer using the same culling rules as stained glass.
 *
 * The coremod changes the single "new BlockColored(Material.cloth)" call in
 * Block's static initializer to instantiate this class instead. No blocks or
 * items are re-registered, so the registry id "minecraft:wool" and all 16
 * colors stay exactly the same.
 */
public class BlockGlassWool extends BlockColored {
    public BlockGlassWool(Material materialIn) {
        super(materialIn);
        // The non-opaque rendering flag below would otherwise reset light
        // opacity to 0 in Block's constructor. Keep wool's original behavior
        // of blocking light; only the rendering is transparent.
        this.setLightOpacity(255);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFullBlock() {
        // Keep the full-block classification for gameplay (chests, torches,
        // etc.), even though rendering treats the block as non-opaque.
        return true;
    }

    @Override
    public boolean doesSideBlockRendering(IBlockAccess worldIn, BlockPos pos, EnumFacing side) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public EnumWorldBlockLayer getBlockLayer() {
        return EnumWorldBlockLayer.TRANSLUCENT;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess worldIn, BlockPos pos, EnumFacing side) {
        IBlockState neighbor = worldIn.getBlockState(pos);
        // Same face-culling rule as stained glass: adjacent wool states of
        // different colors show their border, identical states are seamless.
        if (worldIn.getBlockState(pos.offset(side.getOpposite())) != neighbor) {
            return true;
        }
        if (neighbor.getBlock() == this) {
            return false;
        }
        return super.shouldSideBeRendered(worldIn, pos, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float getAmbientOcclusionLightValue() {
        return 1.0F;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isTranslucent() {
        return true;
    }
}
