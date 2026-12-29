package io.github.jscyl.ncnn;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Thin Java wrapper around {@code ncnn_mat_t}.
 */
public final class NcnnMat implements AutoCloseable {

    public static final int PIXEL_RGB = NcnnNative.NCNN_MAT_PIXEL_RGB;
    public static final int PIXEL_BGR = NcnnNative.NCNN_MAT_PIXEL_BGR;
    public static final int PIXEL_GRAY = NcnnNative.NCNN_MAT_PIXEL_GRAY;
    public static final int PIXEL_RGBA = NcnnNative.NCNN_MAT_PIXEL_RGBA;
    public static final int PIXEL_BGRA = NcnnNative.NCNN_MAT_PIXEL_BGRA;

    private MemorySegment handle;

    NcnnMat(MemorySegment handle) {
        if (handle == null || MemorySegment.NULL.equals(handle)) {
            throw new NcnnException("Native ncnn_mat_t handle is NULL");
        }
        this.handle = handle;
    }

    /**
     * Creates an {@code NcnnMat} from interleaved unsigned byte pixel data.
     */
    public static NcnnMat fromPixels(byte[] pixels, int pixelType, int width, int height, int stride) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pixelSeg = arena.allocateFrom(ValueLayout.JAVA_BYTE, pixels);
            MemorySegment matHandle = (MemorySegment) NcnnNative.ncnn_mat_from_pixels.invokeExact(
                    pixelSeg, pixelType, width, height, stride, MemorySegment.NULL);
            return new NcnnMat(matHandle);
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to create NcnnMat from pixels", t);
        }
    }

    /**
     * Applies per-channel mean subtraction and normalization: {@code out = (in - mean[c]) * norm[c]}.
     * Either {@code meanVals} or {@code normVals} may be {@code null}.
     */
    public void subtractMeanNormalize(float[] meanVals, float[] normVals) {
        ensureOpen();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment meanSeg = meanVals != null
                    ? arena.allocateFrom(ValueLayout.JAVA_FLOAT, meanVals)
                    : MemorySegment.NULL;
            MemorySegment normSeg = normVals != null
                    ? arena.allocateFrom(ValueLayout.JAVA_FLOAT, normVals)
                    : MemorySegment.NULL;
            NcnnNative.ncnn_mat_substract_mean_normalize.invokeExact(handle, meanSeg, normSeg);
        } catch (Throwable t) {
            throw new NcnnException("Failed to normalize NcnnMat", t);
        }
    }

    /**
     * Converts this {@code NcnnMat} into interleaved unsigned byte pixel data (clamped to 0..255).
     */
    public void toPixels(byte[] dst, int pixelType, int stride) {
        ensureOpen();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment outSeg = arena.allocate(dst.length);
            NcnnNative.ncnn_mat_to_pixels.invokeExact(handle, outSeg, pixelType, stride);
            MemorySegment.copy(outSeg, ValueLayout.JAVA_BYTE, 0, dst, 0, dst.length);
        } catch (Throwable t) {
            throw new NcnnException("Failed to convert NcnnMat to pixels", t);
        }
    }

    public int dims() {
        ensureOpen();
        try {
            return (int) NcnnNative.ncnn_mat_get_dims.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to read NcnnMat dims", t);
        }
    }

    public int width() {
        ensureOpen();
        try {
            return (int) NcnnNative.ncnn_mat_get_w.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to read NcnnMat width", t);
        }
    }

    public int height() {
        ensureOpen();
        try {
            return (int) NcnnNative.ncnn_mat_get_h.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to read NcnnMat height", t);
        }
    }

    public int channels() {
        ensureOpen();
        try {
            return (int) NcnnNative.ncnn_mat_get_c.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to read NcnnMat channels", t);
        }
    }

    MemorySegment handle() {
        ensureOpen();
        return handle;
    }

    private void ensureOpen() {
        if (handle == null) {
            throw new IllegalStateException("NcnnMat has already been closed");
        }
    }

    @Override
    public void close() {
        if (handle != null) {
            MemorySegment toFree = handle;
            handle = null;
            try {
                NcnnNative.ncnn_mat_destroy.invokeExact(toFree);
            } catch (Throwable t) {
                throw new NcnnException("Failed to destroy ncnn_mat_t", t);
            }
        }
    }
}
