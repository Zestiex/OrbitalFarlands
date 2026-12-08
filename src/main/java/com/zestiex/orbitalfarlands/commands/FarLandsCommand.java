package com.zestiex.orbitalfarlands.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.Axis;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Registers the {@code /farlands} operator command suite and {@code /fltp} teleport alias.
 */
public final class FarLandsCommand {
	private static final SuggestionProvider<CommandSourceStack> AXIS_SUGGESTIONS = (ctx, builder) ->
			SharedSuggestionProvider.suggest(
					Arrays.stream(Axis.values()).map(Axis::id),
					builder
			);

	private static final SuggestionProvider<CommandSourceStack> ZONE_SUGGESTIONS = (ctx, builder) -> {
		String rawAxis = StringArgumentType.getString(ctx, "axis");
		Axis axis = Axis.fromString(rawAxis);
		if (axis == null) {
			return builder.buildFuture();
		}
		return SharedSuggestionProvider.suggest(
				ZoneRegistry.getZonesForAxis(axis).stream().map(entry -> entry.zone().id()),
				builder
		);
	};

	private static SuggestionProvider<CommandSourceStack> zoneSuggestionsForAxis(Axis axis) {
		return (ctx, builder) -> SharedSuggestionProvider.suggest(
				ZoneRegistry.getZonesForAxis(axis).stream().map(entry -> entry.zone().id()),
				builder
		);
	}

	private FarLandsCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		registerCommands(dispatcher, Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
	}

	public static void registerCommands(
			CommandDispatcher<CommandSourceStack> dispatcher,
			Predicate<CommandSourceStack> permissionRequirement
	) {
		dispatcher.register(
				Commands.literal("farlands")
						.requires(permissionRequirement)
						.then(Commands.literal("info").executes(FarLandsCommand::executeInfo))
						.then(Commands.literal("list").executes(FarLandsCommand::executeList))
						.then(Commands.literal("reload").executes(FarLandsCommand::executeReload))
						.then(buildLocateCommand())
						.then(buildTeleportCommand("tp"))
						.then(Commands.literal("config")
								.executes(FarLandsCommand::executeConfigShow)
								.then(Commands.literal("reset").executes(FarLandsCommand::executeConfigReset))
								.then(Commands.literal("enabled")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "enabled", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.enabled = v))))
								.then(Commands.literal("start_distance")
										.then(Commands.argument("blocks", IntegerArgumentType.integer(16))
												.executes(ctx -> {
													int blocks = IntegerArgumentType.getInteger(ctx, "blocks");
													return applyConfigChange(ctx, "farLandsStartDistance=" + blocks,
															cfg -> cfg.farLandsStartDistance = blocks);
												})))
								.then(Commands.literal("zone_multiplier")
										.then(Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.01))
												.executes(ctx -> {
													double mult = DoubleArgumentType.getDouble(ctx, "multiplier");
													return applyConfigChange(ctx, "zoneLengthMultiplier=" + mult,
															cfg -> cfg.zoneLengthMultiplier = mult);
												})))
								.then(Commands.literal("fireworks_block")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "disableFireworksInDeepZones", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.disableFireworksInDeepZones = v))))
								.then(Commands.literal("fast_ravagers")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "enableFastRavagers", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.enableFastRavagers = v))))
								.then(Commands.literal("tiny_armadillos")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "enableTinyArmadillos", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.enableTinyArmadillos = v))))
								.then(Commands.literal("pitch_black_darkness")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "enablePitchBlackDarkness", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.enablePitchBlackDarkness = v))))
								.then(Commands.literal("suppress_structures")
										.then(Commands.argument("value", BoolArgumentType.bool())
												.executes(ctx -> updateFlag(ctx, "suppressVanillaStructures", BoolArgumentType.getBool(ctx, "value"),
														(cfg, v) -> cfg.suppressVanillaStructures = v)))))
		);

		dispatcher.register(buildTeleportCommand("fltp").requires(permissionRequirement));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildLocateCommand() {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("locate");

		for (String zoneId : ZoneRegistry.allKnownZoneIds()) {
			root.then(
					Commands.literal(zoneId)
							.executes(ctx -> executeLocateByZone(ctx, zoneId, null))
							.then(Commands.argument("axis", StringArgumentType.word())
									.suggests(AXIS_SUGGESTIONS)
									.executes(ctx -> executeLocateByZone(ctx, zoneId, StringArgumentType.getString(ctx, "axis"))))
			);
		}

		for (Axis axis : Axis.values()) {
			root.then(
					Commands.literal(axis.id())
							.then(Commands.argument("zone_id", StringArgumentType.word())
									.suggests(zoneSuggestionsForAxis(axis))
									.executes(ctx -> executeLocateOnAxis(ctx, axis, StringArgumentType.getString(ctx, "zone_id"))))
			);
		}

		root.then(
				Commands.argument("axis", StringArgumentType.word())
						.then(Commands.argument("zone_id", StringArgumentType.word())
								.suggests(ZONE_SUGGESTIONS)
								.executes(FarLandsCommand::executeLocate))
		);
		return root;
	}

	private static LiteralArgumentBuilder<CommandSourceStack> buildTeleportCommand(String literalName) {
		LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(literalName)
				.then(Commands.literal("next").executes(ctx -> executeTeleportRelative(ctx, 1)))
				.then(Commands.literal("prev").executes(ctx -> executeTeleportRelative(ctx, -1)));

		for (String zoneId : ZoneRegistry.allKnownZoneIds()) {
			root.then(
					Commands.literal(zoneId)
							.executes(ctx -> executeTeleportByZone(ctx, zoneId, null))
							.then(Commands.argument("axis", StringArgumentType.word())
									.suggests(AXIS_SUGGESTIONS)
									.executes(ctx -> executeTeleportByZone(ctx, zoneId, StringArgumentType.getString(ctx, "axis"))))
			);
		}

		for (Axis axis : Axis.values()) {
			root.then(
					Commands.literal(axis.id())
							.then(Commands.argument("zone_id", StringArgumentType.word())
									.suggests(zoneSuggestionsForAxis(axis))
									.executes(ctx -> executeTeleportOnAxis(ctx, axis, StringArgumentType.getString(ctx, "zone_id"))))
			);
		}

		root.then(
				Commands.argument("axis", StringArgumentType.word())
						.then(Commands.argument("zone_id", StringArgumentType.word())
								.suggests(ZONE_SUGGESTIONS)
								.executes(FarLandsCommand::executeTeleport))
		);
		return root;
	}

	@FunctionalInterface
	private interface BooleanConfigSetter {
		void set(FarLandsConfig cfg, boolean value);
	}

	private static int updateFlag(
			CommandContext<CommandSourceStack> ctx,
			String key,
			boolean value,
			BooleanConfigSetter setter
	) {
		return applyConfigChange(ctx, key + "=" + value, cfg -> setter.set(cfg, value));
	}

	private static int applyConfigChange(
			CommandContext<CommandSourceStack> ctx,
			String summary,
			Consumer<FarLandsConfig> mutator
	) {
		ConfigManager.updateAndSave(mutator);
		ctx.getSource().sendSuccess(
				() -> Component.literal("Updated OrbitalFarlands config: " + summary).withStyle(ChatFormatting.GREEN),
				true
		);
		return 1;
	}

	private static int executeInfo(CommandContext<CommandSourceStack> ctx) {
		CommandSourceStack source = ctx.getSource();
		BlockPos pos = BlockPos.containing(source.getPosition());
		ZoneRegistry.ZoneLookup lookup = ZoneRegistry.lookup(pos.getX(), pos.getZ());
		if (lookup == null) {
			int dist = ConfigManager.get().farLandsStartDistance;
			source.sendSuccess(
					() -> Component.literal("Location: Normal Overworld (Far Lands begin at ±" + dist + ")")
							.withStyle(ChatFormatting.YELLOW),
					false
			);
			return 1;
		}
		String fwStatus = lookup.zone().allowsFireworks() ? "Allowed" : "BLOCKED";
		ChatFormatting fwColor = lookup.zone().allowsFireworks() ? ChatFormatting.GREEN : ChatFormatting.RED;
		source.sendSuccess(
				() -> Component.literal("Axis: ").withStyle(ChatFormatting.GRAY)
						.append(Component.literal(lookup.axis().displayLabel()).withStyle(ChatFormatting.AQUA))
						.append(Component.literal(" | Zone: ").withStyle(ChatFormatting.GRAY))
						.append(Component.literal(lookup.zone().displayName() + " (" + lookup.zone().id() + ")").withStyle(ChatFormatting.GOLD))
						.append(Component.literal(" | Depth: ").withStyle(ChatFormatting.GRAY))
						.append(Component.literal(lookup.depth() + " (local " + lookup.localDepth() + ")").withStyle(ChatFormatting.WHITE))
						.append(Component.literal(" | Fireworks: ").withStyle(ChatFormatting.GRAY))
						.append(Component.literal(fwStatus).withStyle(fwColor)),
				false
		);
		return 1;
	}

	private static int executeList(CommandContext<CommandSourceStack> ctx) {
		CommandSourceStack source = ctx.getSource();
		FarLandsConfig cfg = ConfigManager.get();
		source.sendSuccess(
				() -> Component.literal("OrbitalFarlands Zones (start=" + cfg.farLandsStartDistance
						+ ", mult=" + cfg.zoneLengthMultiplier + "):").withStyle(ChatFormatting.GOLD),
				false
		);
		for (Axis axis : Axis.values()) {
			List<ZoneRegistry.ZoneEntry> entries = ZoneRegistry.getZonesForAxis(axis);
			StringBuilder sb = new StringBuilder();
			sb.append(axis.displayLabel()).append(" (").append(axis.id()).append("): ");
			for (int i = 0; i < entries.size(); i++) {
				ZoneRegistry.ZoneEntry entry = entries.get(i);
				if (i > 0) {
					sb.append(", ");
				}
				String end = entry.endDepth() == Integer.MAX_VALUE ? "+" : (".." + entry.endDepth());
				sb.append(entry.zone().id()).append("[").append(entry.startDepth()).append(end).append("]");
			}
			String line = sb.toString();
			source.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
		}
		return 1;
	}

	private static int executeReload(CommandContext<CommandSourceStack> ctx) {
		FarLandsConfig cfg = ConfigManager.reload();
		ctx.getSource().sendSuccess(
				() -> Component.literal("Reloaded OrbitalFarlands config (enabled=" + cfg.enabled
						+ ", start=" + cfg.farLandsStartDistance
						+ ", zoneLengthMultiplier=" + cfg.zoneLengthMultiplier + ")").withStyle(ChatFormatting.GREEN),
				true
		);
		return 1;
	}

	private static int executeConfigShow(CommandContext<CommandSourceStack> ctx) {
		FarLandsConfig cfg = ConfigManager.get();
		ctx.getSource().sendSuccess(
				() -> Component.literal("OrbitalFarlands Config (" + ConfigManager.getConfigPath().getFileName() + "): "
						+ "enabled=" + cfg.enabled
						+ ", startDistance=" + cfg.farLandsStartDistance
						+ ", zoneLengthMultiplier=" + cfg.zoneLengthMultiplier
						+ ", suppressVanillaStructures=" + cfg.suppressVanillaStructures
						+ ", disableFireworksInDeepZones=" + cfg.disableFireworksInDeepZones
						+ ", enableFastRavagers=" + cfg.enableFastRavagers
						+ ", enableTinyArmadillos=" + cfg.enableTinyArmadillos
						+ ", enablePitchBlackDarkness=" + cfg.enablePitchBlackDarkness
						+ ", axes=" + cfg.axisAssignments).withStyle(ChatFormatting.AQUA),
				false
		);
		return 1;
	}

	private static int executeConfigReset(CommandContext<CommandSourceStack> ctx) {
		FarLandsConfig cfg = ConfigManager.reset();
		ctx.getSource().sendSuccess(
				() -> Component.literal("Reset OrbitalFarlands config to defaults (start=" + cfg.farLandsStartDistance
						+ ", zoneLengthMultiplier=" + cfg.zoneLengthMultiplier + ")").withStyle(ChatFormatting.YELLOW),
				true
		);
		return 1;
	}

	private static int executeLocate(CommandContext<CommandSourceStack> ctx) {
		CommandSourceStack source = ctx.getSource();
		String rawAxis = StringArgumentType.getString(ctx, "axis");
		String zoneId = StringArgumentType.getString(ctx, "zone_id");
		Axis axis = Axis.fromString(rawAxis);
		if (axis == null) {
			source.sendFailure(Component.literal("Unknown axis: " + rawAxis + " (use pos_x, neg_x, pos_z, neg_z)"));
			return 0;
		}
		return executeLocateOnAxis(ctx, axis, zoneId);
	}

	private static int executeLocateOnAxis(CommandContext<CommandSourceStack> ctx, Axis axis, String zoneId) {
		CommandSourceStack source = ctx.getSource();
		ZoneRegistry.ZoneEntry entry = ZoneRegistry.findZone(axis, zoneId);
		if (entry == null) {
			source.sendFailure(Component.literal("Unknown zone '" + zoneId + "' on axis " + axis.id()));
			return 0;
		}
		return sendLocateInfo(source, axis, entry);
	}

	private static int executeLocateByZone(CommandContext<CommandSourceStack> ctx, String zoneId, String rawAxis) {
		CommandSourceStack source = ctx.getSource();
		if (rawAxis != null) {
			Axis axis = Axis.fromString(rawAxis);
			if (axis == null) {
				source.sendFailure(Component.literal("Unknown axis: " + rawAxis + " (use pos_x, neg_x, pos_z, neg_z)"));
				return 0;
			}
			return executeLocateOnAxis(ctx, axis, zoneId);
		}
		ZoneRegistry.AxisZone resolved = ZoneRegistry.findZoneAnyAxis(zoneId);
		if (resolved == null) {
			source.sendFailure(Component.literal("Variation '" + zoneId
					+ "' is not active on any configured axis (check enableTinyArmadillos or axisAssignments)."));
			return 0;
		}
		return sendLocateInfo(source, resolved.axis(), resolved.entry());
	}

	private static int sendLocateInfo(CommandSourceStack source, Axis axis, ZoneRegistry.ZoneEntry entry) {
		FarLandsConfig cfg = ConfigManager.get();
		BlockPos startPos = axis.toBlockPos(cfg.farLandsStartDistance, entry.startDepth(), 72);
		String range = entry.endDepth() == Integer.MAX_VALUE
				? (entry.startDepth() + "+")
				: (entry.startDepth() + ".." + entry.endDepth());
		String fw = entry.zone().allowsFireworks() ? "Allowed" : "BLOCKED";
		source.sendSuccess(
				() -> Component.literal(entry.zone().displayName() + " (" + entry.zone().id() + ") ["
						+ axis.displayLabel() + "] starts at Overworld (" + startPos.getX() + ", ~, " + startPos.getZ()
						+ ") | depth " + range + " | Fireworks: " + fw).withStyle(ChatFormatting.GOLD),
				false
		);
		return 1;
	}

	public static int computeTeleportOffset(ZoneRegistry.ZoneEntry entry) {
		String id = entry.zone().id();
		int desired = switch (id) {
			case "pure_void_end" -> 0;
			case "giant_mushroom_flower" -> 200;
			case "pitch_black_forest" -> Math.max(40, entry.length() / 6) + 16;
			default -> 8;
		};
		if (entry.endDepth() == Integer.MAX_VALUE) {
			return desired;
		}
		return Math.max(0, Math.min(desired, entry.length() - 1));
	}

	private static int executeTeleport(CommandContext<CommandSourceStack> ctx) {
		CommandSourceStack source = ctx.getSource();
		String rawAxis = StringArgumentType.getString(ctx, "axis");
		String zoneId = StringArgumentType.getString(ctx, "zone_id");
		Axis axis = Axis.fromString(rawAxis);
		if (axis == null) {
			source.sendFailure(Component.literal("Unknown axis: " + rawAxis + " (use pos_x, neg_x, pos_z, neg_z)"));
			return 0;
		}
		return executeTeleportOnAxis(ctx, axis, zoneId);
	}

	private static int executeTeleportOnAxis(CommandContext<CommandSourceStack> ctx, Axis axis, String zoneId) {
		CommandSourceStack source = ctx.getSource();
		if (!ConfigManager.get().enabled) {
			source.sendFailure(Component.literal("OrbitalFarlands is currently disabled in config. Enable it with /farlands config enabled true."));
			return 0;
		}
		ZoneRegistry.ZoneEntry entry = ZoneRegistry.findZone(axis, zoneId);
		if (entry == null) {
			source.sendFailure(Component.literal("Unknown zone '" + zoneId + "' on axis " + axis.id()));
			return 0;
		}
		return teleportToZone(source, axis, entry);
	}

	private static int executeTeleportByZone(CommandContext<CommandSourceStack> ctx, String zoneId, String rawAxis) {
		CommandSourceStack source = ctx.getSource();
		if (!ConfigManager.get().enabled) {
			source.sendFailure(Component.literal("OrbitalFarlands is currently disabled in config. Enable it with /farlands config enabled true."));
			return 0;
		}
		if (rawAxis != null) {
			Axis axis = Axis.fromString(rawAxis);
			if (axis == null) {
				source.sendFailure(Component.literal("Unknown axis: " + rawAxis + " (use pos_x, neg_x, pos_z, neg_z)"));
				return 0;
			}
			return executeTeleportOnAxis(ctx, axis, zoneId);
		}
		ZoneRegistry.AxisZone resolved = ZoneRegistry.findZoneAnyAxis(zoneId);
		if (resolved == null) {
			source.sendFailure(Component.literal("Variation '" + zoneId
					+ "' is not active on any configured axis (check enableTinyArmadillos or axisAssignments)."));
			return 0;
		}
		return teleportToZone(source, resolved.axis(), resolved.entry());
	}

	private static int executeTeleportRelative(CommandContext<CommandSourceStack> ctx, int step) {
		CommandSourceStack source = ctx.getSource();
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			source.sendFailure(Component.literal("Only players can use Far Lands teleport commands."));
			return 0;
		}
		if (!ConfigManager.get().enabled) {
			source.sendFailure(Component.literal("OrbitalFarlands is currently disabled in config. Enable it with /farlands config enabled true."));
			return 0;
		}
		ZoneRegistry.AxisZone target = ZoneRegistry.getAdjacentZone(player.getBlockX(), player.getBlockZ(), step);
		if (target == null) {
			source.sendFailure(Component.literal("No active Far Lands variations are configured."));
			return 0;
		}
		return teleportToZone(source, target.axis(), target.entry());
	}

	private static int teleportToZone(CommandSourceStack source, Axis axis, ZoneRegistry.ZoneEntry entry) {
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			source.sendFailure(Component.literal("Only players can use Far Lands teleport commands."));
			return 0;
		}
		FarLandsConfig cfg = ConfigManager.get();
		if (!cfg.enabled) {
			source.sendFailure(Component.literal("OrbitalFarlands is currently disabled in config. Enable it with /farlands config enabled true."));
			return 0;
		}

		ServerLevel overworld = source.getServer().getLevel(Level.OVERWORLD);
		if (overworld == null) {
			source.sendFailure(Component.literal("Overworld dimension is not available."));
			return 0;
		}

		int offsetIntoZone = computeTeleportOffset(entry);
		BlockPos targetXZ = axis.toBlockPos(cfg.farLandsStartDistance, entry.startDepth() + offsetIntoZone, 72);

		// Force chunk load to find a safe landing height or build a safety stone platform
		overworld.getChunk(targetXZ.getX() >> 4, targetXZ.getZ() >> 4);
		int surfaceY = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, targetXZ.getX(), targetXZ.getZ());

		double safeY;
		BlockPos support = new BlockPos(targetXZ.getX(), surfaceY - 1, targetXZ.getZ());
		BlockState belowState = overworld.getBlockState(support);
		if (surfaceY <= overworld.getMinY() + 1 || !belowState.getFluidState().isEmpty() || belowState.isAir()) {
			int platformY = 72;
			BlockState stone = Blocks.STONE.defaultBlockState();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					overworld.setBlockAndUpdate(new BlockPos(targetXZ.getX() + dx, platformY, targetXZ.getZ() + dz), stone);
					overworld.setBlockAndUpdate(new BlockPos(targetXZ.getX() + dx, platformY + 1, targetXZ.getZ() + dz), Blocks.AIR.defaultBlockState());
					overworld.setBlockAndUpdate(new BlockPos(targetXZ.getX() + dx, platformY + 2, targetXZ.getZ() + dz), Blocks.AIR.defaultBlockState());
				}
			}
			safeY = platformY + 1.0;
		} else {
			safeY = Math.max(overworld.getMinY() + 2, surfaceY);
		}

		player.teleportTo(
				overworld,
				targetXZ.getX() + 0.5,
				safeY,
				targetXZ.getZ() + 0.5,
				Set.of(),
				player.getYRot(),
				player.getXRot(),
				false
		);

		source.sendSuccess(
				() -> Component.literal("Teleported to " + entry.zone().displayName()
						+ " (" + entry.zone().id() + ") [" + axis.displayLabel() + "] at ("
						+ targetXZ.getX() + ", " + (int) safeY + ", " + targetXZ.getZ() + ")")
						.withStyle(ChatFormatting.GREEN),
				true
		);
		return 1;
	}
}
