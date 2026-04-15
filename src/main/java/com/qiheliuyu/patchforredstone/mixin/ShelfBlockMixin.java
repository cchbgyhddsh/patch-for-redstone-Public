package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShelfBlock;
import net.minecraft.block.entity.ShelfBlockEntity;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

import java.util.ArrayList;
import java.util.List;

@Mixin(ShelfBlock.class)
public abstract class ShelfBlockMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        ShelfBlock self = (ShelfBlock) (Object) this;

        if (mode == ComparatorMode.COMPARE) {
            // ======== 比较模式 ========
            // 需求：被激活时若有相连情况，所有相连槽位纳入计算。未激活或无相连则只计算自身。
            List<BlockPos> targetPositions = new ArrayList<>();

            // Properties.POWERED 即源码中的 ShelfBlock.POWERED
            if (state.get(Properties.POWERED)) {
                // 借助 SideChaining 接口自带的 getPositionsInChain 方法一键获取整个链条坐标
                List<BlockPos> chain = self.getPositionsInChain(world, pos);
                if (chain != null && !chain.isEmpty()) {
                    targetPositions.addAll(chain);
                } else {
                    targetPositions.add(pos);
                }
            } else {
                targetPositions.add(pos);
            }

            double totalFillRate = 0.0;
            int totalSlots = 0;

            // 遍历所有目标展示架
            for (BlockPos targetPos : targetPositions) {
                if (world.getBlockEntity(targetPos) instanceof ShelfBlockEntity shelfEntity) {
                    int size = shelfEntity.size(); // 获取单个展示架的槽位数（默认是 3）
                    totalSlots += size;

                    // 计算每个槽位的填充率
                    for (int j = 0; j < size; j++) {
                        ItemStack stack = shelfEntity.getStack(j);
                        if (!stack.isEmpty()) {
                            // 槽位填充率 = 槽位物品数 / 此物品最大堆叠数
                            totalFillRate += (double) stack.getCount() / (double) stack.getMaxCount();
                        }
                    }
                }
            }

            // 容器均为空（填充率为 0）时，输出 0
            if (totalSlots == 0 || totalFillRate <= 0.0001) {
                return 0;
            }

            // 信号强度计算公式 = ⌊1 + 14 × 槽位填充率之和 / 槽位总数⌋
            int signal = (int) Math.floor(1.0 + (14.0 * totalFillRate / (double) totalSlots));

            return Math.min(15, signal); // 防御性限制最高不超过15

        } else {
            // ======== 减法模式 ========
            // 需求：保持原版二进制逻辑，左、中、右有物品增加1、2、4
            if (world.getBlockEntity(pos) instanceof ShelfBlockEntity shelfEntity) {

                int i = shelfEntity.getStack(0).isEmpty() ? 0 : 1;
                int j = shelfEntity.getStack(1).isEmpty() ? 0 : 1;
                int k = shelfEntity.getStack(2).isEmpty() ? 0 : 1;

                // 完全按照原装代码中的按位或计算：
                // 位移计算后等同于：左侧乘1，中间乘2，右侧乘4。相加输出。
                return i | (j << 1) | (k << 2);
            }

            return 0;
        }
    }
}
