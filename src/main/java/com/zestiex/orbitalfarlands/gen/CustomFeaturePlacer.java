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

	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState OAK_LOG = Blocks.OAK_LOG.defaultBlockState();
	private static final BlockState BIRCH_LOG = Blocks.BIRCH_LOG.defaultBlockState();
	private static final BlockState CHERRY_LOG = Blocks.CHERRY_LOG.defaultBlockState();
	private static final BlockState DARK_OAK_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
	private static final BlockState OAK_LEAVES = persistentLeaves(Blocks.OAK_LEAVES);
	private static final BlockState CHERRY_LEAVES = persistentLeaves(Blocks.CHERRY_LEAVES);
	private static final BlockState DARK_OAK_LEAVES = persistentLeaves(Blocks.DARK_OAK_LEAVES);
	private static final BlockState BLACK_WOOL = Blocks.WOOL.black().defaultBlockState();
	private static final BlockState DIAMOND_BLOCK = Blocks.DIAMOND_BLOCK.defaultBlockState();
	private static final BlockState DIAMOND_ORE = Blocks.DIAMOND_ORE.defaultBlockState();
	private static final BlockState ANDESITE = Blocks.ANDESITE.defaultBlockState();
	private static final BlockState POLISHED_ANDESITE = Blocks.POLISHED_ANDESITE.defaultBlockState();
	private static final BlockState NETHER_WART_BLOCK = Blocks.NETHER_WART_BLOCK.defaultBlockState();
	private static final BlockState WARPED_WART_BLOCK = Blocks.WARPED_WART_BLOCK.defaultBlockState();
	private static final BlockState RED_CONCRETE = Blocks.CONCRETE.red().defaultBlockState();
	private static final BlockState YELLOW_CONCRETE = Blocks.CONCRETE.yellow().defaultBlockState();
	private static final BlockState WARPED_STEM = Blocks.WARPED_STEM.defaultBlockState();
	private static final BlockState CRIMSON_STEM = Blocks.CRIMSON_STEM.defaultBlockState();
	private static final BlockState MUSHROOM_STEM = Blocks.MUSHROOM_STEM.defaultBlockState();
	private static final BlockState RED_MUSHROOM_BLOCK = Blocks.RED_MUSHROOM_BLOCK.defaultBlockState();
	private static final BlockState BROWN_MUSHROOM_BLOCK = Blocks.BROWN_MUSHROOM_BLOCK.defaultBlockState();
	private static final BlockState GREEN_TERRACOTTA = Blocks.DYED_TERRACOTTA.green().defaultBlockState();
	private static final BlockState MOSS_BLOCK = Blocks.MOSS_BLOCK.defaultBlockState();
	private static final BlockState LIGHTNING_ROD = Blocks.LIGHTNING_ROD.weathering().unaffected().defaultBlockState();
	private static final BlockState OAK_PLANKS = Blocks.OAK_PLANKS.defaultBlockState();
	private static final BlockState OAK_FENCE = Blocks.OAK_FENCE.defaultBlockState();
	private static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
	private static final BlockState DEEPSLATE_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
	private static final BlockState SCULK = Blocks.SCULK.defaultBlockState();
	private static final BlockState REINFORCED_DEEPSLATE = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
	private static final BlockState TUFF_BRICKS = Blocks.TUFF_BRICKS.defaultBlockState();
	private static final BlockState COPPER_BLOCK = Blocks.COPPER_BLOCK.weathering().unaffected().defaultBlockState();
	private static final BlockState OXIDIZED_COPPER_BLOCK = Blocks.COPPER_BLOCK.weathering().oxidized().defaultBlockState();
	private static final BlockState TRIAL_SPAWNER = Blocks.TRIAL_SPAWNER.defaultBlockState();
	private static final BlockState COBBLESTONE = Blocks.COBBLESTONE.defaultBlockState();
	private static final BlockState MOSSY_COBBLESTONE = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
	private static final BlockState SPAWNER = Blocks.SPAWNER.defaultBlockState();

	private static final BlockState[] SMALL_FLOWER_STATES = {
			Blocks.POPPY.defaultBlockState(),
			Blocks.DANDELION.defaultBlockState(),
			Blocks.ALLIUM.defaultBlockState(),
			Blocks.AZURE_BLUET.defaultBlockState(),
			Blocks.RED_TULIP.defaultBlockState(),
			Blocks.CORNFLOWER.defaultBlockState(),
			Blocks.LILY_OF_THE_VALLEY.defaultBlockState()
	};

	private static final BlockState[] TALL_FLOWER_LOWER = {
			Blocks.SUNFLOWER.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER),
			Blocks.ROSE_BUSH.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER),
			Blocks.PEONY.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER)
	};

	private static final BlockState[] TALL_FLOWER_UPPER = {
			Blocks.SUNFLOWER.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
			Blocks.ROSE_BUSH.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
			Blocks.PEONY.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
	};

	private static final BlockState[] PINK_PETALS_STATES = buildPinkPetalsStates();

	private static final BlockState[] TWISTED_LEAF_STATES = {
			persistentLeaves(Blocks.SPRUCE_LEAVES),
			persistentLeaves(Blocks.ACACIA_LEAVES),
			persistentLeaves(Blocks.AZALEA_LEAVES),
			persistentLeaves(Blocks.JUNGLE_LEAVES),
			CHERRY_LEAVES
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

	private static BlockState[] buildPinkPetalsStates() {
		BlockState base = Blocks.PINK_PETALS.defaultBlockState();
		if (!base.hasProperty(BlockStateProperties.FLOWER_AMOUNT)) {
			return new BlockState[]{base};
		}
		BlockState[] states = new BlockState[4];
		for (int i = 0; i < 4; i++) {
			states[i] = base.setValue(BlockStateProperties.FLOWER_AMOUNT, i + 1);
		}
		return states;
	}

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
		int y = pos.getY();
		int minY = level.getMinY();
		int maxY = level.getMaxY();
		if (y < minY || y > maxY || !level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) {
			return;
		}
		if (random.nextFloat() < 0.22f && y + 1 <= maxY) {
			int tallIdx = random.nextInt(TALL_FLOWER_LOWER.length);
			BlockPos above = new BlockPos(pos.getX(), y + 1, pos.getZ());
			if (level.ensureCanWrite(above) && level.getBlockState(above).isAir()) {
				level.setBlock(pos, TALL_FLOWER_LOWER[tallIdx], SAFE_FLAGS);
				level.setBlock(above, TALL_FLOWER_UPPER[tallIdx], SAFE_FLAGS);
				return;
			}
		}
		level.setBlock(pos, SMALL_FLOWER_STATES[random.nextInt(SMALL_FLOWER_STATES.length)], SAFE_FLAGS);
	}

	public static void placePinkPetals(WorldGenLevel level, BlockPos pos, RandomSource random) {
		int y = pos.getY();
		if (y < level.getMinY() || y > level.getMaxY() || !level.ensureCanWrite(pos) || !level.getBlockState(pos).isAir()) {
			return;
		}
		BlockState petals = PINK_PETALS_STATES.length == 1
				? PINK_PETALS_STATES[0]
				: PINK_PETALS_STATES[random.nextInt(PINK_PETALS_STATES.length)];
		level.setBlock(pos, petals, SAFE_FLAGS);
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

		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(bx, by + dy, bz), log);
		}

		int topY = by + height;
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
					setBlockIfAir(level, cursor.set(bx + dx, topY + dy, bz + dz), leafState);
				}
			}
		}
	}

	public static void placeOakTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		placeStandardTree(level, base, OAK_LOG, OAK_LEAVES, 4 + random.nextInt(3), 2);
	}

	public static void placeCherryTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 5 + random.nextInt(3);
		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(bx, by + dy, bz), CHERRY_LOG);
		}
		int branchDirX = random.nextBoolean() ? 1 : -1;
		int branchDirZ = random.nextBoolean() ? 1 : -1;
		setBlockSafe(level, cursor.set(bx + branchDirX, by + height - 2, bz), CHERRY_LOG);
		setBlockSafe(level, cursor.set(bx, by + height - 1, bz + branchDirZ), CHERRY_LOG);

		int crownY = by + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 2 : 3;
			int maxDistSq = r * r + 1;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= maxDistSq) {
						setBlockIfAir(level, cursor.set(bx + dx, crownY + dy, bz + dz), CHERRY_LEAVES);
					}
				}
			}
		}
	}

	public static void placeDarkOakTree(WorldGenLevel level, BlockPos base, RandomSource random, boolean darkWoolAccent) {
		int height = 6 + random.nextInt(4);
		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = 0; dx <= 1; dx++) {
			for (int dz = 0; dz <= 1; dz++) {
				for (int dy = 0; dy < height; dy++) {
					setBlockSafe(level, cursor.set(bx + dx, by + dy, bz + dz), DARK_OAK_LOG);
				}
			}
		}

		for (int dy = -1; dy <= 2; dy++) {
			int r = dy == 2 ? 2 : 3;
			int maxDistSq = (r + 1) * (r + 1);
			for (int dx = -r; dx <= r + 1; dx++) {
				for (int dz = -r; dz <= r + 1; dz++) {
					if (dx * dx + dz * dz <= maxDistSq) {
						BlockState canopy = (darkWoolAccent && dy == 2 && random.nextFloat() < 0.35f) ? BLACK_WOOL : DARK_OAK_LEAVES;
						setBlockIfAir(level, cursor.set(bx + dx, by + height + dy, bz + dz), canopy);
					}
				}
			}
		}
	}

	public static void placeTwistedWeirdTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 8 + random.nextInt(6);
		BlockState trunk = random.nextBoolean() ? OAK_LOG : BIRCH_LOG;
		BlockState leaves = TWISTED_LEAF_STATES[random.nextInt(TWISTED_LEAF_STATES.length)];

		int cx = base.getX();
		int by = base.getY();
		int cz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(cx, by + dy, cz), trunk);
			if (dy > 2 && dy % 3 == 0) {
				cx += random.nextInt(3) - 1;
				cz += random.nextInt(3) - 1;
			}
		}

		int topY = by + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.abs(dx) + Math.abs(dz) <= r + 1) {
						setBlockIfAir(level, cursor.set(cx + dx, topY + dy, cz + dz), leaves);
					}
				}
			}
		}
	}

	public static void placeDiamondTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 6 + random.nextInt(3);
		BlockState trunk = random.nextBoolean() ? OAK_LOG : BIRCH_LOG;
		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(bx, by + dy, bz), trunk);
		}
		int topY = by + height;
		for (int dy = -2; dy <= 1; dy++) {
			int r = dy == 1 ? 1 : 2;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.abs(dx) == r && Math.abs(dz) == r && dy >= 0) {
						continue;
					}
					BlockState canopy = random.nextFloat() < 0.35f ? DIAMOND_BLOCK : DIAMOND_ORE;
					setBlockIfAir(level, cursor.set(bx + dx, topY + dy, bz + dz), canopy);
				}
			}
		}
	}

	public static void placeAndesiteRedTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 5 + random.nextInt(4);
		BlockState trunk = random.nextBoolean() ? ANDESITE : POLISHED_ANDESITE;
		BlockState canopy = random.nextBoolean() ? NETHER_WART_BLOCK : RED_CONCRETE;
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
		DyeColor accentColor = RAINBOW_COLORS[random.nextInt(RAINBOW_COLORS.length)];
		BlockState accentLeaf = Blocks.STAINED_GLASS.pick(accentColor).defaultBlockState();

		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(bx, by + dy, bz), trunk);
			if (dy >= 4 && dy % 2 == 0) {
				Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
				setBlockSafe(level, cursor.set(bx + dir.getStepX(), by + dy, bz + dir.getStepZ()), trunk);
			}
		}
		int topY = by + height;
		for (int dy = -2; dy <= 2; dy++) {
			int r = Math.abs(dy) == 2 ? 1 : 3;
			int maxDistSq = r * r + 1;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (dx * dx + dz * dz <= maxDistSq) {
						BlockState state = random.nextFloat() < 0.25f ? accentLeaf : primaryLeaf;
						setBlockIfAir(level, cursor.set(bx + dx, topY + dy, bz + dz), state);
					}
				}
			}
		}
	}

	public static void placeNetherWoodTree(WorldGenLevel level, BlockPos base, RandomSource random) {
		boolean warped = random.nextFloat() < 0.65f;
		BlockState stem = warped ? WARPED_STEM : CRIMSON_STEM;
		BlockState wart = warped ? WARPED_WART_BLOCK : NETHER_WART_BLOCK;
		placeStandardTree(level, base, stem, wart, 5 + random.nextInt(4), 2);
	}

	public static void placeGiantMushroom(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 15 + random.nextInt(21); // 15..35 blocks tall
		boolean red = random.nextBoolean();
		BlockState cap = red ? RED_MUSHROOM_BLOCK : BROWN_MUSHROOM_BLOCK;

		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					setBlockSafe(level, cursor.set(bx + dx, by + dy, bz + dz), MUSHROOM_STEM);
				}
			}
		}

		int capRadius = 4 + random.nextInt(3);
		int centerY = by + height;
		if (red) {
			for (int dy = -3; dy <= 2; dy++) {
				int r = dy >= 1 ? capRadius - 1 : capRadius;
				double maxDistSq = (r + 0.3) * (r + 0.3);
				double minDistSq = (r - 1.2) * (r - 1.2);
				for (int dx = -r; dx <= r + 1; dx++) {
					double ox = dx - 0.5;
					double oxSq = ox * ox;
					for (int dz = -r; dz <= r + 1; dz++) {
						double oz = dz - 0.5;
						double distSq = oxSq + oz * oz;
						boolean shell = dy >= 1 ? distSq <= maxDistSq : (distSq >= minDistSq && distSq <= maxDistSq);
						if (shell) {
							setBlockSafe(level, cursor.set(bx + dx, centerY + dy, bz + dz), cap);
						}
					}
				}
			}
		} else {
			for (int dy = 0; dy <= 1; dy++) {
				int r = dy == 1 ? capRadius - 1 : capRadius;
				double maxDistSq = (r + 0.3) * (r + 0.3);
				for (int dx = -r; dx <= r + 1; dx++) {
					double ox = dx - 0.5;
					double oxSq = ox * ox;
					for (int dz = -r; dz <= r + 1; dz++) {
						double oz = dz - 0.5;
						if (oxSq + oz * oz <= maxDistSq) {
							setBlockSafe(level, cursor.set(bx + dx, centerY + dy, bz + dz), cap);
						}
					}
				}
			}
		}
	}

	public static void placeGiantFlower(WorldGenLevel level, BlockPos base, RandomSource random) {
		int height = 7 + random.nextInt(8);
		BlockState stem = random.nextBoolean() ? GREEN_TERRACOTTA : MOSS_BLOCK;
		DyeColor petalColor = RAINBOW_COLORS[random.nextInt(RAINBOW_COLORS.length)];
		BlockState petal = random.nextBoolean()
				? Blocks.WOOL.pick(petalColor).defaultBlockState()
				: Blocks.CONCRETE.pick(petalColor).defaultBlockState();

		int bx = base.getX();
		int by = base.getY();
		int bz = base.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dy = 0; dy < height; dy++) {
			setBlockSafe(level, cursor.set(bx, by + dy, bz), stem);
		}
		int headY = by + height;
		setBlockSafe(level, cursor.set(bx, headY, bz), YELLOW_CONCRETE);
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				if (Math.abs(dx) + Math.abs(dz) <= 3) {
					int petalY = (Math.abs(dx) == 2 || Math.abs(dz) == 2) ? 1 : 0;
					setBlockSafe(level, cursor.set(bx + dx, headY + petalY, bz + dz), petal);
				}
			}
		}
		if (random.nextFloat() < 0.45f) {
			setBlockSafe(level, cursor.set(bx, headY + 1, bz), LIGHTNING_ROD);
		}
	}

	public static void placeFloatingMineshaft(WorldGenLevel level, BlockPos origin, boolean alongX) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int i = 0; i < 12; i++) {
			int sx = alongX ? ox + i : ox;
			int sz = alongX ? oz : oz + i;
			for (int w = -1; w <= 1; w++) {
				int fx = alongX ? sx : sx + w;
				int fz = alongX ? sz + w : sz;
				setBlockSafe(level, cursor.set(fx, oy, fz), OAK_PLANKS);
			}
			setBlockSafe(level, cursor.set(sx, oy + 1, sz), RAIL);
			if (i % 4 == 0) {
				int lx = alongX ? sx : sx - 1;
				int lz = alongX ? sz - 1 : sz;
				int rx = alongX ? sx : sx + 1;
				int rz = alongX ? sz + 1 : sz;
				for (int h = 1; h <= 3; h++) {
					setBlockSafe(level, cursor.set(lx, oy + h, lz), OAK_FENCE);
					setBlockSafe(level, cursor.set(rx, oy + h, rz), OAK_FENCE);
				}
				for (int w = -1; w <= 1; w++) {
					int bx = alongX ? sx : sx + w;
					int bz = alongX ? sz + w : sz;
					setBlockSafe(level, cursor.set(bx, oy + 3, bz), OAK_PLANKS);
				}
			}
		}
	}

	public static void placeAncientCityRuins(WorldGenLevel level, BlockPos origin) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = 0; dx < 9; dx++) {
			for (int dz = 0; dz < 9; dz++) {
				BlockState floor = (dx + dz) % 3 == 0 ? SCULK : DEEPSLATE_BRICKS;
				setBlockSafe(level, cursor.set(ox + dx, oy, oz + dz), floor);
			}
		}
		// Mini Ancient City portal arch floating over void
		for (int dy = 1; dy <= 5; dy++) {
			setBlockSafe(level, cursor.set(ox + 2, oy + dy, oz + 4), REINFORCED_DEEPSLATE);
			setBlockSafe(level, cursor.set(ox + 6, oy + dy, oz + 4), REINFORCED_DEEPSLATE);
		}
		for (int dx = 2; dx <= 6; dx++) {
			setBlockSafe(level, cursor.set(ox + dx, oy + 5, oz + 4), REINFORCED_DEEPSLATE);
		}
	}

	public static void placeTrialChamberRoom(WorldGenLevel level, BlockPos origin) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = 0; dx < 7; dx++) {
			for (int dz = 0; dz < 7; dz++) {
				BlockState floor = (dx == 0 || dx == 6 || dz == 0 || dz == 6) ? COPPER_BLOCK : TUFF_BRICKS;
				setBlockSafe(level, cursor.set(ox + dx, oy, oz + dz), floor);
				setBlockSafe(level, cursor.set(ox + dx, oy + 5, oz + dz), OXIDIZED_COPPER_BLOCK);
			}
		}
		for (int dy = 1; dy <= 4; dy++) {
			setBlockSafe(level, cursor.set(ox, oy + dy, oz), COPPER_BLOCK);
			setBlockSafe(level, cursor.set(ox + 6, oy + dy, oz), COPPER_BLOCK);
			setBlockSafe(level, cursor.set(ox, oy + dy, oz + 6), COPPER_BLOCK);
			setBlockSafe(level, cursor.set(ox + 6, oy + dy, oz + 6), COPPER_BLOCK);
		}
		setBlockSafe(level, origin.offset(3, 1, 3), TRIAL_SPAWNER);
	}

	public static void placeDungeonRoom(WorldGenLevel level, BlockPos origin, RandomSource random) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = 0; dx < 7; dx++) {
			for (int dz = 0; dz < 7; dz++) {
				for (int dy = 0; dy <= 4; dy++) {
					boolean wall = dx == 0 || dx == 6 || dz == 0 || dz == 6 || dy == 0 || dy == 4;
					cursor.set(ox + dx, oy + dy, oz + dz);
					if (wall) {
						setBlockSafe(level, cursor, random.nextFloat() < 0.4f ? MOSSY_COBBLESTONE : COBBLESTONE);
					} else {
						setBlockSafe(level, cursor, AIR);
					}
				}
			}
		}

		BlockPos spawnerPos = origin.offset(3, 1, 3);
		setBlockSafe(level, spawnerPos, SPAWNER);
		if (level.ensureCanWrite(spawnerPos)) {
			BlockEntity be = level.getBlockEntity(spawnerPos);
			if (be instanceof SpawnerBlockEntity spawnerBe) {
				EntityType<?> mob = random.nextBoolean() ? EntityTypes.ZOMBIE : EntityTypes.SKELETON;
				spawnerBe.setEntityId(mob, random);
			}
		}
	}

	public static void placeCanyonBridge(WorldGenLevel level, BlockPos origin, boolean alongX) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int i = 0; i < 14; i++) {
			int sx = alongX ? ox + i : ox;
			int sz = alongX ? oz : oz + i;
			BlockState deckState = (i == 0 || i == 13) ? COBBLESTONE : OAK_PLANKS;
			for (int w = -1; w <= 1; w++) {
				int dx = alongX ? sx : sx + w;
				int dz = alongX ? sz + w : sz;
				setBlockSafe(level, cursor.set(dx, oy, dz), deckState);
			}
			int lx = alongX ? sx : sx - 1;
			int lz = alongX ? sz - 1 : sz;
			int rx = alongX ? sx : sx + 1;
			int rz = alongX ? sz + 1 : sz;
			setBlockSafe(level, cursor.set(lx, oy + 1, lz), OAK_FENCE);
			setBlockSafe(level, cursor.set(rx, oy + 1, rz), OAK_FENCE);
		}
	}

	public static void placeGlitchedVillageHouse(WorldGenLevel level, BlockPos origin, RandomSource random) {
		int ox = origin.getX();
		int oy = origin.getY();
		int oz = origin.getZ();
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int dx = 0; dx < 5; dx++) {
			for (int dz = 0; dz < 5; dz++) {
				setBlockSafe(level, cursor.set(ox + dx, oy, oz + dz), COBBLESTONE);
				boolean edge = dx == 0 || dx == 4 || dz == 0 || dz == 4;
				boolean corner = (dx == 0 || dx == 4) && (dz == 0 || dz == 4);
				for (int dy = 1; dy <= 3; dy++) {
					if (edge && random.nextFloat() < 0.72f) {
						setBlockSafe(level, cursor.set(ox + dx, oy + dy, oz + dz), corner ? OAK_LOG : OAK_PLANKS);
					}
				}
				if (random.nextFloat() < 0.65f) {
					setBlockSafe(level, cursor.set(ox + dx, oy + 4, oz + dz), OAK_PLANKS);
				}
			}
		}
	}
}
