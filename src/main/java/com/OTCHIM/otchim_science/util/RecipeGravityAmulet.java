package com.OTCHIM.otchim_science.util;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.ModRecipeSerializers;
import com.OTCHIM.otchim_science.items.ItemGravityPendant;
import com.OTCHIM.otchim_science.items.ItemPendantCase;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

/**
 * Port of 1.12.2 {@code util/RecipeGravityAmulet}: combines a Gravity Pendant
 * with a Pendant Case into a cased Gravity Well Amulet, carrying over the
 * pendant's charge/cooldown NBT and enchantments.
 *
 * <p>1.21.1 notes: implemented as a {@link CustomRecipe} (special recipe,
 * serializer {@code otchim_science:crafting_special_gravity_amulet}). The
 * pendant's {@code custom_data} is copied with the pendant-only fields removed
 * (rain timer, low health / water implosion flags, virtual durability) and a
 * fresh case (durability = 100, not broken). Enchantments are separate data
 * components in 1.21.1 and are copied too.</p>
 */
public class RecipeGravityAmulet extends CustomRecipe {
    private static final String TAG_RAIN_TIMER = "RainExposureTimer";
    private static final String TAG_LOW_HEALTH = "LowHealthImplosionTriggered";
    private static final String TAG_WATER_IMPLOSION = "WaterImplosionTriggered";
    private static final String TAG_VIRTUAL_DURABILITY = "VirtualDurability";

    public RecipeGravityAmulet(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack pendant = ItemStack.EMPTY;
        ItemStack caseStack = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ItemGravityPendant) {
                if (!pendant.isEmpty()) {
                    return false; // two pendants - not valid
                }
                pendant = stack;
            } else if (stack.getItem() instanceof ItemPendantCase) {
                if (!caseStack.isEmpty()) {
                    return false; // two cases - not valid
                }
                caseStack = stack;
            } else {
                return false; // extra item
            }
        }
        // Both items are required
        return !pendant.isEmpty() && !caseStack.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack pendant = ItemStack.EMPTY;
        ItemStack caseStack = ItemStack.EMPTY;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof ItemGravityPendant) {
                pendant = stack;
            } else if (stack.getItem() instanceof ItemPendantCase) {
                caseStack = stack;
            }
        }

        if (pendant.isEmpty() || caseStack.isEmpty()) {
            return ItemStack.EMPTY;
        }

        ItemStack result = new ItemStack(ModItems.GRAVITY_WELL_AMULET.get());

        // Transfer the pendant's custom data (charge, cooldown, ...) into the new amulet
        CustomData customData = pendant.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag nbt = customData.copyTag();

            // Remove pendant-only fields
            nbt.remove(TAG_RAIN_TIMER);
            nbt.remove(TAG_LOW_HEALTH);
            nbt.remove(TAG_WATER_IMPLOSION);
            nbt.remove(TAG_VIRTUAL_DURABILITY);

            // Fresh case: full durability, not broken
            nbt.putInt(GravityWellHelper.TAG_CASE_DURABILITY, GravityWellHelper.CASE_DURABILITY);
            nbt.putBoolean(GravityWellHelper.TAG_CASE_BROKEN, false);

            result.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt));
        } else {
            // Initialize the default NBT
            GravityWellHelper.initNBT(result);
        }

        // Enchantments are data components in 1.21.1 (1.12.2 copied the whole NBT tag)
        ItemEnchantments enchantments = pendant.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null && !enchantments.isEmpty()) {
            result.set(DataComponents.ENCHANTMENTS, enchantments);
        }
        ItemEnchantments storedEnchantments = pendant.get(DataComponents.STORED_ENCHANTMENTS);
        if (storedEnchantments != null && !storedEnchantments.isEmpty()) {
            result.set(DataComponents.STORED_ENCHANTMENTS, storedEnchantments);
        }

        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.GRAVITY_AMULET.get();
    }
}
