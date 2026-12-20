package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.ModDamageTypes;
import com.OTCHIM.otchim_science.ModItems;
import com.OTCHIM.otchim_science.ModMobEffects;
import com.OTCHIM.otchim_science.world.ChaosNodeData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Port of 1.12.2 {@code tile/TileChaosNode}: the Chaos Node block entity.
 * Causes chrono-decay damage and Chaos Vision to players in a 10 block
 * radius, swaps pairs of players that enter the zone, spawns chaosium shards,
 * plays random sounds/particles, spawns "red cubes" (synced via full NBT) and
 * randomly shuffles blocks around.
 *
 * <p>1.21.1 notes: {@code ITickable.update()} became {@link #tick()} called by
 * the block's ticker; {@code EnumParticleTypes} became {@code ParticleTypes};
 * the 1.12 sound constant names were renamed (BLOCK_/ENTITY_/ITEM_ prefixes
 * dropped, some entities renamed).</p>
 */
public class TileChaosNode extends BlockEntity {

    private int tickCounter = 0;
    private int soundTimer = 0;
    private int spawnTimer = 0;
    private int swapTimer = 0;
    private final Random rand = new Random();

    public List<ChaosCubeData> cubes = new ArrayList<>();
    /** UUIDs of players currently within the 10 block radius. */
    private final Set<UUID> playersInside = new HashSet<>();
    /** UUIDs of players already swapped since entering the zone. */
    private final Set<UUID> swappedPlayers = new HashSet<>();

    public TileChaosNode(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHAOS_NODE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // When the BE loads into the world - store the coordinates in WorldSavedData
        if (level != null && !level.isClientSide) {
            ChaosNodeData data = ChaosNodeData.get(level);
            data.setNode(worldPosition, level.dimension());
        }
    }

    // ==========================================
    // MAXIMUM SOUND LIST
    // ==========================================
    private static final SoundEvent[] CHAOS_SOUNDS = {
            SoundEvents.AMBIENT_CAVE.value(), SoundEvents.ANVIL_BREAK, SoundEvents.ANVIL_DESTROY, SoundEvents.ANVIL_HIT,
            SoundEvents.ANVIL_LAND, SoundEvents.ANVIL_PLACE, SoundEvents.ANVIL_STEP, SoundEvents.ANVIL_USE,
            SoundEvents.BREWING_STAND_BREW, SoundEvents.CHEST_CLOSE, SoundEvents.CHEST_LOCKED, SoundEvents.CHEST_OPEN,
            SoundEvents.CHORUS_FLOWER_DEATH, SoundEvents.CHORUS_FLOWER_GROW, SoundEvents.COMPARATOR_CLICK, SoundEvents.DISPENSER_DISPENSE,
            SoundEvents.DISPENSER_FAIL, SoundEvents.ENCHANTMENT_TABLE_USE, SoundEvents.END_GATEWAY_SPAWN, SoundEvents.END_PORTAL_SPAWN,
            SoundEvents.FURNACE_FIRE_CRACKLE, SoundEvents.GLASS_BREAK, SoundEvents.GLASS_FALL, SoundEvents.GLASS_HIT,
            SoundEvents.GLASS_PLACE, SoundEvents.GLASS_STEP, SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN,
            SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.LADDER_FALL, SoundEvents.LADDER_HIT,
            SoundEvents.LADDER_PLACE, SoundEvents.LADDER_STEP, SoundEvents.LEVER_CLICK, SoundEvents.NOTE_BLOCK_BASEDRUM.value(),
            SoundEvents.NOTE_BLOCK_BASS.value(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundEvents.NOTE_BLOCK_FLUTE.value(),
            SoundEvents.NOTE_BLOCK_GUITAR.value(), SoundEvents.NOTE_BLOCK_HARP.value(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundEvents.NOTE_BLOCK_PLING.value(),
            SoundEvents.NOTE_BLOCK_SNARE.value(), SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundEvents.PISTON_CONTRACT, SoundEvents.PISTON_EXTEND,
            SoundEvents.PORTAL_AMBIENT, SoundEvents.PORTAL_TRAVEL, SoundEvents.PORTAL_TRIGGER, SoundEvents.REDSTONE_TORCH_BURNOUT,
            SoundEvents.SHULKER_BOX_CLOSE, SoundEvents.SHULKER_BOX_OPEN, SoundEvents.WOODEN_DOOR_CLOSE, SoundEvents.WOODEN_DOOR_OPEN,
            SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundEvents.ARROW_HIT, SoundEvents.ARROW_HIT_PLAYER,
            SoundEvents.BAT_AMBIENT, SoundEvents.BAT_DEATH, SoundEvents.BAT_HURT, SoundEvents.BAT_LOOP,
            SoundEvents.BAT_TAKEOFF, SoundEvents.BLAZE_AMBIENT, SoundEvents.BLAZE_BURN, SoundEvents.BLAZE_DEATH,
            SoundEvents.BLAZE_HURT, SoundEvents.BLAZE_SHOOT, SoundEvents.FISHING_BOBBER_RETRIEVE, SoundEvents.FISHING_BOBBER_SPLASH,
            SoundEvents.FISHING_BOBBER_THROW, SoundEvents.CAT_AMBIENT, SoundEvents.CAT_DEATH, SoundEvents.CAT_HISS,
            SoundEvents.CAT_HURT, SoundEvents.CAT_PURR, SoundEvents.CAT_PURREOW, SoundEvents.CHICKEN_AMBIENT,
            SoundEvents.CHICKEN_DEATH, SoundEvents.CHICKEN_EGG, SoundEvents.CHICKEN_HURT, SoundEvents.CHICKEN_STEP,
            SoundEvents.COW_AMBIENT, SoundEvents.COW_DEATH, SoundEvents.COW_HURT, SoundEvents.COW_MILK,
            SoundEvents.COW_STEP, SoundEvents.CREEPER_DEATH, SoundEvents.CREEPER_HURT, SoundEvents.DONKEY_AMBIENT,
            SoundEvents.DONKEY_ANGRY, SoundEvents.DONKEY_CHEST, SoundEvents.DONKEY_DEATH, SoundEvents.DONKEY_HURT,
            SoundEvents.EGG_THROW, SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundEvents.ELDER_GUARDIAN_CURSE, SoundEvents.ELDER_GUARDIAN_DEATH,
            SoundEvents.ELDER_GUARDIAN_DEATH_LAND, SoundEvents.ELDER_GUARDIAN_FLOP, SoundEvents.ELDER_GUARDIAN_HURT, SoundEvents.ELDER_GUARDIAN_HURT_LAND,
            SoundEvents.ENDERMITE_AMBIENT, SoundEvents.ENDERMITE_DEATH, SoundEvents.ENDERMITE_HURT, SoundEvents.ENDERMITE_STEP,
            SoundEvents.ENDER_DRAGON_AMBIENT, SoundEvents.ENDER_DRAGON_DEATH, SoundEvents.ENDER_DRAGON_FLAP, SoundEvents.ENDER_DRAGON_GROWL,
            SoundEvents.ENDER_DRAGON_HURT, SoundEvents.ENDER_DRAGON_SHOOT, SoundEvents.ENDER_EYE_LAUNCH, SoundEvents.ENDER_EYE_DEATH,
            SoundEvents.EXPERIENCE_BOTTLE_THROW, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.FIREWORK_ROCKET_BLAST, SoundEvents.FIREWORK_ROCKET_BLAST_FAR,
            SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundEvents.FIREWORK_ROCKET_TWINKLE,
            SoundEvents.FIREWORK_ROCKET_TWINKLE_FAR, SoundEvents.GENERIC_BIG_FALL, SoundEvents.GENERIC_BURN, SoundEvents.GENERIC_DEATH,
            SoundEvents.GENERIC_DRINK, SoundEvents.GENERIC_EAT, SoundEvents.GENERIC_EXPLODE.value(), SoundEvents.GENERIC_EXTINGUISH_FIRE,
            SoundEvents.GENERIC_HURT, SoundEvents.GENERIC_SMALL_FALL, SoundEvents.GENERIC_SPLASH, SoundEvents.GENERIC_SWIM,
            SoundEvents.GHAST_AMBIENT, SoundEvents.GHAST_DEATH, SoundEvents.GHAST_HURT, SoundEvents.GHAST_SCREAM,
            SoundEvents.GHAST_SHOOT, SoundEvents.GHAST_WARN, SoundEvents.GUARDIAN_AMBIENT, SoundEvents.GUARDIAN_AMBIENT_LAND,
            SoundEvents.GUARDIAN_ATTACK, SoundEvents.GUARDIAN_DEATH, SoundEvents.GUARDIAN_DEATH_LAND, SoundEvents.GUARDIAN_FLOP,
            SoundEvents.GUARDIAN_HURT, SoundEvents.GUARDIAN_HURT_LAND, SoundEvents.HORSE_AMBIENT, SoundEvents.HORSE_ANGRY,
            SoundEvents.HORSE_ARMOR, SoundEvents.HORSE_BREATHE, SoundEvents.HORSE_DEATH, SoundEvents.HORSE_EAT,
            SoundEvents.HORSE_GALLOP, SoundEvents.HORSE_HURT, SoundEvents.HORSE_JUMP, SoundEvents.HORSE_LAND,
            SoundEvents.HORSE_SADDLE, SoundEvents.HORSE_STEP, SoundEvents.HORSE_STEP_WOOD, SoundEvents.HOSTILE_BIG_FALL,
            SoundEvents.HOSTILE_DEATH, SoundEvents.HOSTILE_HURT, SoundEvents.HOSTILE_SMALL_FALL, SoundEvents.HOSTILE_SPLASH,
            SoundEvents.HOSTILE_SWIM, SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_DEATH, SoundEvents.HUSK_HURT,
            SoundEvents.HUSK_STEP, SoundEvents.IRON_GOLEM_ATTACK, SoundEvents.IRON_GOLEM_DEATH, SoundEvents.IRON_GOLEM_HURT,
            SoundEvents.IRON_GOLEM_STEP, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundEvents.ITEM_FRAME_BREAK, SoundEvents.ITEM_FRAME_PLACE,
            SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundEvents.LEASH_KNOT_BREAK, SoundEvents.LEASH_KNOT_PLACE,
            SoundEvents.LIGHTNING_BOLT_IMPACT, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.LINGERING_POTION_THROW, SoundEvents.LLAMA_AMBIENT,
            SoundEvents.LLAMA_ANGRY, SoundEvents.LLAMA_CHEST, SoundEvents.LLAMA_DEATH, SoundEvents.LLAMA_EAT,
            SoundEvents.LLAMA_HURT, SoundEvents.LLAMA_SPIT, SoundEvents.LLAMA_STEP, SoundEvents.LLAMA_SWAG.value(),
            SoundEvents.MAGMA_CUBE_DEATH, SoundEvents.MAGMA_CUBE_HURT, SoundEvents.MAGMA_CUBE_JUMP, SoundEvents.MAGMA_CUBE_SQUISH,
            SoundEvents.MINECART_INSIDE, SoundEvents.MINECART_RIDING, SoundEvents.MOOSHROOM_SHEAR, SoundEvents.MULE_AMBIENT,
            SoundEvents.MULE_CHEST, SoundEvents.MULE_DEATH, SoundEvents.MULE_HURT, SoundEvents.PAINTING_BREAK,
            SoundEvents.PAINTING_PLACE, SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_DEATH, SoundEvents.PARROT_EAT,
            SoundEvents.PARROT_FLY, SoundEvents.PARROT_HURT, SoundEvents.PIG_AMBIENT, SoundEvents.PIG_DEATH,
            SoundEvents.PIG_HURT, SoundEvents.PIG_SADDLE, SoundEvents.PIG_STEP, SoundEvents.POLAR_BEAR_AMBIENT,
            SoundEvents.POLAR_BEAR_DEATH, SoundEvents.POLAR_BEAR_HURT, SoundEvents.POLAR_BEAR_STEP, SoundEvents.POLAR_BEAR_WARNING,
            SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_ATTACK, SoundEvents.RABBIT_DEATH, SoundEvents.RABBIT_HURT,
            SoundEvents.RABBIT_JUMP, SoundEvents.SHEEP_AMBIENT, SoundEvents.SHEEP_DEATH, SoundEvents.SHEEP_HURT,
            SoundEvents.SHEEP_SHEAR, SoundEvents.SHEEP_STEP, SoundEvents.SHULKER_AMBIENT, SoundEvents.SHULKER_BULLET_HIT,
            SoundEvents.SHULKER_BULLET_HURT, SoundEvents.SHULKER_CLOSE, SoundEvents.SHULKER_DEATH, SoundEvents.SHULKER_HURT,
            SoundEvents.SHULKER_OPEN, SoundEvents.SHULKER_SHOOT, SoundEvents.SHULKER_TELEPORT, SoundEvents.SILVERFISH_AMBIENT,
            SoundEvents.SILVERFISH_DEATH, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_STEP, SoundEvents.SKELETON_AMBIENT,
            SoundEvents.SKELETON_DEATH, SoundEvents.SKELETON_HORSE_AMBIENT, SoundEvents.SKELETON_HORSE_DEATH, SoundEvents.SKELETON_HORSE_HURT,
            SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_SHOOT, SoundEvents.SKELETON_STEP, SoundEvents.SLIME_ATTACK,
            SoundEvents.SLIME_DEATH, SoundEvents.SLIME_HURT, SoundEvents.SLIME_JUMP, SoundEvents.SLIME_SQUISH,
            SoundEvents.MAGMA_CUBE_DEATH_SMALL, SoundEvents.MAGMA_CUBE_HURT_SMALL, SoundEvents.MAGMA_CUBE_SQUISH_SMALL, SoundEvents.SLIME_DEATH_SMALL,
            SoundEvents.SLIME_HURT_SMALL, SoundEvents.SLIME_JUMP_SMALL, SoundEvents.SLIME_SQUISH_SMALL, SoundEvents.SNOW_GOLEM_AMBIENT,
            SoundEvents.SNOW_GOLEM_DEATH, SoundEvents.SNOW_GOLEM_HURT, SoundEvents.SNOW_GOLEM_SHOOT, SoundEvents.SNOWBALL_THROW,
            SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_DEATH, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_STEP,
            SoundEvents.SPLASH_POTION_BREAK, SoundEvents.SPLASH_POTION_THROW, SoundEvents.SQUID_AMBIENT, SoundEvents.SQUID_DEATH,
            SoundEvents.SQUID_HURT, SoundEvents.STRAY_AMBIENT, SoundEvents.STRAY_DEATH, SoundEvents.STRAY_HURT,
            SoundEvents.STRAY_STEP, SoundEvents.TNT_PRIMED, SoundEvents.VEX_AMBIENT, SoundEvents.VEX_CHARGE,
            SoundEvents.VEX_DEATH, SoundEvents.VEX_HURT, SoundEvents.VILLAGER_AMBIENT, SoundEvents.VILLAGER_DEATH,
            SoundEvents.VILLAGER_HURT, SoundEvents.VILLAGER_NO, SoundEvents.VILLAGER_TRADE, SoundEvents.VILLAGER_YES,
            SoundEvents.WITCH_AMBIENT, SoundEvents.WITCH_DEATH, SoundEvents.WITCH_DRINK, SoundEvents.WITCH_HURT,
            SoundEvents.WITCH_THROW, SoundEvents.WITHER_AMBIENT, SoundEvents.WITHER_BREAK_BLOCK, SoundEvents.WITHER_DEATH,
            SoundEvents.WITHER_HURT, SoundEvents.WITHER_SHOOT, SoundEvents.WITHER_SKELETON_AMBIENT, SoundEvents.WITHER_SKELETON_DEATH,
            SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_SKELETON_STEP, SoundEvents.WOLF_AMBIENT, SoundEvents.WOLF_DEATH,
            SoundEvents.WOLF_GROWL, SoundEvents.WOLF_HOWL, SoundEvents.WOLF_HURT, SoundEvents.WOLF_PANT,
            SoundEvents.WOLF_SHAKE, SoundEvents.WOLF_STEP, SoundEvents.WOLF_WHINE, SoundEvents.ZOMBIE_AMBIENT,
            SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundEvents.ZOMBIE_DEATH,
            SoundEvents.ZOMBIE_HORSE_AMBIENT, SoundEvents.ZOMBIE_HORSE_DEATH, SoundEvents.ZOMBIE_HORSE_HURT, SoundEvents.ZOMBIE_HURT,
            SoundEvents.ZOMBIE_INFECT, SoundEvents.ZOMBIE_STEP, SoundEvents.ZOMBIE_VILLAGER_AMBIENT, SoundEvents.ZOMBIE_VILLAGER_CONVERTED,
            SoundEvents.ZOMBIE_VILLAGER_CURE, SoundEvents.ZOMBIE_VILLAGER_DEATH, SoundEvents.ZOMBIE_VILLAGER_HURT, SoundEvents.ZOMBIE_VILLAGER_STEP,
            SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundEvents.ARMOR_EQUIP_DIAMOND.value(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundEvents.ARMOR_EQUIP_GOLD.value(),
            SoundEvents.ARMOR_EQUIP_IRON.value(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundEvents.BOTTLE_EMPTY, SoundEvents.BOTTLE_FILL,
            SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundEvents.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA, SoundEvents.BUCKET_FILL,
            SoundEvents.BUCKET_FILL_LAVA, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundEvents.ELYTRA_FLYING, SoundEvents.FIRECHARGE_USE,
            SoundEvents.FLINTANDSTEEL_USE, SoundEvents.HOE_TILL, SoundEvents.SHIELD_BLOCK, SoundEvents.SHIELD_BREAK,
            SoundEvents.SHOVEL_FLATTEN, SoundEvents.TOTEM_USE, SoundEvents.WEATHER_RAIN, SoundEvents.WEATHER_RAIN_ABOVE
    };

    private static final ParticleOptions[] CHAOS_PARTICLES = {
            ParticleTypes.FIREWORK, ParticleTypes.BUBBLE, ParticleTypes.SPLASH, ParticleTypes.FISHING,
            ParticleTypes.UNDERWATER, ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT, ParticleTypes.SMOKE,
            ParticleTypes.LARGE_SMOKE, ParticleTypes.EFFECT, ParticleTypes.INSTANT_EFFECT, ParticleTypes.EFFECT,
            ParticleTypes.WITCH, ParticleTypes.DRIPPING_WATER, ParticleTypes.DRIPPING_LAVA, ParticleTypes.ANGRY_VILLAGER,
            ParticleTypes.HAPPY_VILLAGER, ParticleTypes.MYCELIUM, ParticleTypes.NOTE, ParticleTypes.PORTAL,
            ParticleTypes.ENCHANT, ParticleTypes.FLAME, ParticleTypes.LAVA, ParticleTypes.CLOUD,
            new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.0F), ParticleTypes.ITEM_SNOWBALL, ParticleTypes.ITEM_SLIME, ParticleTypes.HEART,
            ParticleTypes.RAIN, ParticleTypes.DRAGON_BREATH, ParticleTypes.END_ROD, ParticleTypes.DAMAGE_INDICATOR,
            ParticleTypes.SWEEP_ATTACK
    };

    public void tick() {
        if (level == null || level.isClientSide) return;

        tickCounter++;
        BlockPos pos = worldPosition;
        AABB aabb10 = new AABB(pos).inflate(10);

        List<ServerPlayer> players10 = level.getEntitiesOfClass(ServerPlayer.class, aabb10);

        // 1. AGING DAMAGE
        if (tickCounter % 20 == 0) {
            for (ServerPlayer player : players10) {
                double dist = Math.sqrt(player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
                if (dist <= 10.0) {
                    float damage = (float) (7.0 * (1.0 - (dist / 10.0)));
                    if (damage > 0.05F) {
                        player.hurt(level.damageSources().source(ModDamageTypes.CHRONO_DECAY), damage);
                    }
                    player.addEffect(new MobEffectInstance(
                            ModMobEffects.CHAOS_VISION, 200, 0, true, false));
                }
            }
        }

        // ==========================================
        // 6. TELEPORTATION (SWAP 2 PLAYERS)
        // ==========================================

        // 1. Collect UUIDs of all players currently within 10 blocks
        Set<UUID> currentUUIDs = new HashSet<>();
        for (ServerPlayer p : players10) {
            currentUUIDs.add(p.getUUID());
        }

        // 2. If a player left the zone, reset his teleport "counter"
        swappedPlayers.retainAll(currentUUIDs);

        // 3. Find players who entered the zone and have NOT been teleported yet
        List<ServerPlayer> unswappedPlayers = new ArrayList<>();
        for (ServerPlayer p : players10) {
            if (!swappedPlayers.contains(p.getUUID())) {
                unswappedPlayers.add(p);
            }
        }

        // 4. If there are 2 or more such players, swap the first pair
        if (unswappedPlayers.size() >= 2) {
            ServerPlayer p1 = unswappedPlayers.get(0);
            ServerPlayer p2 = unswappedPlayers.get(1);

            double x1 = p1.getX(), y1 = p1.getY(), z1 = p1.getZ();
            double x2 = p2.getX(), y2 = p2.getY(), z2 = p2.getZ();

            p1.teleportTo(x2, y2, z2);
            p2.teleportTo(x1, y1, z1);

            swappedPlayers.add(p1.getUUID());
            swappedPlayers.add(p2.getUUID());

            // === VISUAL AND SOUND EFFECTS ===
            level.playSound(null, x1, y1, z1, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
            level.playSound(null, x2, y2, z2, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.2F);

            if (level instanceof ServerLevel ws) {
                ws.sendParticles(ParticleTypes.PORTAL, x1, y1 + 1, z1, 30, 0.5, 1.0, 0.5, 0.2);
                ws.sendParticles(ParticleTypes.PORTAL, x2, y2 + 1, z2, 30, 0.5, 1.0, 0.5, 0.2);
            }
        }

        // 2. SPAWN CHAOSIUM CRYSTAL (once every 5 minutes)
        spawnTimer++;
        if (spawnTimer >= 6000) {
            spawnTimer = 0;
            if (!players10.isEmpty()) {
                ItemStack chaosStack = new ItemStack(ModItems.CHAOSIUM_SHARD.get(), 1);
                ItemEntity entityItem = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, chaosStack);
                entityItem.setDefaultPickUpDelay();
                level.addFreshEntity(entityItem);
            }
        }

        // 3. HORROR SOUNDS
        soundTimer--;
        if (soundTimer <= 0) {
            soundTimer = 20 + rand.nextInt(200);

            SoundEvent sound = CHAOS_SOUNDS[rand.nextInt(CHAOS_SOUNDS.length)];
            float pitch = 0.4F + rand.nextFloat() * 1.2F;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.2F, pitch);
        }

        // 4. PARTICLES AND RED CUBES (radius 3 blocks, once every 2 seconds)
        if (tickCounter % 40 == 0) {
            if (level instanceof ServerLevel ws) {
                for (int i = 0; i < 8; i++) {
                    double px = pos.getX() + 0.5 + (rand.nextDouble() - 0.5) * 6;
                    double py = pos.getY() + 0.5 + (rand.nextDouble() - 0.5) * 6;
                    double pz = pos.getZ() + 0.5 + (rand.nextDouble() - 0.5) * 6;

                    ParticleOptions type = CHAOS_PARTICLES[rand.nextInt(CHAOS_PARTICLES.length)];
                    ws.sendParticles(type, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
                }
            }

            // Spawn a new red cube
            double cx = pos.getX() + 0.5 + (rand.nextDouble() - 0.5) * 6;
            double cy = pos.getY() + 0.5 + (rand.nextDouble() - 0.5) * 6;
            double cz = pos.getZ() + 0.5 + (rand.nextDouble() - 0.5) * 6;
            cubes.add(new ChaosCubeData(cx, cy, cz, 40));

            setChanged();
            // Send full NBT to clients to sync the cubes
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        // 5. BLOCK SHUFFLING
        swapTimer--;
        if (swapTimer <= 0) {
            performBlockSwap();
            swapTimer = 20 + rand.nextInt(1180);
        }

        // Decrease cube lifetime
        cubes.removeIf(c -> {
            c.life--;
            return c.life <= 0;
        });
    }

    // ==========================================
    // BLOCK SHUFFLING LOGIC
    // ==========================================
    private void performBlockSwap() {
        BlockPos pos1 = getRandomNonAirPos(10);
        BlockPos pos2 = getRandomNonAirPos(10);

        if (pos1 == null || pos2 == null || pos1.equals(pos2)) return;
        if (level.getBlockEntity(pos1) != null || level.getBlockEntity(pos2) != null) return;

        BlockState state1 = level.getBlockState(pos1);
        BlockState state2 = level.getBlockState(pos2);

        if (!state1.getFluidState().isEmpty() || !state2.getFluidState().isEmpty()) return;
        if (state1.getDestroySpeed(level, pos1) < 0 || state2.getDestroySpeed(level, pos2) < 0) return;

        level.setBlock(pos1, state2, 3);
        level.setBlock(pos2, state1, 3);

        level.playSound(null, pos1, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.6F, 1.8F);
        level.playSound(null, pos2, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.6F, 1.8F);

        if (level instanceof ServerLevel ws) {
            ws.sendParticles(ParticleTypes.PORTAL, pos1.getX() + 0.5, pos1.getY() + 0.5, pos1.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.05);
            ws.sendParticles(ParticleTypes.PORTAL, pos2.getX() + 0.5, pos2.getY() + 0.5, pos2.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.05);
        }
    }

    private BlockPos getRandomNonAirPos(int radius) {
        for (int attempt = 0; attempt < 8000; attempt++) {
            int x = worldPosition.getX() + rand.nextInt(radius * 2 + 1) - radius;
            int y = worldPosition.getY() + rand.nextInt(radius * 2 + 1) - radius;
            int z = worldPosition.getZ() + rand.nextInt(radius * 2 + 1) - radius;
            BlockPos target = new BlockPos(x, y, z);
            if (!level.getBlockState(target).isAir()) {
                return target;
            }
        }
        return null;
    }

    // ==========================================
    // SYNCHRONISATION
    // ==========================================
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void saveAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.saveAdditional(compound, registries);
        ListTag list = new ListTag();
        for (ChaosCubeData c : cubes) {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("x", c.x);
            tag.putDouble("y", c.y);
            tag.putDouble("z", c.z);
            tag.putInt("life", c.life);
            list.add(tag);
        }
        compound.put("cubes", list);
    }

    @Override
    protected void loadAdditional(CompoundTag compound, HolderLookup.Provider registries) {
        super.loadAdditional(compound, registries);
        cubes.clear();
        ListTag list = compound.getList("cubes", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            cubes.add(new ChaosCubeData(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"), tag.getInt("life")));
        }
    }

    public static class ChaosCubeData {
        public double x, y, z;
        public int life;

        public ChaosCubeData(double x, double y, double z, int life) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.life = life;
        }
    }
}
