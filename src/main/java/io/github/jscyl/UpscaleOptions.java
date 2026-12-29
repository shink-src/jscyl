package io.github.jscyl;

/**
 * Configuration options for {@link ImageUpscaler}.
 */
public final class UpscaleOptions {

    private final int tileSize;
    private final int tilePad;
    private final int numThreads;
    private final boolean useVulkan;
    private final int gpuId;
    private final String inputBlobName;
    private final String outputBlobName;

    private UpscaleOptions(Builder builder) {
        this.tileSize = builder.tileSize;
        this.tilePad = builder.tilePad;
        this.numThreads = builder.numThreads;
        this.useVulkan = builder.useVulkan;
        this.gpuId = builder.gpuId;
        this.inputBlobName = builder.inputBlobName;
        this.outputBlobName = builder.outputBlobName;
    }

    public static UpscaleOptions defaults() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public int tileSize() {
        return tileSize;
    }

    public int tilePad() {
        return tilePad;
    }

    public int numThreads() {
        return numThreads;
    }

    public boolean useVulkan() {
        return useVulkan;
    }

    public int gpuId() {
        return gpuId;
    }

    public String inputBlobName() {
        return inputBlobName;
    }

    public String outputBlobName() {
        return outputBlobName;
    }

    public static final class Builder {
        private int tileSize = 200;
        private int tilePad = 10;
        private int numThreads = Math.max(1, Runtime.getRuntime().availableProcessors());
        private boolean useVulkan = false;
        private int gpuId = 0;
        private String inputBlobName;
        private String outputBlobName;

        private Builder() {
        }

        /**
         * Tile size in pixels (0 disables tiling and processes the full image at once).
         */
        public Builder tileSize(int tileSize) {
            if (tileSize < 0) {
                throw new IllegalArgumentException("tileSize must be >= 0");
            }
            this.tileSize = tileSize;
            return this;
        }

        /**
         * Overlap padding around each tile in pixels to avoid seam artifacts.
         */
        public Builder tilePad(int tilePad) {
            if (tilePad < 0) {
                throw new IllegalArgumentException("tilePad must be >= 0");
            }
            this.tilePad = tilePad;
            return this;
        }

        /**
         * Number of CPU threads used by ncnn.
         */
        public Builder numThreads(int numThreads) {
            if (numThreads < 1) {
                throw new IllegalArgumentException("numThreads must be >= 1");
            }
            this.numThreads = numThreads;
            return this;
        }

        /**
         * Enables Vulkan GPU acceleration if supported by the loaded ncnn library and system driver.
         */
        public Builder useVulkan(boolean useVulkan) {
            this.useVulkan = useVulkan;
            return this;
        }

        /**
         * Vulkan GPU device index (only used when {@link #useVulkan(boolean)} is enabled).
         */
        public Builder gpuId(int gpuId) {
            if (gpuId < 0) {
                throw new IllegalArgumentException("gpuId must be >= 0");
            }
            this.gpuId = gpuId;
            return this;
        }

        /**
         * Optional override for the model's input blob name (defaults to auto-detected first input).
         */
        public Builder inputBlobName(String inputBlobName) {
            this.inputBlobName = inputBlobName;
            return this;
        }

        /**
         * Optional override for the model's output blob name (defaults to auto-detected first output).
         */
        public Builder outputBlobName(String outputBlobName) {
            this.outputBlobName = outputBlobName;
            return this;
        }

        public UpscaleOptions build() {
            return new UpscaleOptions(this);
        }
    }
}
