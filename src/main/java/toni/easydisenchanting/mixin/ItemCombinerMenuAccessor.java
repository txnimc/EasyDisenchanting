package toni.easydisenchanting.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerMenuAccessor {
    @Accessor("inputSlots")
    Container easydisenchanting$inputSlots();

    @Accessor("resultSlots")
    ResultContainer easydisenchanting$resultSlots();

    @Accessor("player")
    Player easydisenchanting$player();
}
