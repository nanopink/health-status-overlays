package com.healthstatusoverlays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import org.junit.Test;

public class ProceduralRendererTest
{
	private static final int WIDTH = 320;
	private static final int HEIGHT = 180;
	private static final int BACKGROUND = 0xff111923;
	private static final double DELTA = 0.000_001d;
	private static final double CONTOUR_CORNER_RADIUS_FRACTION = 0.52d;
	private static final double CONTOUR_SIDE_OPACITY = 0.84d;
	private static final Color PRAYER_VIGNETTE = new Color(0x48, 0x35, 0x6a, 190);
	private static final Color PRAYER_SYMBOL = new Color(0xf4, 0xfe, 0xf9, 255);
	private static final HealthStatusOverlaysConfig STATIC_CONFIG = new HealthStatusOverlaysConfig()
	{
		@Override
		public int effectIntensity()
		{
			return 100;
		}

		@Override
		public int edgeDepth()
		{
			return 20;
		}

		@Override
		public int dangerEscalation()
		{
			return 0;
		}

		@Override
		public int screenTint()
		{
			return 0;
		}

		@Override
		public int motionStrength()
		{
			return 0;
		}

		@Override
		public int healthPulseStrength()
		{
			return 0;
		}
	};

	private static final HealthStatusOverlaysConfig TINT_CONFIG = new HealthStatusOverlaysConfig()
	{
		@Override
		public int effectIntensity()
		{
			return 100;
		}

		@Override
		public int edgeDepth()
		{
			return 20;
		}

		@Override
		public int dangerEscalation()
		{
			return 0;
		}

		@Override
		public int screenTint()
		{
			return 15;
		}

		@Override
		public int motionStrength()
		{
			return 0;
		}
	};

	private static final HealthStatusOverlaysConfig OPAQUE_CONFIG = new HealthStatusOverlaysConfig()
	{
		@Override
		public int effectIntensity()
		{
			return 100;
		}

		@Override
		public int edgeDepth()
		{
			return 50;
		}

		@Override
		public int dangerEscalation()
		{
			return 0;
		}

		@Override
		public int screenTint()
		{
			return 0;
		}

		@Override
		public int motionStrength()
		{
			return 0;
		}

		@Override
		public int healthSplatter()
		{
			return 100;
		}

		@Override
		public int damageFlash()
		{
			return 0;
		}

		@Override
		public Color diseaseColor()
		{
			return new Color(164, 126, 52, 255);
		}

		@Override
		public Color poisonColor()
		{
			return new Color(99, 146, 47, 255);
		}

		@Override
		public Color venomColor()
		{
			return new Color(35, 92, 61, 255);
		}

		@Override
		public Color lowPrayerColor()
		{
			return new Color(105, 172, 188, 255);
		}

		@Override
		public Color lowHealthColor()
		{
			return new Color(166, 39, 45, 255);
		}

		@Override
		public Color freezeColor()
		{
			return new Color(145, 198, 222, 255);
		}
	};

	private static final HealthStatusOverlaysConfig MAX_MOTION_CONFIG = rendererConfig(50, 100, 0, 0, 100);
	private static final HealthStatusOverlaysConfig NO_FLASH_CONFIG = rendererConfig(35, 0, 0, 0, 100);
	private static final HealthStatusOverlaysConfig FLASH_CONFIG = rendererConfig(35, 0, 15, 15, 100);
	private static final HealthStatusOverlaysConfig FULL_TINT_CONFIG = rendererConfig(35, 0, 100, 0, 100);
	private static final HealthStatusOverlaysConfig FULL_FLASH_CONFIG = rendererConfig(35, 0, 0, 100, 100);

	private static final HealthStatusOverlaysConfig MONOCHROME_CONFIG = new HealthStatusOverlaysConfig()
	{
		private final Color materialColor = new Color(154, 154, 154, 180);

		@Override
		public int effectIntensity()
		{
			return 100;
		}

		@Override
		public int edgeDepth()
		{
			return 35;
		}

		@Override
		public int dangerEscalation()
		{
			return 0;
		}

		@Override
		public int screenTint()
		{
			return 0;
		}

		@Override
		public int motionStrength()
		{
			return 0;
		}

		@Override
		public int healthSplatter()
		{
			return 100;
		}

		@Override
		public int damageFlash()
		{
			return 0;
		}

		@Override
		public Color diseaseColor()
		{
			return materialColor;
		}

		@Override
		public Color poisonColor()
		{
			return materialColor;
		}

		@Override
		public Color venomColor()
		{
			return materialColor;
		}

		@Override
		public Color lowPrayerColor()
		{
			return materialColor;
		}

		@Override
		public Color lowHealthColor()
		{
			return materialColor;
		}

		@Override
		public Color freezeColor()
		{
			return materialColor;
		}
	};

	@Test
	public void tintControlCanReachFullOpacity()
	{
		BufferedImage image = renderTransparent(
			effects(StatusEffect.POISON, 1.0d),
			FULL_TINT_CONFIG,
			0);
		assertEquals(255, alpha(image.getRGB(WIDTH / 2, HEIGHT / 2)));
		assertEquals(1.0d, ProceduralRenderer.tintResponse(1.0d, 100), DELTA);
	}

	@Test
	public void lowHealthTintKeepsFiftyVisibleAndSeparatesTenFromOne()
	{
		double atThreshold = ProceduralRenderer.lowHealthTintResponse(
			healthSeverity(75, 75),
			50,
			0.65d);
		double atFifty = ProceduralRenderer.lowHealthTintResponse(
			healthSeverity(50, 75),
			50,
			0.65d);
		double atTen = ProceduralRenderer.lowHealthTintResponse(
			healthSeverity(10, 75),
			50,
			0.65d);
		double atOne = ProceduralRenderer.lowHealthTintResponse(
			healthSeverity(1, 75),
			50,
			0.65d);

		assertEquals("Threshold tint", 0.5d * 0.14d * Math.sqrt(0.65d), atThreshold, DELTA);
		assertTrue("50% tint: " + atFifty, atFifty > 0.17d && atFifty < 0.19d);
		assertTrue("10% tint: " + atTen, atTen > 0.29d && atTen < 0.31d);
		assertTrue("1% tint: " + atOne, atOne > 0.39d && atOne < 0.41d);
		assertTrue(atTen > atFifty + 0.10d);
		assertTrue(atOne > atTen + 0.09d);

		assertEquals(0, ProceduralRenderer.lowHealthTintResponse(1, 0, 1), DELTA);
		assertEquals(0, ProceduralRenderer.lowHealthTintResponse(1, 100, 0), DELTA);
		assertEquals(0.5d,
			ProceduralRenderer.lowHealthTintResponse(1, 50, 1), DELTA);
		assertEquals(1.0d,
			ProceduralRenderer.lowHealthTintResponse(1, 100, 1), DELTA);
		assertEquals(
			ProceduralRenderer.lowHealthTintResponse(1, 100, 0.25d) * 0.5d,
			ProceduralRenderer.lowHealthTintResponse(1, 50, 0.25d),
			DELTA);

		double previous = 0;
		for (int step = 0; step <= 100; step++)
		{
			double current = ProceduralRenderer.lowHealthTintResponse(
				step / 100.0d,
				50,
				0.65d);
			assertTrue("Tint decreased at severity " + step, current + DELTA >= previous);
			previous = current;
		}
	}

	@Test
	public void severityResponseSeparatesMildAndCriticalStates()
	{
		assertEquals(0, ProceduralRenderer.severityResponse(-1, 65), DELTA);
		assertEquals(1, ProceduralRenderer.severityResponse(2, 65), DELTA);
		assertEquals(0.20d, ProceduralRenderer.severityResponse(0.20d, 0), DELTA);
		assertEquals(0.20d, ProceduralRenderer.severityResponse(0.20d, 100), DELTA);
		assertTrue(ProceduralRenderer.severityResponse(0.80d, 100) > 0.80d);

		double previous = 0;
		for (int step = 0; step <= 100; step++)
		{
			double current = ProceduralRenderer.severityResponse(step / 100.0d, 65);
			assertTrue(current + DELTA >= previous);
			previous = current;
		}

		assertEquals(0, ProceduralRenderer.distressResponse(0.20d), DELTA);
		assertTrue(ProceduralRenderer.distressResponse(0.60d) > 0);
		assertEquals(1, ProceduralRenderer.distressResponse(1), DELTA);
		assertEquals(0, ProceduralRenderer.activeBaseResponse(0), DELTA);
		assertTrue(ProceduralRenderer.activeBaseResponse(0.20d) > 0.20d);
		assertEquals(1, ProceduralRenderer.activeBaseResponse(1), DELTA);
	}

	@Test
	public void featherControlsOneMonotonicContour()
	{
		assertEquals(1, ProceduralRenderer.contourWeight(0, 100, 0), DELTA);
		assertEquals(0, ProceduralRenderer.contourWeight(100, 100, 0), DELTA);
		assertEquals(0, ProceduralRenderer.contourWeight(Double.NaN, 100, 50), DELTA);
		assertEquals(0, ProceduralRenderer.contourWeight(20, -1, 50), DELTA);

		double crispMiddle = ProceduralRenderer.contourWeight(50, 100, 0);
		double softMiddle = ProceduralRenderer.contourWeight(50, 100, 100);
		assertEquals(1, crispMiddle, DELTA);
		assertTrue(softMiddle < crispMiddle);

		for (int feather : new int[] {0, 25, 75, 100})
		{
			double previous = 1;
			for (int depth = 0; depth <= 100; depth++)
			{
				double current = ProceduralRenderer.contourWeight(depth, 100, feather);
				assertTrue(current <= previous + DELTA);
				previous = current;
			}
		}

	}

	@Test
	public void contourIsAnExactRoundedRectangleWithFlatSides()
	{
		int width = 321;
		int height = 183;
		double centerX = (width - 1) * 0.5d;
		double centerY = (height - 1) * 0.5d;
		double radius = CONTOUR_CORNER_RADIUS_FRACTION * Math.min(centerX, centerY);
		double flatHalfWidth = centerX - radius;
		double flatHalfHeight = centerY - radius;

		assertEquals(0, contourDepth(width, height, 0, centerY), DELTA);
		assertEquals(0, contourDepth(width, height, width - 1, centerY), DELTA);
		assertEquals(0, contourDepth(width, height, 0, centerY - flatHalfHeight * 0.75d), DELTA);
		assertEquals(0, contourDepth(width, height, 0, centerY + flatHalfHeight * 0.75d), DELTA);
		assertEquals(0, contourDepth(width, height, centerX - flatHalfWidth * 0.75d, 0), DELTA);
		assertEquals(0, contourDepth(width, height, centerX + flatHalfWidth * 0.75d, 0), DELTA);

		assertEquals(20, contourDepth(width, height, 20, centerY), DELTA);
		assertEquals(20, contourDepth(width, height, centerX, 20), DELTA);
		assertEquals(Math.min(centerX, centerY), contourDepth(width, height, centerX, centerY), DELTA);

		double arcOffset = radius / Math.sqrt(2);
		double arcX = centerX + flatHalfWidth + arcOffset;
		double arcY = centerY + flatHalfHeight + arcOffset;
		assertEquals(0, contourDepth(width, height, arcX, arcY), DELTA);

		double expectedCornerDepth = radius * (1 - Math.sqrt(2));
		assertEquals(expectedCornerDepth, contourDepth(width, height, 0, 0), DELTA);
		assertEquals(expectedCornerDepth, contourDepth(width, height, width - 1, height - 1), DELTA);
		assertEquals(
			contourDepth(width, height, 23.5d, 54.25d),
			contourDepth(width, height, width - 1 - 23.5d, height - 1 - 54.25d),
			DELTA);
	}

	@Test
	public void cornerOpacityKeepsFlatSidesStrongAndRaisesOnlyRoundedCorners()
	{
		int width = 321;
		int height = 183;
		double centerX = (width - 1) * 0.5d;
		double centerY = (height - 1) * 0.5d;
		double radius = CONTOUR_CORNER_RADIUS_FRACTION * Math.min(centerX, centerY);
		double flatHalfWidth = centerX - radius;

		assertEquals(CONTOUR_SIDE_OPACITY,
			ProceduralRenderer.contourCornerOpacity(width, height, 0, centerY), DELTA);
		assertEquals(CONTOUR_SIDE_OPACITY,
			ProceduralRenderer.contourCornerOpacity(width, height, centerX, 0), DELTA);
		assertEquals(CONTOUR_SIDE_OPACITY,
			ProceduralRenderer.contourCornerOpacity(
				width,
				height,
				centerX + flatHalfWidth * 0.75d,
				0), DELTA);
		assertEquals(1, ProceduralRenderer.contourCornerOpacity(width, height, 0, 0), DELTA);
		assertEquals(1,
			ProceduralRenderer.contourCornerOpacity(width, height, width - 1, height - 1), DELTA);

		double halfwayX = centerX + flatHalfWidth + radius * 0.5d;
		double halfwayDepth = contourDepth(width, height, halfwayX, 0);
		double maximumOutsideDepth = radius * (Math.sqrt(2) - 1);
		double cornerProgress = Math.min(1, Math.max(0, -halfwayDepth / maximumOutsideDepth));
		double expectedHalfwayOpacity = CONTOUR_SIDE_OPACITY
			+ (1 - CONTOUR_SIDE_OPACITY) * smootherstepForTest(cornerProgress);
		double halfwayOpacity = ProceduralRenderer.contourCornerOpacity(
			width,
			height,
			halfwayX,
			0);
		assertEquals(expectedHalfwayOpacity, halfwayOpacity, DELTA);
		assertTrue(halfwayOpacity > CONTOUR_SIDE_OPACITY);
		assertTrue(halfwayOpacity < 1);

		double previous = CONTOUR_SIDE_OPACITY;
		for (int step = 0; step <= 32; step++)
		{
			double x = centerX + centerX * step / 32.0d;
			double current = ProceduralRenderer.contourCornerOpacity(width, height, x, 0);
			assertTrue("Corner opacity fell at step " + step, current + DELTA >= previous);
			assertTrue(current >= CONTOUR_SIDE_OPACITY - DELTA);
			assertTrue(current <= 1 + DELTA);
			previous = current;
		}
	}

	@Test
	public void motionOffKeepsHealthPulseAndRasterStatic()
	{
		assertEquals(1.0d, ProceduralRenderer.healthPulse(0, 0.8, 0, 50), DELTA);
		assertEquals(1.0d, ProceduralRenderer.healthPulse(1234.5, 0.8, 0, 50), DELTA);

		double animated = ProceduralRenderer.healthPulse(0.2, 0.8, 100, 50);
		assertTrue(animated >= 0.86d && animated <= 1.0d);

		StatusEffects health = effects(StatusEffect.LOW_HEALTH, 0.9d);
		assertArrayEquals(pixels(render(health, STATIC_CONFIG, 1.0)), pixels(render(health, STATIC_CONFIG, 999.0)));
	}

	@Test
	public void maximumMotionProducesVisibleChangeWithoutExposingThePerimeter()
	{
		StatusEffects poison = effects(StatusEffect.POISON, 1.0d);
		BufferedImage first = render(337, 193, poison, MAX_MOTION_CONFIG, 0.0d, 0);
		BufferedImage second = render(337, 193, poison, MAX_MOTION_CONFIG, 0.83d, 0);

		assertTrue(differingPixelCount(first, second) > 2_000);
		assertOuterPerimeterChanged(first, 0);
		assertOuterPerimeterChanged(second, 0);
	}

	@Test
	public void freezeRemainsByteIdenticalAcrossTimeAtMaximumMotion()
	{
		ProceduralRenderer renderer = new ProceduralRenderer();
		StatusEffects freeze = effects(StatusEffect.FREEZE, 1.0d);
		BufferedImage first = renderTransparent(renderer, freeze, MAX_MOTION_CONFIG, 0.0d);
		BufferedImage second = renderTransparent(renderer, freeze, MAX_MOTION_CONFIG, 17.25d);
		BufferedImage third = renderTransparent(renderer, freeze, MAX_MOTION_CONFIG, 9_999.0d);

		assertArrayEquals(pixels(first), pixels(second));
		assertArrayEquals(pixels(first), pixels(third));
	}

	@Test
	public void identicalInputsProduceIdenticalRasters()
	{
		StatusEffects effects = new StatusEffects(0.4, 0.7, 0, 0, 0.8, 0.9);
		BufferedImage first = render(effects, STATIC_CONFIG, 9.25);
		BufferedImage second = render(effects, STATIC_CONFIG, 9.25);

		assertArrayEquals(pixels(first), pixels(second));
	}

	@Test
	public void sampledTransformMatchesEquivalentCanvasTransform()
	{
		int canvasWidth = 337;
		int canvasHeight = 193;
		int sampledWidth = 113;
		int sampledHeight = 65;
		double scaleX = canvasWidth / (double) sampledWidth;
		double scaleY = canvasHeight / (double) sampledHeight;

		AffineTransform canvasTransform = new AffineTransform();
		canvasTransform.translate(174.5d, 92.0d);
		canvasTransform.rotate(0.13d);
		canvasTransform.scale(1.08d, 0.96d);
		canvasTransform.translate(-168.5d, -96.5d);
		AffineTransform sampledTransform = ProceduralRenderer.toSampledTransform(
			canvasTransform,
			canvasWidth,
			canvasHeight,
			sampledWidth,
			sampledHeight);

		Point2D.Double[] points =
		{
			new Point2D.Double(0, 0),
			new Point2D.Double(24.25d, 17.75d),
			new Point2D.Double(sampledWidth - 1, sampledHeight - 1)
		};
		for (Point2D.Double sampledPoint : points)
		{
			Point2D expected = canvasTransform.transform(
				new Point2D.Double(sampledPoint.x * scaleX, sampledPoint.y * scaleY),
				null);
			Point2D actualSampled = sampledTransform.transform(sampledPoint, null);
			assertEquals(expected.getX(), actualSampled.getX() * scaleX, DELTA);
			assertEquals(expected.getY(), actualSampled.getY() * scaleY, DELTA);
		}

		assertTrue(ProceduralRenderer.toSampledTransform(
			null,
			canvasWidth,
			canvasHeight,
			sampledWidth,
			sampledHeight).isIdentity());
	}

	@Test
	public void reusedSampledFrameDoesNotGhostThePreviousEffect()
	{
		ProceduralRenderer reused = new ProceduralRenderer();
		renderTransparent(reused, effects(StatusEffect.POISON, 1.0d), STATIC_CONFIG, 0.25d);
		BufferedImage actual = renderTransparent(
			reused,
			effects(StatusEffect.FREEZE, 0.82d),
			STATIC_CONFIG,
			1.75d);
		BufferedImage expected = renderTransparent(
			effects(StatusEffect.FREEZE, 0.82d),
			STATIC_CONFIG,
			1.75d);

		assertArrayEquals(pixels(expected), pixels(actual));
	}

	@Test
	public void stableCompositionsReuseOneFullResolutionUpscale()
	{
		ProceduralRenderer renderer = new ProceduralRenderer();
		StatusEffects poison = effects(StatusEffect.POISON, 0.82d);
		BufferedImage first = renderTransparent(renderer, poison, STATIC_CONFIG, 0);
		BufferedImage second = renderTransparent(renderer, poison, STATIC_CONFIG, 9999);

		assertArrayEquals(pixels(first), pixels(second));
		assertEquals(1, renderer.getStableUpscaleBuildCount());

		renderTransparent(renderer, effects(StatusEffect.POISON, 0.91d), STATIC_CONFIG, 9999);
		assertEquals(2, renderer.getStableUpscaleBuildCount());

		renderTransparent(renderer, poison, MAX_MOTION_CONFIG, 9999);
		assertEquals(2, renderer.getStableUpscaleBuildCount());
	}

	@Test
	public void stableCachedContourCompositesOverTheCurrentCanvas()
	{
		ProceduralRenderer reused = new ProceduralRenderer();
		StatusEffects poison = effects(StatusEffect.POISON, 0.82d);
		render(reused, WIDTH, HEIGHT, poison, STATIC_CONFIG, 0, 0xff17120f);
		BufferedImage actual = render(reused, WIDTH, HEIGHT, poison, STATIC_CONFIG, 9999, 0xff213047);
		BufferedImage expected = render(WIDTH, HEIGHT, poison, STATIC_CONFIG, 9999, 0xff213047);

		assertArrayEquals(pixels(expected), pixels(actual));
		assertEquals(1, reused.getStableUpscaleBuildCount());
	}

	@Test
	public void staticFreezeCanCacheAtMaximumMotionButTransientsDoNot()
	{
		ProceduralRenderer freezeRenderer = new ProceduralRenderer();
		StatusEffects freeze = effects(StatusEffect.FREEZE, 1.0d);
		renderTransparent(freezeRenderer, freeze, MAX_MOTION_CONFIG, 0);
		renderTransparent(freezeRenderer, freeze, MAX_MOTION_CONFIG, 9999);
		assertEquals(1, freezeRenderer.getStableUpscaleBuildCount());
		assertEquals(1, freezeRenderer.getFreezeDetailBuildCount());
		assertEquals((long) WIDTH * HEIGHT, freezeRenderer.getFreezeDetailPixelCount());
		renderTransparent(freezeRenderer, StatusEffects.NONE, MAX_MOTION_CONFIG, 9999);
		assertEquals(0, freezeRenderer.getFreezeDetailPixelCount());

		ProceduralRenderer transientRenderer = new ProceduralRenderer();
		StatusEffects damage = effects(StatusEffect.DAMAGE, 1.0d);
		renderTransparent(transientRenderer, damage, STATIC_CONFIG, 0);
		renderTransparent(transientRenderer, damage, STATIC_CONFIG, 0);
		assertEquals(0, transientRenderer.getStableUpscaleBuildCount());
	}

	@Test
	public void resizeAndReturnMatchesAFreshRenderer()
	{
		ProceduralRenderer reused = new ProceduralRenderer();
		StatusEffects poison = effects(StatusEffect.POISON, 1.0d);
		render(reused, 337, 193, poison, MAX_MOTION_CONFIG, 0.83d, 0);
		render(reused, 1280, 720, poison, MAX_MOTION_CONFIG, 0.83d, 0);
		BufferedImage actual = render(reused, 337, 193, poison, MAX_MOTION_CONFIG, 0.83d, 0);
		BufferedImage expected = render(337, 193, poison, MAX_MOTION_CONFIG, 0.83d, 0);

		assertArrayEquals(pixels(expected), pixels(actual));
		assertEquals(1, reused.getCachedContourCount());
	}

	@Test
	public void expandedEffectStackAddressesAndRendersEveryChannel()
	{
		for (StatusEffect active : StatusEffect.values())
		{
			StatusEffects channel = effects(active, 0.73d);
			assertEquals(0.73d, channel.get(active), DELTA);
			assertFalse(channel.isEmpty());

			for (StatusEffect other : StatusEffect.values())
			{
				if (other != active)
				{
					assertEquals(0, channel.get(other), DELTA);
				}
			}

			BufferedImage rendered = renderTransparent(channel, NO_FLASH_CONFIG, 0.25d);
			assertTrue("No rendered pixels for " + active, alphaSum(rendered) > 0);
		}
	}

	@Test
	public void everyEffectUsesAContinuousEdgeAndClearCenter()
	{
		for (EffectPreview preview : activePreviews())
		{
			BufferedImage image = render(StatusEffects.preview(preview), STATIC_CONFIG, 3.0);
			assertEquals("Center changed for " + preview, BACKGROUND, image.getRGB(WIDTH / 2, HEIGHT / 2));
			assertTrue("Edge did not change for " + preview, changedBorderPixelCount(image, 32) > 100);
			assertOuterPerimeterChanged(image, BACKGROUND);
		}
	}

	@Test
	public void oddCanvasHasNoFormerBandJoinOrCornerHole()
	{
		int width = 337;
		int height = 193;
		BufferedImage image = render(
			width,
			height,
			StatusEffects.preview(EffectPreview.POISON),
			STATIC_CONFIG,
			0,
			0);
		assertOuterPerimeterChanged(image, 0);

		for (int x : new int[] {0, 1, width / 2, width - 2, width - 1})
		{
			assertTrue(alpha(image.getRGB(x, 0)) > 0);
			assertTrue(alpha(image.getRGB(x, height - 1)) > 0);
		}
		for (int y : new int[] {0, 1, height / 2, height - 2, height - 1})
		{
			assertTrue(alpha(image.getRGB(0, y)) > 0);
			assertTrue(alpha(image.getRGB(width - 1, y)) > 0);
		}
	}

	@Test
	public void edgeDepthAndMaterialScaleRemainResponsiveAtHighResolution()
	{
		assertEquals(0.80d, ProceduralRenderer.materialScale(320, 180), DELTA);
		assertEquals(1.0d, ProceduralRenderer.materialScale(1280, 720), DELTA);
		assertEquals(1.5d, ProceduralRenderer.materialScale(1920, 1080), DELTA);
		assertEquals(2.40d, ProceduralRenderer.materialScale(7680, 4320), DELTA);

		assertDepthRangeScales(320, 180);
		assertDepthRangeScales(1920, 1080);
	}

	@Test
	public void mediumAndCriticalStatusStatesEscalateClearly()
	{
		HealthStatusOverlaysConfig config = rendererConfig(35, 0, 0, 0, 0);
		StatusEffect[] statuses =
		{
			StatusEffect.DISEASE,
			StatusEffect.POISON,
			StatusEffect.VENOM,
			StatusEffect.LOW_HEALTH
		};

		for (StatusEffect status : statuses)
		{
			BufferedImage mild = renderTransparent(effects(status, 0.20d), config, 0);
			BufferedImage medium = renderTransparent(effects(status, 0.60d), config, 0);
			BufferedImage critical = renderTransparent(effects(status, 1.0d), config, 0);
			long mildAlpha = alphaSum(mild);
			long mediumAlpha = alphaSum(medium);
			long criticalAlpha = alphaSum(critical);

			assertTrue(status + " medium alpha: " + mediumAlpha + " vs " + mildAlpha,
				mediumAlpha >= mildAlpha * 2);
			assertTrue(status + " critical alpha: " + criticalAlpha + " vs " + mediumAlpha,
				criticalAlpha >= mediumAlpha * 1.20d);
			assertTrue(status + " medium peak alpha",
				maximumAlpha(medium) >= maximumAlpha(mild) + 35);
			assertTrue(status + " critical peak alpha",
				maximumAlpha(critical) >= maximumAlpha(medium) + 20);
			assertEquals("Mild center changed for " + status, 0, mild.getRGB(WIDTH / 2, HEIGHT / 2));
			assertEquals("Critical center changed for " + status, 0, critical.getRGB(WIDTH / 2, HEIGHT / 2));
		}
	}

	@Test
	public void fortyNineOfSeventyOneHealthIsClearlyRenderedAtAnEightyPercentThreshold()
	{
		double severity = PlayerStatus.thresholdDangerStrength(49, 71, 80);
		assertTrue(severity > PlayerStatus.VISIBLE_DANGER_FLOOR);

		BufferedImage image = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, severity),
			OPAQUE_CONFIG,
			0);
		assertTrue("Low-health alpha sum: " + alphaSum(image), alphaSum(image) > 100_000);
		assertTrue("Visible low-health pixels: " + pixelCountAtLeast(image, 12),
			pixelCountAtLeast(image, 12) > 1_000);
	}

	@Test
	public void defaultHealthWarningClearlySeparatesFiftyTenAndOnePercent()
	{
		HealthStatusOverlaysConfig defaults = new HealthStatusOverlaysConfig()
		{
		};
		BufferedImage atThreshold = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, healthSeverity(75, 75)),
			defaults,
			0);
		BufferedImage atFifty = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, healthSeverity(50, 75)),
			defaults,
			0);
		BufferedImage atTen = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, healthSeverity(10, 75)),
			defaults,
			0);
		BufferedImage atOne = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, healthSeverity(1, 75)),
			defaults,
			0);

		long thresholdAlpha = alphaSum(atThreshold);
		long fiftyAlpha = alphaSum(atFifty);
		long tenAlpha = alphaSum(atTen);
		long oneAlpha = alphaSum(atOne);
		assertTrue("Threshold raster missing", thresholdAlpha > 0);
		assertTrue("Threshold raster too strong: " + thresholdAlpha + "/" + fiftyAlpha,
			thresholdAlpha * 2 < fiftyAlpha);
		assertTrue("50% to 10% alpha: " + fiftyAlpha + "/" + tenAlpha,
			tenAlpha > fiftyAlpha * 1.45d);
		assertTrue("10% to 1% alpha: " + tenAlpha + "/" + oneAlpha,
			oneAlpha > tenAlpha * 1.15d);

		int thresholdCenter = alpha(atThreshold.getRGB(WIDTH / 2, HEIGHT / 2));
		int fiftyCenter = alpha(atFifty.getRGB(WIDTH / 2, HEIGHT / 2));
		int tenCenter = alpha(atTen.getRGB(WIDTH / 2, HEIGHT / 2));
		int oneCenter = alpha(atOne.getRGB(WIDTH / 2, HEIGHT / 2));
		assertTrue("Threshold center presence: " + thresholdCenter,
			Math.abs(thresholdCenter - 14) <= 1);
		assertTrue("50% center presence: " + fiftyCenter, Math.abs(fiftyCenter - 46) <= 2);
		assertTrue("50% to 10% center: " + fiftyCenter + "/" + tenCenter,
			tenCenter >= fiftyCenter + 20);
		assertTrue("10% to 1% center: " + tenCenter + "/" + oneCenter,
			oneCenter >= tenCenter + 12);
		assertTrue("10% center presence: " + tenCenter, Math.abs(tenCenter - 76) <= 2);
		assertTrue("1% center presence: " + oneCenter, Math.abs(oneCenter - 102) <= 2);
	}

	@Test
	public void tintIsCriticalOnlyUsesDominantColorAndDoesNotChangeCache()
	{
		ProceduralRenderer renderer = new ProceduralRenderer();
		BufferedImage clear = renderTransparent(renderer, effects(StatusEffect.POISON, 1.0d), STATIC_CONFIG, 0);
		assertEquals(0, clear.getRGB(WIDTH / 2, HEIGHT / 2));
		assertEquals(1, renderer.getCachedContourCount());

		BufferedImage mild = renderTransparent(renderer, effects(StatusEffect.POISON, 0.20d), TINT_CONFIG, 0);
		BufferedImage serious = renderTransparent(renderer, effects(StatusEffect.POISON, 0.70d), TINT_CONFIG, 0);
		BufferedImage critical = renderTransparent(renderer, effects(StatusEffect.POISON, 1.0d), TINT_CONFIG, 0);
		assertEquals(0, alpha(mild.getRGB(WIDTH / 2, HEIGHT / 2)));
		assertTrue(alpha(serious.getRGB(WIDTH / 2, HEIGHT / 2)) > 0);
		assertTrue(alpha(serious.getRGB(WIDTH / 2, HEIGHT / 2)) < alpha(critical.getRGB(WIDTH / 2, HEIGHT / 2)));
		Color tint = new Color(critical.getRGB(WIDTH / 2, HEIGHT / 2), true);
		assertTrue(tint.getGreen() > tint.getRed());
		assertTrue(tint.getGreen() > tint.getBlue());
		assertEquals(1, renderer.getCachedContourCount());
	}

	@Test
	public void opaqueLayersAreNotSilentlyScaled()
	{
		StatusEffects all = new StatusEffects(1, 1, 1, 1, 1, 1, 1, 1, 1);
		BufferedImage image = renderTransparent(all, OPAQUE_CONFIG, 2.0);

		int maximumAlpha = 0;
		for (int pixel : pixels(image))
		{
			maximumAlpha = Math.max(maximumAlpha, alpha(pixel));
		}
		assertEquals(255, maximumAlpha);
	}

	@Test
	public void damageFlashChangesTheCenterButOtherTransientEffectsDoNotTintIt()
	{
		BufferedImage withoutFlash = renderTransparent(
			effects(StatusEffect.DAMAGE, 1.0d),
			NO_FLASH_CONFIG,
			0);
		assertEquals(0, alpha(withoutFlash.getRGB(WIDTH / 2, HEIGHT / 2)));
		assertOuterPerimeterChanged(withoutFlash, 0);

		BufferedImage withFlash = renderTransparent(
			effects(StatusEffect.DAMAGE, 1.0d),
			FLASH_CONFIG,
			0);
		Color center = new Color(withFlash.getRGB(WIDTH / 2, HEIGHT / 2), true);
		assertTrue(center.getAlpha() > 0);
		assertTrue(center.getRed() > center.getGreen());
		assertTrue(center.getRed() > center.getBlue());

		BufferedImage maximumFlash = renderTransparent(
			effects(StatusEffect.DAMAGE, 1.0d),
			FULL_FLASH_CONFIG,
			0);
		assertEquals(255, alpha(maximumFlash.getRGB(WIDTH / 2, HEIGHT / 2)));

		BufferedImage poisonTick = renderTransparent(
			effects(StatusEffect.POISON_TICK, 1.0d),
			FLASH_CONFIG,
			0);
		BufferedImage venomTick = renderTransparent(
			effects(StatusEffect.VENOM_TICK, 1.0d),
			FLASH_CONFIG,
			0);
		assertEquals(0, alpha(poisonTick.getRGB(WIDTH / 2, HEIGHT / 2)));
		assertEquals(0, alpha(venomTick.getRGB(WIDTH / 2, HEIGHT / 2)));
	}

	@Test
	public void damageFlashFadeProvidesSmoothSixtyHertzAlphaProgression()
	{
		int durationMillis = 650;
		ImpactTracker tracker = new ImpactTracker();
		assertTrue(tracker.triggerSeverity(1.0d, 0, durationMillis));
		ProceduralRenderer renderer = new ProceduralRenderer();
		boolean[] observedAlpha = new boolean[256];
		int previousAlpha = 256;
		int peakAlpha = 0;
		int finalAlpha = -1;
		for (int frame = 0; frame <= 39; frame++)
		{
			long nowNanos = frame * 1_000_000_000L / 60L;
			double strength = tracker.strength(nowNanos, durationMillis, 100);
			BufferedImage image = renderTransparent(
				renderer,
				effects(StatusEffect.DAMAGE, strength),
				FULL_FLASH_CONFIG,
				nowNanos / 1_000_000_000.0d);
			int currentAlpha = alpha(image.getRGB(WIDTH / 2, HEIGHT / 2));
			assertTrue("Flash alpha increased at frame " + frame, currentAlpha <= previousAlpha);
			observedAlpha[currentAlpha] = true;
			peakAlpha = Math.max(peakAlpha, currentAlpha);
			previousAlpha = currentAlpha;
			finalAlpha = currentAlpha;
		}

		int distinctLevels = 0;
		for (boolean observed : observedAlpha)
		{
			if (observed)
			{
				distinctLevels++;
			}
		}
		assertEquals(255, peakAlpha);
		assertEquals(0, finalAlpha);
		assertTrue("Distinct center alpha levels: " + distinctLevels, distinctLevels >= 35);
	}

	@Test
	public void contourCacheKeepsOneCurrentRasterPerEffect()
	{
		ProceduralRenderer renderer = new ProceduralRenderer();
		render(renderer, effects(StatusEffect.POISON, 0.3d), STATIC_CONFIG, 1.0);
		assertEquals(1, renderer.getCachedContourCount());
		long originalPoisonPixels = renderer.getCachedPixelCount();
		render(renderer, effects(StatusEffect.POISON, 1.0d), STATIC_CONFIG, 200.0);
		assertEquals(1, renderer.getCachedContourCount());
		assertEquals(originalPoisonPixels, renderer.getCachedPixelCount());
		render(renderer, effects(StatusEffect.POISON, 1.0d), TINT_CONFIG, 2.0);
		assertEquals(1, renderer.getCachedContourCount());
		assertEquals(originalPoisonPixels, renderer.getCachedPixelCount());
		render(renderer, effects(StatusEffect.FREEZE, 1.0d), STATIC_CONFIG, 2.0);
		assertEquals(2, renderer.getCachedContourCount());

		HealthStatusOverlaysConfig noSplatter = rendererConfig(20, 0, 0, 0, 0);
		HealthStatusOverlaysConfig fullSplatter = rendererConfig(20, 0, 0, 0, 100);
		render(renderer, effects(StatusEffect.LOW_HEALTH, 1.0d), noSplatter, 2.0);
		assertEquals(3, renderer.getCachedContourCount());
		render(renderer, effects(StatusEffect.LOW_HEALTH, 1.0d), fullSplatter, 2.0);
		assertEquals(3, renderer.getCachedContourCount());

		HealthStatusOverlaysConfig differentFeather = new HealthStatusOverlaysConfig()
		{
			@Override
			public int effectIntensity()
			{
				return 100;
			}

			@Override
			public int edgeDepth()
			{
				return 20;
			}

			@Override
			public int screenTint()
			{
				return 0;
			}

			@Override
			public int motionStrength()
			{
				return 0;
			}
		};
		render(renderer, effects(StatusEffect.POISON, 1.0d), differentFeather, 2.0);
		assertEquals(3, renderer.getCachedContourCount());

		for (int i = 0; i < 20; i++)
		{
			render(renderer, 120 + i, 90 + i, effects(StatusEffect.DISEASE, 1), STATIC_CONFIG, 0, 0);
		}
		assertEquals(4, renderer.getCachedContourCount());
		assertTrue(renderer.getCachedContourCount() <= StatusEffect.values().length);
		assertTrue(renderer.getCachedPixelCount() > 0);
		renderer.clearCache();
		assertEquals(0, renderer.getCachedContourCount());
		assertEquals(0, renderer.getCachedPixelCount());
	}

	@Test
	public void materialsProduceDifferentRastersEvenWithTheSameColor()
	{
		StatusEffect[] materials =
		{
			StatusEffect.DISEASE,
			StatusEffect.POISON,
			StatusEffect.VENOM,
			StatusEffect.LOW_PRAYER,
			StatusEffect.LOW_HEALTH,
			StatusEffect.FREEZE
		};
		int[] hashes = new int[materials.length];
		for (int i = 0; i < materials.length; i++)
		{
			hashes[i] = Arrays.hashCode(pixels(renderTransparent(
				effects(materials[i], 1.0d),
				MONOCHROME_CONFIG,
				1.0d)));
		}

		for (int first = 0; first < hashes.length; first++)
		{
			for (int second = first + 1; second < hashes.length; second++)
			{
				assertNotEquals(materials[first] + " matched " + materials[second], hashes[first], hashes[second]);
			}
		}
	}

	@Test
	public void prayerUsesNearWhiteAntialiasedSymbolsOverPurpleVignette()
	{
		int width = 640;
		int height = 360;
		StatusEffects prayer = effects(StatusEffect.LOW_PRAYER, 1.0d);
		BufferedImage vignetteOnly = render(
			width,
			height,
			prayer,
			prayerConfig(new Color(0, 0, 0, 0)),
			0,
			0);
		BufferedImage withSymbols = render(
			width,
			height,
			prayer,
			prayerConfig(PRAYER_SYMBOL),
			0,
			0);

		int purplePixels = 0;
		int nearWhitePixels = 0;
		int intermediateSymbolPixels = 0;
		int closestSymbolDistance = Integer.MAX_VALUE;
		int[] vignettePixels = pixels(vignetteOnly);
		int[] symbolPixels = pixels(withSymbols);
		for (int i = 0; i < symbolPixels.length; i++)
		{
			Color vignette = new Color(vignettePixels[i], true);
			Color symbol = new Color(symbolPixels[i], true);
			if (vignette.getAlpha() > 12
				&& vignette.getBlue() > vignette.getRed() + 15
				&& vignette.getRed() > vignette.getGreen())
			{
				purplePixels++;
			}

			int configuredDistance = Math.abs(symbol.getRed() - PRAYER_SYMBOL.getRed())
				+ Math.abs(symbol.getGreen() - PRAYER_SYMBOL.getGreen())
				+ Math.abs(symbol.getBlue() - PRAYER_SYMBOL.getBlue());
			closestSymbolDistance = Math.min(closestSymbolDistance, configuredDistance);
			if (symbol.getAlpha() > 180
				&& symbol.getRed() >= 225
				&& symbol.getGreen() >= 230
				&& symbol.getBlue() >= 225)
			{
				nearWhitePixels++;
			}

			int difference = pixelDistance(vignettePixels[i], symbolPixels[i]);
			if (difference >= 6 && difference <= 220)
			{
				intermediateSymbolPixels++;
			}
		}

		assertTrue("Purple pixels: " + purplePixels, purplePixels > 2_000);
		assertTrue("Near-white pixels: " + nearWhitePixels, nearWhitePixels > 40);
		assertTrue("Closest symbol distance: " + closestSymbolDistance, closestSymbolDistance < 24);
		assertTrue("Intermediate symbol pixels: " + intermediateSymbolPixels, intermediateSymbolPixels > 100);
	}

	@Test
	public void prayerMarksFadeInAlreadyFallingAtEveryMotionSetting()
	{
		assertEquals(0.60d, ProceduralRenderer.prayerMotionSpeed(0), DELTA);
		assertEquals(0.95d, ProceduralRenderer.prayerMotionSpeed(0.25d), DELTA);
		assertEquals(2.0d, ProceduralRenderer.prayerMotionSpeed(1), DELTA);

		assertEquals(0.18d, ProceduralRenderer.prayerTravel(0), DELTA);
		assertEquals(0.221d, ProceduralRenderer.prayerTravel(0.05d), DELTA);
		assertEquals(0.262d, ProceduralRenderer.prayerTravel(0.10d), DELTA);
		assertTrue(ProceduralRenderer.prayerTravel(0.051d)
			> ProceduralRenderer.prayerTravel(0.05d));

		assertEquals(0, ProceduralRenderer.prayerFade(0), DELTA);
		assertEquals(0.5d, ProceduralRenderer.prayerFade(0.05d), DELTA);
		assertEquals(1, ProceduralRenderer.prayerFade(0.10d), DELTA);
		assertEquals(1, ProceduralRenderer.prayerFade(0.68d), DELTA);
		assertEquals(0, ProceduralRenderer.prayerFade(1), DELTA);
	}

	@Test
	public void prayerMarksContinueFallingWhenAmbientTextureMotionIsZero()
	{
		StatusEffects prayer = effects(StatusEffect.LOW_PRAYER, 1.0d);
		BufferedImage first = renderTransparent(prayer, prayerConfig(PRAYER_SYMBOL), 0);
		BufferedImage sameTime = renderTransparent(prayer, prayerConfig(PRAYER_SYMBOL), 0);
		BufferedImage later = renderTransparent(prayer, prayerConfig(PRAYER_SYMBOL), 1.2d);

		assertArrayEquals(pixels(first), pixels(sameTime));
		assertNotEquals(Arrays.hashCode(pixels(first)), Arrays.hashCode(pixels(later)));
	}

	@Test
	public void healthSplatterChangesCriticalHealthMaterial()
	{
		BufferedImage clean = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, 1.0d),
			rendererConfig(35, 0, 0, 0, 0),
			0);
		BufferedImage splattered = renderTransparent(
			effects(StatusEffect.LOW_HEALTH, 1.0d),
			rendererConfig(35, 0, 0, 0, 100),
			0);
		int changedPixels = differingPixelCount(clean, splattered);
		assertTrue("Changed splatter pixels: " + changedPixels, changedPixels > 60);
		assertTrue("Oversized splatter footprint: " + changedPixels, changedPixels < 1_200);
		assertTrue("Oversized individual splatter",
			maximumDeltaRun(clean, splattered, 8) < 24);
		assertNotEquals(Arrays.hashCode(pixels(clean)), Arrays.hashCode(pixels(splattered)));
	}

	@Test
	public void cachedBloodGeometryStaysStableAcrossCoverageChanges()
	{
		int width = 640;
		int height = 360;
		StatusEffects health = effects(StatusEffect.LOW_HEALTH, 1.0d);
		ProceduralRenderer renderer = new ProceduralRenderer();
		BufferedImage baseline = render(width, height, health, bloodConfig(0, 0), 0, 0);
		BufferedImage lowFirst = render(renderer, width, height, health, bloodConfig(0, 35), 0, 0);
		BufferedImage high = render(renderer, width, height, health, bloodConfig(0, 100), 0, 0);
		BufferedImage lowAgain = render(renderer, width, height, health, bloodConfig(0, 35), 0, 0);
		BufferedImage freshLow = render(width, height, health, bloodConfig(0, 35), 0, 0);

		assertArrayEquals(pixels(lowFirst), pixels(lowAgain));
		assertArrayEquals(pixels(freshLow), pixels(lowAgain));

		int lowFootprint = 0;
		int highFootprint = 0;
		int lowPixelsMissingAtHighCoverage = 0;
		int[] baselinePixels = pixels(baseline);
		int[] lowPixels = pixels(lowFirst);
		int[] highPixels = pixels(high);
		for (int index = 0; index < baselinePixels.length; index++)
		{
			boolean lowBlood = pixelDistance(baselinePixels[index], lowPixels[index]) > 8;
			boolean highBlood = pixelDistance(baselinePixels[index], highPixels[index]) > 8;
			if (lowBlood)
			{
				lowFootprint++;
				if (!highBlood)
				{
					lowPixelsMissingAtHighCoverage++;
				}
			}
			if (highBlood)
			{
				highFootprint++;
			}
		}

		assertTrue("Low-coverage blood footprint: " + lowFootprint, lowFootprint > 60);
		assertTrue("Coverage did not reveal more cached decals: " + lowFootprint + "/" + highFootprint,
			highFootprint > lowFootprint);
		assertEquals("Blood geometry disappeared when coverage increased",
			0,
			lowPixelsMissingAtHighCoverage);
	}

	@Test
	public void bloodDecalsStayFixedWhenAmbientMaterialMoves()
	{
		int width = 640;
		int height = 360;
		StatusEffects health = effects(StatusEffect.LOW_HEALTH, 1.0d);
		BufferedImage withoutDecals = render(width, height, health, bloodConfig(0, 0), 0, 0);
		BufferedImage fixedDecals = render(width, height, health, bloodConfig(0, 100), 0, 0);
		BufferedImage movingFirst = render(width, height, health, bloodConfig(100, 100), 0, 0);
		BufferedImage movingSecond = render(width, height, health, bloodConfig(100, 100), 4.0d, 0);

		int decalPixelsBeyondContour = 0;
		int antialiasedDecalPixels = 0;
		int fixedCorePixels = 0;
		int changedCorePixels = 0;
		int movingFootprintPixels = 0;
		int movingChangedPixels = 0;
		for (int y = 1; y < height - 1; y++)
		{
			for (int x = 1; x < width - 1; x++)
			{
				if (!isBeyondAtmosphericContour(width, height, x, y))
				{
					continue;
				}

				int baseline = withoutDecals.getRGB(x, y);
				int fixed = fixedDecals.getRGB(x, y);
				int first = movingFirst.getRGB(x, y);
				int second = movingSecond.getRGB(x, y);
				int decalDifference = pixelDistance(baseline, fixed);
				if (decalDifference > 8)
				{
					decalPixelsBeyondContour++;
				}
				if (decalDifference >= 8 && decalDifference <= 180)
				{
					antialiasedDecalPixels++;
				}

				if (isSolidDeltaCore(withoutDecals, fixedDecals, x, y, 80))
				{
					fixedCorePixels++;
					if (first != second)
					{
						changedCorePixels++;
					}
				}

				if (pixelDistance(baseline, first) > 8 || pixelDistance(baseline, second) > 8)
				{
					movingFootprintPixels++;
					if (first != second)
					{
						movingChangedPixels++;
					}
				}
			}
		}

		assertTrue("Decal pixels beyond contour: " + decalPixelsBeyondContour,
			decalPixelsBeyondContour > 100);
		assertTrue("Oversized decal footprint beyond contour: " + decalPixelsBeyondContour,
			decalPixelsBeyondContour < 1_600);
		assertTrue("Antialiased decal pixels: " + antialiasedDecalPixels,
			antialiasedDecalPixels > 12);
		assertTrue("Fixed core pixels: " + fixedCorePixels, fixedCorePixels > 30);
		assertTrue("Oversized fixed cores: " + fixedCorePixels, fixedCorePixels < 500);
		assertTrue("Changed core pixels: " + changedCorePixels,
			changedCorePixels * 2 < fixedCorePixels);
		assertTrue("Visible fixed blood footprint: " + movingFootprintPixels,
			movingFootprintPixels > 100);
		assertEquals("Ambient motion moved blood decals", 0, movingChangedPixels);
	}

	@Test
	public void tinyCanvasesAreSafe()
	{

		BufferedImage tiny = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = tiny.createGraphics();
		try
		{
			ProceduralRenderer renderer = new ProceduralRenderer();
			renderer.render(graphics, 0, 0, StatusEffects.preview(EffectPreview.FREEZE), STATIC_CONFIG, 0);
			renderer.render(graphics, 1, 1, StatusEffects.preview(EffectPreview.FREEZE), STATIC_CONFIG, 0);
		}
		finally
		{
			graphics.dispose();
		}
	}

	private static EffectPreview[] activePreviews()
	{
		return new EffectPreview[]
		{
			EffectPreview.DISEASE,
			EffectPreview.POISON,
			EffectPreview.VENOM,
			EffectPreview.LOW_PRAYER,
			EffectPreview.LOW_HEALTH,
			EffectPreview.FREEZE
		};
	}

	private static StatusEffects effects(StatusEffect effect, double strength)
	{
		switch (effect)
		{
			case DISEASE:
				return new StatusEffects(strength, 0, 0, 0, 0, 0);
			case POISON:
				return new StatusEffects(0, strength, 0, 0, 0, 0);
			case VENOM:
				return new StatusEffects(0, 0, strength, 0, 0, 0);
			case LOW_PRAYER:
				return new StatusEffects(0, 0, 0, strength, 0, 0);
			case LOW_HEALTH:
				return new StatusEffects(0, 0, 0, 0, strength, 0);
			case FREEZE:
				return new StatusEffects(0, 0, 0, 0, 0, strength);
			case DAMAGE:
				return new StatusEffects(0, 0, 0, 0, 0, 0, strength, 0, 0);
			case POISON_TICK:
				return new StatusEffects(0, 0, 0, 0, 0, 0, 0, strength, 0);
			case VENOM_TICK:
				return new StatusEffects(0, 0, 0, 0, 0, 0, 0, 0, strength);
			default:
				return StatusEffects.NONE;
		}
	}

	private static HealthStatusOverlaysConfig rendererConfig(
		int edgeDepth,
		int motionStrength,
		int screenTint,
		int damageFlash,
		int healthSplatter)
	{
		return new HealthStatusOverlaysConfig()
		{
			@Override
			public int effectIntensity()
			{
				return 100;
			}

			@Override
			public int edgeDepth()
			{
				return edgeDepth;
			}

			@Override
			public int dangerEscalation()
			{
				return 0;
			}

			@Override
			public int screenTint()
			{
				return screenTint;
			}

			@Override
			public int motionStrength()
			{
				return motionStrength;
			}

			@Override
			public int damageFlash()
			{
				return damageFlash;
			}

			@Override
			public int healthSplatter()
			{
				return healthSplatter;
			}
		};
	}

	private static HealthStatusOverlaysConfig prayerConfig(Color symbolColor)
	{
		return new HealthStatusOverlaysConfig()
		{
			@Override
			public int effectIntensity()
			{
				return 100;
			}

			@Override
			public int edgeDepth()
			{
				return 35;
			}

			@Override
			public int dangerEscalation()
			{
				return 0;
			}

			@Override
			public int screenTint()
			{
				return 0;
			}

			@Override
			public int motionStrength()
			{
				return 0;
			}

			@Override
			public Color lowPrayerColor()
			{
				return PRAYER_VIGNETTE;
			}

			@Override
			public Color prayerSymbolColor()
			{
				return symbolColor;
			}
		};
	}

	private static HealthStatusOverlaysConfig bloodConfig(int motionStrength, int healthSplatter)
	{
		return new HealthStatusOverlaysConfig()
		{
			@Override
			public int effectIntensity()
			{
				return 100;
			}

			@Override
			public int edgeDepth()
			{
				return 4;
			}

			@Override
			public int dangerEscalation()
			{
				return 0;
			}

			@Override
			public int screenTint()
			{
				return 0;
			}

			@Override
			public int motionStrength()
			{
				return motionStrength;
			}

			@Override
			public int healthSplatter()
			{
				return healthSplatter;
			}

			@Override
			public Color lowHealthColor()
			{
				return new Color(154, 28, 34, 255);
			}
		};
	}

	private static BufferedImage render(
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds)
	{
		return render(new ProceduralRenderer(), effects, config, seconds);
	}

	private static BufferedImage render(
		ProceduralRenderer renderer,
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds)
	{
		return render(renderer, WIDTH, HEIGHT, effects, config, seconds, BACKGROUND);
	}

	private static BufferedImage render(
		ProceduralRenderer renderer,
		int width,
		int height,
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds,
		int background)
	{
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			if (background != 0)
			{
				graphics.setColor(new Color(background, true));
				graphics.fillRect(0, 0, width, height);
			}
			renderer.render(graphics, width, height, effects, config, seconds);
		}
		finally
		{
			graphics.dispose();
		}
		return image;
	}

	private static BufferedImage render(
		int width,
		int height,
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds,
		int background)
	{
		return render(new ProceduralRenderer(), width, height, effects, config, seconds, background);
	}

	private static BufferedImage renderTransparent(
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds)
	{
		return renderTransparent(new ProceduralRenderer(), effects, config, seconds);
	}

	private static BufferedImage renderTransparent(
		ProceduralRenderer renderer,
		StatusEffects effects,
		HealthStatusOverlaysConfig config,
		double seconds)
	{
		return render(renderer, WIDTH, HEIGHT, effects, config, seconds, 0);
	}

	private static void assertOuterPerimeterChanged(BufferedImage image, int unchanged)
	{
		int width = image.getWidth();
		int height = image.getHeight();
		for (int x = 0; x < width; x++)
		{
			assertNotEquals("Top perimeter hole at " + x, unchanged, image.getRGB(x, 0));
			assertNotEquals("Bottom perimeter hole at " + x, unchanged, image.getRGB(x, height - 1));
		}
		for (int y = 0; y < height; y++)
		{
			assertNotEquals("Left perimeter hole at " + y, unchanged, image.getRGB(0, y));
			assertNotEquals("Right perimeter hole at " + y, unchanged, image.getRGB(width - 1, y));
		}
	}

	private static void assertDepthRangeScales(int width, int height)
	{
		StatusEffects poison = effects(StatusEffect.POISON, 1.0d);
		BufferedImage shallow = render(
			width,
			height,
			poison,
			rendererConfig(4, 0, 0, 0, 100),
			0,
			0);
		BufferedImage deep = render(
			width,
			height,
			poison,
			rendererConfig(50, 0, 0, 0, 100),
			0,
			0);

		double shallowReach = maximumAlphaDepthFraction(shallow, 2, 4);
		double deepReach = maximumAlphaDepthFraction(deep, 2, 50);
		assertTrue("Shallow reach was " + shallowReach, shallowReach < 0.10d);
		assertTrue("Deep reach was " + deepReach, deepReach > 0.30d);
		assertTrue(deepReach > shallowReach + 0.24d);
		assertTrue(alpha(deep.getRGB(width / 2, height / 2)) <= 1);
	}

	private static double contourDepth(int width, int height, double x, double y)
	{
		return ProceduralRenderer.contourDepth(width, height, x, y, 0);
	}

	private static double healthSeverity(int healthPercent, int thresholdPercent)
	{
		return PlayerStatus.thresholdDangerStrength(
			healthPercent,
			100,
			thresholdPercent);
	}

	private static double smootherstepForTest(double value)
	{
		double bounded = Math.min(1, Math.max(0, value));
		return bounded * bounded * bounded * (bounded * (bounded * 6 - 15) + 10);
	}

	private static double maximumAlphaDepthFraction(
		BufferedImage image,
		int minimumAlpha,
		int depthPercent)
	{
		int width = image.getWidth();
		int height = image.getHeight();
		int shorter = Math.min(width, height);
		int requestedBand = (int) Math.round(shorter * depthPercent / 100.0d);
		int band = Math.max(1, Math.min(Math.max(1, shorter / 2 - 1), requestedBand));
		double cornerSmoothing = Math.max(1, band * 0.22d);
		double maximumDepth = 0;
		for (int y = 0; y < height; y++)
		{
			for (int x = 0; x < width; x++)
			{
				if (alpha(image.getRGB(x, y)) >= minimumAlpha)
				{
					double depth = ProceduralRenderer.contourDepth(
						width,
						height,
						x,
						y,
						cornerSmoothing);
					maximumDepth = Math.max(maximumDepth, depth);
				}
			}
		}
		return maximumDepth / (double) shorter;
	}

	private static int changedBorderPixelCount(BufferedImage image, int border)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if ((x < border || x >= image.getWidth() - border || y < border || y >= image.getHeight() - border)
					&& image.getRGB(x, y) != BACKGROUND)
				{
					count++;
				}
			}
		}
		return count;
	}

	private static long alphaSum(BufferedImage image)
	{
		long sum = 0;
		for (int pixel : pixels(image))
		{
			sum += alpha(pixel);
		}
		return sum;
	}

	private static int maximumAlpha(BufferedImage image)
	{
		int maximum = 0;
		for (int pixel : pixels(image))
		{
			maximum = Math.max(maximum, alpha(pixel));
		}
		return maximum;
	}

	private static int differingPixelCount(BufferedImage first, BufferedImage second)
	{
		assertEquals(first.getWidth(), second.getWidth());
		assertEquals(first.getHeight(), second.getHeight());
		int count = 0;
		int[] firstPixels = pixels(first);
		int[] secondPixels = pixels(second);
		for (int i = 0; i < firstPixels.length; i++)
		{
			if (firstPixels[i] != secondPixels[i])
			{
				count++;
			}
		}
		return count;
	}

	private static int maximumDeltaRun(
		BufferedImage baseline,
		BufferedImage changed,
		int minimumDistance)
	{
		assertEquals(baseline.getWidth(), changed.getWidth());
		assertEquals(baseline.getHeight(), changed.getHeight());
		int maximum = 0;
		for (int y = 0; y < baseline.getHeight(); y++)
		{
			int run = 0;
			for (int x = 0; x < baseline.getWidth(); x++)
			{
				if (pixelDistance(baseline.getRGB(x, y), changed.getRGB(x, y)) > minimumDistance)
				{
					run++;
					maximum = Math.max(maximum, run);
				}
				else
				{
					run = 0;
				}
			}
		}
		for (int x = 0; x < baseline.getWidth(); x++)
		{
			int run = 0;
			for (int y = 0; y < baseline.getHeight(); y++)
			{
				if (pixelDistance(baseline.getRGB(x, y), changed.getRGB(x, y)) > minimumDistance)
				{
					run++;
					maximum = Math.max(maximum, run);
				}
				else
				{
					run = 0;
				}
			}
		}
		return maximum;
	}

	private static boolean isBeyondAtmosphericContour(int width, int height, int x, int y)
	{
		int shorter = Math.min(width, height);
		int band = Math.max(1, (int) Math.round(shorter * 0.04d));
		double contourDepth = ProceduralRenderer.contourDepth(
			width,
			height,
			x,
			y,
			Math.max(1, band * 0.22d));
		return contourDepth > shorter * 0.09d;
	}

	private static boolean isSolidDeltaCore(
		BufferedImage baseline,
		BufferedImage decals,
		int x,
		int y,
		int minimumAlpha)
	{
		for (int offsetY = -1; offsetY <= 1; offsetY++)
		{
			for (int offsetX = -1; offsetX <= 1; offsetX++)
			{
				int baselineAlpha = alpha(baseline.getRGB(x + offsetX, y + offsetY));
				int decalAlpha = alpha(decals.getRGB(x + offsetX, y + offsetY));
				if (decalAlpha - baselineAlpha < minimumAlpha)
				{
					return false;
				}
			}
		}
		return true;
	}

	private static int pixelDistance(int first, int second)
	{
		return Math.abs(alpha(first) - alpha(second))
			+ Math.abs((first >>> 16 & 0xff) - (second >>> 16 & 0xff))
			+ Math.abs((first >>> 8 & 0xff) - (second >>> 8 & 0xff))
			+ Math.abs((first & 0xff) - (second & 0xff));
	}

	private static int pixelCountAtLeast(BufferedImage image, int minimumAlpha)
	{
		int count = 0;
		for (int pixel : pixels(image))
		{
			if (alpha(pixel) >= minimumAlpha)
			{
				count++;
			}
		}
		return count;
	}

	private static int alpha(int pixel)
	{
		return pixel >>> 24;
	}

	private static int[] pixels(BufferedImage image)
	{
		return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
	}
}
