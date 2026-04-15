package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import com.qiheliuyu.patchforredstone.util.NoteBlockSignalMemory;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.NoteBlock;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.block.enums.NoteBlockInstrument;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.block.WireOrientation;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.tick.ScheduledTickView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(NoteBlock.class)
public class NoteBlockMixin implements MultiModeSignalProvider {

    // 【修改点1】：换成 "all" 让多管闲事的 IDE 插件彻底闭嘴
    @SuppressWarnings("all")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    // 【修改点1】：换成 "all"
    @SuppressWarnings("all")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.COMPARE);
    }

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            int note = state.get(Properties.NOTE);
            return (int) Math.ceil(note / 2.0);
        } else {
            NoteBlockInstrument instrument = state.get(Properties.INSTRUMENT);
            return switch (instrument) {
                case BASS -> 1;
                case SNARE -> 2;
                case HAT -> 3;
                case BASEDRUM -> 4;
                case BELL -> 5;
                case FLUTE -> 6;
                case CHIME -> 7;
                case GUITAR -> 8;
                case XYLOPHONE -> 9;
                case IRON_XYLOPHONE -> 10;
                case COW_BELL -> 11;
                case DIDGERIDOO -> 12;
                case BIT -> 13;
                case BANJO -> 14;
                case PLING -> 15;
                default -> 0;
            };
        }
    }

    // 【修改点2】：如果这里还报 Signature mismatch，请进行以下神级操作：
    // 1. 把括号里的参数全删掉，变成 private void onSurroundingBlocksChanged()
    // 2. 此时 IDEA 会标红该方法，鼠标光标放上去，按下快捷键 Alt + Enter
    // 3. 选择 "Update method signature"，IDEA 会自动填入当前版本绝对正确的参数！
    @Inject(method = "neighborUpdate", at = @At("TAIL"))
    private void onSurroundingBlocksChanged(BlockState state, World world, BlockPos pos, Block sourceBlock, WireOrientation wireOrientation, boolean notify, CallbackInfo ci) {
        NoteBlockSignalMemory.checkAndRefresh(world, pos, state, (Block) (Object) this);
    }


    // 【修改点2】：同样，如果报错，删掉参数 -> Alt+Enter -> Update method signature！
    @Inject(method = "onUseWithItem", at = @At("RETURN"))
    private void onNoteChanged(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
        if (cir.getReturnValue().isAccepted()) {
            NoteBlockSignalMemory.checkAndRefresh(world, pos, world.getBlockState(pos), (Block) (Object) this);
        }
    }
    // 监听周围方块被破坏、被活塞推拉、放上骷髅头等物理环境变化
    @Inject(method = "getStateForNeighborUpdate", at = @At("RETURN"))
    private void onEnvironmentChanged(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, Random random, CallbackInfoReturnable<BlockState> cir) {
        // getStateForNeighborUpdate 提供的是接口 WorldAccess，我们需要检查并转换为真正的 World
        if (world instanceof net.minecraft.world.World realWorld && !realWorld.isClient()) {
            // 重点：这里必须传入 cir.getReturnValue()，因为这才是带有最新“乐器”或“头颅”状态的 BlockState！
            NoteBlockSignalMemory.checkAndRefresh(realWorld, pos, cir.getReturnValue(), (Block) (Object) this);
        }
    }

    // 拦截音符盒的播放动作，实现紫水晶块共振
    @Inject(method = "playNote", at = @At("HEAD"))
    private void onPlayNote(net.minecraft.entity.Entity entity, BlockState state, net.minecraft.world.World world, BlockPos pos, CallbackInfo ci) {
        // 共振和发声只在服务端处理即可，避免客户端重复执行
        if (world.isClient()) return;

        BlockPos upPos = pos.up();
        BlockState upState = world.getBlockState(upPos);

        // 1. 判断上方是不是紫水晶块
        if (upState.isOf(net.minecraft.block.Blocks.AMETHYST_BLOCK)) {

            // 2. 调用我们刚刚补全的静态方法，获取你的算法算出的信号等级！
            int frequency = NoteBlockSignalMemory.getResonanceFrequency(world, pos, state, (Block) (Object) this);

            // 3. 只有算出来的等级在 1~15 之间，才触发共振
            if (frequency > 0 && frequency <= 15) {
                // 播放紫水晶块共振清脆“叮当”声响
                world.playSound(null, upPos, net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, net.minecraft.sound.SoundCategory.BLOCKS, 1.0F, 1.0F);

                // 核心：通过安全的方法获取共振事件
                var resonateEvent = getResonateEventByFrequency(frequency);
                if (resonateEvent != null) {
                    world.emitGameEvent(resonateEvent, upPos, net.minecraft.world.event.GameEvent.Emitter.of(entity, upState));
                }
            }
        }
    }

    // 新增一个辅助方法，完美避开不同环境下的映射名冲突，直接返回原版注册好的 GameEvent
    private net.minecraft.registry.entry.RegistryEntry<net.minecraft.world.event.GameEvent> getResonateEventByFrequency(int frequency) {
        return switch (frequency) {
            case 1 -> net.minecraft.world.event.GameEvent.RESONATE_1;
            case 2 -> net.minecraft.world.event.GameEvent.RESONATE_2;
            case 3 -> net.minecraft.world.event.GameEvent.RESONATE_3;
            case 4 -> net.minecraft.world.event.GameEvent.RESONATE_4;
            case 5 -> net.minecraft.world.event.GameEvent.RESONATE_5;
            case 6 -> net.minecraft.world.event.GameEvent.RESONATE_6;
            case 7 -> net.minecraft.world.event.GameEvent.RESONATE_7;
            case 8 -> net.minecraft.world.event.GameEvent.RESONATE_8;
            case 9 -> net.minecraft.world.event.GameEvent.RESONATE_9;
            case 10 -> net.minecraft.world.event.GameEvent.RESONATE_10;
            case 11 -> net.minecraft.world.event.GameEvent.RESONATE_11;
            case 12 -> net.minecraft.world.event.GameEvent.RESONATE_12;
            case 13 -> net.minecraft.world.event.GameEvent.RESONATE_13;
            case 14 -> net.minecraft.world.event.GameEvent.RESONATE_14;
            case 15 -> net.minecraft.world.event.GameEvent.RESONATE_15;
            default -> null;
        };
    }


}
