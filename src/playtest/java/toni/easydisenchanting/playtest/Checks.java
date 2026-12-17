package toni.easydisenchanting.playtest;

import toni.easydisenchanting.*;
import toni.easydisenchanting.platform.Platform;
import ol1v3.comparator.api.CheckSet;

/** Easy Disenchanting's playtest checks (`java <name>` in dev/playtest scripts). Only part of dev runs, never of the release jar. */
public final class Checks implements CheckSet {
    private static int countPlain(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack like) {
        int count = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.getItem() == like.getItem() && !stack.isEnchanted())
                count++;
        }
        return count;
    }

    @Override
    public void register() {
        // disenchant: on the integrated server, the enchanted item in the player's hand and a book in an anvil give
        // an enchanted book and the item back; that book and the item again give the next level
        ol1v3.comparator.api.Checks.register("disenchant", () -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            var server = minecraft.getSingleplayerServer();
            var player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
            String report = server.submit(() -> {
                var item = player.getMainHandItem().copy();
                String before = AnvilModifier.describe(item);
                var access = net.minecraft.world.inventory.ContainerLevelAccess.NULL;

                var anvil = new net.minecraft.world.inventory.AnvilMenu(0, player.getInventory(), access);
                anvil.getSlot(0).set(item.copy());
                anvil.getSlot(1).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK));
                var book = anvil.getSlot(2).getItem().copy();
                int cost = anvil.getCost();
                if (book.getItem() != net.minecraft.world.item.Items.ENCHANTED_BOOK || !AnvilModifier.describe(book).equals(before) || cost < 1)
                    return "FAIL item + book gave " + book + " [" + AnvilModifier.describe(book) + "] for " + cost + " levels, item had [" + before + "]";

                int plain = countPlain(player, item);
                anvil.getSlot(2).onTake(player, book);
                if (countPlain(player, item) != plain + 1)
                    return "FAIL the item was not given back without enchantments";
                if (!anvil.getSlot(0).getItem().isEmpty() || !anvil.getSlot(1).getItem().isEmpty())
                    return "FAIL the anvil kept its inputs";

                var second = new net.minecraft.world.inventory.AnvilMenu(0, player.getInventory(), access);
                second.getSlot(0).set(book.copy());
                second.getSlot(1).set(item.copy());
                var merged = second.getSlot(2).getItem();
                String after = AnvilModifier.describe(merged);
                if (merged.getItem() != net.minecraft.world.item.Items.ENCHANTED_BOOK || after.equals(before) || after.isEmpty())
                    return "FAIL book + item gave " + merged + " [" + after + "]";

                var vanilla = new net.minecraft.world.inventory.AnvilMenu(0, player.getInventory(), access);
                vanilla.getSlot(0).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
                vanilla.getSlot(1).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK));
                if (!vanilla.getSlot(2).getItem().isEmpty())
                    return "FAIL a stick and a book gave " + vanilla.getSlot(2).getItem();

                // a stack of books: one becomes the enchanted book, the others stay in the anvil
                var stacked = new net.minecraft.world.inventory.AnvilMenu(0, player.getInventory(), access);
                stacked.getSlot(0).set(item.copy());
                stacked.getSlot(1).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK, 16));
                var fromStack = stacked.getSlot(2).getItem().copy();
                if (fromStack.getItem() != net.minecraft.world.item.Items.ENCHANTED_BOOK)
                    return "FAIL item + 16 books gave " + fromStack;
                stacked.getSlot(2).onTake(player, fromStack);
                if (stacked.getSlot(1).getItem().getCount() != 15)
                    return "FAIL 16 books left " + stacked.getSlot(1).getItem() + " in the anvil";

                return "[" + before + "] to a book for " + cost + " levels, item returned, merged to [" + after + "]";
            }).join();
            return ol1v3.comparator.api.Checks.result(!report.startsWith("FAIL"), report);
        });
    }
}
