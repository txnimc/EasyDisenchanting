package toni.easydisenchanting;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import toni.easydisenchanting.foundation.config.AllConfigs;

//? if >=1.21 {
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
//?} else {
/*import net.minecraft.world.item.enchantment.EnchantmentHelper;
*///?}

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;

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
    public record Result(ItemStack output, int cost) {
    }

    /** The result for these two input slots, or null to leave the anvil to vanilla. */
    public static Result result(ItemStack left, ItemStack right) {
        Result result = transfer(left, right);
        Result other = transfer(right, left);
        if (other != null)
            result = other;
        Result merged = merge(right, left);
        return merged != null ? merged : result;
    }

    private static Result transfer(ItemStack item, ItemStack book) {
        if (!item.isEnchanted() || item.getItem() == Items.ENCHANTED_BOOK || book.getItem() != Items.BOOK)
            return null;

        ItemStack finalBook = new ItemStack(Items.ENCHANTED_BOOK);
        var enchantments = getEnchantments(item);
        setEnchantments(enchantments, finalBook);
        return new Result(finalBook, getCost(enchantments));
    }

    private static Result merge(ItemStack item, ItemStack book) {
        if (!item.isEnchanted() || book.getItem() != Items.ENCHANTED_BOOK || book.getCount() != 1)
            return null;

        ItemStack finalBook = new ItemStack(Items.ENCHANTED_BOOK);
        var fromItem = getEnchantments(item);
        var fromBook = getEnchantments(book);

        //? if >=1.21 {
        var mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);

        HashSet<Holder<Enchantment>> all = new HashSet<>();
        all.addAll(fromItem.keySet());
        all.addAll(fromBook.keySet());

        for (var key : all) {
            int a = fromItem.getLevel(key);
            int b = fromBook.getLevel(key);
            mutable.set(key, Math.min(key.value().getMaxLevel(), a == b ? a + 1 : Math.max(a, b)));
        }

        var enchantments = mutable.toImmutable();
        //?} else {
        /*var enchantments = new HashMap<Enchantment, Integer>();

        HashSet<Enchantment> all = new HashSet<>();
        all.addAll(fromItem.keySet());
        all.addAll(fromBook.keySet());

        for (var key : all) {
            int a = fromItem.getOrDefault(key, 0);
            int b = fromBook.getOrDefault(key, 0);
            enchantments.put(key, Math.min(key.getMaxLevel(), a == b ? a + 1 : Math.max(a, b)));
        }
        *///?}

        setEnchantments(enchantments, finalBook);
        return new Result(finalBook, getCost(enchantments));
    }

    /** When the result is taken: gives the disenchanted item back. Call before the anvil empties its input slots. */
    public static void onTake(Player player, ItemStack left, ItemStack right) {
        if (right.getItem() == Items.BOOK)
            giveBack(player, left);
        else if (left.getItem() == Items.BOOK) {
            giveBack(player, right);
            // a stack of books on the left: one is used, the anvil empties that slot, the rest come back
            if (left.getCount() > 1 && right.isEnchanted())
                giveBack(player, new ItemStack(Items.BOOK, left.getCount() - 1), false);
        }
        else if (left.getItem() == Items.ENCHANTED_BOOK)
            giveBack(player, right);
    }

    private static void giveBack(Player player, ItemStack stack, boolean unused) {
        if (!player.getInventory().add(stack)) {
            //? if >=26.3 {
            player.drop(stack, true, net.minecraft.util.Prediction.PREDICTED);
            //?} else {
            /*player.drop(stack, true);
            *///?}
        }
    }

    private static void giveBack(Player player, ItemStack item) {
        if (!item.isEnchanted() || item.getItem() == Items.ENCHANTED_BOOK)
            return;

        if (AllConfigs.common().return_value.get() == 0)
            return;

        ItemStack disenchanted = item.copy();
        //? if >=1.21 {
        setEnchantments(ItemEnchantments.EMPTY, disenchanted);
        //?} else {
        /*setEnchantments(new HashMap<>(), disenchanted);
        *///?}

        // a fixed cost of 0: the anvil still takes one level, which is given back
        if (AllConfigs.common().fixed_value.get() == 0)
            player.giveExperienceLevels(1);

        if (!player.getInventory().add(disenchanted)) {
            //? if >=26.3 {
            player.drop(disenchanted, true, net.minecraft.util.Prediction.PREDICTED);
            //?} else {
            /*player.drop(disenchanted, true);
            *///?}
        }
    }

    //? if >=1.21 {
    private static int getCost(ItemEnchantments enchantments) {
        int costFactor = 0;
        for (var enchant : enchantments.keySet()) {
            int level = Math.min(enchant.value().getMaxLevel(), enchantments.getLevel(enchant));
            int rarity = Math.max(1, enchant.value().getAnvilCost() / 2);
            costFactor += rarity * level;
        }
        return configuredCost(costFactor);
    }

    public static ItemEnchantments getEnchantments(ItemStack stack) {
        if (stack.getItem() == Items.ENCHANTED_BOOK)
            return stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        else
            return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    private static void setEnchantments(ItemEnchantments enchantments, ItemStack stack) {
        if (stack.getItem() == Items.ENCHANTED_BOOK)
            stack.set(DataComponents.STORED_ENCHANTMENTS, enchantments);
        else
            stack.set(DataComponents.ENCHANTMENTS, enchantments);
    }

    /** "efficiency=3, unbreaking=2": for the logs and the playtests. */
    public static String describe(ItemStack stack) {
        var sorted = new TreeMap<String, Integer>();
        var enchantments = getEnchantments(stack);
        for (var key : enchantments.keySet())
            sorted.put(key.unwrapKey().map(k -> k.identifier().getPath()).orElse("?"), enchantments.getLevel(key));
        return join(sorted);
    }
    //?} else {
    /*private static int getCost(Map<Enchantment, Integer> enchantments) {
        int costFactor = 0;
        for (var enchant : enchantments.keySet()) {
            if (enchant == null)
                continue;

            int level = Math.min(enchant.getMaxLevel(), enchantments.get(enchant));
            int rarity = switch (enchant.getRarity()) {
                case COMMON -> 1;
                case UNCOMMON -> 2;
                case RARE -> 4;
                case VERY_RARE -> 8;
            };
            costFactor += Math.max(1, rarity / 2) * level;
        }
        return configuredCost(costFactor);
    }

    public static Map<Enchantment, Integer> getEnchantments(ItemStack stack) {
        return EnchantmentHelper.getEnchantments(stack);
    }

    private static void setEnchantments(Map<Enchantment, Integer> enchantments, ItemStack stack) {
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }

    // "efficiency=3, unbreaking=2": for the logs and the playtests
    public static String describe(ItemStack stack) {
        var sorted = new TreeMap<String, Integer>();
        for (var entry : getEnchantments(stack).entrySet())
            sorted.put(net.minecraft.core.registries.BuiltInRegistries.ENCHANTMENT.getKey(entry.getKey()).getPath(), entry.getValue());
        return join(sorted);
    }
    *///?}

    private static String join(Map<String, Integer> levels) {
        StringJoiner joiner = new StringJoiner(", ");
        levels.forEach((name, level) -> joiner.add(name + "=" + level));
        return joiner.toString();
    }

    private static int configuredCost(int costFactor) {
        int fixedValue = AllConfigs.common().fixed_value.get();
        double factor = AllConfigs.common().factor_value.get();
        return fixedValue != 1000
            ? Math.max(1, fixedValue)
            : factor > 0.0 ? (int) Math.round(costFactor * factor) : 1;
    }
}
