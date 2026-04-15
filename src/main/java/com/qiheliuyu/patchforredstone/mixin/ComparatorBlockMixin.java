package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.ContainerSignalHelper;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.*;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.entity.vehicle.StorageMinecartEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ComparatorBlock.class)
public abstract class ComparatorBlockMixin {

    // 逻辑 A：点击铜灯自动改模式（保持现有的，很好用）
    @Inject(method = "updatePowered", at = @At("HEAD"))
    private void updateModeLogic(World world, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (world.isClient()) return;
        BlockState stateDown = world.getBlockState(pos.down());
        if (stateDown.getBlock() instanceof BulbBlock) {
            boolean isLit = stateDown.get(Properties.LIT);
            ComparatorMode targetMode = isLit ? ComparatorMode.SUBTRACT : ComparatorMode.COMPARE;
            if (state.get(Properties.COMPARATOR_MODE) != targetMode) {
                world.setBlockState(pos, state.with(Properties.COMPARATOR_MODE, targetMode), 3);
            }
        }
    }

    /**
     * 逻辑 B：关键修正！
     * 原版的 getPower 会检测红石线强度 i = super.getPower(world, pos, state)。
     * 如果后面有红石线充能铜灯，i 就会变成 15。
     * 我们必须让比较器在面对铜灯时清空这个检测值。
     */
    @Inject(method = "getPower", at = @At("HEAD"), cancellable = true)
    private void calculateMultiModeSignal(World world, BlockPos pos, BlockState state, CallbackInfoReturnable<Integer> cir) {
        Direction facing = state.get(Properties.HORIZONTAL_FACING);
        BlockPos behindPos = pos.offset(facing);
        BlockState behindState = world.getBlockState(behindPos);
        ComparatorMode mode = state.get(Properties.COMPARATOR_MODE);

        // 1. 直连支持多模式接口的方块
        if (behindState.getBlock() instanceof MultiModeSignalProvider provider) {
            cir.setReturnValue(provider.patch_for_redstone$getSignalForMode(behindState, world, behindPos, mode));
            return;
        }

        // 2. 直连探测铁轨上的带库存矿车 (替换为 StorageMinecartEntity)
        if (behindState.isOf(Blocks.DETECTOR_RAIL)) {
            Box box = behindState.getOutlineShape(world, behindPos).getBoundingBox().offset(behindPos);
            // StorageMinecartEntity 天生具备 Inventory 属性，所以去掉了 instanceof Inventory 判断
            List<StorageMinecartEntity> carts = world.getEntitiesByClass(
                    StorageMinecartEntity.class, box, e -> true
            );
            if (!carts.isEmpty()) {
                StorageMinecartEntity cart = carts.get(0); // 直接取出，它就是 Inventory
                cir.setReturnValue(ContainerSignalHelper.calculateSignal(cart, mode));
                return;
            }
        }

        // 3. 透墙检测逻辑
        if (behindState.isSolidBlock(world, behindPos)) {
            BlockPos furtherPos = behindPos.offset(facing);
            BlockState furtherState = world.getBlockState(furtherPos);

            // 3.1 透墙检测多模式方块 (箱子/陶罐等)
            if (furtherState.getBlock() instanceof MultiModeSignalProvider provider) {
                cir.setReturnValue(provider.patch_for_redstone$getSignalForMode(furtherState, world, furtherPos, mode));
                return; // 记得这里加上 return!
            }

            // 3.2 [新增] 透墙检测探测铁轨上的带库存矿车
            if (furtherState.isOf(Blocks.DETECTOR_RAIL)) {
                Box box = furtherState.getOutlineShape(world, furtherPos).getBoundingBox().offset(furtherPos);
                List<StorageMinecartEntity> carts = world.getEntitiesByClass(
                        StorageMinecartEntity.class, box, e -> true
                );
                if (!carts.isEmpty()) {
                    StorageMinecartEntity cart = carts.get(0);
                    cir.setReturnValue(ContainerSignalHelper.calculateSignal(cart, mode));
                    return;
                }
            }
        }
    }


}
