package io.github.jscyl.ncnn;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

/**
 * Thin Java wrapper around {@code ncnn_extractor_t}.
 */
public final class NcnnExtractor implements AutoCloseable {

    private MemorySegment handle;

    NcnnExtractor(MemorySegment netHandle) {
        try {
            this.handle = (MemorySegment) NcnnNative.ncnn_extractor_create.invokeExact(netHandle);
            if (MemorySegment.NULL.equals(this.handle)) {
                throw new NcnnException("ncnn_extractor_create returned NULL");
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to create ncnn_extractor_t", t);
        }
    }

    public void setOption(NcnnOption option) {
        ensureOpen();
        try {
            NcnnNative.ncnn_extractor_set_option.invokeExact(handle, option.handle());
        } catch (Throwable t) {
            throw new NcnnException("Failed to set extractor option", t);
        }
    }

    public void input(String blobName, NcnnMat mat) {
        ensureOpen();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(blobName);
            int rc = (int) NcnnNative.ncnn_extractor_input.invokeExact(handle, nameSeg, mat.handle());
            if (rc != 0) {
                throw new NcnnException("ncnn_extractor_input failed for blob '" + blobName + "' with code " + rc);
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to feed input blob '" + blobName + "'", t);
        }
    }

    public NcnnMat extract(String blobName) {
        ensureOpen();
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment nameSeg = arena.allocateFrom(blobName);
            MemorySegment outMatPtr = arena.allocate(ValueLayout.ADDRESS);
            int rc = (int) NcnnNative.ncnn_extractor_extract.invokeExact(handle, nameSeg, outMatPtr);
            if (rc != 0) {
                throw new NcnnException("ncnn_extractor_extract failed for blob '" + blobName + "' with code " + rc);
            }
            MemorySegment matHandle = outMatPtr.get(ValueLayout.ADDRESS, 0);
            return new NcnnMat(matHandle);
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to extract output blob '" + blobName + "'", t);
        }
    }

    private void ensureOpen() {
        if (handle == null) {
            throw new IllegalStateException("NcnnExtractor has already been closed");
        }
    }

    @Override
    public void close() {
        if (handle != null) {
            MemorySegment toFree = handle;
            handle = null;
            try {
                NcnnNative.ncnn_extractor_destroy.invokeExact(toFree);
            } catch (Throwable t) {
                throw new NcnnException("Failed to destroy ncnn_extractor_t", t);
            }
        }
    }
}
