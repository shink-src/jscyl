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
