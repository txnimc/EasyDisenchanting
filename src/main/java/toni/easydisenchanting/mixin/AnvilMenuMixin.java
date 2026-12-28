package toni.easydisenchanting.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import toni.easydisenchanting.AnvilModifier;

/**
 * The anvil asks {@link AnvilModifier} first: for an enchanted item and a book it makes the book, and vanilla (and
 * the loaders' own anvil events) are skipped. The same on every loader.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Shadow @Final private DataSlot cost;
    @Shadow private int repairItemCountCost;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void easydisenchanting$createResult(CallbackInfo ci) {
        var menu = (ItemCombinerMenuAccessor) this;
        var inputs = menu.easydisenchanting$inputSlots();
        var result = AnvilModifier.result(inputs.getItem(0), inputs.getItem(1));
        if (result == null)
            return;

        menu.easydisenchanting$resultSlots().setItem(0, result.output());
        this.cost.set(result.cost());
        // a stack of books on the right: only one is used (0 would empty the whole slot)
        var right = inputs.getItem(1);
        this.repairItemCountCost = right.getItem() == net.minecraft.world.item.Items.BOOK && right.getCount() > 1 ? 1 : 0;
        ((AbstractContainerMenu) (Object) this).broadcastChanges();
        ci.cancel();
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    //? if >=1.17 {
    private void easydisenchanting$onTake(Player player, ItemStack stack, CallbackInfo ci) {
    //?} else {
    /*private void easydisenchanting$onTake(Player player, ItemStack stack, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<ItemStack> cir) {
    *///?}
        var inputs = ((ItemCombinerMenuAccessor) this).easydisenchanting$inputSlots();
        AnvilModifier.onTake(player, inputs.getItem(0), inputs.getItem(1));
    }
}
