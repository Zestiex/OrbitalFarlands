package com.zestiex.orbitalfarlands.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Safe, vanilla-block-only feature and structure placer for Far Lands chunks.
 *
 * <p>All block writes verify {@link WorldGenLevel#ensureCanWrite(BlockPos)} and pass
 * {@link Block#UPDATE_KNOWN_SHAPE} without neighbor updates to prevent cascading chunk loads
 * and preserve unstable anomalies like suspended gravel and void water.
 */
public final class CustomFeaturePlacer {
	private static final int SAFE_FLAGS = Block.UPDATE_KNOWN_SHAPE;

	private static final Block[] SMALL_FLOWERS = {
			Blocks.POPPY,
			Blocks.DANDELION,
			Blocks.ALLIUM,
			Blocks.AZURE_BLUET,
			Blocks.RED_TULIP,
			Blocks.CORNFLOWER,
			Blocks.LILY_OF_THE_VALLEY
	};

	private static final Block[] TALL_FLOWERS = {
			Blocks.SUNFLOWER,
			Blocks.ROSE_BUSH,
			Blocks.PEONY
	};

	private static final DyeColor[] RAINBOW_COLORS = {
			DyeColor.RED,
			DyeColor.ORANGE,
			DyeColor.YELLOW,
			DyeColor.LIME,
			DyeColor.CYAN,
			DyeColor.BLUE,
			DyeColor.PURPLE,
			DyeColor.MAGENTA
	};

	private CustomFeaturePlacer() {
	}

	public static void setBlockSafe(WorldGenLevel level, BlockPos pos, BlockState state) {
		if (pos.getY() < level.getMinY() || pos.getY() > level.getMaxY()) {
			return;
		}
		if (!level.ensureCanWrite(pos)) {
			return;
		}
		level.setBlock(pos, state, SAFE_FLAGS);
	}

	public static void setBlockIfAir(WorldGenLevel level, BlockPos pos, BlockState state) {
		if (pos.getY() < level.getMinY() || pos.getY() > level.getMaxY()) {
			return;
		}
		if (!level.ensureCanWrite(pos)) {
			return;
		}
		if (level.getBlockState(pos).isAir()) {
			level.setBlock(pos, state, SAFE_FLAGS);
		}
	}

	private static BlockState persistentLeaves(Block leafBlock) {
		BlockState base = leafBlock.defaultBlockState();
		if (base.hasProperty(BlockStateProperties.PERSISTENT)) {
			return base.setValue(BlockStateProperties.PERSISTENT, true);
		}
		return base;
	}

	public static void placeFlower(WorldGenLevel level, BlockPos pos, RandomSource random) {
		if (!level.ensureCanWrite(pos)) {
			return;
		}
		if (!level.getBlockState(pos).isAir()) {
			return;
		}
		if (random.nextFloat() < 0.22f && pos.getY() + 1 <= level.getMaxY()) {
			Block tall = TALL_FLOWERS[random.nextInt(TALL_FLOWERS.length)];
			BlockPos above = pos.above();
			if (level.ensureCanWrite(above) && level.getBlockState(above).isAir()) {
				BlockState lower = tall.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
				BlockState upper = tall.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
				setBlockSafe(level, pos, lower);
				setBlockSafe(level, above, upper);
				return;
			}
		}
		Block small = SMALL_FLOWERS[random.nextInt(SMALL_FLOWERS.length)];
		setBlockSafe(level, pos, small.defaultBlockState());
	}

	public static void placePinkPetals(WorldGenLevel level, BlockPos pos, RandomSource random) {
		if (!level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) {
			return;
		}
		BlockState petals = Blocks.PINK_PETALS.defaultBlockState();
		if (petals.hasProperty(BlockStateProperties.FLOWER_AMOUNT)) {
			petals = petals.setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + random.nextInt(4));
		}
		setBlockSafe(level, pos, petals);
	}

	public static void placeStandardTree(
			WorldGenLevel level,
			BlockPos base,
			BlockState log,
			BlockState leaves,
			int height,
			int canopyRadius
	) {
		BlockState leafState = leaves.hasProperty(BlockStateProperties.PERSISTENT)
				? leaves.setValue(BlockStateProperties.PERSISTENT, true)
				: leaves;

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, base.above(dy), log);
		}

		int topY = base.getY() + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? Math.max(1, canopyRadius - 1) : canopyRadius;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.abs(dx) == r && Math.abs(dz) == r && dy >= 0) {
						continue;
					}
					if (dx == 0 && dz == 0 && dy < 0) {
						continue;
					}
					setBlockIfAir(level, new BlockPos(base.getX() + dx, topY + dy, base.getZ() + dz), leafState);
				}
			}
		}
	}

	public static void placeOakTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		placeStandardTree(
				level,
				base,
				Blocks.OAK_LOG.defaultBlockState(),
				persistentLeaves(Blocks.OAK_LEAVES),
				4 + random.nextInt(3),
				2
		);
	}

	public static void placeCherryTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 5 + random.nextInt(3);
		BlockState log = Blocks.CHERRY_LOG.defaultBlockState();
		BlockState leaves = persistentLeaves(Blocks.CHERRY_LEAVES);

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, base.above(dy), log);
		}
		int branchDirX = random.nextBoolean() ? 1 : -1;
		int branchDirZ = random.nextBoolean() ? 1 : -1;
		setBlockSafe(level, base.offset(branchDirX, height - 2, 0), log);
		setBlockSafe(level, base.offset(0, height - 1, branchDirZ), log);

		BlockPos crownCenter = base.above(height);
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 2 : 3;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= r * r + 1) {
						setBlockIfAir(level, crownCenter.offset(dx, dy, dz), leaves);
					}
				}
			}
		}
	}

	public static void placeDarkOakTree(WorldGenLevel level, BlockPos base, RandomSource random, boolean darkWoolAccent) {
		int height = 6 + random.nextInt(4);
		BlockState log = Blocks.DARK_OAK_LOG.defaultBlockState();
		BlockState leaves = persistentLeaves(Blocks.DARK_OAK_LEAVES);
		BlockState wool = Blocks.WOOL.black().defaultBlockState();

		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				for (int dy = 0; dy < height; dy++) {
					setBlockSafe(level, base.offset(dx, dy, dz), log);
				}
			}
		}

		for (int dy = -1; dy <= 2; dy++) {
			int r = dy == 2 ? 2 : 3;
			for (int dx = -r; dx <= r + 1; dx++) {
				for (int dz = -r; dz <= r + 1; dz++) {
					if (dx * dx + dz * dz <= (r + 1) * (r + 1)) {
						BlockState canopy = (darkWoolAccent && dy == 2 && random.nextFloat() < 0.35f) ? wool : leaves;
						setBlockIfAir(level, base.offset(dx, height + dy, dz), canopy);
					}
				}
			}
		}
	}

	public static void placeTwistedWeirdTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 8 + random.nextInt(6);
		BlockState trunk = random.nextBoolean() ? Blocks.OAK_LOG.defaultBlockState() : Blocks.BIRCH_LOG.defaultBlockState();
		Block[] leafChoices = {
				Blocks.SPRUCE_LEAVES,
				Blocks.ACACIA_LEAVES,
				Blocks.AZALEA_LEAVES,
				Blocks.JUNGLE_LEAVES,
				Blocks.CHERRY_LEAVES
		};
		BlockState leaves = persistentLeaves(leafChoices[random.nextInt(leafChoices.length)]);

		int cx = base.getX();
		int cz = base.getZ();
		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, new BlockPos(cx, base.getY() + dy, cz), trunk);
			if (dy > 2 && dy % 3 == 0) {
				cx += random.nextInt(3) - 1;
				cz += random.nextInt(3) - 1;
			}
		}

		int topY = base.getY() + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.abs(dx) + Math.abs(dz) <= r + 1) {
						setBlockIfAir(level, new BlockPos(cx + dx, topY + dy, cz + dz), leaves);
					}
				}
			}
		}
	}

	public static void placeDiamondTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 6 + random.nextInt(3);
		BlockState trunk = random.nextBoolean() ? Blocks.OAK_LOG.defaultBlockState() : Blocks.BIRCH_LOG.defaultBlockState();
		BlockState diamondBlock = Blocks.DIAMOND_BLOCK.defaultBlockState();
		BlockState diamondOre = Blocks.DIAMOND_ORE.defaultBlockState();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, base.above(dy), trunk);
		}
		int topY = base.getY() + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.abs(dx) == r && Math.abs(dz) == r && dy >= 0) {
						continue;
					}
					BlockState canopy = random.nextFloat() < 0.35f ? diamondBlock : diamondOre;
					setBlockIfAir(level, new BlockPos(base.getX() + dx, topY + dy, base.getZ() + dz), canopy);
				}
			}
		}
	}

	public static void placeAndesiteRedTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 5 + random.nextInt(4);
		BlockState trunk = random.nextBoolean()
				? Blocks.ANDESITE.defaultBlockState()
				: Blocks.POLISHED_ANDESITE.defaultBlockState();
		BlockState canopy = random.nextBoolean()
				? Blocks.NETHER_WART_BLOCK.defaultBlockState()
				: Blocks.CONCRETE.red().defaultBlockState();
		placeStandardTree(level, base, trunk, canopy, height, 2);
	}

	public static void placeRainbowTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 8 + random.nextInt(5);
		DyeColor trunkColor = RAINBOW_COLORS[random.nextInt(RAINBOW_COLORS.length)];
		DyeColor canopyColor = RAINBOW_COLORS[random.nextInt(RAINBOW_COLORS.length)];
		BlockState trunk = Blocks.DYED_TERRACOTTA.pick(trunkColor).defaultBlockState();
		BlockState primaryLeaf = switch (random.nextInt(3)) {
			case 0 -> Blocks.WOOL.pick(canopyColor).defaultBlockState();
			case 1 -> Blocks.CONCRETE.pick(canopyColor).defaultBlockState();
			default -> Blocks.STAINED_GLASS.pick(canopyColor).defaultBlockState();
		};
		DyeColor accentColor = RAINBOW_COLORS[(random.nextInt(RAINBOW_COLORS.length))];
		BlockState accentLeaf = Blocks.STAINED_GLASS.pick(accentColor).defaultBlockState();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, base.above(dy), trunk);
			if (dy >= 4 && dy % 2 == 0) {
				Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
				setBlockSafe(level, base.above(dy).relative(dir), trunk);
			}
		}
		BlockPos top = base.above(height);
		for (int dy = -2; dy <= 2; dy++) {
			int r = Math.abs(dy) == 2 ? 1 : 3;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= r * r + 1) {
						BlockState state = random.nextFloat() < 0.25f ? accentLeaf : primaryLeaf;
						setBlockIfAir(level, top.offset(dx, dy, dz), state);
					}
				}
			}
		}
	}

	public static void placeNetherWoodTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		boolean warped = random.nextFloat() < 0.65f;
		BlockState stem = (warped ? Blocks.WARPED_STEM : Blocks.CRIMSON_STEM).defaultBlockState();
		BlockState wart = (warped ? Blocks.WARPED_WART_BLOCK : Blocks.NETHER_WART_BLOCK).defaultBlockState();
		placeStandardTree(level, base, stem, wart, 5 + random.nextInt(4), 2);
	}

	public static void placeGiantMushroom(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 15 + random.nextInt(21); // 15..35 blocks tall
		boolean red = random.nextBoolean();
		BlockState stem = Blocks.MUSHROOM_STEM.defaultBlockState();
		BlockState cap = (red ? Blocks.RED_MUSHROOM_BLOCK : Blocks.BROWN_MUSHROOM_BLOCK).defaultBlockState();

		for (int dy = 0; dy < height; dy++) {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					setBlockSafe(level, base.offset(dx, dy, dz), stem);
				}
			}
		}

		int capRadius = 4 + random.nextInt(3);
		BlockPos center = base.above(height);
		if (red) {
			for (int dy = -3; dy <= 2; dy++) {
				int r = dy >= 1 ? capRadius - 1 : capRadius;
				for (int dx = -r; dx <= r + 1; dx++) {
					for (int dz = -r; dz <= r + 1; dz++) {
						double dist = Math.hypot(dx - 0.5, dz - 0.5);
						boolean shell = dy >= 1 ? dist <= r + 0.3 : (dist >= r - 1.2 && dist <= r + 0.3);
						if (shell) {
							setBlockSafe(level, center.offset(dx, dy, dz), cap);
						}
					}
				}
			}
		} else {
			for (int dy = 0; dy <= 1; dy++) {
				int r = dy == 1 ? capRadius - 1 : capRadius;
				for (int dx = -r; dx <= r + 1; dx++) {
					for (int dz = -r; dz <= r + 1; dz++) {
						double dist = Math.hypot(dx - 0.5, dz - 0.5);
						if (dist <= r + 0.3) {
							setBlockSafe(level, center.offset(dx, dy, dz), cap);
						}
					}
				}
			}
		}
	}

	public static void placeGiantFlower(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 7 + random.nextInt(8);
		BlockState stem = random.nextBoolean()
				? Blocks.DYED_TERRACOTTA.green().defaultBlockState()
				: Blocks.MOSS_BLOCK.defaultBlockState();
		DyeColor petalColor = RAINBOW_COLORS[random.nextInt(RAINBOW_COLORS.length)];
		BlockState petal = random.nextBoolean()
				? Blocks.WOOL.pick(petalColor).defaultBlockState()
				: Blocks.CONCRETE.pick(petalColor).defaultBlockState();
		BlockState core = Blocks.CONCRETE.yellow().defaultBlockState();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, base.above(dy), stem);
		}
		BlockPos head = base.above(height);
		setBlockSafe(level, head, core);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				if (Math.abs(dx) + Math.abs(dz) <= 3) {
					int petalY = (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? 1 : 0;
					setBlockSafe(level, head.offset(dx, petalY, dz), petal);
				}
			}
		}
		if (random.nextFloat() < 0.45f) {
			setBlockSafe(level, head.above(), Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState());
		}
	}

	public static void placeFloatingMineshaft(WorldGenLevel level, BlockPos origin, boolean alongX) {
		BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
		BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
		BlockState rail = Blocks.RAIL.defaultBlockState();

		for (int i = 0; i < 12; i++) {
			BlockPos seg = alongX ? origin.east(i) : origin.south(i);
			for (int w = -1; w <= 1; w++) {
				BlockPos floor = alongX ? seg.south(w) : seg.east(w);
				setBlockSafe(level, floor, planks);
			}
			setBlockSafe(level, seg.above(), rail);
			if (i % 4 == 0) {
				BlockPos left = alongX ? seg.north() : seg.west();
				BlockPos right = alongX ? seg.south() : seg.east();
				for (int h = 1; h <= 3; h++) {
					setBlockSafe(level, left.above(h), fence);
					setBlockSafe(level, right.above(h), fence);
				}
				for (int w = -1; w <= 1; w++) {
					BlockPos beam = (alongX ? seg.south(w) : seg.east(w)).above(3);
					setBlockSafe(level, beam, planks);
				}
			}
		}
	}

	public static void placeAncientCityRuins(WorldGenLevel level, BlockPos origin) {
		BlockState bricks = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
		BlockState sculk = Blocks.SCULK.defaultBlockState();
		BlockState reinforced = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();

		for (int dx = 0; dx < 9; dx++) {
			for (int dz = 0; dz < 9; dz++) {
				BlockState floor = (dx + dz) % 3 == 0 ? sculk : bricks;
				setBlockSafe(level, origin.offset(dx, 0, dz), floor);
			}
		}
		// Mini Ancient City portal arch floating over void
		for (int dy = 1; dy <= 5; dy++) {
			setBlockSafe(level, origin.offset(2, dy, 4), reinforced);
			setBlockSafe(level, origin.offset(6, dy, 4), reinforced);
		}
		for (int dx = 2; dx <= 6; dx++) {
			setBlockSafe(level, origin.offset(dx, 5, 4), reinforced);
		}
	}

	public static void placeTrialChamberRoom(WorldGenLevel level, BlockPos origin) {
		BlockState tuff = Blocks.TUFF_BRICKS.defaultBlockState();
		BlockState copper = Blocks.COPPER_BLOCK.weathering().unaffected().defaultBlockState();
		BlockState oxidized = Blocks.COPPER_BLOCK.weathering().oxidized().defaultBlockState();
		BlockState spawner = Blocks.TRIAL_SPAWNER.defaultBlockState();

		for (int dx = 0; dx < 7; dx++) {
			for (int dz = 0; dz < 7; dz++) {
				BlockState floor = (dx == 0 || dx == 6 || dz == 0 || dz == 6) ? copper : tuff;
				setBlockSafe(level, origin.offset(dx, 0, dz), floor);
				setBlockSafe(level, origin.offset(dx, 5, dz), oxidized);
			}
		}
		for (int dy = 1; dy <= 4; dy++) {
			setBlockSafe(level, origin.offset(0, dy, 0), copper);
			setBlockSafe(level, origin.offset(6, dy, 0), copper);
			setBlockSafe(level, origin.offset(0, dy, 6), copper);
			setBlockSafe(level, origin.offset(6, dy, 6), copper);
		}
		setBlockSafe(level, origin.offset(3, 1, 3), spawner);
	}

	public static void placeDungeonRoom(WorldGenLevel level, BlockPos origin, RandomSource random) {
		BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
		BlockState mossy = Blocks.MOSSY_COBBLESTONE.defaultBlockState();

		for (int dx = 0; dx < 7; dx++) {
			for (int dz = 0; dz < 7; dz++) {
				for (int dy = 0; dy <= 4; dy++) {
					boolean wall = dx == 0 || dx == 6 || dz == 0 || dz == 6 || dy == 0 || dy == 4;
					BlockPos pos = origin.offset(dx, dy, dz);
					if (wall) {
						setBlockSafe(level, pos, random.nextFloat() < 0.4f ? mossy : cobble);
					} else {
						setBlockSafe(level, pos, Blocks.AIR.defaultBlockState());
					}
				}
			}
		}

		BlockPos spawnerPos = origin.offset(3, 1, 3);
		setBlockSafe(level, spawnerPos, Blocks.SPAWNER.defaultBlockState());
		if (level.ensureCanWrite(spawnerPos)) {
			BlockEntity be = level.getBlockEntity(spawnerPos);
			if (be instanceof SpawnerBlockEntity spawnerBe) {
				EntityType<?> mob = random.nextBoolean() ? EntityTypes.ZOMBIE : EntityTypes.SKELETON;
				spawnerBe.setEntityId(mob, random);
			}
		}
	}

	public static void placeCanyonBridge(WorldGenLevel level, BlockPos origin, boolean alongX) {
		BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
		BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
		BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();

		for (int i = 0; i < 14; i++) {
			BlockPos seg = alongX ? origin.east(i) : origin.south(i);
			for (int w = -1; w <= 1; w++) {
				BlockPos deck = alongX ? seg.south(w) : seg.east(w);
				setBlockSafe(level, deck, (i == 0 || i == 13) ? cobble : planks);
			}
			BlockPos railL = (alongX ? seg.north() : seg.west()).above();
			BlockPos railR = (alongX ? seg.south() : seg.east()).above();
			setBlockSafe(level, railL, fence);
			setBlockSafe(level, railR, fence);
		}
	}

	public static void placeGlitchedVillageHouse(WorldGenLevel level, BlockPos origin, RandomSource random) {
		BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
		BlockState planks = Blocks.OAK_PLANKS.defaultBlockState();
		BlockState log = Blocks.OAK_LOG.defaultBlockState();

		for (int dx = 0; dx < 5; dx++) {
			for (int dz = 0; dz < 5; dz++) {
				setBlockSafe(level, origin.offset(dx, 0, dz), cobble);
				for (int dy = 1; dy <= 3; dy++) {
					boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 4;
					if (edge && random.nextFloat() < 0.72f) {
						boolean corner = (dx == 0 || dx == 4) && (dz == 0 || dz == 4);
						setBlockSafe(level, origin.offset(dx, dy, dz), corner ? log : planks);
					}
				}
				if (random.nextFloat() < 0.65f) {
					setBlockSafe(level, origin.offset(dx, 4, dz), planks);
				}
			}
		}
	}
}
