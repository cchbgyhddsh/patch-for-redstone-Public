package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.CopperBuffManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Oxidizable;
import net.minecraft.entity.projectile.thrown.PotionEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PotionEntity.class)
public class ThrownPotionEntityMixin {

    @Inject(
            method = "onCollision",
            at = @At("TAIL")
    )
    private void applyBuffOnCollision(HitResult hitResult, CallbackInfo ci) {
        PotionEntity self = (PotionEntity) (Object) this;

        if (!(self.getEntityWorld() instanceof ServerWorld serverWorld)) {
            return;
        }

        double x = self.getX();
        double y = self.getY();
        double z = self.getZ();

        Box scanBox = new Box(x - 4, y - 2, z - 4, x + 4, y + 2, z + 4);
        CopperBuffManager manager = CopperBuffManager.getServerState(serverWorld);

        // 提前获取当前世界时间戳
        long currentTime = serverWorld.getTime();

        BlockPos.stream(scanBox).forEach(blockPos -> {
            BlockState state = serverWorld.getBlockState(blockPos);
            Block block = state.getBlock();

            if (block instanceof Oxidizable) {
                // 传入不可变的方块坐标和当前的世界时间戳
                manager.addBuff(blockPos.toImmutable(), currentTime);
            }
        });
    }
}
