package dev.azarloo.anchor.mixin;

import dev.azarloo.anchor.AzarlooAnchor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Priority above the default 1000, so this is applied after other optimizers.
@Mixin(value = MultiPlayerGameMode.class, priority = 1500)
public class MultiPlayerGameModeMixin {
    @Unique
    private BlockState azarloo$exploding;

    // Before the click: decide whether vanilla rules say this anchor will explode.
    @Inject(method = "performUseItemOn", at = @At("HEAD"))
    private void azarloo$before(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                CallbackInfoReturnable<InteractionResult> cir) {
        azarloo$exploding = null;
        if (!AzarlooAnchor.enabled || hand != InteractionHand.MAIN_HAND || player.isSpectator()) return;

        Level level = player.level();
        // Anchors are safe in the Nether, so there is nothing to predict there.
        if (level.dimension() == Level.NETHER) return;

        BlockState state = level.getBlockState(hit.getBlockPos());
        if (!state.is(Blocks.RESPAWN_ANCHOR)) return;

        int charge = state.getValue(RespawnAnchorBlock.CHARGE);
        if (charge == 0) return;

        boolean glowstone = player.getMainHandItem().is(Items.GLOWSTONE)
                || player.getOffhandItem().is(Items.GLOWSTONE);
        if (glowstone && charge < 4) return; // this click charges instead

        boolean holding = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
        if (player.isSecondaryUseActive() && holding) return; // sneaking places a block

        azarloo$exploding = state;
    }

    // After the click: act only if no other mod has already changed the block.
    // Runs inside vanilla's block prediction, so the server can still restore it.
    @Inject(method = "performUseItemOn", at = @At("RETURN"))
    private void azarloo$after(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                               CallbackInfoReturnable<InteractionResult> cir) {
        BlockState expected = azarloo$exploding;
        azarloo$exploding = null;
        if (expected == null || !cir.getReturnValue().consumesAction()) return;

        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        if (level.getBlockState(pos) == expected) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 11);
        }
    }
}
