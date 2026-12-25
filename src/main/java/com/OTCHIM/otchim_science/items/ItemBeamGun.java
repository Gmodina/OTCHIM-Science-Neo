package com.OTCHIM.otchim_science.items;

import com.OTCHIM.otchim_science.ModDamageTypes;
import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.ModSounds;
import com.OTCHIM.otchim_science.entity.EntityLuminiumItem;
import com.OTCHIM.otchim_science.mana.ManaManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Port of 1.12.2 {@code items/ItemBeamGun} (registry id {@code beamgun}):
 * the Experimental Rifle V3.4. Shift+right-click reloads, right-click fires a
 * hitscan beam. Power above the wear/mana-derived limit R causes a meltdown.
 *
 * <p>State is stored in the {@code custom_data} component under the same NBT
 * keys as 1.12.2 ({@code Ammo}, {@code AmmoType}, {@code Power}).</p>
 */
public class ItemBeamGun extends Item {
    private static final double BASE_MAX_RANGE = 32.0;
    private static final float BASE_DAMAGE = 40.0F;
    private static final float BASE_EXPLOSION_RADIUS = 10.0F;
    private static final double SIGMA_M = 2.74127;

    public static final int MAX_AMMO = 5;
    public static final int AMMO_TYPE_NORMAL = 0;
    public static final int AMMO_TYPE_LUMINIUM = 1;

    public static final String TAG_AMMO = "Ammo";
    public static final String TAG_AMMO_TYPE = "AmmoType";
    public static final String TAG_POWER = "Power";

    public ItemBeamGun(Properties properties) {
        super(properties);
    }

    // ==========================================
    // AMMO SYSTEM AND TYPES
    // ==========================================

    private static CompoundTag getTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static void saveTag(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static int getAmmo(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (!tag.contains(TAG_AMMO)) {
            return MAX_AMMO;
        }
        return tag.getInt(TAG_AMMO);
    }

    public static void setAmmo(ItemStack stack, int ammo) {
        CompoundTag tag = getTag(stack);
        tag.putInt(TAG_AMMO, Math.max(0, Math.min(MAX_AMMO, ammo)));
        saveTag(stack, tag);
    }

    public static int getAmmoType(ItemStack stack) {
        CompoundTag tag = getTag(stack);
        if (!tag.contains(TAG_AMMO_TYPE)) {
            return AMMO_TYPE_NORMAL;
        }
        return tag.getInt(TAG_AMMO_TYPE);
    }

    public static void setAmmoType(ItemStack stack, int type) {
        CompoundTag tag = getTag(stack);
        tag.putInt(TAG_AMMO_TYPE, type);
        saveTag(stack, tag);
    }

    /** Current power setting in percent (0..100; 0 when never set, as in 1.12.2). */
    public static int getPower(ItemStack stack) {
        return getTag(stack).getInt(TAG_POWER);
    }

    /** Stores the power setting (sent by the potentiometer GUI, clamped to 0..100). */
    public static void setPower(ItemStack stack, int power) {
        CompoundTag tag = getTag(stack);
        tag.putInt(TAG_POWER, Math.max(0, Math.min(100, power)));
        saveTag(stack, tag);
    }

    private boolean isAmmo(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof ItemBeamAmmo || stack.getItem() instanceof ItemLuminiumBullet);
    }

    private int getAmmoTypeFromItem(ItemStack stack) {
        return stack.getItem() instanceof ItemLuminiumBullet ? AMMO_TYPE_LUMINIUM : AMMO_TYPE_NORMAL;
    }

    // ==========================================
    // MAIN CLICK HANDLER
    // ==========================================

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        // Shift + right click -> reload
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                boolean success = performReload(player, stack);
                // Cooldown only when ammo was actually loaded
                if (success) {
                    player.getCooldowns().addCooldown(this, 60);
                }
            }
            return InteractionResultHolder.success(stack);
        }

        // Normal right click -> fire
        if (!level.isClientSide) {
            int currentAmmo = getAmmo(stack);
            if (currentAmmo <= 0) {
                player.displayClientMessage(Component.literal("§cМагазин пуст! Shift+ПКМ для перезарядки."), true);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5F, 1.0F);
                return InteractionResultHolder.fail(stack);
            }

            // Power and wear calculation
            float power = stack.has(DataComponents.CUSTOM_DATA)
                    ? Mth.clamp(getTag(stack).getInt(TAG_POWER) / 100f, 0.0f, 1.0f)
                    : 0.1f;
            int maxDurability = stack.getMaxDamage();
            int currentDurability = maxDurability - stack.getDamageValue();
            double kWear = Math.round(((double) currentDurability / maxDurability) * 10.0) / 10.0;
            double psi = ManaManager.getEffectivePsiForPlayer(player);
            double r = (psi * SIGMA_M * kWear) / 2.4;
            r = Math.max(0.0, Math.min(100.0, r));
            int currentPowerPercent = (int) (power * 100);

            // Overheat check
            if (currentPowerPercent > r) {
                float explosionRadius = currentPowerPercent / 5.0f;

                // 1. Visual explosion and block destruction (player as the source)
                level.explode(player, player.getX(), player.getEyeY(), player.getZ(),
                        explosionRadius, Level.ExplosionInteraction.TNT);

                // 2. Guaranteed instant execution of the owner
                player.hurt(level.damageSources().source(ModDamageTypes.BEAMGUN_MELTDOWN), 10000.0F);

                // 3. Destroy the item
                stack.shrink(1);
                player.displayClientMessage(Component.literal("§cПревышен лимит мощности!"), true);

                return InteractionResultHolder.fail(stack);
            }

            // Raycast
            double effectiveRange = BASE_MAX_RANGE * (2.0F - power);
            Vec3 lookVec = player.getLookAngle().normalize();
            Vec3 startPos = new Vec3(player.getX(), player.getEyeY(), player.getZ())
                    .add(lookVec.x * 0.2, lookVec.y * 0.2, lookVec.z * 0.2);
            Vec3 endPos = startPos.add(lookVec.scale(effectiveRange));

            BlockHitResult rawBlockHit = level.clip(new ClipContext(startPos, endPos,
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            BlockHitResult blockHit = rawBlockHit.getType() == HitResult.Type.MISS ? null : rawBlockHit;
            double maxDist = blockHit != null ? startPos.distanceTo(blockHit.getLocation()) : effectiveRange;

            Vec3 hitPos = endPos;
            LivingEntity hitEntity = null;
            double step = 0.2;

            boolean triggeredImplosion = false;

            for (double d = step; d <= maxDist; d += step) {
                Vec3 currentPos = startPos.add(lookVec.scale(d));
                BlockPos currentBlockPos = BlockPos.containing(currentPos);

                // Liquids anywhere along the beam instantly cause an implosion
                if (!level.getBlockState(currentBlockPos).getFluidState().isEmpty()) {
                    EntityLuminiumItem.createImplosion(level, currentPos, 16);
                    triggeredImplosion = true;
                    break;
                }

                // Entity check
                AABB checkBB = new AABB(
                        currentPos.x - 0.4, currentPos.y - 0.4, currentPos.z - 0.4,
                        currentPos.x + 0.4, currentPos.y + 0.4, currentPos.z + 0.4);
                List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, checkBB);
                for (LivingEntity entity : entities) {
                    if (entity != player && entity.isAlive() && entity.isPickable()) {
                        hitEntity = entity;
                        hitPos = currentPos;
                        break;
                    }
                }
                if (hitEntity != null || triggeredImplosion) {
                    break;
                }
            }

            int ammoType = getAmmoType(stack);

            if (ammoType == AMMO_TYPE_LUMINIUM) {
                // === LUMINIUM BULLET LOGIC ===
                if (level.isRaining() && level.canSeeSky(player.blockPosition())) {
                    EntityLuminiumItem.createImplosion(level, startPos, 8);
                    triggeredImplosion = true;
                } else if (hitEntity != null) {
                    EntityLuminiumItem.createImplosion(level, hitPos, 4);
                    triggeredImplosion = true;
                } else if (blockHit != null
                        && !level.getBlockState(BlockPos.containing(blockHit.getLocation())).getFluidState().isEmpty()) {
                    EntityLuminiumItem.createImplosion(level, blockHit.getLocation(), 16);
                    triggeredImplosion = true;
                }

                if (triggeredImplosion) {
                    level.playSound(null, startPos.x, startPos.y, startPos.z, ModSounds.BEAM_GUN_FIRE.get(),
                            SoundSource.PLAYERS, 0.5F, 0.9F + level.random.nextFloat() * 0.2F);
                } else {
                    // Hit a regular block or missed (behaves like a normal bullet)
                    fireStandardBeam(level, player, startPos, endPos, effectiveRange, power, hitEntity, hitPos, blockHit);
                }
            } else {
                // === STANDARD LOGIC (NORMAL AMMO) ===
                fireStandardBeam(level, player, startPos, endPos, effectiveRange, power, hitEntity, hitPos, blockHit);
            }

            // Ammo consumption and wear
            setAmmo(stack, currentAmmo - 1);
            if (level instanceof ServerLevel serverLevel) {
                stack.hurtAndBreak(1, serverLevel, player, item -> {
                });
            }
            player.getCooldowns().addCooldown(this, 10);
        }

        return InteractionResultHolder.success(stack);
    }

    /** Standard beam hit resolution: entity damage or block explosion + particles. */
    private void fireStandardBeam(Level level, Player player, Vec3 startPos, Vec3 endPos, double effectiveRange,
                                  float power, LivingEntity hitEntity, Vec3 hitPos, BlockHitResult blockHit) {
        RandomSource rand = level.random;
        double traveledDist = (hitEntity != null) ? startPos.distanceTo(hitPos)
                : (blockHit != null) ? startPos.distanceTo(blockHit.getLocation()) : effectiveRange;
        double t = Math.max(0.0, Math.min(1.0, traveledDist / effectiveRange));
        double distFactor = 0.3 + 0.7 * (1.0 - 4.0 * Math.pow(t - 0.5, 2));
        boolean missed = (hitEntity == null && blockHit == null);
        Vec3 finalHitPos = hitEntity != null ? hitPos : (blockHit != null ? blockHit.getLocation() : endPos);

        level.playSound(null, startPos.x, startPos.y, startPos.z, ModSounds.BEAM_GUN_FIRE.get(),
                SoundSource.PLAYERS, 0.5F, 0.9F + rand.nextFloat() * 0.2F);

        if (hitEntity != null) {
            float damage = BASE_DAMAGE * power;
            hitEntity.hurt(level.damageSources().playerAttack(player), damage);
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z, ModSounds.BEAM_HIT_ENTITY.get(),
                    SoundSource.NEUTRAL, 0.8F, 0.8F + rand.nextFloat() * 0.4F);
        } else if (blockHit != null) {
            Vec3 hit = blockHit.getLocation();
            float radius = BASE_EXPLOSION_RADIUS * power * (float) distFactor;
            if (radius > 0.1F) {
                level.explode(player, hit.x, hit.y, hit.z, radius, Level.ExplosionInteraction.TNT);
            }
            level.playSound(null, hit.x, hit.y, hit.z, ModSounds.BEAM_HIT_BLOCK.get(),
                    SoundSource.BLOCKS, 0.6F, 0.8F + rand.nextFloat() * 0.4F);
        }
        spawnBeamParticlesNetworked(level, startPos, finalHitPos, power, missed);
    }

    // ==========================================
    // RELOAD
    // ==========================================

    private boolean performReload(Player player, ItemStack stack) {
        int currentAmmo = getAmmo(stack);
        int currentType = getAmmoType(stack);

        // 1. Find the first ammo stack (priority: offhand -> main inventory)
        ItemStack foundStack = ItemStack.EMPTY;
        int foundSlot = -1; // -1 for offhand, 0-35 for main inventory
        int foundType = -1;

        ItemStack offhand = player.getOffhandItem();
        if (isAmmo(offhand)) {
            foundStack = offhand;
            foundSlot = -1;
            foundType = getAmmoTypeFromItem(offhand);
        } else {
            Inventory inventory = player.getInventory();
            for (int i = 0; i < 36; i++) {
                ItemStack invStack = inventory.getItem(i);
                if (isAmmo(invStack)) {
                    foundStack = invStack;
                    foundSlot = i;
                    foundType = getAmmoTypeFromItem(invStack);
                    break;
                }
            }
        }

        // No ammo at all
        if (foundStack.isEmpty()) {
            player.displayClientMessage(Component.literal("§cНет патронов для перезарядки!"), true);
            return false;
        }

        // 2. Type change: unload the old rounds -> load the new ones
        if (currentAmmo > 0 && foundType != currentType) {
            ItemStack oldAmmoStack = getAmmoItemStack(currentType);
            oldAmmoStack.setCount(currentAmmo);

            safeAddToInventory(player, oldAmmoStack);
            setAmmo(stack, 0); // clear the magazine from the old rounds
        }

        // 3. Load new rounds
        int ammoInGun = getAmmo(stack); // 0 after unloading if the type changed
        if (ammoInGun >= MAX_AMMO) {
            player.displayClientMessage(Component.literal("§eМагазин уже заполнен"), true);
            return false;
        }

        int needed = MAX_AMMO - ammoInGun;
        int toTake = Math.min(needed, foundStack.getCount());

        // Take the rounds from the source stack
        foundStack.shrink(toTake);
        if (foundStack.isEmpty()) {
            if (foundSlot == -1) {
                player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            } else {
                player.getInventory().setItem(foundSlot, ItemStack.EMPTY);
            }
        }

        // Update the weapon state
        setAmmo(stack, ammoInGun + toTake);
        setAmmoType(stack, foundType);

        // Status message with proper Russian plural form
        String typeName = foundType == AMMO_TYPE_LUMINIUM ? "§dЛюминиевые" : "§eОбычные";
        String word = getAmmoWord(toTake);
        player.displayClientMessage(Component.literal("§aПерезарядка: " + toTake + " " + typeName + " §a" + word), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.PLAYERS, 1.0F, 1.5F);

        return true;
    }

    // ==========================================
    // TOOLTIP
    // ==========================================

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int power = getTag(stack).getInt(TAG_POWER);
        String powerColor = power > 70 ? "§c" : (power > 30 ? "§e" : "§a");
        tooltip.add(Component.literal("§7Мощность: " + powerColor + power + "%"));

        int ammo = getAmmo(stack);
        String ammoColor = ammo == 0 ? "§c" : (ammo == MAX_AMMO ? "§a" : "§e");
        int ammoType = getAmmoType(stack);
        String typeName = ammoType == AMMO_TYPE_LUMINIUM ? "§dЛюминиевые" : "§eОбычные";
        tooltip.add(Component.literal("§7Патроны (" + typeName + "§7): " + ammoColor + ammo + "§7/" + MAX_AMMO));

        int maxDurability = stack.getMaxDamage();
        int currentDurability = maxDurability - stack.getDamageValue();
        double kWear = Math.round(((double) currentDurability / maxDurability) * 10.0) / 10.0;
        String wearColor = kWear > 0.7 ? "§a" : (kWear > 0.3 ? "§e" : "§c");
        tooltip.add(Component.literal("§7Состояние ствола: " + wearColor + kWear));
    }

    // ==========================================
    // PARTICLES (ORIGINAL CODE)
    // ==========================================

    private void spawnBeamParticlesNetworked(Level level, Vec3 start, Vec3 end, float power, boolean missed) {
        if (!(level instanceof ServerLevel ws)) {
            return;
        }
        Vec3 direction = end.subtract(start).normalize();
        double distance = start.distanceTo(end);
        if (distance < 0.1) {
            return;
        }
        int steps = (int) (distance / 0.25);
        RandomSource rand = ws.random;
        for (int i = 0; i < steps; i++) {
            double currentDist = i * 0.25;
            Vec3 pos = start.add(direction.scale(currentDist));
            ws.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 1,
                    (rand.nextDouble() - 0.5) * 1.5, (rand.nextDouble() - 0.5) * 1.5, (rand.nextDouble() - 0.5) * 1.5, 0.0);
            ws.sendParticles(ParticleTypes.POOF,
                    pos.x + (rand.nextDouble() - 0.5) * 0.1,
                    pos.y + (rand.nextDouble() - 0.5) * 0.1,
                    pos.z + (rand.nextDouble() - 0.5) * 0.1, 1,
                    (rand.nextDouble() - 0.5) * 0.4, (rand.nextDouble() - 0.5) * 0.4, (rand.nextDouble() - 0.5) * 0.4, 0.0);
            if (missed && currentDist > distance * 0.7) {
                double meltProgress = (currentDist - distance * 0.7) / (distance * 0.3);
                int flameCount = 2 + (int) (meltProgress * 4);
                for (int f = 0; f < flameCount; f++) {
                    ws.sendParticles(ParticleTypes.FLAME,
                            pos.x + (rand.nextDouble() - 0.5) * 0.3,
                            pos.y + (rand.nextDouble() - 0.5) * 0.3,
                            pos.z + (rand.nextDouble() - 0.5) * 0.3, 1,
                            (rand.nextDouble() - 0.5) * 1.5, (rand.nextDouble() - 0.5) * 1.5, (rand.nextDouble() - 0.5) * 1.5, 0.0);
                }
            }
        }
    }

    /**
     * Returns the proper Russian declension of "патрон" for the given count:
     * 1 -> патрон, 2 -> патрона, 5 -> патронов, 11 -> патронов, 21 -> патрон, etc.
     */
    private String getAmmoWord(int count) {
        int n = Math.abs(count) % 100;
        int n1 = n % 10;
        if (n > 10 && n < 20) {
            return "патронов";
        }
        if (n1 > 1 && n1 < 5) {
            return "патрона";
        }
        if (n1 == 1) {
            return "патрон";
        }
        return "патронов";
    }

    /** Creates the ammo stack of the given type (for unloading the gun). */
    private ItemStack getAmmoItemStack(int type) {
        if (type == AMMO_TYPE_LUMINIUM) {
            return new ItemStack(ModItems.LUMINIUM_BULLET.get());
        }
        return new ItemStack(ModItems.BEAM_AMMO.get());
    }

    /**
     * Safely adds an item to the player's inventory; anything that does not fit
     * is dropped on the ground so it is never lost.
     */
    private void safeAddToInventory(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            player.drop(stack, false);
        }
    }

    /**
     * Opens the potentiometer dial when holding the beam gun (old
     * {@code GuiPotentiometer}). Only does anything on the client; the
     * client-only class is resolved lazily, so this is safe on a server.
     */
    public static void openGuiIfHolding(Player player) {
        if (player.level().isClientSide && player.getMainHandItem().getItem() instanceof ItemBeamGun) {
            com.OTCHIM.otchim_science.client.ClientScreens.openPotentiometer(player);
        }
    }
}
