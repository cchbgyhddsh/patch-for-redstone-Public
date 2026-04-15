package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.CopperBuffManager;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Oxidizable;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBlock.class)
public class AbstractBlockMixin {

    @Inject(
            method = "onStateReplaced",
            at = @At("HEAD")
    )
    private void onCopperReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved, CallbackInfo ci) {
        // 1. 拦截客户端调用，确保后续强转安全
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }

        // 2. 如果方块是被活塞推动而发生状态改变，交由活塞专属的 Mixin 处理以防冲突

        // 3. 动态从世界中提取变化后最新的方块状态替代失效的 newState 参数
        BlockState newState = world.getBlockState(pos);

        // 4. 自然氧化和刮去氧化层时，新旧方块都属于 Oxidizable，不会符合此条件进入
        // 只有被破坏（变成空气）或被涂蜡（涂蜡方块不实现 Oxidizable）时，才触发移除逻辑
        if (state.getBlock() instanceof Oxidizable && !(newState.getBlock() instanceof Oxidizable)) {
            CopperBuffManager.getServerState(serverWorld).removeBuff(pos);
        }
    }
}
