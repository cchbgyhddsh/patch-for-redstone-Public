package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChiseledBookshelfBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChiseledBookshelfBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ChiseledBookshelfBlock.class)
public abstract class ChiseledBookshelfBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：输出存储书的数量 (1~6) ========
            int bookCount = 0;

            // 原版使用了一个包含6个布尔属性的列表来记录6个槽位是否有书
            // 我们遍历这6个槽位的状态，有书则书本数量+1
            for (BooleanProperty slotProperty : ChiseledBookshelfBlock.SLOT_OCCUPIED_PROPERTIES) {
                if (state.get(slotProperty)) {
                    bookCount++;
                }
            }
            return bookCount;

        } else {
            // ======== 减法模式：保持原版逻辑 (最后一次互动的槽位号) ========
            // 注意：原版的“最后互动槽位”并不存在于 BlockState 中，而是存在方块实体(BlockEntity)里
            BlockEntity blockEntity = world.getBlockEntity(pos);

            if (blockEntity instanceof ChiseledBookshelfBlockEntity bookshelfEntity) {
                // 原版逻辑：getLastInteractedSlot() 返回的是 0-5 (槽位索引)
                // 转换成红石信号就是 索引 + 1 (即输出 1-6)
                return bookshelfEntity.getLastInteractedSlot() + 1;
            }

            return 0;
        }
    }
}
