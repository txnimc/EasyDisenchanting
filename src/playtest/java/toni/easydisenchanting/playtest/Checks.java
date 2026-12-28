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

    private static String state(net.minecraft.world.entity.player.Player player) {
        var inventory = player.getInventory();
        String book = "none";
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).getItem() == net.minecraft.world.item.Items.ENCHANTED_BOOK)
                book = AnvilModifier.describe(inventory.getItem(i));
        return countPlain(player, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD)) + " plain, book [" + book + "], "
            + player.containerMenu.getSlot(1).getItem().getCount() + " books left, " + player.experienceLevel + " levels";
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

        // anvil_open: uses the anvil at 2 -60 0 and puts the item in the player's hand and a stack of books into it
        ol1v3.comparator.api.Checks.register("anvil_open", () -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            var server = minecraft.getSingleplayerServer();
            var player = server.getPlayerList().getPlayer(minecraft.player.getUUID());
            boolean open = server.submit(() -> {
                var pos = player.blockPosition().offset(2, 0, 0);
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
                var item = player.getMainHandItem().copy();
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
                player.level.getBlockState(pos).use(player.level, player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                if (!(player.containerMenu instanceof net.minecraft.world.inventory.AnvilMenu))
                    return false;
                player.containerMenu.getSlot(0).set(item);
                player.containerMenu.getSlot(1).set(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOOK, 16));
                return true;
            }).join();
            return ol1v3.comparator.api.Checks.result(open, open ? "anvil filled" : "no anvil menu");
        });

        // anvil_take: a shift-click on the result, sent by the client like a real one
        ol1v3.comparator.api.Checks.register("anvil_take", () -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            var menu = minecraft.player.containerMenu;
            String shown = AnvilModifier.describe(menu.getSlot(2).getItem());
            minecraft.gameMode.handleInventoryMouseClick(menu.containerId, 2, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, minecraft.player);
            return ol1v3.comparator.api.Checks.result(!shown.isEmpty(), "client sees a book with [" + shown + "]");
        });

        // anvil_taken <levels>: server and client both have the book, the plain item, 15 books in the anvil and that many levels left
        ol1v3.comparator.api.Checks.registerWithArgument("anvil_taken", levels -> {
            var minecraft = net.minecraft.client.Minecraft.getInstance();
            var server = minecraft.getSingleplayerServer();
            var onServer = server.getPlayerList().getPlayer(minecraft.player.getUUID());
            String serverSide = server.submit(() -> state(onServer)).join();
            String clientSide = state(minecraft.player);
            String expected = "1 plain, book [sharpness=3, unbreaking=2], 15 books left, " + levels.trim() + " levels";
            return ol1v3.comparator.api.Checks.result(serverSide.equals(expected) && clientSide.equals(expected),
                "server: " + serverSide + " | client: " + clientSide);
        });
    }
}
