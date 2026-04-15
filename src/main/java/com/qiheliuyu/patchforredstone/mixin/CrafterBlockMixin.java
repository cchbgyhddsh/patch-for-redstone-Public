package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.CrafterBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.CrafterBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof CrafterBlockEntity crafter)) {
            return 0;
        }

        int occupiedOrDisabledCount = 0; // 被占用及被禁用的槽位总数 (0-9)
        float totalFillRate = 0.0F;      // 槽位填充率之和

        // 遍历合成器的 9 个格子
        for (int i = 0; i < 9; i++) {
            boolean isDisabled = crafter.isSlotDisabled(i);
            ItemStack stack = crafter.getStack(i);

            if (isDisabled) {
                // 1. 被禁用的槽位：视为放置了最大堆叠数为 1 的不可堆叠物品
                occupiedOrDisabledCount++;
                totalFillRate += 1.0F; // 1 / 1 = 1.0
            } else if (!stack.isEmpty()) {
                // 2. 有物品的槽位：计算实际填充率
                occupiedOrDisabledCount++;
                int maxStackSize = Math.min(crafter.getMaxCountPerStack(), stack.getMaxCount());
                totalFillRate += (float) stack.getCount() / maxStackSize;
            }
        }

        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：基于填充率的容器通用公式 (0-15) ========
            if (occupiedOrDisabledCount == 0) {
                return 0; // 槽位均为空(既没有物品也没有禁用槽位)
            }
            // 信号强度 = ⌊1 + 14 × 槽位填充率之和 / 槽位总数(9)⌋
            return MathHelper.floor(1.0F + 14.0F * totalFillRate / 9.0F);

        } else {
            // ======== 减法模式：保持原版特性 (0-9) ========
            // 直接返回占用/禁用的格子数量即可
            return occupiedOrDisabledCount;
        }
    }
}
