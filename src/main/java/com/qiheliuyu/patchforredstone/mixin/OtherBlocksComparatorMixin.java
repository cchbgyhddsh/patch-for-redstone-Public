package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.*;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({
        RespawnAnchorBlock.class,
        ComposterBlock.class,
        AbstractCauldronBlock.class, // 使用 Abstract 涵盖了所有种类的炼药锅（如水、熔岩、细雪）
        CakeBlock.class,
        LecternBlock.class
})
public class OtherBlocksComparatorMixin implements MultiModeSignalProvider {

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {

        // 解析：直接通过 state 获取该方块最纯正的原版比较器输出值
        // 直接在 state 上调用，并且传入第 3 个参数 Direction
        int vanillaOutput = state.getComparatorOutput(world, pos, net.minecraft.util.math.Direction.UP);


        // 比较 (COMPARE) 模式：走常规原版逻辑，返回原版值就可以
        if (mode == ComparatorMode.COMPARE) {
            return vanillaOutput;
        }
        // 减法 (SUBTRACT) 模式：按照需求返回 (15 - 原版值)
        else if (mode == ComparatorMode.SUBTRACT) {
            // 这里自动实现了比如：空炼药锅(原版0)被减法模式测出得并输出 15 的独特玩法
            return 15 - vanillaOutput;
        }

        // 默认保底逻辑
        return vanillaOutput;
    }
}
