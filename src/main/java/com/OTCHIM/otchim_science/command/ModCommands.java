package com.OTCHIM.otchim_science.command;

import com.OTCHIM.otchim_science.ModBlocks;
import com.OTCHIM.otchim_science.OtchimScience;
import com.OTCHIM.otchim_science.network.PacketSyncUnknownItems;
import com.OTCHIM.otchim_science.tile.TileManaTemperer;
import com.OTCHIM.otchim_science.util.ScreenShakeHelper;
import com.OTCHIM.otchim_science.util.UnknownItemsSavedData;
import com.OTCHIM.otchim_science.world.BiomeSourceOtchim;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Brigadier ports of the 1.12.2 commands:
 * <ul>
 *   <li>{@code /otevents shake <targets> <power 1..20> [seconds]} - screen shake;</li>
 *   <li>{@code /otevents shakestop <targets>} - stop screen shake;</li>
 *   <li>{@code /otevents temarmor [player]} - give a full set of tempered iron armor;</li>
 *   <li>{@code /otevents findore} - nearest mana ore in loaded chunks;</li>
 *   <li>{@code /otevents timefreeze <radius> <speed> <tick>} - NEW (2.3.0): chaosium shatter
 *       (timebox + delayed Time Freeze) around the caller, excluding the caller;</li>
 *   <li>{@code /unknown hide|reveal [item] | sync | list} - hidden ("unknown") item types;</li>
 *   <li>{@code /otchim islands [radius]} - NEW (user request 2026-12-20): list island
 *       coordinates of the archipelago biome source around the caller for the current seed.</li>
 * </ul>
 *
 * <p>Old {@code CommandEvents}/{@code CommandUnknown}/{@code CommandTemArmor} are merged
 * here; selectors are resolved by Brigadier's {@link EntityArgument} instead of the old
 * hand-written {@code @a/@p/@r/@s} parsing.</p>
 */
@EventBusSubscriber(modid = OtchimScience.MODID)
public final class ModCommands {

    private ModCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        registerEventsCommand(dispatcher);
        registerUnknownCommand(dispatcher);
        registerOtchimCommand(dispatcher);
    }

    // ==========================================
    // /otevents
    // ==========================================

    private static void registerEventsCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("otevents")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("shake")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("power", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 20))
                                        .executes(ctx -> shake(ctx, false))
                                        .then(Commands.argument("seconds", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 3600))
                                                .executes(ctx -> shake(ctx, true))))))
                .then(Commands.literal("shakestop")
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ModCommands::shakeStop)))
                .then(Commands.literal("temarmor")
                        .executes(ctx -> giveTemperedArmor(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> giveTemperedArmor(ctx.getSource(), EntityArgument.getPlayer(ctx, "target")))))
                .then(Commands.literal("findore")
                        .executes(ModCommands::findOre))
                .then(Commands.literal("journal")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.literal("list")
                                        .executes(ModCommands::journalList))
                                .then(Commands.literal("clear")
                                        .executes(ModCommands::journalClear))
                                .then(Commands.literal("unlock")
                                        .then(Commands.argument("entry", com.mojang.brigadier.arguments.StringArgumentType.string())
                                                .suggests(ModCommands::suggestJournalEntries)
                                                .executes(ctx -> journalChange(ctx, true))))
                                .then(Commands.literal("lock")
                                        .then(Commands.argument("entry", com.mojang.brigadier.arguments.StringArgumentType.string())
                                                .suggests(ModCommands::suggestJournalEntries)
                                                .executes(ctx -> journalChange(ctx, false))))
                                .then(Commands.literal("create")
                                        .then(Commands.argument("id", com.mojang.brigadier.arguments.StringArgumentType.string())
                                                .then(Commands.argument("title", com.mojang.brigadier.arguments.StringArgumentType.string())
                                                        .then(Commands.argument("body", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                                                .executes(ModCommands::journalCreate)))))))
                .then(Commands.literal("timefreeze")
                        .then(Commands.argument("radius", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0.5, 256.0))
                                .then(Commands.argument("speed", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(0.01, 100.0))
                                        .then(Commands.argument("tick", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 72000))
                                                .executes(ModCommands::timeFreeze))))));
    }

    private static int shake(CommandContext<CommandSourceStack> ctx, boolean timed) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        int power = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "power");
        int seconds = timed ? com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "seconds") : 0;

        if (targets.isEmpty()) {
            ctx.getSource().sendFailure(Component.literal("§c[OtEvents] Игроки не найдены."));
            return 0;
        }

        for (ServerPlayer player : targets) {
            if (timed) {
                ScreenShakeHelper.shakeFor(player, power, seconds);
            } else {
                ScreenShakeHelper.startShake(player, power);
            }
        }

        ctx.getSource().sendSuccess(() -> Component.literal("§a[Otchim Events] Тряска уровня §e" + power
                + (timed ? ("§a на §e" + seconds + "с") : "§a (бесконечно)")
                + " §aприменена к §e" + targets.size() + "§a игроку(ам)."), true);
        return targets.size();
    }

    private static int shakeStop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(ctx, "targets");
        for (ServerPlayer player : targets) {
            ScreenShakeHelper.stopShake(player, 1);
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§a[Otchim Events] Тряска остановлена у §e" + targets.size() + "§a игрок(ов)."), true);
        return targets.size();
    }

    private static int giveTemperedArmor(CommandSourceStack source, ServerPlayer player) {
        giveItem(player, createTempered(new ItemStack(Items.IRON_HELMET)));
        giveItem(player, createTempered(new ItemStack(Items.IRON_CHESTPLATE)));
        giveItem(player, createTempered(new ItemStack(Items.IRON_LEGGINGS)));
        giveItem(player, createTempered(new ItemStack(Items.IRON_BOOTS)));

        source.sendSuccess(() -> Component.literal(
                "Выдан полный сет закалённой железной брони игроку " + player.getScoreboardName()), true);
        return 4;
    }

    /**
     * Tempered state: {@code ManaTemperState = 2} (TEMPERED) + unbreakable
     * (1.12.2: NBT {@code Unbreakable = true}).
     */
    private static ItemStack createTempered(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(TileManaTemperer.TAG_STATE, TileManaTemperer.STATE_TEMPERED);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        return stack;
    }

    private static void giveItem(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static int findOre(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        Vec3 pos = source.getPosition();
        BlockPos origin = BlockPos.containing(pos);

        int chunkRadius = Math.max(4, Math.min(32, source.getServer().getPlayerList().getViewDistance()));
        int originChunkX = origin.getX() >> 4;
        int originChunkZ = origin.getZ() >> 4;

        BlockPos nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        // Scan loaded chunks around the caller (mana ore generates at Y 1..16; scan up to 24)
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(originChunkX + dx, originChunkZ + dz);
                if (chunk == null) {
                    continue;
                }
                int baseX = chunk.getPos().getMinBlockX();
                int baseZ = chunk.getPos().getMinBlockZ();
                BlockPos.MutableBlockPos check = new BlockPos.MutableBlockPos();
                for (int y = 0; y <= 24; y++) {
                    for (int x = 0; x < 16; x++) {
                        for (int z = 0; z < 16; z++) {
                            check.set(baseX + x, y, baseZ + z);
                            if (chunk.getBlockState(check).is(ModBlocks.MANA_ORE.get())) {
                                double distSq = check.distSqr(origin);
                                if (distSq < nearestDistSq) {
                                    nearestDistSq = distSq;
                                    nearest = check.immutable();
                                }
                            }
                        }
                    }
                }
            }
        }

        if (nearest != null) {
            final BlockPos found = nearest;
            int dist = (int) Math.sqrt(nearestDistSq);
            source.sendSuccess(() -> Component.literal("§b[OtEvents] Ближайшая руда мана-кристалла: §e"
                    + found.getX() + ", " + found.getY() + ", " + found.getZ()
                    + " §7(дистанция: " + dist + " блоков)"), false);
            return 1;
        }
        source.sendFailure(Component.literal(
                "§c[OtEvents] Руда мана-кристалла не найдена в загруженных чанках. Попробуй загрузить больше территории."));
        return 0;
    }

    // ==========================================
    // /otevents timefreeze <radius> <speed> <tick>
    // ==========================================

    private static int timeFreeze(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        double radius = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "radius");
        double speed = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "speed");
        int ticks = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "tick");
        ServerLevel level = source.getLevel();
        net.minecraft.world.entity.Entity excluded = source.getEntity();

        boolean scheduled = com.OTCHIM.otchim_science.api.TimeFreezeAPI.triggerChaosiumShatter(
                level, source.getPosition(), radius, speed, ticks, excluded);

        if (!scheduled) {
            source.sendFailure(Component.literal("§c[OtEvents] Не удалось запустить разлом хаосия."));
            return 0;
        }
        String who = excluded != null ? excluded.getScoreboardName() : "все";
        source.sendSuccess(() -> Component.literal("§b[OtEvents] Разлом хаосия: timebox R=" + radius
                + ", скорость=" + speed + ", " + ticks + " тиков; заморозка всех в радиусе " + radius
                + " блоков (исключение: " + who + ")."), true);
        return 1;
    }

    // ==========================================
    // /otevents journal <player> list|clear|unlock|lock|create
    // ==========================================

    private static java.util.concurrent.CompletableFuture<Suggestions> suggestJournalEntries(
            CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        return SharedSuggestionProvider.suggest(
                com.OTCHIM.otchim_science.api.JournalAPI.getAllEntries().stream()
                        .map(entry -> entry.id().toString())
                        .filter(id -> id.toLowerCase(Locale.ROOT).contains(remaining)),
                builder);
    }

    private static int journalList(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        List<com.OTCHIM.otchim_science.api.JournalEntry> entries =
                com.OTCHIM.otchim_science.api.JournalAPI.getEntries(target);
        source.sendSuccess(() -> Component.literal("§b[OtEvents] Журнал игрока §e" + target.getScoreboardName()
                + "§b: записей " + entries.size()), false);
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§7- (журнал пуст)"), false);
        } else {
            for (com.OTCHIM.otchim_science.api.JournalEntry entry : entries) {
                source.sendSuccess(() -> Component.literal("§7- §f" + entry.id() + " §7— §e" + entry.title()), false);
            }
        }
        return entries.size();
    }

    private static int journalClear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        int count = com.OTCHIM.otchim_science.api.JournalAPI.getUnlockedEntryIds(target).size();
        com.OTCHIM.otchim_science.api.JournalAPI.clearEntries(target);
        source.sendSuccess(() -> Component.literal("§a[OtEvents] Журнал игрока §e" + target.getScoreboardName()
                + "§a очищен (удалено записей: " + count + ")."), true);
        return count;
    }

    private static int journalChange(CommandContext<CommandSourceStack> ctx, boolean unlock) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        String rawId = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "entry");
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || com.OTCHIM.otchim_science.api.JournalAPI.getEntry(id) == null) {
            source.sendFailure(Component.literal("§c[OtEvents] Запись не найдена: " + rawId));
            return 0;
        }
        boolean changed = unlock
                ? com.OTCHIM.otchim_science.api.JournalAPI.unlockEntry(target, id)
                : com.OTCHIM.otchim_science.api.JournalAPI.lockEntry(target, id);
        if (!changed) {
            source.sendSuccess(() -> Component.literal(unlock
                    ? "§e[OtEvents] Запись §f" + id + " §eуже есть в журнале игрока §e" + target.getScoreboardName() + "."
                    : "§e[OtEvents] Записи §f" + id + " §eнет в журнале игрока §e" + target.getScoreboardName() + "."), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(unlock
                ? "§a[OtEvents] Запись §f" + id + "§a добавлена в журнал игрока §e" + target.getScoreboardName() + "§a."
                : "§a[OtEvents] Запись §f" + id + "§a удалена из журнала игрока §e" + target.getScoreboardName() + "§a."), true);
        return 1;
    }

    private static int journalCreate(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        String rawId = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "id");
        String title = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "title");
        String body = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "body");
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null) {
            source.sendFailure(Component.literal("§c[OtEvents] Некорректный id записи: " + rawId));
            return 0;
        }
        com.OTCHIM.otchim_science.api.JournalAPI.registerEntry(id, title, body);
        com.OTCHIM.otchim_science.api.JournalAPI.unlockEntry(target, id);
        source.sendSuccess(() -> Component.literal("§a[OtEvents] Запись §f" + id + "§a («" + title
                + "») создана и добавлена в журнал игрока §e" + target.getScoreboardName() + "§a."), true);
        return 1;
    }

    // ==========================================
    // /unknown
    // ==========================================

    private static void registerUnknownCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("unknown")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("sync")
                        .executes(ctx -> unknownSync(ctx.getSource())))
                .then(Commands.literal("list")
                        .executes(ctx -> unknownList(ctx.getSource())))
                .then(Commands.literal("hide")
                        .executes(ctx -> unknownChange(ctx.getSource(), null, true))
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests(ModCommands::suggestItems)
                                .executes(ctx -> unknownChange(ctx.getSource(),
                                        ResourceLocationArgument.getId(ctx, "item"), true))))
                .then(Commands.literal("reveal")
                        .executes(ctx -> unknownChange(ctx.getSource(), null, false))
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests(ModCommands::suggestItems)
                                .executes(ctx -> unknownChange(ctx.getSource(),
                                        ResourceLocationArgument.getId(ctx, "item"), false)))));
    }

    private static int unknownSync(CommandSourceStack source) {
        UnknownItemsSavedData data = UnknownItemsSavedData.get(source.getServer());
        PacketSyncUnknownItems.sendToAll(data.getAll());
        source.sendSuccess(() -> Component.literal("§aСписок разослан всем клиентам (скрыто: "
                + data.getAll().size() + " шт)."), true);
        return 1;
    }

    private static int unknownList(CommandSourceStack source) {
        UnknownItemsSavedData data = UnknownItemsSavedData.get(source.getServer());
        source.sendSuccess(() -> Component.literal("§eСкрыто предметов: " + data.getAll().size()), false);
        for (String id : data.getAll()) {
            source.sendSuccess(() -> Component.literal("§7- " + id), false);
        }
        return data.getAll().size();
    }

    private static int unknownChange(CommandSourceStack source, ResourceLocation itemIdArg, boolean hide)
            throws CommandSyntaxException {
        UnknownItemsSavedData data = UnknownItemsSavedData.get(source.getServer());

        String itemId;
        if (itemIdArg != null) {
            Item item = BuiltInRegistries.ITEM.getOptional(itemIdArg).orElse(null);
            if (item == null || item == Items.AIR) {
                source.sendFailure(Component.literal("Предмет не найден: " + itemIdArg));
                return 0;
            }
            itemId = itemIdArg.toString();
        } else {
            ServerPlayer player = source.getPlayerOrException();
            ItemStack held = player.getMainHandItem();
            if (held.isEmpty()) {
                source.sendFailure(Component.literal("В руке нет предмета и не указан айди!"));
                return 0;
            }
            itemId = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        }

        boolean changed = hide ? data.hide(itemId) : data.reveal(itemId);

        // Always broadcast the full list, even if nothing changed: this forces
        // the clients to resync and fixes stale hidden lists.
        PacketSyncUnknownItems.sendToAll(data.getAll());

        if (!changed) {
            source.sendSuccess(() -> Component.literal("§eПредмет уже "
                    + (hide ? "скрыт" : "раскрыт") + " — список повторно разослан клиентам."), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(hide
                ? "§dПредмет §f" + itemId + " §dтеперь скрыт глобально."
                : "§aПредмет §f" + itemId + " §aраскрыт."), true);
        return 1;
    }

    private static CompletableFuture<Suggestions> suggestItems(CommandContext<CommandSourceStack> ctx,
                                                               SuggestionsBuilder builder) {
        String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
        return SharedSuggestionProvider.suggest(
                BuiltInRegistries.ITEM.keySet().stream()
                        .map(ResourceLocation::toString)
                        .filter(id -> id.toLowerCase(Locale.ROOT).contains(remaining)),
                builder);
    }

    // ==========================================
    // /otchim islands [radius]
    // ==========================================

    private static void registerOtchimCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("otchim")
                .then(Commands.literal("islands")
                        .executes(ctx -> listIslands(ctx, 1))
                        .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 6))
                                .executes(ctx -> listIslands(ctx,
                                        com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radius"))))));
    }

    /**
     * Lists island cells of {@link BiomeSourceOtchim} around the caller for the
     * current world seed. Each line: {@code [idx] biome [x, z] dist=N y=Y}.
     * Y is sampled with {@link ChunkGenerator#getBaseHeight} (no chunk loading).
     */
    private static int listIslands(CommandContext<CommandSourceStack> ctx, int cellRadius) {
        CommandSourceStack source = ctx.getSource();
        LevelStem overworldStem = source.getServer().registryAccess()
                .registryOrThrow(Registries.LEVEL_STEM)
                .get(LevelStem.OVERWORLD);
        if (overworldStem == null
                || !(overworldStem.generator().getBiomeSource() instanceof BiomeSourceOtchim biomeSource)) {
            source.sendFailure(Component.literal("§c[OTCHIM] Архипелаг-биом-сорс не найден в оверворлде."));
            return 0;
        }
        ServerLevel overworld = source.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            source.sendFailure(Component.literal("§c[OTCHIM] Оверворлд не загружен."));
            return 0;
        }

        Vec3 pos = source.getPosition();
        int blockX = (int) Math.floor(pos.x);
        int blockZ = (int) Math.floor(pos.z);
        List<BiomeSourceOtchim.Island> islands = biomeSource.findIslandsNear(blockX, blockZ, cellRadius);

        if (islands.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§7[OTCHIM] В радиусе " + cellRadius
                    + " ячеек островов не найдено."), false);
            return 0;
        }

        ChunkGenerator generator = overworld.getChunkSource().getGenerator();
        RandomState randomState = overworld.getChunkSource().randomState();

        source.sendSuccess(() -> Component.literal("§b[OTCHIM] Острова (радиус " + cellRadius
                + " ячеек, сид " + biomeSource.getSeed() + "):"), false);
        int idx = 0;
        for (BiomeSourceOtchim.Island island : islands) {
            idx++;
            final int lineNo = idx;
            int x = (int) Math.round(island.centerX());
            int z = (int) Math.round(island.centerZ());
            int y = generator.getBaseHeight(x, z, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, overworld, randomState);
            int dist = (int) Math.round(island.distance());
            source.sendSuccess(() -> Component.literal("§e[" + lineNo + "] §f" + island.biomeId()
                    + " §a[" + x + ", " + z + "] §7dist=" + dist + " §7y=" + y), false);
        }
        return islands.size();
    }
}
