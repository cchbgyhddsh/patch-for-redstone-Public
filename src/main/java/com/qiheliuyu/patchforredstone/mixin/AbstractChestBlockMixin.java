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

@Mixin(AbstractChestBlock.class)
public abstract class AbstractChestBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        Inventory inventory = null;

        // 逻辑如下：
        // 1. 先判断当前的 block 是否真的是 ChestBlock (包括原版箱子和陷阱箱)
        // 2. 如果是，则调用它的静态方法（这样可以处理大箱子合并库存）
        // 3. 如果不是（比如某些模组箱子），则直接获取该位置的 BlockEntity 作为 Inventory

        if ((Object)this instanceof ChestBlock chestBlock) {
            // 处理原版及其子类，支持双箱合并
            inventory = ChestBlock.getInventory(chestBlock, state, world, pos, false);
        } else {
            // 处理直接继承 AbstractChestBlock 的模组箱子
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof Inventory inv) {
                inventory = inv;
            }
        }

        return ContainerSignalHelper.calculateSignal(inventory, mode);
    }
}
