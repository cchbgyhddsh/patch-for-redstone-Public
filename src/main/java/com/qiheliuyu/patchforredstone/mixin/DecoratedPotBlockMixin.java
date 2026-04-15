package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.DecoratedPotBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(DecoratedPotBlock.class)
public abstract class DecoratedPotBlockMixin implements MultiModeSignalProvider {
    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);

        if (blockEntity instanceof Inventory inventory) {
            // Minecraft 原版计算红石强度的标准方法（即 1 + 14 * 填充率）
            // 当容器为空时，该方法返回 0
            int baseSignal = ScreenHandler.calculateComparatorOutput(inventory);

            // 1. 比较模式 (COMPARE) - 保留原版逻辑
            if (mode == ComparatorMode.COMPARE) {
                return baseSignal;
            }

            // 2. 减法模式 (SUBTRACT) - 修改逻辑
            else {
                if (inventory.isEmpty()) {
                    // 容器为空时，输入 15
                    return 15;
                } else {
                    // 容器不为空时：15 - 原信号
                    return 15 - baseSignal;
                }
            }
        }

        return 0;
    }
}
