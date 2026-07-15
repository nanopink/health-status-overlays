package com.healthstatusoverlays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.Arrays;
import org.junit.Test;

public class UpscalerTest
{
	@Test
	public void customPremultipliedUpscaleTracksJava2dBilinearReference()
	{
		assertCloseToReference(7, 5, 21, 15);
		assertCloseToReference(7, 5, 20, 14);
		assertCloseToReference(11, 8, 32, 23);
		assertCloseToReference(1, 1, 9, 7);
	}

	@Test
	public void upscaleOverwritesOldPixelsAndKeepsPremultipliedChannelsValid()
	{
		BufferedImage source = patternedImage(9, 6);
		BufferedImage target = new BufferedImage(27, 18, BufferedImage.TYPE_INT_ARGB_PRE);
		ProceduralRenderer renderer = new ProceduralRenderer();
		renderer.upscalePremultiplied(source, target);

		for (int pixel : pixels(target))
		{
			int alpha = pixel >>> 24;
			assertTrue(((pixel >>> 16) & 0xff) <= alpha);
			assertTrue(((pixel >>> 8) & 0xff) <= alpha);
			assertTrue((pixel & 0xff) <= alpha);
		}

		Arrays.fill(pixels(source), 0);
		renderer.upscalePremultiplied(source, target);
		for (int pixel : pixels(target))
		{
			assertEquals(0, pixel);
		}
	}

	private static void assertCloseToReference(
		int sourceWidth,
		int sourceHeight,
		int targetWidth,
		int targetHeight)
	{
		BufferedImage source = patternedImage(sourceWidth, sourceHeight);
		BufferedImage expected = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB_PRE);
		Graphics2D graphics = expected.createGraphics();
		try
		{
			graphics.setComposite(AlphaComposite.Src);
			graphics.setRenderingHint(
				RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
		}
		finally
		{
			graphics.dispose();
		}

		BufferedImage actual = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_ARGB_PRE);
		new ProceduralRenderer().upscalePremultiplied(source, actual);
		int maximumDelta = 0;
		int[] expectedPixels = pixels(expected);
		int[] actualPixels = pixels(actual);
		for (int index = 0; index < expectedPixels.length; index++)
		{
			for (int shift = 0; shift <= 24; shift += 8)
			{
				int expectedChannel = (expectedPixels[index] >>> shift) & 0xff;
				int actualChannel = (actualPixels[index] >>> shift) & 0xff;
				maximumDelta = Math.max(maximumDelta, Math.abs(expectedChannel - actualChannel));
			}
		}
		assertTrue("Maximum channel delta: " + maximumDelta, maximumDelta <= 2);
	}

	private static BufferedImage patternedImage(int width, int height)
	{
		BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB_PRE);
		int[] pixels = pixels(image);
		for (int y = 0; y < height; y++)
		{
			for (int x = 0; x < width; x++)
			{
				int alpha = (x * 37 + y * 61 + 29) & 0xff;
				int red = alpha * ((x * 73 + y * 19 + 41) & 0xff) / 255;
				int green = alpha * ((x * 17 + y * 89 + 83) & 0xff) / 255;
				int blue = alpha * ((x * 53 + y * 31 + 127) & 0xff) / 255;
				pixels[y * width + x] = alpha << 24 | red << 16 | green << 8 | blue;
			}
		}
		return image;
	}

	private static int[] pixels(BufferedImage image)
	{
		return ((DataBufferInt) image.getRaster().getDataBuffer()).getData();
	}
}
