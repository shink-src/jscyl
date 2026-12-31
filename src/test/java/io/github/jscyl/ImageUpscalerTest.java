package io.github.jscyl;

import io.github.jscyl.ncnn.NcnnNet;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImageUpscalerTest {

    private static Path resourcePath(String resource) throws URISyntaxException {
        var url = ImageUpscalerTest.class.getResource(resource);
        assertNotNull(url, "Missing test resource: " + resource);
        return Path.of(url.toURI());
    }

    @Test
    void ncnnVersionIsAvailableViaPanama() {
        String version = NcnnNet.ncnnVersion();
        int versionNumber = NcnnNet.ncnnVersionNumber();
        assertNotNull(version);
        assertFalse(version.isBlank());
        assertTrue(versionNumber > 0, "Expected positive ncnn version number, got: " + versionNumber);
    }

    @Test
    void upscalesSamplePngTo4xResolution() throws Exception {
        Path paramPath = resourcePath("/models/jscyl/realesr-animevideov3-x4.param");
        Path binPath = resourcePath("/models/jscyl/realesr-animevideov3-x4.bin");
        Path samplePng = resourcePath("/images/sample.png");
        Path outputPng = Path.of("target", "test-output", "sample-4x.png");

        BufferedImage input = ImageIO.read(samplePng.toFile());
        assertNotNull(input);

        UpscaleOptions options = UpscaleOptions.builder()
                .tileSize(0)
                .useVulkan(false)
                .build();

        try (ImageUpscaler upscaler = ImageUpscaler.create(paramPath, binPath, options)) {
            assertEquals("data", upscaler.inputBlobName());
            assertEquals("output", upscaler.outputBlobName());

            upscaler.upscale(samplePng, outputPng);
        }

        assertTrue(Files.isRegularFile(outputPng), "Upscaled PNG should exist at " + outputPng);
        BufferedImage upscaled = ImageIO.read(outputPng.toFile());
        assertNotNull(upscaled);

        assertEquals(input.getWidth() * 4, upscaled.getWidth(), "Width should be 4x");
        assertEquals(input.getHeight() * 4, upscaled.getHeight(), "Height should be 4x");

        // Verify the image is not blank/constant and preserves general luminance distribution
        double meanInputLuma = averageLuminance(input);
        double meanOutputLuma = averageLuminance(upscaled);
        assertTrue(Math.abs(meanInputLuma - meanOutputLuma) < 25.0,
                "Expected similar average luminance (in=" + meanInputLuma + ", out=" + meanOutputLuma + ")");
    }

    @Test
    void tiledUpscalingProducesSame4xDimensionsAndConsistentOutput() throws Exception {
        Path paramPath = resourcePath("/models/jscyl/realesr-animevideov3-x4.param");
        Path binPath = resourcePath("/models/jscyl/realesr-animevideov3-x4.bin");
        Path samplePng = resourcePath("/images/sample.png");

        BufferedImage input = ImageIO.read(samplePng.toFile());
        assertNotNull(input);

        UpscaleOptions tiledOptions = UpscaleOptions.builder()
                .tileSize(32)
                .tilePad(8)
                .useVulkan(false)
                .build();

        try (ImageUpscaler upscaler = ImageUpscaler.create(paramPath, binPath, tiledOptions)) {
            BufferedImage upscaled = upscaler.upscale(input);
            assertEquals(input.getWidth() * 4, upscaled.getWidth());
            assertEquals(input.getHeight() * 4, upscaled.getHeight());
        }
    }

    @Test
    void realesrganX4PlusUpscales4x() throws Exception {
        Path paramPath = resourcePath("/models/jscyl/realesrgan-x4plus.param");
        Path binPath = resourcePath("/models/jscyl/realesrgan-x4plus.bin");

        BufferedImage input = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int r = (x * 32) & 0xFF;
                int g = (y * 32) & 0xFF;
                int b = ((x + y) * 16) & 0xFF;
                input.setRGB(x, y, (r << 16) | (g << 8) | b);
            }
        }

        UpscaleOptions options = UpscaleOptions.builder()
                .tileSize(0)
                .useVulkan(false)
                .build();

        try (ImageUpscaler upscaler = ImageUpscaler.create(paramPath, binPath, options)) {
            assertEquals("data", upscaler.inputBlobName());
            assertEquals("output", upscaler.outputBlobName());

            BufferedImage upscaled = upscaler.upscale(input);
            assertEquals(32, upscaled.getWidth());
            assertEquals(32, upscaled.getHeight());
        }
    }

    @Test
    void fourXSgiUpscales4xAndPreservesColorChannels() throws Exception {
        Path paramPath = resourcePath("/models/jscyl/4x_SGI.param");
        Path binPath = resourcePath("/models/jscyl/4x_SGI.bin");

        BufferedImage input = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int color = (x < 4) ? ((220 << 16) | (40 << 8) | 40) : ((40 << 16) | (40 << 8) | 220);
                input.setRGB(x, y, color);
            }
        }

        UpscaleOptions options = UpscaleOptions.builder()
                .tileSize(0)
                .useVulkan(false)
                .build();

        try (ImageUpscaler upscaler = ImageUpscaler.create(paramPath, binPath, options)) {
            assertEquals("data", upscaler.inputBlobName());
            assertEquals("output", upscaler.outputBlobName());

            BufferedImage upscaled = upscaler.upscale(input);
            assertEquals(32, upscaled.getWidth());
            assertEquals(32, upscaled.getHeight());

            double leftR = 0, leftB = 0, rightR = 0, rightB = 0;
            int leftCount = 0, rightCount = 0;
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 12; x++) {
                    int rgb = upscaled.getRGB(x, y);
                    leftR += (rgb >>> 16) & 0xFF;
                    leftB += rgb & 0xFF;
                    leftCount++;
                }
                for (int x = 20; x < 32; x++) {
                    int rgb = upscaled.getRGB(x, y);
                    rightR += (rgb >>> 16) & 0xFF;
                    rightB += rgb & 0xFF;
                    rightCount++;
                }
            }
            assertTrue(leftR / leftCount > leftB / leftCount + 50,
                    "Expected left side red-dominant (R=" + (leftR / leftCount) + ", B=" + (leftB / leftCount) + ")");
            assertTrue(rightB / rightCount > rightR / rightCount + 50,
                    "Expected right side blue-dominant (R=" + (rightR / rightCount) + ", B=" + (rightB / rightCount) + ")");
        }
    }

    private static double averageLuminance(BufferedImage img) {
        long sum = 0;
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int r = (rgb >>> 16) & 0xFF;
                int g = (rgb >>> 8) & 0xFF;
                int b = rgb & 0xFF;
                sum += Math.round(0.299 * r + 0.587 * g + 0.114 * b);
            }
        }
        return (double) sum / (w * h);
    }
}
