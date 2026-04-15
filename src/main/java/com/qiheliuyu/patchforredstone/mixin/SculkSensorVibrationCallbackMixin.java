package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.DirectionCalculator;
import com.qiheliuyu.patchforredstone.util.DirectionalVibrationTracker;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.Vibrations;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

// 拦截原版内部类中接收声源的方法
@Mixin(targets = "net.minecraft.block.entity.SculkSensorBlockEntity$VibrationCallback")
public class SculkSensorVibrationCallbackMixin {

    @Inject(method = "accept", at = @At("HEAD"))
    private void onVibrationAccepted(ServerWorld world, BlockPos pos, RegistryEntry<?> event, Entity sourceEntity, Entity projectileOwner, float distance, CallbackInfo ci) {
        Vibrations.Callback callback = (Vibrations.Callback) (Object) this;

        // 解析出当前感测体的位置
        Optional<Vec3d> sensorPosOpt = callback.getPositionSource().getPos(world);
        if (sensorPosOpt.isPresent()) {
            BlockPos sensorPos = BlockPos.ofFloored(sensorPosOpt.get());

            // 计算 1~12 点方向
            int direction = DirectionCalculator.getClockDirection(sensorPos, pos);

            // 存入对应 BlockEntity 备用
            BlockEntity be = world.getBlockEntity(sensorPos);
            if (be instanceof DirectionalVibrationTracker tracker) {
                tracker.patch_for_redstone$setLastVibrationDirection(direction);
            }
        }
    }
}
