package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.ContainerSignalHelper;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.inventory.Inventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({BarrelBlock.class, HopperBlock.class, DispenserBlock.class, DropperBlock.class, ShulkerBoxBlock.class})
public abstract class GeneralContainerMixin implements MultiModeSignalProvider {
    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof Inventory inventory) {
            return ContainerSignalHelper.calculateSignal(inventory, mode);
        }
        return 0;
    }
}

