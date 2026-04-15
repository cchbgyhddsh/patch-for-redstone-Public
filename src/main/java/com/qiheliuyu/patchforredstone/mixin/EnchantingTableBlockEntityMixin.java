package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.IEnchantingTableRedstone;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.EnchantingTableBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EnchantingTableBlockEntity.class)
public abstract class EnchantingTableBlockEntityMixin extends BlockEntity implements IEnchantingTableRedstone {

    @Unique
    private int patch_for_redstone$lastCompareSignal = -1;
    @Unique
    private int patch_for_redstone$lastSubtractSignal = -1;

    public EnchantingTableBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void patch_for_redstone$checkRedstone(World world, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof MultiModeSignalProvider provider) {
            int currentCompare = provider.patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.COMPARE);
            int currentSubtract = provider.patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.SUBTRACT);

            // 如果计算出的信号与上一次记录的不同，则更新比较器
            if (currentCompare != this.patch_for_redstone$lastCompareSignal ||
                    currentSubtract != this.patch_for_redstone$lastSubtractSignal) {

                this.patch_for_redstone$lastCompareSignal = currentCompare;
                this.patch_for_redstone$lastSubtractSignal = currentSubtract;

                // 触发红石更新！
                world.updateComparators(pos, state.getBlock());
            }
        }
    }
}
