package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.CopperBuffManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Oxidizable;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AreaEffectCloudEntity.class)
public class AreaEffectCloudEntityMixin {

    @Inject(
            method = "tick",
            at = @At("TAIL")
    )
    private void applyBuffToNearbyCopper(CallbackInfo ci) {
        AreaEffectCloudEntity self = (AreaEffectCloudEntity) (Object) this;

        // 修复：1.21 中统一使用 getWorld() 获取世界
        if (!(self.getEntityWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        // 需求：每 20 tick 检测一次与其接触的铜类方块 (移除不需要的 Accessor)
        if (self.age % 20 != 0) {
            return;
        }

        float radius = self.getRadius();
        if (radius <= 0) {
            return;
        }

        // 修复：1.21 中直接使用 getX(), getY(), getZ() 获取实体坐标
        double x = self.getX();
        double y = self.getY();
        double z = self.getZ();

        Box scanBox = new Box(
                x - radius, y - 0.5, z - radius,
                x + radius, y + 0.5, z + radius
        );

        CopperBuffManager manager = CopperBuffManager.getServerState(serverWorld);
        long currentTime = serverWorld.getTime();

        BlockPos.stream(scanBox).forEach(blockPos -> {
            BlockState state = serverWorld.getBlockState(blockPos);
            Block block = state.getBlock();

            if (block instanceof Oxidizable) {
                // 修复：转为不可变对象，并传入第二个实参（当前世界时间）
                manager.addBuff(blockPos.toImmutable(), currentTime);
            }
        });
    }
}
