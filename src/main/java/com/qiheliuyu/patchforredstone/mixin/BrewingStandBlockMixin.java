package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BrewingStandBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BrewingStandBlock.class)
public abstract class BrewingStandBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return 0;
        }

        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：只看 酿造材料槽 (3 号槽位) ========
            ItemStack ingredientStack = inventory.getStack(3);
            if (ingredientStack.isEmpty()) {
                return 0; // 酿造材料为空，为0
            }
            // 计算此物品的最大堆叠数
            int maxStackSize = Math.min(inventory.getMaxCountPerStack(), ingredientStack.getMaxCount());
            // 信号强度 = ⌊1 + 14 × 酿造材料物品数 / 酿造材料物品最大堆叠数⌋
            return MathHelper.floor(1.0F + 14.0F * ((float) ingredientStack.getCount() / maxStackSize));

        } else {
            // ======== 减法模式：只看 燃料槽 (4 号槽位) ========
            ItemStack fuelStack = inventory.getStack(4);
            if (fuelStack.isEmpty()) {
                return 0; // 燃料槽为空，为0
            }
            // 计算此物品的最大堆叠数 (烈焰粉通常是 64)
            int maxStackSize = Math.min(inventory.getMaxCountPerStack(), fuelStack.getMaxCount());
            // 信号强度 = ⌊1 + 14 × 燃料槽物品数 / 燃料槽物品最大堆叠数⌋
            return MathHelper.floor(1.0F + 14.0F * ((float) fuelStack.getCount() / maxStackSize));
        }
    }
}
