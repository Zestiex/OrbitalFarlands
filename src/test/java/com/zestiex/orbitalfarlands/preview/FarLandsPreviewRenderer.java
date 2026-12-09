package com.zestiex.orbitalfarlands.preview;

import com.zestiex.orbitalfarlands.config.ConfigManager;
import com.zestiex.orbitalfarlands.config.FarLandsConfig;
import com.zestiex.orbitalfarlands.core.Axis;
import com.zestiex.orbitalfarlands.core.FarLandsZone;
import com.zestiex.orbitalfarlands.core.ZoneRegistry;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Offline PNG preview generator for OrbitalFarlands.
 *
 * <p>Renders top-down shaded terrain maps and vertical Y=-64..319 cross-section slices
 * for every registered Far Lands zone, plus combined axis overview contact sheets.
 */
public final class FarLandsPreviewRenderer {
	private static final int MAP_SIZE = 256;
	private static final int SLICE_WIDTH = 256;
	private static final int SLICE_HEIGHT = 256;
	private static final int MIN_Y = -64;
	private static final int MAX_Y = 319;
	private static final int HEADER_HEIGHT = 48;
	private static final int PADDING = 10;

	private static final int COLOR_VOID = 0xFF0A0B12;
	private static final int COLOR_SKY_TOP = 0xFF78A7FF;
	private static final int COLOR_SKY_BOTTOM = 0xFFC5DCFF;

	private FarLandsPreviewRenderer() {
	}

	public static void main(String[] args) throws IOException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();

		long seed = Long.parseLong(System.getProperty("preview.seed", "42"));
		Path outDir = Path.of(System.getProperty("preview.out", "build/previews"));
		Files.createDirectories(outDir);

		FarLandsConfig cfg = new FarLandsConfig();
		ConfigManager.setForTesting(cfg);

		Axis[] axesToRender = {Axis.POS_X, Axis.POS_Z, Axis.NEG_X};
		int totalRendered = 0;

		for (Axis axis : axesToRender) {
			List<ZoneRegistry.ZoneEntry> entries = ZoneRegistry.getZonesForAxis(axis);
			List<BufferedImage> axisCards = new ArrayList<>(entries.size());

			for (int i = 0; i < entries.size(); i++) {
				ZoneRegistry.ZoneEntry entry = entries.get(i);
				BufferedImage card = renderZoneCard(axis, entry, cfg.farLandsStartDistance, seed);
				String fileName = String.format("%s_%02d_%s.png", axis.id(), i + 1, entry.zone().id());
				Path filePath = outDir.resolve(fileName);
				ImageIO.write(card, "PNG", filePath.toFile());
				axisCards.add(card);
				totalRendered++;
			}

			BufferedImage overview = buildContactSheet(axis, axisCards);
			Path overviewPath = outDir.resolve("overview_" + axis.id() + ".png");
			ImageIO.write(overview, "PNG", overviewPath.toFile());
		}

		System.out.println("Rendered " + totalRendered + " zone previews + 3 axis overview sheets to " + outDir.toAbsolutePath());
	}

	/**
	 * Picks the most representative starting localDepth offset so iconic zone landmarks
	 * (Great Divide, Pitch-Black cliff, Flowery Plains ridge, Pure Void lone island) are framed cleanly.
	 */
	private static int sampleOffsetFor(ZoneRegistry.ZoneEntry entry) {
		int len = entry.length();
		return switch (entry.zone().id()) {
			case "weird_tree_ravine" -> Math.max(0, (len / 2) - (MAP_SIZE / 2));
			case "flowery_plains" -> Math.max(0, len - 280);
			case "red_plains" -> Math.max(0, len - 180);
			case "pitch_black_forest" -> Math.max(0, (len / 6) - 64);
			case "deteriorating_farlands" -> Math.max(0, len / 2);
			case "fractal_grass_grid" -> Math.max(0, len / 3);
			case "pure_void_end" -> 0;
			default -> Math.min(64, Math.max(0, len / 4));
		};
	}

	private static BufferedImage renderZoneCard(
			Axis axis,
			ZoneRegistry.ZoneEntry entry,
			int startDistance,
			long seed
	) {
		FarLandsZone zone = entry.zone();
		int zoneLength = entry.length();
		int localOffset = sampleOffsetFor(entry);
		int baseDepth = entry.startDepth() + localOffset;

		BufferedImage topDown = renderTopDown(axis, zone, startDistance, baseDepth, localOffset, zoneLength, seed);
		BufferedImage crossSection = renderCrossSection(axis, zone, startDistance, baseDepth, localOffset, zoneLength, seed);

		int width = PADDING * 3 + MAP_SIZE + SLICE_WIDTH;
		int height = HEADER_HEIGHT + PADDING * 2 + MAP_SIZE + 18;
		BufferedImage card = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = card.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		// Card background
		g.setColor(new Color(0x181B22));
		g.fillRect(0, 0, width, height);

		// Header bar (2 lines to avoid title/metadata overlap)
		g.setColor(new Color(0x232834));
		g.fillRect(0, 0, width, HEADER_HEIGHT);
		g.setFont(new Font("SansSerif", Font.BOLD, 14));
		g.setColor(new Color(0xF0F4F8));
		String range = entry.endDepth() == Integer.MAX_VALUE
				? entry.startDepth() + "+"
				: entry.startDepth() + ".." + entry.endDepth();
		g.drawString(axis.displayLabel() + "  " + zone.displayName(), PADDING, 20);

		g.setFont(new Font("SansSerif", Font.PLAIN, 12));
		g.setColor(new Color(0x9BA8B8));
		g.drawString("id: " + zone.id() + "   |   Depth " + range, PADDING, 39);

		String fwText = "Fireworks: " + (zone.allowsFireworks() ? "ON" : "OFF");
		g.setColor(zone.allowsFireworks() ? new Color(0x7CE38B) : new Color(0xFF7B72));
		int fwWidth = g.getFontMetrics().stringWidth(fwText);
		g.drawString(fwText, width - PADDING - fwWidth, 39);

		// Draw panels
		int panelY = HEADER_HEIGHT + PADDING;
		g.drawImage(topDown, PADDING, panelY, null);
		g.drawImage(crossSection, PADDING * 2 + MAP_SIZE, panelY, null);

		// Panel borders & labels
		g.setColor(new Color(0x3B4252));
		g.drawRect(PADDING - 1, panelY - 1, MAP_SIZE + 1, MAP_SIZE + 1);
		g.drawRect(PADDING * 2 + MAP_SIZE - 1, panelY - 1, SLICE_WIDTH + 1, SLICE_HEIGHT + 1);

		g.setFont(new Font("SansSerif", Font.PLAIN, 11));
		g.setColor(new Color(0xAEB8C4));
		g.drawString("Top-Down Map (256x256 blocks)", PADDING, panelY + MAP_SIZE + 14);
		g.drawString("Cross-Section (Y=" + MIN_Y + ".." + MAX_Y + ", guides: Y=0, 62, 128)", PADDING * 2 + MAP_SIZE, panelY + MAP_SIZE + 14);

		g.dispose();
		return card;
	}

	private static BufferedImage renderTopDown(
			Axis axis,
			FarLandsZone zone,
			int startDistance,
			int baseDepth,
			int localOffset,
			int zoneLength,
			long seed
	) {
		BufferedImage img = new BufferedImage(MAP_SIZE, MAP_SIZE, BufferedImage.TYPE_INT_ARGB);
		int[][] heights = new int[MAP_SIZE][MAP_SIZE];
		int[][] baseColors = new int[MAP_SIZE][MAP_SIZE];

		for (int px = 0; px < MAP_SIZE; px++) {
			int depth = baseDepth + px;
			int localDepth = localOffset + px;
			int primary = startDistance + depth;
			for (int pz = 0; pz < MAP_SIZE; pz++) {
				int lateral = pz - (MAP_SIZE / 2);
				int worldX = axis.isXAxis() ? axis.dirX() * primary : lateral;
				int worldZ = axis.isXAxis() ? lateral : axis.dirZ() * primary;

				int topY = MIN_Y - 1;
				BlockState topState = Blocks.AIR.defaultBlockState();
				for (int y = MAX_Y; y >= MIN_Y; y--) {
					BlockState state = zone.getBlockState(worldX, y, worldZ, depth, localDepth, zoneLength, seed);
					if (!state.isAir()) {
						topY = y;
						topState = state;
						break;
					}
				}
				heights[px][pz] = topY;
				baseColors[px][pz] = topY < MIN_Y ? COLOR_VOID : blockColor(topState);
			}
		}

		for (int px = 0; px < MAP_SIZE; px++) {
			for (int pz = 0; pz < MAP_SIZE; pz++) {
				int rgb = baseColors[px][pz];
				int h = heights[px][pz];
				if (h >= MIN_Y) {
					int hPrev = (px > 0 && pz > 0 && heights[px - 1][pz - 1] >= MIN_Y) ? heights[px - 1][pz - 1] : h;
					int slope = Math.max(-8, Math.min(8, h - hPrev));
					double shade = 1.0 + slope * 0.045 + ((h - 64) / 600.0);
					rgb = shadeColor(rgb, shade);
				}
				img.setRGB(px, pz, rgb);
			}
		}
		return img;
	}

	private static BufferedImage renderCrossSection(
			Axis axis,
			FarLandsZone zone,
			int startDistance,
			int baseDepth,
			int localOffset,
			int zoneLength,
			long seed
	) {
		BufferedImage img = new BufferedImage(SLICE_WIDTH, SLICE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
		int totalY = MAX_Y - MIN_Y + 1;

		for (int px = 0; px < SLICE_WIDTH; px++) {
			int depth = baseDepth + px;
			int localDepth = localOffset + px;
			int primary = startDistance + depth;
			int worldX = axis.isXAxis() ? axis.dirX() * primary : 0;
			int worldZ = axis.isXAxis() ? 0 : axis.dirZ() * primary;

			boolean hasAnySolid = false;
			int[] colRgb = new int[SLICE_HEIGHT];
			for (int py = 0; py < SLICE_HEIGHT; py++) {
				double frac = 1.0 - ((double) py / (SLICE_HEIGHT - 1));
				int y = MIN_Y + (int) Math.round(frac * (totalY - 1));
				BlockState state = zone.getBlockState(worldX, y, worldZ, depth, localDepth, zoneLength, seed);
				if (!state.isAir()) {
					hasAnySolid = true;
					colRgb[py] = blockColor(state);
				} else {
					colRgb[py] = 0;
				}
			}

			for (int py = 0; py < SLICE_HEIGHT; py++) {
				int rgb = colRgb[py];
				if (rgb == 0) {
					double frac = (double) py / (SLICE_HEIGHT - 1);
					rgb = hasAnySolid ? lerpColor(COLOR_SKY_TOP, COLOR_SKY_BOTTOM, frac) : COLOR_VOID;
				}
				img.setRGB(px, py, rgb);
			}
		}

		// Subtle elevation guide lines at Y=0, Y=62, Y=128
		drawGuideLine(img, 0, 0x66FF5555);
		drawGuideLine(img, 62, 0x6655AAFF);
		drawGuideLine(img, 128, 0x55FFFFFF);
		return img;
	}

	private static void drawGuideLine(BufferedImage img, int targetY, int argb) {
		int totalY = MAX_Y - MIN_Y + 1;
		double frac = (double) (targetY - MIN_Y) / (totalY - 1);
		int py = (int) Math.round((1.0 - frac) * (SLICE_HEIGHT - 1));
		if (py < 0 || py >= SLICE_HEIGHT) {
			return;
		}
		int alpha = (argb >>> 24) & 0xFF;
		for (int x = 0; x < SLICE_WIDTH; x += 2) {
			int dst = img.getRGB(x, py);
			img.setRGB(x, py, blend(dst, argb, alpha / 255.0));
		}
	}

	private static BufferedImage buildContactSheet(Axis axis, List<BufferedImage> cards) {
		if (cards.isEmpty()) {
			return new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		}
		int cols = cards.size() <= 2 ? cards.size() : 2;
		int rows = (cards.size() + cols - 1) / cols;
		int cardW = cards.get(0).getWidth();
		int cardH = cards.get(0).getHeight();
		int gap = 12;
		int titleH = 44;

		int sheetW = cols * cardW + (cols + 1) * gap;
		int sheetH = titleH + rows * cardH + (rows + 1) * gap;
		BufferedImage sheet = new BufferedImage(sheetW, sheetH, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = sheet.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

		g.setColor(new Color(0x0F1117));
		g.fillRect(0, 0, sheetW, sheetH);

		g.setColor(new Color(0xF0F4F8));
		g.setFont(new Font("SansSerif", Font.BOLD, 20));
		g.drawString("OrbitalFarlands Preview — " + axis.displayLabel() + " Axis (" + cards.size() + " zones)", gap, 30);

		for (int i = 0; i < cards.size(); i++) {
			int col = i % cols;
			int row = i / cols;
			int x = gap + col * (cardW + gap);
			int y = titleH + gap + row * (cardH + gap);
			g.drawImage(cards.get(i), x, y, null);
		}
		g.dispose();
		return sheet;
	}

	private static int blockColor(BlockState state) {
		Block b = state.getBlock();
		if (b == Blocks.GRASS_BLOCK) {
			if (state.hasProperty(BlockStateProperties.SNOWY) && state.getValue(BlockStateProperties.SNOWY)) {
				return 0xFFD9EFF2;
			}
			return 0xFF5DA142;
		}
		if (b == Blocks.DIRT) return 0xFF866043;
		if (b == Blocks.COARSE_DIRT) return 0xFF77553B;
		if (b == Blocks.DIRT_PATH) return 0xFF94794A;
		if (b == Blocks.STONE) return 0xFF7D7D7D;
		if (b == Blocks.DEEPSLATE) return 0xFF4C4C52;
		if (b == Blocks.BEDROCK) return 0xFF2B2B2B;
		if (b == Blocks.POLISHED_ANDESITE || b == Blocks.ANDESITE) return 0xFF888A8A;
		if (b == Blocks.SMOOTH_STONE) return 0xFF9E9E9E;
		if (b == Blocks.MOSSY_COBBLESTONE) return 0xFF6B7B5C;
		if (b == Blocks.MOSS_BLOCK) return 0xFF5A7832;
		if (b == Blocks.GRAVEL) return 0xFF837F7E;
		if (b == Blocks.SNOW_BLOCK) return 0xFFF2F7F9;
		if (b == Blocks.PACKED_ICE) return 0xFF8DB4FA;
		if (b == Blocks.BLUE_ICE) return 0xFF74A7FD;
		if (b == Blocks.CALCITE) return 0xFFE0E1DD;
		if (b == Blocks.SAND) return 0xFFDBD3A0;
		if (b == Blocks.SANDSTONE) return 0xFFD8CB99;
		if (b == Blocks.RED_SAND) return 0xFFBE6621;
		if (b == Blocks.RED_SANDSTONE) return 0xFFBA631D;
		if (b == Blocks.TERRACOTTA) return 0xFF985E43;
		if (b == Blocks.DYED_TERRACOTTA.orange()) return 0xFFA15325;
		if (b == Blocks.NETHERRACK) return 0xFF612626;
		if (b == Blocks.CRIMSON_NYLIUM) return 0xFF821F1F;
		if (b == Blocks.WARPED_NYLIUM) return 0xFF2B7365;
		if (b == Blocks.CRIMSON_ROOTS) return 0xFF7E0927;
		if (b == Blocks.SCULK) return 0xFF0C2229;
		if (b == Blocks.PEARLESCENT_FROGLIGHT) return 0xFFF5DCF0;
		if (b == Blocks.DRIPSTONE_BLOCK) return 0xFF866B5C;
		if (b == Blocks.POINTED_DRIPSTONE) return 0xFF7B6254;
		if (b == Blocks.JUNGLE_PLANKS) return 0xFFA07351;
		if (b == Blocks.STRIPPED_JUNGLE_WOOD) return 0xFFAB7E53;
		if (b == Blocks.SPRUCE_PLANKS) return 0xFF725430;
		if (b == Blocks.MUD) return 0xFF3C393C;
		if (b == Blocks.MANGROVE_ROOTS) return 0xFF4B3C27;
		if (b == Blocks.MYCELIUM) return 0xFF6F6265;
		if (b == Blocks.OBSIDIAN) return 0xFF1A1229;
		if (b == Blocks.CONCRETE.black()) return 0xFF14151A;
		if (b == Blocks.WATER) return 0xFF2F6FE0;
		if (b == Blocks.LAVA) return 0xFFFF6A1A;
		return 0xFFB070FF;
	}

	private static int shadeColor(int argb, double factor) {
		int r = clamp((int) Math.round(((argb >> 16) & 0xFF) * factor));
		int g = clamp((int) Math.round(((argb >> 8) & 0xFF) * factor));
		int b = clamp((int) Math.round((argb & 0xFF) * factor));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static int lerpColor(int c1, int c2, double t) {
		double clamped = Math.max(0.0, Math.min(1.0, t));
		int r = clamp((int) Math.round(((c1 >> 16) & 0xFF) * (1.0 - clamped) + ((c2 >> 16) & 0xFF) * clamped));
		int g = clamp((int) Math.round(((c1 >> 8) & 0xFF) * (1.0 - clamped) + ((c2 >> 8) & 0xFF) * clamped));
		int b = clamp((int) Math.round((c1 & 0xFF) * (1.0 - clamped) + (c2 & 0xFF) * clamped));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	private static int blend(int dst, int src, double alpha) {
		return lerpColor(dst, src, alpha);
	}

	private static int clamp(int v) {
		return Math.max(0, Math.min(255, v));
	}
}
