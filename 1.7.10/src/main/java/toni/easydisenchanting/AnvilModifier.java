package toni.easydisenchanting;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/**
 * What the anvil does with an enchanted item and a book:
 * <ul>
 * <li>enchanted item + book (either way round): an enchanted book with all of the item's enchantments;</li>
 * <li>enchanted book on the left + enchanted item on the right: the book and the item's enchantments merged
 *     (equal levels go up by one, as in vanilla).</li>
 * </ul>
 * When the result is taken, the item comes back without its enchantments (unless the config says not to).
 */
public final class AnvilModifier {
    private AnvilModifier() {
    }

    /** What the anvil should make instead of the vanilla result. */
    public static final class Result {
        public final ItemStack output;
        public final int cost;

        Result(ItemStack output, int cost) {
            this.output = output;
            this.cost = cost;
        }
    }

    static boolean isBook(ItemStack stack) {
        return stack.getItem() == Items.book;
    }

    private static boolean isEnchantedBook(ItemStack stack) {
        return stack.getItem() == Items.enchanted_book;
    }

    private static boolean isEnchantedItem(ItemStack stack) {
        return stack.isItemEnchanted() && !isEnchantedBook(stack);
    }

    /** The result for these two input slots, or null to leave the anvil to vanilla. */
    public static Result result(ItemStack left, ItemStack right) {
        Result merged = merge(right, left);
        if (merged != null) return merged;

        Result other = transfer(right, left);
        return other != null ? other : transfer(left, right);
    }

    private static Result transfer(ItemStack item, ItemStack book) {
        if (!isEnchantedItem(item) || !isBook(book)) return null;

        return book(enchantments(item));
    }

    private static Result merge(ItemStack item, ItemStack book) {
        if (!isEnchantedItem(item) || !isEnchantedBook(book) || book.stackSize != 1) return null;

        Map<Integer, Integer> fromItem = enchantments(item);
        Map<Integer, Integer> fromBook = enchantments(book);
        Set<Integer> all = new HashSet<>(fromItem.keySet());
        all.addAll(fromBook.keySet());

        Map<Integer, Integer> merged = new HashMap<>();
        for (Integer id : all) {
            int a = fromItem.getOrDefault(id, 0), b = fromBook.getOrDefault(id, 0);
            merged.put(id, Math.min(Enchantment.enchantmentsList[id].getMaxLevel(), a == b ? a + 1 : Math.max(a, b)));
        }
        return book(merged);
    }

    private static Result book(Map<Integer, Integer> enchantments) {
        if (enchantments.isEmpty()) return null;

        ItemStack book = new ItemStack(Items.enchanted_book);
        EnchantmentHelper.setEnchantments(enchantments, book);
        return new Result(book, cost(enchantments));
    }

    private static int cost(Map<Integer, Integer> enchantments) {
        if (EasyDisenchanting.fixedCost != 1000) return Math.max(1, EasyDisenchanting.fixedCost);
        if (EasyDisenchanting.costFactor <= 0f) return 1;

        int cost = 0;
        for (Map.Entry<Integer, Integer> entry : enchantments.entrySet())
            cost += rarity(entry.getKey()) * Math.min(Enchantment.enchantmentsList[entry.getKey()].getMaxLevel(), entry.getValue());
        return (int) Math.round(cost * (double) EasyDisenchanting.costFactor);
    }

    /** What one level costs: half of what vanilla asks for that rarity from an item, at least 1. */
    private static int rarity(int id) {
        int weight = Enchantment.enchantmentsList[id].getWeight(); // 10 common, 5 uncommon, 2 rare, 1 very rare
        return weight >= 5 ? 1 : weight >= 2 ? 2 : 4;
    }

    /** Enchantment id to level, without those of mods that are gone. */
    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> enchantments(ItemStack stack) {
        Map<Integer, Integer> enchantments = new HashMap<>(EnchantmentHelper.getEnchantments(stack));
        enchantments.keySet().removeIf(id -> id < 0 || id >= Enchantment.enchantmentsList.length || Enchantment.enchantmentsList[id] == null);
        return enchantments;
    }

    /** When the result is taken: gives the disenchanted item back. Call before the anvil empties its input slots. */
    public static void onTake(EntityPlayer player, ItemStack left, ItemStack right) {
        if (isBook(right)) {
            giveBack(player, left);
        } else if (isBook(left)) {
            giveBack(player, right);
            // a stack of books on the left: one is used, the anvil empties that slot, the rest come back
            if (left.stackSize > 1 && right.isItemEnchanted()) give(player, new ItemStack(Items.book, left.stackSize - 1));
        } else if (isEnchantedBook(left)) {
            giveBack(player, right);
        }
    }

    private static void giveBack(EntityPlayer player, ItemStack item) {
        if (!isEnchantedItem(item) || EasyDisenchanting.shouldReturn == 0) return;

        ItemStack disenchanted = item.copy();
        EnchantmentHelper.setEnchantments(new HashMap<Integer, Integer>(), disenchanted);

        // a fixed cost of 0: the anvil still takes one level, which is given back
        if (EasyDisenchanting.fixedCost == 0) player.addExperienceLevel(1);
        give(player, disenchanted);
    }

    private static void give(EntityPlayer player, ItemStack stack) {
        if (!player.inventory.addItemStackToInventory(stack) && !player.worldObj.isRemote) player.dropPlayerItemWithRandomChoice(stack, true);
    }
}
