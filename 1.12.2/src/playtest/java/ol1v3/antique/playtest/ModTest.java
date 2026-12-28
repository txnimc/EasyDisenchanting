package ol1v3.antique.playtest;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.World;

/** Real anvils: containers on the server thread, then the anvil screen with real clicks. */
final class ModTest {
    static void client(Playtest t) {
        t.modLoaded("easydisenchanting");
        t.onServer("item + book", () -> {
            player().setGameType(GameType.SURVIVAL);
            player().inventory.clear();
            player().addExperienceLevel(100);
            int levels = player().experienceLevel;
            ContainerRepair anvil = anvil(pickaxe(), new ItemStack(Items.BOOK));
            ItemStack book = anvil.getSlot(2).getStack();
            Playtest.same(Items.ENCHANTED_BOOK, book.getItem(), "result");
            Playtest.same("efficiency=3, unbreaking=2", describe(book), "book");
            // Efficiency is common (3 x 1), Unbreaking uncommon (2 x 1)
            Playtest.same(5, anvil.maximumCost, "cost");
            take(anvil);
            Playtest.same(1, count(Items.DIAMOND_PICKAXE), "plain pickaxes back");
            Playtest.same(levels - 5, player().experienceLevel, "levels left");
            Playtest.check(anvil.getSlot(0).getStack().isEmpty() && anvil.getSlot(1).getStack().isEmpty(), "the anvil kept its inputs");
            return "5 levels, pickaxe returned";
        });
        t.onServer("book + item", () -> {
            player().inventory.clear();
            ContainerRepair anvil = anvil(new ItemStack(Items.BOOK, 16), pickaxe());
            Playtest.same("efficiency=3, unbreaking=2", describe(anvil.getSlot(2).getStack()), "book");
            take(anvil);
            Playtest.same(1, count(Items.DIAMOND_PICKAXE), "plain pickaxes back");
            Playtest.same(15, count(Items.BOOK), "books back");
            return null;
        });
        t.onServer("item + 16 books uses one", () -> {
            ContainerRepair anvil = anvil(pickaxe(), new ItemStack(Items.BOOK, 16));
            take(anvil);
            Playtest.same(15, anvil.getSlot(1).getStack().getCount(), "books left in the anvil");
            return null;
        });
        t.onServer("enchanted book + item merges", () -> {
            player().inventory.clear();
            ItemStack book = anvil(pickaxe(), new ItemStack(Items.BOOK)).getSlot(2).getStack().copy();
            ContainerRepair anvil = anvil(book, pickaxe());
            Playtest.same("efficiency=4, unbreaking=3", describe(anvil.getSlot(2).getStack()), "merged");
            take(anvil);
            Playtest.same(1, count(Items.DIAMOND_PICKAXE), "plain pickaxes back");
            return null;
        });
        t.onServer("vanilla is left alone", () -> {
            Playtest.check(anvil(new ItemStack(Items.STICK), new ItemStack(Items.BOOK)).getSlot(2).getStack().isEmpty(), "stick + book gave something");
            ItemStack book = anvil(pickaxe(), new ItemStack(Items.BOOK)).getSlot(2).getStack().copy();
            ItemStack applied = anvil(new ItemStack(Items.IRON_PICKAXE), book).getSlot(2).getStack();
            Playtest.same(Items.IRON_PICKAXE, applied.getItem(), "item + enchanted book");
            Playtest.same("efficiency=3, unbreaking=2", describe(applied), "item + enchanted book");
            return null;
        });
        // the way a player does it: on the client, with clicks sent to the server
        t.onServer("open an anvil", () -> {
            World world = player().world;
            BlockPos pos = player().getPosition().east(2);
            world.setBlockState(pos, Blocks.ANVIL.getDefaultState());
            player().inventory.clear();
            player().inventory.setInventorySlotContents(0, pickaxe());
            player().inventory.setInventorySlotContents(1, new ItemStack(Items.BOOK));
            player().displayGui(new net.minecraft.block.BlockAnvil.Anvil(world, pos));
            return null;
        }).pause(20);
        click(t, "pick up the pickaxe", 30);
        click(t, "put it into the anvil", 0);
        click(t, "pick up the book", 31);
        click(t, "put it into the anvil", 1);
        t.pause(10).shot("anvil");
        click(t, "take the enchanted book", 2);
        click(t, "put it into the inventory", 32);
        t.pause(10).shot("taken").step("client inventory", () -> inventory(Minecraft.getMinecraft().player.inventory));
        t.onServer("server inventory is the same", () -> inventory(player().inventory));
    }

    private static String inventory(net.minecraft.entity.player.InventoryPlayer inventory) {
        int plain = 0, books = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack.getItem() == Items.DIAMOND_PICKAXE && !stack.isItemEnchanted()) plain++;
            if (stack.getItem() == Items.ENCHANTED_BOOK && describe(stack).equals("efficiency=3, unbreaking=2")) books++;
        }
        Playtest.same("1 plain pickaxe, 1 enchanted book", plain + " plain pickaxe, " + books + " enchanted book", "inventory");
        return null;
    }

    private static void click(Playtest t, String name, int slot) {
        t.step(name, () -> {
            Minecraft mc = Minecraft.getMinecraft();
            Playtest.check(mc.player.openContainer instanceof ContainerRepair, "no anvil screen is open");
            mc.playerController.windowClick(mc.player.openContainer.windowId, slot, 0, ClickType.PICKUP, mc.player);
            return null;
        }).pause(5);
    }

    private static ItemStack pickaxe() {
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        stack.addEnchantment(Enchantments.EFFICIENCY, 3);
        stack.addEnchantment(Enchantments.UNBREAKING, 2);
        return stack;
    }

    private static ContainerRepair anvil(ItemStack left, ItemStack right) {
        ContainerRepair anvil = new ContainerRepair(player().inventory, player().world, new BlockPos(0, 100, 0), player());
        anvil.getSlot(0).putStack(left);
        anvil.getSlot(1).putStack(right);
        return anvil;
    }

    private static void take(ContainerRepair anvil) {
        Playtest.check(anvil.getSlot(2).canTakeStack(player()), "the result cannot be taken");
        anvil.getSlot(2).onTake(player(), anvil.getSlot(2).getStack());
    }

    private static int count(Item item) {
        int count = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player().inventory.getStackInSlot(i);
            if (stack.getItem() == item && !stack.isItemEnchanted()) count += stack.getCount();
        }
        return count;
    }

    private static String describe(ItemStack stack) {
        Map<String, Integer> sorted = new TreeMap<>();
        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet())
            sorted.put(entry.getKey().getRegistryName().getPath(), entry.getValue());
        return sorted.toString().replaceAll("[{}]", "");
    }

    private static EntityPlayerMP player() {
        return Playtest.server().getPlayerList().getPlayers().get(0);
    }
}
