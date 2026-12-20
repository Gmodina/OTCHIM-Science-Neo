package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.client.KeyBindings;
import com.OTCHIM.otchim_science.util.GravityWellHelper;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemGravityWellAmulet} (registry id
 * {@code gravity_well_amulet}, stack size 1): the cased gravity pendant.
 * Enchantable only with Unbreaking / Mending. While the case is broken the
 * luminuim core reacts with water (implosion).
 */
public class ItemGravityWellAmulet extends Item implements ICurioItem {

    public ItemGravityWellAmulet(Properties properties) {
        super(properties);
    }

    // ==========================================
    // CURIO TICK
    // ==========================================

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player)) {
            return;
        }
        if (player.level().isClientSide) {
            return;
        }

        GravityWellHelper.initNBT(stack);
        CompoundTag nbt = GravityWellHelper.getTag(stack);

        int cooldown = nbt.getInt(GravityWellHelper.TAG_ABILITY_COOLDOWN);
        if (cooldown > 0) {
            nbt.putInt(GravityWellHelper.TAG_ABILITY_COOLDOWN, cooldown - 1);
            GravityWellHelper.saveTag(stack, nbt);
        }

        // === Gravity well visual effect ===
        GravityWellHelper.tickGravityWellParticles(player, stack);

        // Re-read after the helper saved the tag
        nbt = GravityWellHelper.getTag(stack);
        if (nbt.getBoolean(GravityWellHelper.TAG_CASE_BROKEN) && player.isInWater()) {
            if (!nbt.getBoolean(GravityWellHelper.TAG_WATER_IMPLOSION)) {
                nbt.putBoolean(GravityWellHelper.TAG_WATER_IMPLOSION, true);
                GravityWellHelper.saveTag(stack, nbt);
                GravityWellHelper.triggerWaterImplosion(player);
                return;
            }
        } else {
            nbt.putBoolean(GravityWellHelper.TAG_WATER_IMPLOSION, false);
            GravityWellHelper.saveTag(stack, nbt);
        }
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        GravityWellHelper.initNBT(stack);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    // ==========================================
    // ENCHANTING
    // ==========================================

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.UNBREAKING) || enchantment.is(Enchantments.MENDING);
    }

    // ==========================================
    // TOOLTIP
    // ==========================================

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GravityWellHelper.initNBT(stack);
        CompoundTag nbt = GravityWellHelper.getTag(stack);
        int charge = nbt.getInt(GravityWellHelper.TAG_CHARGE);
        int durability = nbt.getInt(GravityWellHelper.TAG_CASE_DURABILITY);
        boolean caseBroken = nbt.getBoolean(GravityWellHelper.TAG_CASE_BROKEN);
        String btn = KeyBindings.getGravityWellKeyName();

        tooltip.add(Component.literal("§7Кулон из гравитония и люминия в защитном корпусе."));
        tooltip.add(Component.literal(""));
        String chargeColor = charge >= GravityWellHelper.MAX_CHARGE ? "§a" : "§e";
        tooltip.add(Component.literal("§7Заряд: " + chargeColor + charge + "/" + GravityWellHelper.MAX_CHARGE));

        if (caseBroken) {
            tooltip.add(Component.literal("§4Корпус: РАЗРУШЕН — люминий уязвим к воде!"));
        } else {
            String durColor = durability > 60 ? "§a" : (durability > 30 ? "§e" : "§c");
            tooltip.add(Component.literal("§7Корпус: " + durColor + durability + "/" + GravityWellHelper.CASE_DURABILITY));
        }
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("§5Кнопка способности(" + btn + "): " + "Гравитационный колодец"));
    }
}
