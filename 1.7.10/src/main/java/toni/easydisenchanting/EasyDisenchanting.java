package toni.easydisenchanting;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.player.AnvilRepairEvent;

/** Moves enchantments from items onto books in an anvil: Forge's two anvil events around {@link AnvilModifier}. */
@Mod(modid = EasyDisenchanting.MOD_ID, useMetadata = true, acceptableRemoteVersions = "*")
public final class EasyDisenchanting {
    public static final String MOD_ID = "easydisenchanting";

    static int fixedCost = 1000;
    static int shouldReturn = 1;
    static float costFactor = 1f;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        fixedCost = config.getInt("Fixed Experience Cost", "common", 1000, 0, Integer.MAX_VALUE,
            "Here you can set a fixed value for any enchantment transfer from item to book. Default is 1000 which disables the fixed value.");
        shouldReturn = config.getInt("Should Return", "common", 1, 0, 1,
            "Should the anvil give you back the item you disenchanted? Change this value to 0 to block the original item from being returned. Default is 1.");
        costFactor = config.getFloat("Experience Cost Factor", "common", 1f, 0f, 1000f,
            "Here you can set a factor to multiply any enchantment transfer XP cost by. This will be overwritten if a fixed value other than 1000 is defined. Default is 1.0.");
        if (config.hasChanged()) config.save();
        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Both slots are filled: what should the anvil make? Without an output here, vanilla decides. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.left, right = event.right;
        AnvilModifier.Result result = AnvilModifier.result(left, right);
        if (result == null) return;

        event.output = result.output;
        event.cost = result.cost;
        // a stack of books on the right: only one is used (0 would empty the whole slot)
        event.materialCost = AnvilModifier.isBook(right) && right.stackSize > 1 ? 1 : 0;
    }

    /** The result is taken; the input slots are emptied right after this. Runs on the server and on the client. */
    @SubscribeEvent
    public void onAnvilTake(AnvilRepairEvent event) {
        // Forge 1.7.10 fills this event's fields in the wrong order: output is the left input, left the right one
        AnvilModifier.onTake(event.entityPlayer, event.output, event.left);
    }
}
