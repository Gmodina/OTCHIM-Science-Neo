package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemGravityWellAmulet;
import com.OTCHIM.otchim_science.util.GravityWellHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

/**
 * Port of 1.12.2 {@code events/AnvilRepairHandler}: repairs a damaged cased
 * gravity amulet with HBM boron glass (3 levels, 1 glass).
 * Missing HBM is handled gracefully (the recipe just never matches).
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class AnvilRepairHandler {
    /** Item id of borosilicate glass from HBM (optional dependency). */
    private static final ResourceLocation BORON_GLASS_ID =
            ResourceLocation.fromNamespaceAndPath("hbm", "glass_boron");

    private AnvilRepairHandler() {
    }

    @SubscribeEvent
    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        if (left.isEmpty() || right.isEmpty()) {
            return;
        }
        if (!(left.getItem() instanceof ItemGravityWellAmulet)) {
            return;
        }

        Item glass = BuiltInRegistries.ITEM.get(BORON_GLASS_ID);
        if (glass == null || right.getItem() != glass) {
            return;
        }

        GravityWellHelper.initNBT(left);
        CompoundTag nbt = GravityWellHelper.getTag(left);

        // Repair only when the case is actually damaged
        boolean damaged = nbt.getBoolean(GravityWellHelper.TAG_CASE_BROKEN)
                || nbt.getInt(GravityWellHelper.TAG_CASE_DURABILITY) < GravityWellHelper.CASE_DURABILITY;
        if (!damaged) {
            return;
        }

        // Repaired copy
        ItemStack output = left.copy();
        CompoundTag outNbt = GravityWellHelper.getTag(output);
        outNbt.putInt(GravityWellHelper.TAG_CASE_DURABILITY, GravityWellHelper.CASE_DURABILITY);
        outNbt.putBoolean(GravityWellHelper.TAG_CASE_BROKEN, false);
        GravityWellHelper.saveTag(output, outNbt);

        event.setOutput(output);
        event.setCost(3);          // 3 experience levels
        event.setMaterialCost(1);  // 1 glass
    }
}
