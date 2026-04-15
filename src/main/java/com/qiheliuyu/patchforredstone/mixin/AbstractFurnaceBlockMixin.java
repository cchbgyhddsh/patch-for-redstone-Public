package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractFurnaceBlock.class)
public abstract class AbstractFurnaceBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (!(blockEntity instanceof Inventory inventory)) {
            return 0;
        }

        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：只看 烧炼槽 (0 号槽位) ========
            ItemStack inputStack = inventory.getStack(0);
            if (inputStack.isEmpty()) {
                return 0; // 烧炼槽为空，为0
            }
            // 计算此物品的最大堆叠数
            int maxStackSize = Math.min(inventory.getMaxCountPerStack(), inputStack.getMaxCount());
            // 信号强度 = ⌊1 + 14 × 烧炼槽物品数 / 烧炼槽物品最大堆叠数⌋
            return MathHelper.floor(1.0F + 14.0F * ((float) inputStack.getCount() / maxStackSize));

        } else {
            // ======== 减法模式：只看 燃料槽 (1 号槽位) ========
            ItemStack fuelStack = inventory.getStack(1);
            if (fuelStack.isEmpty()) {
                return 0; // 燃料槽为空，为0
            }
            // 计算此物品的最大堆叠数
            int maxStackSize = Math.min(inventory.getMaxCountPerStack(), fuelStack.getMaxCount());
            // 信号强度 = ⌊1 + 14 × 燃料槽物品数 / 燃料槽物品最大堆叠数⌋
            return MathHelper.floor(1.0F + 14.0F * ((float) fuelStack.getCount() / maxStackSize));
        }
    }
}
