package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BeehiveBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BeehiveBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式：保持原版逻辑 ========
            // 读取方块状态中的 honey_level (蜂蜜等级，原版范围一般为 0-5)
            return state.get(BeehiveBlock.HONEY_LEVEL);

        } else {
            // ======== 减法模式：返回蜜蜂数量 ========
            // 蜜蜂存储在内存层面的方块实体(BlockEntity)中，需要获取其实体实例
            BlockEntity blockEntity = world.getBlockEntity(pos);

            // 确保安全转换，防止区块未加载或方块实体遭到破坏时引发崩溃
            if (blockEntity instanceof BeehiveBlockEntity beehiveEntity) {
                // 返回当前里面装载的蜜蜂数量 (原版情况下是 0-3)
                // 若有其他 Mod 修改了蜂箱容量上限，这个方法也会聪明地自适应返回实际的大数值
                return beehiveEntity.getBeeCount();
            }

            // 兜底返回 0
            return 0;
        }
    }
}
