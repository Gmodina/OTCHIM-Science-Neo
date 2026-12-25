package com.OTCHIM.otchim_science.util;

import com.OTCHIM.otchim_science.ModSounds;
import com.OTCHIM.otchim_science.entity.EntityLuminiumItem;
import com.OTCHIM.otchim_science.items.ItemGravityPendant;
import com.OTCHIM.otchim_science.items.ItemGravityWellAmulet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

/**
 * Port of 1.12.2 {@code util/GravityWellHelper}.
 *
 * <p>Baubles ({@code BaublesApi.getBaubles}) is replaced with the Curios API:
 * the pendant/amulet are worn in the {@code necklace} slot (see
 * {@code data/curios/tags/item/necklace.json}). Item NBT lives in the
 * {@code custom_data} component under the same keys as in 1.12.2.</p>
 */
public final class GravityWellHelper {

    public static final int MAX_CHARGE = 100;
    public static final int CHARGE_PER_HIT = 10;
    public static final int CASE_DURABILITY = 100;
    public static final int CASE_DAMAGE_PER_HIT = 1;
    public static final double WELL_RADIUS = 5.5;
    public static final int WELL_DURATION_TICKS = 70;   // 3.5 seconds
    public static final int ABILITY_COOLDOWN = 200;
    public static final int BAUBLE_AMULET_SLOT = 0;

    /** Height from which the gravity well particles fall. */
    public static final double PARTICLE_FALL_HEIGHT = 5.0;
    /** Number of particles per tick (plus a small random bonus). */
    public static final int PARTICLES_PER_TICK = 4;

    // NBT keys (same as 1.12.2)
    public static final String TAG_CHARGE = "Charge";
    public static final String TAG_CASE_DURABILITY = "CaseDurability";
    public static final String TAG_CASE_BROKEN = "CaseBroken";
    public static final String TAG_ABILITY_COOLDOWN = "AbilityCooldown";
    public static final String TAG_WATER_IMPLOSION = "WaterImplosionTriggered";
    public static final String TAG_WELL_ACTIVE_TICKS = "GravityWellActiveTicks";

    private GravityWellHelper() {
    }

    // ------------------------------------------------------------------ NBT helpers

    /** Returns a mutable copy of the stack's {@code custom_data} tag. */
    public static CompoundTag getTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /** Writes the tag back into the stack's {@code custom_data} component. */
    public static void saveTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static void initNBT(ItemStack stack) {
        CompoundTag nbt = getTag(stack);
        if (nbt.contains(TAG_CHARGE)) {
            return;
        }
        nbt.putInt(TAG_CHARGE, 0);
        nbt.putInt(TAG_CASE_DURABILITY, CASE_DURABILITY);
        nbt.putBoolean(TAG_CASE_BROKEN, false);
        nbt.putInt(TAG_ABILITY_COOLDOWN, 0);
        nbt.putBoolean(TAG_WATER_IMPLOSION, false);
        nbt.putInt(TAG_WELL_ACTIVE_TICKS, 0);
        saveTag(stack, nbt);
    }

    // ------------------------------------------------------------------ Curios access

    private static boolean isGravityWell(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof ItemGravityPendant
                || stack.getItem() instanceof ItemGravityWellAmulet);
    }

    /** Returns the gravity well worn by the player in any Curios slot (old: Baubles amulet slot). */
    public static ItemStack getWornGravityWell(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(GravityWellHelper::isGravityWell))
                .map(result -> result.stack())
                .orElse(ItemStack.EMPTY);
    }

    /** Removes the worn gravity well from the player's Curios slots. */
    public static void removePendantFromBaubles(Player player) {
        setWornGravityWell(player, ItemStack.EMPTY);
    }

    /** Replaces the worn gravity well (pendant or amulet) in the player's Curios slots. */
    public static void setWornGravityWell(Player player, ItemStack newStack) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler ->
                handler.findFirstCurio(GravityWellHelper::isGravityWell).ifPresent(result -> {
                    var ctx = result.slotContext();
                    handler.setEquippedCurio(ctx.identifier(), ctx.index(), newStack);
                }));
    }

    // ------------------------------------------------------------------ implosion

    public static void triggerWaterImplosion(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        Vec3 pos = player.position().add(0, 1, 0);
        EntityLuminiumItem.createImplosion(player.level(), pos, 4);
        removePendantFromBaubles(player);
        player.displayClientMessage(
                Component.literal("§4[КУЛОН] Люминий вступил в реакцию с водой! Имплозия!"), true);
    }

    public static boolean isPhysicalDamage(DamageSource source) {
        if (source.is(DamageTypeTags.IS_FIRE)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FALL)
                || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.IS_LIGHTNING)
                || source.is(DamageTypeTags.IS_FREEZING)
                || source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return !source.is(DamageTypes.IN_FIRE)
                && !source.is(DamageTypes.ON_FIRE)
                && !source.is(DamageTypes.LAVA)
                && !source.is(DamageTypes.HOT_FLOOR)
                && !source.is(DamageTypes.CAMPFIRE)
                && !source.is(DamageTypes.IN_WALL)
                && !source.is(DamageTypes.CRAMMING)
                && !source.is(DamageTypes.DROWN)
                && !source.is(DamageTypes.STARVE)
                && !source.is(DamageTypes.CACTUS)
                && !source.is(DamageTypes.FALL)
                && !source.is(DamageTypes.FLY_INTO_WALL)
                && !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !source.is(DamageTypes.MAGIC)
                && !source.is(DamageTypes.INDIRECT_MAGIC)
                && !source.is(DamageTypes.WITHER)
                && !source.is(DamageTypes.DRAGON_BREATH)
                && !source.is(DamageTypes.DRY_OUT)
                && !source.is(DamageTypes.SWEET_BERRY_BUSH)
                && !source.is(DamageTypes.FREEZE)
                && !source.is(DamageTypes.LIGHTNING_BOLT)
                && !source.is(DamageTypes.GENERIC_KILL);
    }

    // ------------------------------------------------------------------ charge & ability

    public static void addCharge(ItemStack stack, int amount) {
        initNBT(stack);
        CompoundTag nbt = getTag(stack);
        nbt.putInt(TAG_CHARGE, Math.min(MAX_CHARGE, nbt.getInt(TAG_CHARGE) + amount));
        saveTag(stack, nbt);
    }

    public static void tryActivate(Player player) {
        ItemStack stack = getWornGravityWell(player);
        if (stack.isEmpty()) {
            player.displayClientMessage(Component.literal("§e[КУЛОН] Гравитационный колодец не надет!"), true);
            return;
        }

        initNBT(stack);
        CompoundTag nbt = getTag(stack);
        int charge = nbt.getInt(TAG_CHARGE);
        int cooldown = nbt.getInt(TAG_ABILITY_COOLDOWN);

        if (cooldown > 0) {
            player.displayClientMessage(Component.literal("§e[КУЛОН] Перезарядка: " + (cooldown / 20) + "с"), true);
            return;
        }
        if (charge < MAX_CHARGE) {
            player.displayClientMessage(Component.literal("§e[КУЛОН] Заряд: " + charge + "/" + MAX_CHARGE), true);
            return;
        }

        activateGravityWell(player.level(), player);
        nbt.putInt(TAG_CHARGE, 0);
        nbt.putInt(TAG_ABILITY_COOLDOWN, ABILITY_COOLDOWN);
        nbt.putInt(TAG_WELL_ACTIVE_TICKS, WELL_DURATION_TICKS);
        saveTag(stack, nbt);
    }

    public static void activateGravityWell(Level world, Player player) {
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.GRAVITY_WELL.value(), SoundSource.PLAYERS, 1.5F, 1.0F);

        player.displayClientMessage(Component.literal("§5[ГРАВИТАЦИОННЫЙ КОЛОДЕЦ] Активирован!"), true);

        AABB aabb = new AABB(player.blockPosition()).inflate(WELL_RADIUS);
        List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, aabb);

        for (LivingEntity target : targets) {
            if (target == player) {
                continue;
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WELL_DURATION_TICKS, 255, false, false));
            target.addEffect(new MobEffectInstance(MobEffects.JUMP, WELL_DURATION_TICKS, 200, false, false));
        }
    }

    // ------------------------------------------------------------------ particles

    /**
     * Spawns falling purple particles above the player within the ability radius.
     * Called every tick from the curio tick while {@code GravityWellActiveTicks > 0}.
     */
    public static void tickGravityWellParticles(Player player, ItemStack stack) {
        if (player.level().isClientSide) {
            return;
        }
        if (!(player.level() instanceof ServerLevel ws)) {
            return;
        }

        initNBT(stack);
        CompoundTag nbt = getTag(stack);
        int activeTicks = nbt.getInt(TAG_WELL_ACTIVE_TICKS);
        if (activeTicks <= 0) {
            return;
        }
        nbt.putInt(TAG_WELL_ACTIVE_TICKS, activeTicks - 1);
        saveTag(stack, nbt);

        RandomSource rand = player.level().random;

        for (int i = 0; i < PARTICLES_PER_TICK + 2; i++) {
            double angle = rand.nextDouble() * Math.PI * 2;
            double distance = rand.nextDouble() * WELL_RADIUS;
            double px = player.getX() + Math.cos(angle) * distance;
            double pz = player.getZ() + Math.sin(angle) * distance;
            double py = player.getY() + PARTICLE_FALL_HEIGHT + rand.nextDouble() * 1.0;

            // count = 0 -> (xDist, yDist, zDist) * speed is the particle velocity (falls down)
            ws.sendParticles(ParticleTypes.DRAGON_BREATH, px, py, pz, 0, 0.0, -0.5, 0.0, 0.5);
        }

        // Extra bright sparks for contrast
        if (rand.nextFloat() < 0.4f) {
            double angle = rand.nextDouble() * Math.PI * 2;
            double distance = rand.nextDouble() * WELL_RADIUS;
            double px = player.getX() + Math.cos(angle) * distance;
            double pz = player.getZ() + Math.sin(angle) * distance;
            double py = player.getY() + PARTICLE_FALL_HEIGHT + 0.5;

            ws.sendParticles(ParticleTypes.END_ROD, px, py, pz, 0, 0.0, -0.5, 0.0, 0.5);
        }
    }
}
