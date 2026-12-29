package io.github.jscyl;

import io.github.jscyl.ncnn.NcnnException;
import io.github.jscyl.ncnn.NcnnExtractor;
import io.github.jscyl.ncnn.NcnnMat;
import io.github.jscyl.ncnn.NcnnNet;
import io.github.jscyl.ncnn.NcnnOption;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * High-level AI image upscaler backed by ncnn (compatible with Upscayl / Real-ESRGAN {@code .param} + {@code .bin} models).
 */
public final class ImageUpscaler implements AutoCloseable {

    private static final float[] PRE_NORM = {1.0f / 255.0f, 1.0f / 255.0f, 1.0f / 255.0f};
    private static final float[] POST_NORM = {255.0f, 255.0f, 255.0f};

    private final NcnnNet net;
    private final NcnnOption ncnnOption;
    private final UpscaleOptions options;
    private final String inputBlobName;
    private final String outputBlobName;
    private volatile boolean closed;

    private ImageUpscaler(Path paramPath, Path modelPath, UpscaleOptions options) {
        this.options = Objects.requireNonNull(options, "options");
        this.ncnnOption = new NcnnOption();
        this.net = new NcnnNet();

        try {
            this.ncnnOption.setNumThreads(options.numThreads());
            this.ncnnOption.setUseVulkanCompute(options.useVulkan());
            if (options.useVulkan()) {
                this.net.setVulkanDevice(options.gpuId());
            }
            this.net.setOption(this.ncnnOption);
            this.net.loadParam(paramPath);
            this.net.loadModel(modelPath);

            this.inputBlobName = resolveBlobName(options.inputBlobName(), this.net.getInputNames(), "input");
            this.outputBlobName = resolveBlobName(options.outputBlobName(), this.net.getOutputNames(), "output");
        } catch (RuntimeException e) {
            this.net.close();
            this.ncnnOption.close();
            throw e;
        }
    }

    /**
     * Creates an {@link ImageUpscaler} with default options for the given ncnn model files.
     */
    public static ImageUpscaler create(Path paramPath, Path modelPath) {
        return create(paramPath, modelPath, UpscaleOptions.defaults());
    }

    /**
     * Creates an {@link ImageUpscaler} with custom options for the given ncnn model files.
     */
    public static ImageUpscaler create(Path paramPath, Path modelPath, UpscaleOptions options) {
        return new ImageUpscaler(paramPath, modelPath, options);
    }

    /**
     * Returns the detected or configured ncnn input blob name.
     */
    public String inputBlobName() {
        return inputBlobName;
    }

    /**
     * Returns the detected or configured ncnn output blob name.
     */
    public String outputBlobName() {
        return outputBlobName;
    }

    /**
     * Upscales an image file and writes the result to {@code outputFile}.
     * The output format is inferred from the target file extension (defaults to {@code png}).
     */
    public void upscale(Path inputFile, Path outputFile) throws IOException {
        String format = inferImageFormat(outputFile);
        upscale(inputFile, outputFile, format);
    }

    /**
     * Upscales an image file and writes the result in the requested {@link ImageIO} format.
     */
    public void upscale(Path inputFile, Path outputFile, String formatName) throws IOException {
        Objects.requireNonNull(inputFile, "inputFile");
        Objects.requireNonNull(outputFile, "outputFile");
        Objects.requireNonNull(formatName, "formatName");

        BufferedImage input = ImageIO.read(inputFile.toFile());
        if (input == null) {
            throw new IOException("Unsupported or unreadable image file: " + inputFile);
        }

        BufferedImage upscaled = upscale(input);
        Path parent = outputFile.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        if (!ImageIO.write(upscaled, formatName, outputFile.toFile())) {
            throw new IOException("No ImageIO writer found for format: " + formatName);
        }
    }

    /**
     * Upscales the given {@link BufferedImage} using the loaded ncnn AI model.
     */
    public BufferedImage upscale(BufferedImage input) {
        ensureOpen();
        Objects.requireNonNull(input, "input");

        int width = input.getWidth();
        int height = input.getHeight();
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Image dimensions must be positive: " + width + "x" + height);
        }

        int[] argb = input.getRGB(0, 0, width, height, null, 0, width);
        byte[] srcRgb = new byte[width * height * 3];
        boolean hasTransparency = false;

        for (int i = 0; i < argb.length; i++) {
            int pixel = argb[i];
            int a = (pixel >>> 24) & 0xFF;
            if (a < 255) {
                hasTransparency = true;
            }
            int base = i * 3;
            srcRgb[base] = (byte) ((pixel >>> 16) & 0xFF);
            srcRgb[base + 1] = (byte) ((pixel >>> 8) & 0xFF);
            srcRgb[base + 2] = (byte) (pixel & 0xFF);
        }

        int tileSize = options.tileSize();
        int effTileW = (tileSize <= 0 || tileSize >= width) ? width : tileSize;
        int effTileH = (tileSize <= 0 || tileSize >= height) ? height : tileSize;
        int pad = (effTileW == width && effTileH == height) ? 0 : options.tilePad();

        int scale = -1;
        int outWidth = -1;
        int outHeight = -1;
        byte[] outRgb = null;

        for (int y0 = 0; y0 < height; y0 += effTileH) {
            int y1 = Math.min(y0 + effTileH, height);
            for (int x0 = 0; x0 < width; x0 += effTileW) {
                int x1 = Math.min(x0 + effTileW, width);

                int padX0 = Math.max(0, x0 - pad);
                int padY0 = Math.max(0, y0 - pad);
                int padX1 = Math.min(width, x1 + pad);
                int padY1 = Math.min(height, y1 + pad);
                int padW = padX1 - padX0;
                int padH = padY1 - padY0;

                byte[] tileIn = extractSubRgb(srcRgb, width, padX0, padY0, padW, padH);
                TileResult tileOut = runInference(tileIn, padW, padH);

                if (scale < 0) {
                    if (tileOut.width % padW != 0 || tileOut.height % padH != 0) {
                        throw new NcnnException("Model output dimensions (" + tileOut.width + "x" + tileOut.height
                                + ") are not an integer multiple of tile dimensions (" + padW + "x" + padH + ")");
                    }
                    int scaleX = tileOut.width / padW;
                    int scaleY = tileOut.height / padH;
                    if (scaleX != scaleY || scaleX < 1) {
                        throw new NcnnException("Unsupported non-uniform scale factor: " + scaleX + "x" + scaleY);
                    }
                    scale = scaleX;
                    outWidth = width * scale;
                    outHeight = height * scale;
                    outRgb = new byte[outWidth * outHeight * 3];
                }

                int cropLeft = (x0 - padX0) * scale;
                int cropTop = (y0 - padY0) * scale;
                int copyW = (x1 - x0) * scale;
                int copyH = (y1 - y0) * scale;
                int dstX0 = x0 * scale;
                int dstY0 = y0 * scale;

                for (int row = 0; row < copyH; row++) {
                    int srcOffset = ((cropTop + row) * tileOut.width + cropLeft) * 3;
                    int dstOffset = ((dstY0 + row) * outWidth + dstX0) * 3;
                    System.arraycopy(tileOut.rgb, srcOffset, outRgb, dstOffset, copyW * 3);
                }
            }
        }

        if (hasTransparency) {
            return buildArgbImage(outRgb, outWidth, outHeight, input);
        }
        return buildRgbImage(outRgb, outWidth, outHeight);
    }

    private TileResult runInference(byte[] tileRgb, int tileW, int tileH) {
        try (NcnnMat inMat = NcnnMat.fromPixels(tileRgb, NcnnMat.PIXEL_RGB, tileW, tileH, tileW * 3);
             NcnnExtractor extractor = net.createExtractor()) {
            inMat.subtractMeanNormalize(null, PRE_NORM);
            extractor.input(inputBlobName, inMat);

            try (NcnnMat outMat = extractor.extract(outputBlobName)) {
                int outW = outMat.width();
                int outH = outMat.height();
                outMat.subtractMeanNormalize(null, POST_NORM);

                byte[] outPixels = new byte[outW * outH * 3];
                outMat.toPixels(outPixels, NcnnMat.PIXEL_RGB, outW * 3);
                return new TileResult(outPixels, outW, outH);
            }
        }
    }

    private static byte[] extractSubRgb(byte[] srcRgb, int srcWidth, int x0, int y0, int w, int h) {
        byte[] dst = new byte[w * h * 3];
        int rowBytes = w * 3;
        for (int row = 0; row < h; row++) {
            int srcOffset = ((y0 + row) * srcWidth + x0) * 3;
            System.arraycopy(srcRgb, srcOffset, dst, row * rowBytes, rowBytes);
        }
        return dst;
    }

    private static BufferedImage buildRgbImage(byte[] rgb, int width, int height) {
        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        int[] packed = new int[width * height];
        for (int i = 0; i < packed.length; i++) {
            int base = i * 3;
            int r = rgb[base] & 0xFF;
            int g = rgb[base + 1] & 0xFF;
            int b = rgb[base + 2] & 0xFF;
            packed[i] = (r << 16) | (g << 8) | b;
        }
        out.setRGB(0, 0, width, height, packed, 0, width);
        return out;
    }

    private static BufferedImage buildArgbImage(byte[] rgb, int width, int height, BufferedImage original) {
        BufferedImage scaledAlphaSource = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = scaledAlphaSource.createGraphics();
        try {
            g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2d.drawImage(original, 0, 0, width, height, null);
        } finally {
            g2d.dispose();
        }

        int[] alphaPixels = scaledAlphaSource.getRGB(0, 0, width, height, null, 0, width);
        int[] packed = new int[width * height];
        for (int i = 0; i < packed.length; i++) {
            int base = i * 3;
            int a = (alphaPixels[i] >>> 24) & 0xFF;
            int r = rgb[base] & 0xFF;
            int g = rgb[base + 1] & 0xFF;
            int b = rgb[base + 2] & 0xFF;
            packed[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }

        BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, width, height, packed, 0, width);
        return out;
    }

    private static String resolveBlobName(String configured, List<String> detected, String kind) {
        if (configured != null && !configured.isBlank()) {
            return configured;
        }
        if (detected.isEmpty()) {
            throw new NcnnException("Model has no " + kind + " blobs; please specify " + kind + "BlobName explicitly");
        }
        return detected.getFirst();
    }

    private static String inferImageFormat(Path outputFile) {
        String name = outputFile.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot > 0 && dot < name.length() - 1) {
            return name.substring(dot + 1);
        }
        return "png";
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("ImageUpscaler has already been closed");
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            try {
                net.close();
            } finally {
                ncnnOption.close();
            }
        }
    }

    private record TileResult(byte[] rgb, int width, int height) {
    }
}
