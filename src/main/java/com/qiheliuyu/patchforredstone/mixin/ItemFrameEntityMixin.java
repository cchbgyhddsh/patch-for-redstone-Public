package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ComparatorBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemFrameEntity.class)
public abstract class ItemFrameEntityMixin {

    @Inject(method = "getComparatorPower", at = @At("HEAD"), cancellable = true)
    private void patch_for_redstone$customComparatorPower(CallbackInfoReturnable<Integer> cir) {
        ItemFrameEntity self = (ItemFrameEntity) (Object) this;

        // 【通用情况】：若展示框内没有物品，均在此直接抢先输出 0
        if (self.getHeldItemStack().isEmpty()) {
            cir.setReturnValue(0);
            return;
        }

        /*
         * 【反向寻踪】
         * 红石比较器探测物品展示框时，必然相隔 1 个实体方块。
         * 例如展示框贴向北面 (NORTH)，它背贴在靠南 1 格的方块。探测它的比较器又由于需要紧贴附着方块侦测，
         * 这个比较器一定会位于更南面1格，且朝向也必然是探身向北 (NORTH)！
         * 所以比较器固定在其附着朝向的背面 2 格距离处。
         */
        Direction facing = self.getFacing(); // 物品展示框正脸挂载方向
        BlockPos comparatorPos = self.getBlockPos().offset(facing.getOpposite(), 2);
        World world = self.getEntityWorld();

        // 为了防止区块越界加载触发错误，我们在方块加载安全条件下确认红石组件状态
        if (world != null && world.isChunkLoaded(comparatorPos)) {
            BlockState potentialComparator = world.getBlockState(comparatorPos);

            // 安全匹配：它必须是比较器，且刚好在直直望向这个展示框
            if (potentialComparator.isOf(Blocks.COMPARATOR) && potentialComparator.get(ComparatorBlock.FACING) == facing) {
                ComparatorMode mode = potentialComparator.get(ComparatorBlock.MODE);

                int rotation = self.getRotation() % 8; // 获取当前物品旋转角度的偏移标号 (0-7)

                if (mode == ComparatorMode.COMPARE) {
                    // ======== 比较模式 (COMPARE) ========
                    // 保持原版：由 1 递增至 8。(默认角度： rotation=0 输出 1)
                    cir.setReturnValue(rotation + 1);
                } else {
                    // ======== 减法模式 (SUBTRACT) ========
                    // 翻转递减：默认 8 出发，每转一次减 1 阶，落至 1 然后返还默认。
                    // 算式：8 - rotation (当 rotation 0 时出 8；rotation 1 时 出 7... rotation 7 出 1)
                    cir.setReturnValue(8 - rotation);
                }
                return;
            }
        }

        // 防患判定：当极小概率有其它的模组、或通过特殊检测读取本方法且周围无合适比较器时，兜底返回原本的比较模式逻辑以免引发崩溃。
        cir.setReturnValue((self.getRotation() % 8) + 1);
    }
}
