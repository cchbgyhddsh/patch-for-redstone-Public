package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.CopperBuffManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Degradable;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Degradable.class)
public interface OxidizableMixin {

    @Redirect(
            method = "tickDegradation",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/math/random/Random;nextFloat()F",
                    ordinal = 0
            )
    )
    private float redirectPreOxidationChance(
            Random instance,
            BlockState state,
            ServerWorld world,
            BlockPos pos,
            Random methodRandom
    ) {
        CopperBuffManager manager = CopperBuffManager.getServerState(world);

        // 检查该方块是否在 Buff 列表中
        if (manager.hasBuff(pos, world.getTime())) {
            // 返回 -1.0f 绝对小于原版的 0.05688(64/1125)，
            // 确保100%通过预氧化概率，将控制权交给原版后续的 m(b+1)^2/(a+1)^2 临近铜方块检测
            return -1.0f;
        }

        // 不含 Buff 的正常铜块按原版规则返回随机浮点数
        return instance.nextFloat();
    }
}