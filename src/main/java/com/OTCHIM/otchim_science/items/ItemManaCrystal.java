package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDataComponents;
import com.OTCHIM.otchim_science.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.Random;

/**
 * Port of 1.12.2 {@code items/ItemManaCrystal} (registry id {@code mana_crystal}).
 * Stores mana flux (1000..15000) that determines the "insect species" shown in
 * the tooltip. In 1.21.1 the flux lives in a data component instead of item
 * metadata, which also keeps crystals with different flux from stacking.
 */
public class ItemManaCrystal extends Item {
    private static final Random RAND = new Random();

    public static final int MIN_FLUX = 1000;
    public static final int MAX_FLUX = 15000;

    private static final String[] SPECIES = {
            "Culex pipiens",          // Tier 1
            "Musca domestica",        // Tier 2
            "Blattella germanica",    // Tier 3
            "Gryllus campestris",     // Tier 4
            "Vespa crabro",           // Tier 5
            "Dynastes hercules",      // Tier 6
            "Titanus giganteus",      // Tier 7
            "Meganeura monyi"         // Tier 8
    };

    public ItemManaCrystal(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- flux

    public static int getFlux(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemManaCrystal)) {
            return 0;
        }
        return stack.getOrDefault(ModDataComponents.MANA_FLUX.get(), 0);
    }

    public static void setFlux(ItemStack stack, int flux) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemManaCrystal)) {
            return;
        }
        stack.set(ModDataComponents.MANA_FLUX.get(), Mth.clamp(flux, MIN_FLUX, MAX_FLUX));
    }

    private static int getTierIndex(int flux) {
        int index = (flux - MIN_FLUX) * SPECIES.length / (MAX_FLUX - MIN_FLUX + 1);
        return Mth.clamp(index, 0, SPECIES.length - 1);
    }

    /** Returns the Latin insect species name for the given flux amount. */
    public static String getSpecies(int flux) {
        return SPECIES[getTierIndex(flux)];
    }

    /** Creates a crystal with the given flux (clamped to the valid range). */
    public static ItemStack createCrystal(int flux) {
        ItemStack stack = new ItemStack(ModItems.MANA_CRYSTAL.get());
        setFlux(stack, flux);
        return stack;
    }

    /**
     * Creates a crystal with a random flux amount; the distribution is biased
     * towards lower values (square of a random number).
     */
    public static ItemStack createRandomCrystal() {
        int flux = MIN_FLUX + (int) ((MAX_FLUX - MIN_FLUX) * Math.pow(RAND.nextDouble(), 2.0));
        return createCrystal(flux);
    }

    // ---------------------------------------------------------------- tooltip

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int flux = getFlux(stack);
        if (flux >= MIN_FLUX && flux <= MAX_FLUX) {
            tooltip.add(Component.literal("§6Содержит §o" + getSpecies(flux)));
        } else {
            tooltip.add(Component.literal("§7Обычный янтарь"));
        }
    }
}
