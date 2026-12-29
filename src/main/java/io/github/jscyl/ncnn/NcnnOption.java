package io.github.jscyl.ncnn;

import java.lang.foreign.MemorySegment;

/**
 * Thin Java wrapper around {@code ncnn_option_t}.
 */
public final class NcnnOption implements AutoCloseable {

    private MemorySegment handle;

    public NcnnOption() {
        try {
            this.handle = (MemorySegment) NcnnNative.ncnn_option_create.invokeExact();
            if (MemorySegment.NULL.equals(this.handle)) {
                throw new NcnnException("ncnn_option_create returned NULL");
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to create ncnn_option_t", t);
        }
    }

    public int getNumThreads() {
        ensureOpen();
        try {
            return (int) NcnnNative.ncnn_option_get_num_threads.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to get num_threads", t);
        }
    }

    public void setNumThreads(int numThreads) {
        ensureOpen();
        if (numThreads < 1) {
            throw new IllegalArgumentException("numThreads must be >= 1, got: " + numThreads);
        }
        try {
            NcnnNative.ncnn_option_set_num_threads.invokeExact(handle, numThreads);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set num_threads", t);
        }
    }

    public boolean isUseVulkanCompute() {
        ensureOpen();
        try {
            return ((int) NcnnNative.ncnn_option_get_use_vulkan_compute.invokeExact(handle)) != 0;
        } catch (Throwable t) {
            throw new NcnnException("Failed to get use_vulkan_compute", t);
        }
    }

    public void setUseVulkanCompute(boolean enable) {
        ensureOpen();
        try {
            NcnnNative.ncnn_option_set_use_vulkan_compute.invokeExact(handle, enable ? 1 : 0);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set use_vulkan_compute", t);
        }
    }

    public void setUseFp16Packed(boolean enable) {
        ensureOpen();
        try {
            NcnnNative.ncnn_option_set_use_fp16_packed.invokeExact(handle, enable ? 1 : 0);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set use_fp16_packed", t);
        }
    }

    public void setUseFp16Storage(boolean enable) {
        ensureOpen();
        try {
            NcnnNative.ncnn_option_set_use_fp16_storage.invokeExact(handle, enable ? 1 : 0);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set use_fp16_storage", t);
        }
    }

    public void setUseFp16Arithmetic(boolean enable) {
        ensureOpen();
        try {
            NcnnNative.ncnn_option_set_use_fp16_arithmetic.invokeExact(handle, enable ? 1 : 0);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set use_fp16_arithmetic", t);
        }
    }

    MemorySegment handle() {
        ensureOpen();
        return handle;
    }

    private void ensureOpen() {
        if (handle == null) {
            throw new IllegalStateException("NcnnOption has already been closed");
        }
    }

    @Override
    public void close() {
        if (handle != null) {
            MemorySegment toFree = handle;
            handle = null;
            try {
                NcnnNative.ncnn_option_destroy.invokeExact(toFree);
            } catch (Throwable t) {
                throw new NcnnException("Failed to destroy ncnn_option_t", t);
            }
        }
    }
}
