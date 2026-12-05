package potrefill;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** A "family" groups the normal, long_ and strong_ versions of one potion. */
public final class Potions {
    private Potions() {}

    private static String family(String id) {
        return id.replace(":long_", ":").replace(":strong_", ":");
    }

    public static List<String> families() {
        List<String> result = new ArrayList<>();
        result.add("");
        for (Identifier id : Registries.POTION.getIds()) {
            String name = family(id.toString());
            if (!result.contains(name)) result.add(name);
        }
        result.sort(String::compareTo);
        return result;
    }

    public static ItemStack icon(String family) {
        if (family.isEmpty()) return ItemStack.EMPTY;
        Identifier id = Identifier.tryParse(family);
        if (id == null) return ItemStack.EMPTY;
        for (Identifier other : Registries.POTION.getIds()) {
            if (!other.equals(id)) continue;
            RegistryEntry<Potion> entry = Registries.POTION.getEntry(Registries.POTION.get(other));
            return PotionContentsComponent.createStack(Items.SPLASH_POTION, entry);
        }
        return ItemStack.EMPTY;
    }

    private static String idOf(ItemStack stack) {
        if (!stack.isOf(Items.SPLASH_POTION)) return "";
        PotionContentsComponent contents = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (contents == null || contents.potion().isEmpty()) return "";
        return contents.potion().get().getIdAsString();
    }

    public static boolean matches(ItemStack stack, String family) {
        return !family.isEmpty() && family(idOf(stack)).equals(family);
    }

    /** Splash potions of this family in the main inventory (not the hotbar). */
    public static int count(PlayerInventory inventory, String family) {
        int total = 0;
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (matches(stack, family)) total += stack.getCount();
        }
        return total;
    }

    public static int find(PlayerInventory inventory, String family, Config.Priority priority) {
        int fallback = -1;
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!matches(stack, family)) continue;
            if (priority == Config.Priority.ANY
                    || (priority == Config.Priority.STRONG && idOf(stack).contains(":strong_"))
                    || (priority == Config.Priority.LONG && idOf(stack).contains(":long_"))) return slot;
            if (fallback < 0) fallback = slot;
        }
        return fallback;
    }
}
