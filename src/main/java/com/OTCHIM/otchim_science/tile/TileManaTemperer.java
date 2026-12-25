package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.mana.IManaConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Port of 1.12.2 {@code TileManaTemperer}: tempers iron/steel tools and armor.
 * Requires 10M FE and a sustained mana rate of 1500 F/s over 20 seconds;
 * the result is "hot" for 5 seconds and melts if left in the output slot.
 */
public class TileManaTemperer extends BlockEntity implements IManaConsumer {

    public static final int MAX_ENERGY = 20_000_000;
    public static final int ENERGY_PER_PROCESS = 10_000_000;
    public static final int PROCESS_DURATION = 400;
    public static final int ENERGY_PER_TICK = ENERGY_PER_PROCESS / PROCESS_DURATION;
    public static final float REQUIRED_MANA_RATE = 1500.0f;
    public static final float MANA_PER_TICK = REQUIRED_MANA_RATE / 20.0f;

    public static final String TAG_STATE = "ManaTemperState";
    public static final String TAG_DEADLINE = "TemperDeadline";
    public static final int STATE_HOT = 1;
    public static final int STATE_TEMPERED = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && isValidInput(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private int energy = 0;
    private float manaRate = 0;
    private float manaReceivedThisSecond = 0;
    private int progress = 0;
    private int tickCounter = 0;

    public TileManaTemperer(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MANA_TEMPERER.get(), pos, state);
    }

    /** Called every tick by the block entity ticker. */
    public void tick() {
        if (level == null || level.isClientSide) {
            return;
        }
        tickCounter++;

        // Once per second capture the incoming mana rate
        if (tickCounter % 20 == 0) {
            manaRate = manaReceivedThisSecond;
            manaReceivedThisSecond = 0;
        }

        processTempering();
        checkOutputMelt();

        if (tickCounter % 20 == 0) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ------------------------------------------------------------------ tempering

    private void processTempering() {
        ItemStack input = inventory.getStackInSlot(0);
        ItemStack output = inventory.getStackInSlot(1);

        if (input.isEmpty() || !output.isEmpty()) {
            progress = 0;
            return;
        }
        if (isHot(input) || isTempered(input)) {
            progress = 0;
            return;
        }

        boolean hasEnergy = energy >= ENERGY_PER_TICK;
        boolean hasMana = manaRate >= REQUIRED_MANA_RATE;

        if (hasEnergy && hasMana) {
            energy -= ENERGY_PER_TICK;
            progress++;
            if (progress >= PROCESS_DURATION) {
                finishTempering(input);
                progress = 0;
            }
        }
        // else: paused
    }

    private void finishTempering(ItemStack input) {
        ItemStack result = input.copy();
        CompoundTag tag = getTemperData(result);
        tag.putInt(TAG_STATE, STATE_HOT);
        tag.putLong(TAG_DEADLINE, level.getGameTime() + 100);
        setTemperData(result, tag);

        inventory.setStackInSlot(0, ItemStack.EMPTY);
        inventory.setStackInSlot(1, result);
    }

    /** Melts a hot item that stayed in the output slot past its deadline. */
    private void checkOutputMelt() {
        ItemStack output = inventory.getStackInSlot(1);
        if (!isHot(output)) {
            return;
        }
        long deadline = getTemperData(output).getLong(TAG_DEADLINE);
        if (level.getGameTime() > deadline) {
            inventory.setStackInSlot(1, ItemStack.EMPTY);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5,
                        25, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    // ------------------------------------------------------------------ mana

    @Override
    public float insertMana(float amount, boolean simulate) {
        if (amount <= 0) {
            return 0;
        }
        // Mana is not stored: only the flow per second is tracked
        if (!simulate) {
            manaReceivedThisSecond += amount;
        }
        return amount;
    }

    @Override
    public boolean canAcceptMana() {
        return true;
    }

    // ------------------------------------------------------------------ item checks

    public static boolean isValidInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        boolean isTool = item instanceof SwordItem || item instanceof DiggerItem || item instanceof HoeItem;
        boolean isArmor = item instanceof ArmorItem;
        if (!isTool && !isArmor) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        String name = id.toString().toLowerCase(Locale.ROOT);
        return name.contains("iron") || name.contains("steel");
    }

    private static CompoundTag getTemperData(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    private static void setTemperData(ItemStack stack, CompoundTag tag) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static boolean isHot(ItemStack stack) {
        return !stack.isEmpty() && getTemperData(stack).getInt(TAG_STATE) == STATE_HOT;
    }

    public static boolean isTempered(ItemStack stack) {
        return !stack.isEmpty() && getTemperData(stack).getInt(TAG_STATE) == STATE_TEMPERED;
    }

    // ------------------------------------------------------------------ getters

    public int getEnergy() {
        return energy;
    }

    public void addEnergy(int amount) {
        this.energy = Math.min(MAX_ENERGY, this.energy + Math.max(0, amount));
        setChanged();
    }

    public int getProgress() {
        return progress;
    }

    public float getManaRate() {
        return manaRate;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    /** Energy capability (receive only). */
    public IEnergyStorage getEnergyStorage(@Nullable net.minecraft.core.Direction side) {
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                int added = Math.min(maxReceive, MAX_ENERGY - energy);
                if (!simulate) {
                    energy += added;
                    setChanged();
                }
                return added;
            }

            @Override
            public int extractEnergy(int maxExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return energy;
            }

            @Override
            public int getMaxEnergyStored() {
                return MAX_ENERGY;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    // ------------------------------------------------------------------ sync & NBT

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // Full NBT so the client block entity (used by the GUI) is in sync;
        // the default implementation returns an empty tag.
        return saveWithoutMetadata(registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("energy", energy);
        tag.putFloat("manaRate", manaRate);
        tag.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        energy = tag.getInt("energy");
        manaRate = tag.getFloat("manaRate");
        progress = tag.getInt("progress");
    }
}