package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BulbBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BulbBlock.class)
public abstract class BulbBlockMixin implements MultiModeSignalProvider {

    // 你的激活阈值逻辑（保持不动）
    @Redirect(
            method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;isReceivingRedstonePower(Lnet/minecraft/util/math/BlockPos;)Z")
    )
    private boolean redirectIsReceivingRedstonePower(ServerWorld world, BlockPos pos) {
        int power = world.getReceivedRedstonePower(pos);
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Blocks.EXPOSED_COPPER_BULB) || state.isOf(Blocks.WAXED_EXPOSED_COPPER_BULB)) return power > 3;
        if (state.isOf(Blocks.WEATHERED_COPPER_BULB) || state.isOf(Blocks.WAXED_WEATHERED_COPPER_BULB)) return power > 7;
        if (state.isOf(Blocks.OXIDIZED_COPPER_BULB) || state.isOf(Blocks.WAXED_OXIDIZED_COPPER_BULB)) return power > 11;
        return power > 0;
    }

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        boolean isLit = state.get(Properties.LIT);
        // 使用 getReceivedRedstonePower 获取环境充能强度
        boolean isCurrentlyPowered = world.getReceivedRedstonePower(pos) > 0;
        int baseSignal = getOxidationSignal(state);

        if (mode == ComparatorMode.COMPARE) {
            return isLit ? baseSignal : 0;
        } else {
            // 减法模式：你的自定义逻辑
            boolean conditionMet = (isLit && isCurrentlyPowered) || (!isLit && !isCurrentlyPowered);
            return conditionMet ? baseSignal : 0;
        }
    }

    @Unique
    private int getOxidationSignal(BlockState state) {
        if (state.isOf(Blocks.OXIDIZED_COPPER_BULB) || state.isOf(Blocks.WAXED_OXIDIZED_COPPER_BULB)) return 3;
        if (state.isOf(Blocks.WEATHERED_COPPER_BULB) || state.isOf(Blocks.WAXED_WEATHERED_COPPER_BULB)) return 7;
        if (state.isOf(Blocks.EXPOSED_COPPER_BULB) || state.isOf(Blocks.WAXED_EXPOSED_COPPER_BULB)) return 11;
        return 15;
    }
}
