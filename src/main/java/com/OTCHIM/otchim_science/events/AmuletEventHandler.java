package com.OTCHIM.otchim_science.events;

import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.items.ItemGravityPendant;
import com.OTCHIM.otchim_science.items.ItemGravityWellAmulet;
import com.OTCHIM.otchim_science.util.GravityWellHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/**
 * Port of 1.12.2 {@code events/AmuletEventHandler}: gravity pendant / cased
 * amulet charge &amp; wear on taking damage, case break (amulet turns into a
 * bare pendant) and Mending repair from picked-up XP orbs.
 *
 * <p>Baubles is replaced by Curios ({@link GravityWellHelper#getWornGravityWell}
 * / {@link GravityWellHelper#setWornGravityWell}).</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class AmuletEventHandler {
    private static final String TAG_VIRTUAL_DURABILITY = "VirtualDurability";

    private AmuletEventHandler() {
    }

    // ------------------------------------------------------------------ damage

    @SubscribeEvent
    public static void onPlayerHurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }

        ItemStack stack = GravityWellHelper.getWornGravityWell(player);
        if (stack.isEmpty()) {
            return;
        }
        DamageSource source = event.getSource();

        // === BARE PENDANT ===
        if (stack.getItem() instanceof ItemGravityPendant) {
            // Charge only from physical damage
            if (GravityWellHelper.isPhysicalDamage(source)) {
                GravityWellHelper.addCharge(stack, GravityWellHelper.CHARGE_PER_HIT);
            }
            // Durability is spent on any damage (1 per hit, affected by Unbreaking)
            damagePendant(player, stack, 1);
            return;
        }

        // === CASED AMULET ===
        if (stack.getItem() instanceof ItemGravityWellAmulet) {
            GravityWellHelper.initNBT(stack);

            // Charge only from physical damage
            if (GravityWellHelper.isPhysicalDamage(source)) {
                GravityWellHelper.addCharge(stack, GravityWellHelper.CHARGE_PER_HIT);
            }

            // Durability is spent on any damage
            if (!GravityWellHelper.getTag(stack).getBoolean(GravityWellHelper.TAG_CASE_BROKEN)) {
                damagePendant(player, stack, 1);

                // Case broke -> the amulet turns into a bare pendant
                CompoundTag nbt = GravityWellHelper.getTag(stack);
                if (nbt.getInt(GravityWellHelper.TAG_CASE_DURABILITY) <= 0) {
                    ItemStack pendant = new ItemStack(ModItems.GRAVITY_PENDANT.get());
                    CompoundTag pendantNbt = GravityWellHelper.getTag(pendant);
                    pendantNbt.putInt(GravityWellHelper.TAG_CHARGE, nbt.getInt(GravityWellHelper.TAG_CHARGE));
                    pendantNbt.putInt(GravityWellHelper.TAG_ABILITY_COOLDOWN,
                            nbt.getInt(GravityWellHelper.TAG_ABILITY_COOLDOWN));
                    GravityWellHelper.saveTag(pendant, pendantNbt);

                    GravityWellHelper.setWornGravityWell(player, pendant);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 0.5F);
                }
            }
        }
    }

    /**
     * Spends durability with Unbreaking: chance to skip is level / (level + 1).
     */
    private static void damagePendant(Player player, ItemStack stack, int amount) {
        int unbreakingLevel = getEnchantmentLevel(player, stack, Enchantments.UNBREAKING);
        if (unbreakingLevel > 0 && player.getRandom().nextInt(unbreakingLevel + 1) != 0) {
            return; // Unbreaking triggered
        }

        if (stack.getItem() instanceof ItemGravityPendant) {
            // === BARE PENDANT: virtual durability in NBT (0 = new, 100 = fully worn) ===
            GravityWellHelper.initNBT(stack);
            CompoundTag nbt = GravityWellHelper.getTag(stack);
            int virtualDurability = Math.min(ItemGravityPendant.VIRTUAL_MAX_DURABILITY,
                    nbt.getInt(TAG_VIRTUAL_DURABILITY) + amount);
            nbt.putInt(TAG_VIRTUAL_DURABILITY, virtualDurability);
            GravityWellHelper.saveTag(stack, nbt);
        } else if (stack.getItem() instanceof ItemGravityWellAmulet) {
            // === CASED AMULET: normal case durability ===
            GravityWellHelper.initNBT(stack);
            CompoundTag nbt = GravityWellHelper.getTag(stack);
            int durability = nbt.getInt(GravityWellHelper.TAG_CASE_DURABILITY);
            nbt.putInt(GravityWellHelper.TAG_CASE_DURABILITY, Math.max(0, durability - amount));
            GravityWellHelper.saveTag(stack, nbt);
        }
    }

    // ------------------------------------------------------------------ Mending

    @SubscribeEvent
    public static void onPlayerPickupXp(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }

        ItemStack pendant = GravityWellHelper.getWornGravityWell(player);
        if (pendant.isEmpty()) {
            return;
        }

        int mendingLevel = getEnchantmentLevel(player, pendant, Enchantments.MENDING);
        if (mendingLevel == 0) {
            return;
        }

        ExperienceOrb orb = event.getOrb();
        if (orb.value <= 0) {
            return;
        }

        if (pendant.getItem() instanceof ItemGravityPendant) {
            // === BARE PENDANT: repair virtual durability ===
            GravityWellHelper.initNBT(pendant);
            CompoundTag nbt = GravityWellHelper.getTag(pendant);
            int virtualDamage = nbt.getInt(TAG_VIRTUAL_DURABILITY);
            if (virtualDamage > 0) {
                int xpToUse = Math.min(orb.value, (virtualDamage + 1) / 2);
                if (xpToUse > 0) {
                    nbt.putInt(TAG_VIRTUAL_DURABILITY, Math.max(0, virtualDamage - xpToUse * 2));
                    GravityWellHelper.saveTag(pendant, nbt);
                    orb.value -= xpToUse;
                }
            }
        } else if (pendant.getItem() instanceof ItemGravityWellAmulet) {
            // === CASED AMULET: repair the case ===
            GravityWellHelper.initNBT(pendant);
            CompoundTag nbt = GravityWellHelper.getTag(pendant);
            int durability = nbt.getInt(GravityWellHelper.TAG_CASE_DURABILITY);
            if (durability < GravityWellHelper.CASE_DURABILITY) {
                int xpToUse = Math.min(orb.value, (GravityWellHelper.CASE_DURABILITY - durability) / 2);
                if (xpToUse > 0) {
                    nbt.putInt(GravityWellHelper.TAG_CASE_DURABILITY, durability + xpToUse * 2);
                    if (nbt.getBoolean(GravityWellHelper.TAG_CASE_BROKEN)) {
                        nbt.putBoolean(GravityWellHelper.TAG_CASE_BROKEN, false);
                    }
                    GravityWellHelper.saveTag(pendant, nbt);
                    orb.value -= xpToUse;
                }
            }
        }
    }

    private static int getEnchantmentLevel(Player player, ItemStack stack, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = player.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(key);
        return EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }
}
