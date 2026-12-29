package com.OTCHIM.otchim_science.tile;

import com.OTCHIM.otchim_science.ModBlockEntities;
import com.OTCHIM.otchim_science.config.InfuserConfig;
import com.OTCHIM.otchim_science.config.InfuserRecipe;
import com.OTCHIM.otchim_science.items.ItemChaosium;
import com.OTCHIM.otchim_science.mana.IManaBatteryItem;
import com.OTCHIM.otchim_science.mana.ManaManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Port of 1.12.2 {@code TileManaInfuser}: infuses items using ambient biome
 * mana while generating heat, cooled by adjacent {@link TileCooler}s.
 * At 100M heat the device melts down (explosion + fire).
 */
public class TileManaInfuser extends BlockEntity {

    public float manaFlow = 10.0f;
    public float fluxPerIngot = 100.0f;
    public int ambientMana = 50;
    public double heat = 0;
    public float timer = 0;

    private static final double MELTDOWN_THRESHOLD = 100_000_000.0;

    private final ItemStackHandler inventory = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler topAndSidesHandler = new RangedWrapper(inventory, 0, 1) {
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    };

    private final IItemHandler bottomHandler = new RangedWrapper(inventory, 1, 2) {
        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }
    };

    public TileManaInfuser(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MANA_INFUSER.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    /** Side-aware item handler (top/sides = input, bottom = output). */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        return side == Direction.DOWN ? bottomHandler : topAndSidesHandler;
    }

    /** Called every tick by the block entity ticker. */
    public void tick() {
        if (level == null) {
            return;
        }

        // ================= CLIENT: fire particles =================
        if (level.isClientSide) {
            if (this.heat > 50_000_000.0) {
                RandomSource rand = level.getRandom();
                double x = worldPosition.getX() + 0.5 + (rand.nextDouble() - 0.5) * 0.6;
                double y = worldPosition.getY() + 1.1 + rand.nextDouble() * 0.2;
                double z = worldPosition.getZ() + 0.5 + (rand.nextDouble() - 0.5) * 0.6;
                level.addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, 0.0, 0.0, 0.0);
                level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
            }
            return;
        }

        // ================= SERVER: meltdown =================
        if (this.heat >= MELTDOWN_THRESHOLD) {
            meltdown();
            return;
        }

        // ================= SERVER: ambient mana + thermodynamics =================
        if (level.getGameTime() % 20 == 0) {
            this.ambientMana = (int) ManaManager.getEffectiveManaAtPosition(level, worldPosition);
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }

        ItemStack inputStack = inventory.getStackInSlot(0);
        ItemStack outputStack = inventory.getStackInSlot(1);
        boolean isCrafting = !inputStack.isEmpty() && manaFlow > 0;

        // 1. Heating
        if (isCrafting) {
            double heatPerTick = (manaFlow * 1_000_000.0 / 20.0) * (1.0 - (ambientMana / (ambientMana + 100.0)));
            this.heat += heatPerTick;
        }

        // 2. Cooling
        double coolingPerTick = 0;
        if (!isCrafting) {
            coolingPerTick += 500_000.0;
        }
        for (Direction facing : Direction.values()) {
            BlockEntity te = level.getBlockEntity(worldPosition.relative(facing));
            if (te instanceof TileCooler cooler) {
                coolingPerTick += cooler.getCoolingPerInfuser() / 20.0;
            }
        }
        if (coolingPerTick > 0) {
            this.heat = Math.max(0, this.heat - coolingPerTick);
        }

        // ================= CRAFTING / BATTERY CHARGING =================
        if (isCrafting) {
            if (this.timer <= 0) {
                this.timer = fluxPerIngot / manaFlow;
            }
            // 20 ticks per second -> 0.05 per tick
            this.timer -= 0.05f;

            if (this.timer <= 0) {
                if (inputStack.getItem() instanceof IManaBatteryItem battery) {
                    chargeBattery(battery, inputStack);
                } else if (inputStack.getItem() instanceof ItemChaosium) {
                    chargeChaosium(inputStack);
                } else {
                    processRecipe(inputStack, outputStack);
                }
                this.timer = this.fluxPerIngot / this.manaFlow;
            }
        } else {
            this.timer = 0;
        }
    }

    private void chargeBattery(IManaBatteryItem battery, ItemStack inputStack) {
        int currentFlux = battery.getCurrentFlux(inputStack);
        int maxFlux = battery.getCapacity(inputStack);
        if (currentFlux < maxFlux) {
            int chargeAmount = (int) this.fluxPerIngot;
            battery.setCurrentFlux(inputStack, Math.min(maxFlux, currentFlux + chargeAmount));
            inventory.setStackInSlot(0, inputStack);
        }
    }

    private void chargeChaosium(ItemStack inputStack) {
        int sat = ItemChaosium.getSaturation(inputStack);
        int add = (int) this.fluxPerIngot;
        sat += add;
        if (sat >= 10000) {
            inventory.setStackInSlot(0, ItemStack.EMPTY);
            if (level instanceof ServerLevel serverLevel) {
                com.OTCHIM.otchim_science.api.TimeFreezeAPI.triggerChaosiumShatter(serverLevel, worldPosition);
            }
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    2.0F, Level.ExplosionInteraction.BLOCK);
        } else {
            ItemChaosium.setSaturation(inputStack, sat);
            inventory.setStackInSlot(0, inputStack);
        }
    }

    private void processRecipe(ItemStack inputStack, ItemStack outputStack) {
        ItemStack result = ItemStack.EMPTY;
        InfuserRecipe matchedRecipe = null;

        List<InfuserRecipe> recipes = InfuserConfig.RECIPES;
        for (int i = 0; i < recipes.size(); i++) {
            InfuserRecipe recipe = recipes.get(i);
            if (recipe.matchesInput(inputStack)) {
                matchedRecipe = recipe;
                break;
            }
        }

        if (matchedRecipe != null) {
            if (this.fluxPerIngot < matchedRecipe.requiredFlux) {
                result = inputStack.copy();
            } else if (this.fluxPerIngot > matchedRecipe.requiredFlux) {
                // 1.12.2: over-infused -> hbm dust (only when HBM is installed)
                result = hbmDust();
            } else {
                result = matchedRecipe.output.copy();
            }
        } else {
            result = inputStack.copy();
        }

        result.setCount(1);
        boolean canOutput = outputStack.isEmpty() || (ItemStack.isSameItemSameComponents(outputStack, result)
                && outputStack.getCount() < outputStack.getMaxStackSize());

        if (canOutput) {
            if (outputStack.isEmpty()) {
                inventory.setStackInSlot(1, result);
            } else {
                outputStack.grow(1);
            }
            inputStack.shrink(1);
            if (inputStack.isEmpty()) {
                inventory.setStackInSlot(0, ItemStack.EMPTY);
            }
        }
    }

    private static ItemStack hbmDust() {
        if (!net.neoforged.fml.ModList.get().isLoaded("hbm")) {
            return ItemStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse("hbm:dust");
        if (id == null) {
            return ItemStack.EMPTY;
        }
        return BuiltInRegistries.ITEM.getOptional(id)
                .map(item -> new ItemStack(item, 1))
                .orElse(ItemStack.EMPTY);
    }

    private void meltdown() {
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (!stack.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }

        level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                2.0F, Level.ExplosionInteraction.BLOCK);

        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                new net.minecraft.world.phys.AABB(worldPosition).inflate(5.0));
        for (LivingEntity entity : nearby) {
            entity.igniteForSeconds(10.0F);
        }

        RandomSource rand = level.getRandom();
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos firePos = worldPosition.offset(x, y, z);
                    if (level.getBlockState(firePos).canBeReplaced() && rand.nextFloat() < 0.3f) {
                        level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
                    }
                }
            }
        }
        this.heat = 0;
        setChanged();
    }

    /** Whether the infuser is crafting right now (used by coolers). */
    public boolean isCrafting() {
        return !inventory.getStackInSlot(0).isEmpty() && manaFlow > 0;
    }

    // ------------------------------------------------------------------ sync

    // Full state is synced through the default getUpdateTag() (saveAdditional),
    // so heat/ambient mana/inventory stay consistent on the client.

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

    // ------------------------------------------------------------------ NBT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("manaFlow", manaFlow);
        tag.putFloat("fluxPerIngot", fluxPerIngot);
        tag.putInt("ambientMana", ambientMana);
        tag.putDouble("heat", heat);
        tag.putFloat("timer", timer);
        tag.put("inventory", inventory.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        manaFlow = tag.getFloat("manaFlow");
        fluxPerIngot = tag.getFloat("fluxPerIngot");
        ambientMana = tag.getInt("ambientMana");
        heat = tag.getDouble("heat");
        timer = tag.getFloat("timer");
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
    }
}