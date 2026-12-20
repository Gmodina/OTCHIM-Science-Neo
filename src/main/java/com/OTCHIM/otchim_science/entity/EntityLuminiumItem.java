package com.OTCHIM.otchim_science.entity;

import com.OTCHIM.otchim_science.ModDamageTypes;
import com.OTCHIM.otchim_science.ModEntities;
import com.OTCHIM.otchim_science.ModSounds;
import com.OTCHIM.otchim_science.items.ItemGravitoniumBoots;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of 1.12.2 {@code EntityLuminiumItem}: dropped luminium ingots react with
 * water (instantly) or rain (after 5 seconds) and start an implosion that
 * crushes blocks, pulls entities in, damages them and finally drops the items
 * it has absorbed. Also spawned directly by {@link #createImplosion}.
 */
public class EntityLuminiumItem extends ItemEntity {

    private static final int BASE_RADIUS = 2;
    private static final float HARDNESS_THRESHOLD = 50.0F;
    private static final int RAIN_THRESHOLD = 100; // 5 seconds * 20 ticks

    private boolean isImploding = false;
    private int implosionTimer = 0;
    private int radius = 0;

    /** Time spent under rain (in ticks). */
    private int rainExposureTimer = 0;

    /** Items absorbed during the implosion, stored as serialized ItemStacks. */
    private ListTag collectedItems = new ListTag();
    private List<ImplosionBeam> beams = new ArrayList<>();
    private int spawnDelay = 20;

    public EntityLuminiumItem(EntityType<? extends EntityLuminiumItem> type, Level level) {
        super(type, level);
    }

    public EntityLuminiumItem(Level level, double x, double y, double z, ItemStack stack) {
        this(ModEntities.LUMINIUM_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.lifespan = stack.getEntityLifespan(level);
    }

    @Override
    public void tick() {
        if (!this.isImploding) {
            super.tick();
            if (this.level().isClientSide) {
                return;
            }

            // 1. Activation delay countdown
            if (this.spawnDelay > 0) {
                this.spawnDelay--;
                return;
            }

            // 2. Recursion guard
            if (this.getPersistentData().getBoolean("SpawnedByImplosion")) {
                this.getPersistentData().remove("SpawnedByImplosion");
                return;
            }

            // 3. Contact with a liquid (water / lava / mod fluids)
            if (!this.level().getBlockState(this.blockPosition()).getFluidState().isEmpty()) {
                this.startImplosion();
                return;
            }

            // 4. Rain check
            BlockPos pos = this.blockPosition();
            if (this.level().isRainingAt(pos)) {
                this.rainExposureTimer++;

                // Every 10 ticks spawn steam/smoke particles to visualize the reaction
                if (this.rainExposureTimer % 10 == 0 && this.level() instanceof ServerLevel ws) {
                    ws.sendParticles(ParticleTypes.LARGE_SMOKE,
                            pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            1, 0.0, 0.1, 0.0, 0.05);
                }

                if (this.rainExposureTimer >= RAIN_THRESHOLD) {
                    this.startImplosion();
                }
            } else {
                // Rain stopped or the ingot is under a roof: reset the timer
                this.rainExposureTimer = 0;
            }
        } else {
            if (this.level().isClientSide) {
                return;
            }
            this.implosionTimer--;

            AABB aabb = new AABB(this.blockPosition()).inflate(this.radius + 3);
            List<Entity> nearbyEntities = this.level().getEntitiesOfClass(Entity.class, aabb,
                    e -> e != this && e.isAlive());

            for (Entity entity : nearbyEntities) {
                double dx = this.getX() - entity.getX();
                double dy = this.getY() - entity.getY();
                double dz = this.getZ() - entity.getZ();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

                if (entity instanceof ItemEntity item) {
                    if (this.isOwnerDead(item)) {
                        continue;
                    }

                    if (dist < 1.2) {
                        this.absorbItem(item);
                    } else {
                        this.applyImplosionForce(item, dx, dy, dz, dist, 0.15);
                    }
                } else if (entity instanceof LivingEntity living) {
                    // === ENTITIES (mobs, players): pull and damage ===
                    double currentForce = 0.2;

                    // Gravitonium boots damp 95% of the pull force
                    if (living instanceof Player player) {
                        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
                        if (!boots.isEmpty() && boots.getItem() instanceof ItemGravitoniumBoots) {
                            currentForce *= 0.05;
                        }
                    }

                    this.applyImplosionForce(living, dx, dy, dz, dist, currentForce);

                    // Damage every 5 ticks
                    if (this.implosionTimer % 5 == 0) {
                        float damageMultiplier = (float) (1.0 - (dist / (this.radius + 3.0)));
                        float damage = 2.0F + (damageMultiplier * 13.0F);

                        // Damage reduction from tempered armor
                        if (living instanceof Player player) {
                            int temperedCount = this.countTemperedArmor(player);
                            if (temperedCount >= 4) {
                                // Full set: damage immunity (the pull remains)
                                damage = 0;
                            } else if (temperedCount == 3) {
                                // 3 pieces: random 20-50% damage reduction
                                float reduction = 0.2F + player.getRandom().nextFloat() * 0.3F;
                                damage *= (1.0F - reduction);
                            }
                            // 0-2 pieces: full damage
                        }

                        if (damage > 0) {
                            living.hurt(this.level().damageSources().source(ModDamageTypes.LUMINIUM_IMPLOSION), damage);
                        }
                        living.fallDistance = 0;
                    }
                }
            }

            this.updateBeams();

            if (this.implosionTimer <= 0) {
                this.dropCollectedItems();
                this.discard();
            }
        }
    }

    // ==========================================
    // OTHER METHODS
    // ==========================================

    /** Counts the worn pieces of tempered armor. */
    private int countTemperedArmor(Player player) {
        int count = 0;
        for (ItemStack armor : player.getArmorSlots()) {
            if (TileManaTemperer.isTempered(armor)) {
                count++;
            }
        }
        return count;
    }

    private void applyImplosionForce(Entity entity, double dx, double dy, double dz, double dist, double force) {
        if (dist < 0.1) {
            return;
        }
        Vec3 motion = entity.getDeltaMovement();
        double mx = motion.x + (dx / dist) * force;
        double my = motion.y + (dy / dist) * force;
        double mz = motion.z + (dz / dist) * force;
        double maxSpeed = 1.5;
        double speedSq = mx * mx + my * my + mz * mz;
        if (speedSq > maxSpeed * maxSpeed) {
            double speed = Math.sqrt(speedSq);
            mx *= maxSpeed / speed;
            my *= maxSpeed / speed;
            mz *= maxSpeed / speed;
        }
        entity.setDeltaMovement(mx, my, mz);
        entity.hurtMarked = true;
    }

    /**
     * Forces an implosion at an arbitrary position (old: {@code createImplosion}).
     */
    public static EntityLuminiumItem createImplosion(Level world, Vec3 pos, int equivalentIngots) {
        EntityLuminiumItem item = new EntityLuminiumItem(world, pos.x, pos.y, pos.z, ItemStack.EMPTY);
        item.isImploding = true;
        item.implosionTimer = 40;
        // Radius formula: ceil((BASE_RADIUS + (ingots - 1)) / 5)
        item.radius = Math.ceilDiv((BASE_RADIUS + (equivalentIngots - 1)), 5);

        item.setNoGravity(true);
        item.setPickUpDelay(100);
        item.setDeltaMovement(Vec3.ZERO);

        // Break blocks and generate beams immediately
        item.breakBlocksAround();
        item.generateBeams();

        // Sound of space tearing apart
        world.playSound(null, pos.x, pos.y, pos.z, ModSounds.IMPLODE.get(), SoundSource.BLOCKS, 1.5F, 0.7F);
        world.addFreshEntity(item);

        return item;
    }

    /** Starts the implosion from a dropped luminium stack. */
    private void startImplosion() {
        this.isImploding = true;
        this.implosionTimer = 40;
        this.radius = Math.ceilDiv((BASE_RADIUS + (this.getItem().getCount() - 1)), 5);

        this.setNoGravity(true);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPickUpDelay(100);

        this.level().playSound(null, this.blockPosition(), ModSounds.IMPLODE.get(), SoundSource.BLOCKS, 1.5F, 0.7F);

        this.breakBlocksAround();
        this.generateBeams();
    }

    /** Destroys blocks in a sphere around the implosion and drops their loot. */
    private void breakBlocksAround() {
        if (!(this.level() instanceof ServerLevel ws)) {
            return;
        }
        BlockPos center = this.blockPosition();
        for (int x = -this.radius; x <= this.radius; x++) {
            for (int y = -this.radius; y <= this.radius; y++) {
                for (int z = -this.radius; z <= this.radius; z++) {
                    if (x * x + y * y + z * z > this.radius * this.radius) {
                        continue;
                    }

                    BlockPos targetPos = center.offset(x, y, z);
                    BlockState state = ws.getBlockState(targetPos);

                    if (state.isAir()) {
                        continue;
                    }
                    if (state.liquid()) {
                        ws.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);
                        continue;
                    }
                    float hardness = state.getDestroySpeed(ws, targetPos);
                    if (hardness < 0.0F || hardness >= HARDNESS_THRESHOLD) {
                        continue;
                    }

                    List<ItemStack> drops = Block.getDrops(state, ws, targetPos, ws.getBlockEntity(targetPos));
                    ws.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);

                    for (ItemStack drop : drops) {
                        if (!drop.isEmpty()) {
                            ItemEntity entityItem = new ItemEntity(ws,
                                    targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5, drop.copy());
                            entityItem.setPickUpDelay(60);
                            ws.addFreshEntity(entityItem);
                        }
                    }
                }
            }
        }
    }

    private void generateBeams() {
        this.beams.clear();
        int beamCount = 30 + this.radius * 5;
        RandomSource rand = this.level().random;
        for (int i = 0; i < beamCount; i++) {
            double angle = rand.nextDouble() * Math.PI * 2;
            double elevation = (rand.nextDouble() - 0.5) * Math.PI;
            double startX = this.getX() + Math.cos(angle) * Math.cos(elevation) * (this.radius + 2);
            double startY = this.getY() + Math.sin(elevation) * (this.radius + 2);
            double startZ = this.getZ() + Math.sin(angle) * Math.cos(elevation) * (this.radius + 2);
            Vec3 start = new Vec3(startX, startY, startZ);
            Vec3 end = new Vec3(this.getX(), this.getY(), this.getZ());
            double speed = 0.03 + rand.nextDouble() * 0.05;
            int delay = rand.nextInt(20);
            this.beams.add(new ImplosionBeam(start, end, speed, delay));
        }
    }

    private void updateBeams() {
        if (!(this.level() instanceof ServerLevel ws)) {
            return;
        }
        RandomSource rand = ws.random;
        for (ImplosionBeam beam : this.beams) {
            if (beam.delay > 0) {
                beam.delay--;
                continue;
            }
            beam.progress += beam.speed;
            if (beam.progress >= 1.0) {
                beam.progress = 0;
                beam.delay = rand.nextInt(10);
            } else {
                double x = beam.start.x + (beam.end.x - beam.start.x) * beam.progress;
                double y = beam.start.y + (beam.end.y - beam.start.y) * beam.progress;
                double z = beam.start.z + (beam.end.z - beam.start.z) * beam.progress;
                ws.sendParticles(ParticleTypes.END_ROD, x, y, z, 1, 0, 0, 0, 0.0);
                if (rand.nextFloat() < 0.3f) {
                    ws.sendParticles(ParticleTypes.DRAGON_BREATH, x, y, z, 1, 0, 0, 0, 0.05);
                }
            }
        }
    }

    private boolean isOwnerDead(ItemEntity item) {
        Entity owner = item.getOwner();
        if (owner == null) {
            return false;
        }
        return !owner.isAlive();
    }

    private void absorbItem(ItemEntity item) {
        Tag saved = item.getItem().save(this.level().registryAccess());
        if (saved instanceof CompoundTag tag) {
            this.collectedItems.add(tag);
        }
        item.discard();
    }

    private void dropCollectedItems() {
        if (this.level() instanceof ServerLevel ws) {
            RandomSource rand = ws.random;
            for (int i = 0; i < this.collectedItems.size(); i++) {
                CompoundTag nbt = this.collectedItems.getCompound(i);
                ItemStack stack = ItemStack.parseOptional(ws.registryAccess(), nbt);
                if (!stack.isEmpty()) {
                    ItemEntity entityItem = new ItemEntity(ws, this.getX(), this.getY(), this.getZ(), stack);
                    entityItem.setDefaultPickUpDelay();
                    entityItem.setDeltaMovement((rand.nextDouble() - 0.5) * 0.2, 0.2, (rand.nextDouble() - 0.5) * 0.2);
                    entityItem.getPersistentData().putBoolean("SpawnedByImplosion", true);
                    ws.addFreshEntity(entityItem);
                }
            }
            ws.playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8F, 1.8F);
        }
        this.collectedItems = new ListTag();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("isImploding", this.isImploding);
        compound.putInt("implosionTimer", this.implosionTimer);
        compound.putInt("radius", this.radius);
        compound.put("collectedItems", this.collectedItems);
        compound.putInt("rainExposureTimer", this.rainExposureTimer);
        compound.putInt("spawnDelay", this.spawnDelay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.isImploding = compound.getBoolean("isImploding");
        this.implosionTimer = compound.getInt("implosionTimer");
        this.radius = compound.getInt("radius");
        this.collectedItems = compound.getList("collectedItems", Tag.TAG_COMPOUND);
        this.rainExposureTimer = compound.getInt("rainExposureTimer");
        this.spawnDelay = compound.getInt("spawnDelay");
        if (this.isImploding) {
            this.generateBeams();
        }
    }

    private static class ImplosionBeam {
        final Vec3 start;
        final Vec3 end;
        final double speed;
        double progress;
        int delay;

        ImplosionBeam(Vec3 start, Vec3 end, double speed, int delay) {
            this.start = start;
            this.end = end;
            this.speed = speed;
            this.progress = 0;
            this.delay = delay;
        }
    }
}
