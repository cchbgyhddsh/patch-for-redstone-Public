package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.SculkShriekerBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SculkShriekerBlock.class)
public abstract class SculkShriekerBlockMixin {

    @Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
    private void patchforredstone$onGetPlacementState(ItemPlacementContext ctx, CallbackInfoReturnable<BlockState> cir) {
        BlockState state = cir.getReturnValue();
        if (state != null) {
            ItemStack stack = ctx.getStack();
            // 检查物品是否带有我们在 LivingEntityMixin 中设置的发光组件
            Boolean hasGlintOverride = stack.get(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE);

            // 如果存在发光属性且为 true，则修改方块状态，允许召唤 Warden
            if (Boolean.TRUE.equals(hasGlintOverride) && state.contains(Properties.CAN_SUMMON)) {
                cir.setReturnValue(state.with(Properties.CAN_SUMMON, true));
            }
        }
    }
}
