package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.DirectionalVibrationTracker;
import net.minecraft.block.entity.SculkSensorBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(SculkSensorBlockEntity.class) // 父类覆盖了 CalibratedSculkSensorBlockEntity
public class SculkSensorBlockEntityMixin implements DirectionalVibrationTracker {

    @Unique
    private int patch_for_redstone$lastDirection = 0;

    @Override
    public int patch_for_redstone$getLastVibrationDirection() {
        return this.patch_for_redstone$lastDirection;
    }

    @Override
    public void patch_for_redstone$setLastVibrationDirection(int direction) {
        this.patch_for_redstone$lastDirection = direction;
    }
}
