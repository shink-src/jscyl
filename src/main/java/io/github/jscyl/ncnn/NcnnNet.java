package io.github.jscyl.ncnn;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin Java wrapper around {@code ncnn_net_t}.
 */
public final class NcnnNet implements AutoCloseable {

    private MemorySegment handle;

    public NcnnNet() {
        try {
            this.handle = (MemorySegment) NcnnNative.ncnn_net_create.invokeExact();
            if (MemorySegment.NULL.equals(this.handle)) {
                throw new NcnnException("ncnn_net_create returned NULL");
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to create ncnn_net_t", t);
        }
    }

    public static String ncnnVersion() {
        return NcnnNative.version();
    }

    public static int ncnnVersionNumber() {
        return NcnnNative.versionNumber();
    }

    public void setOption(NcnnOption option) {
        ensureOpen();
        try {
            NcnnNative.ncnn_net_set_option.invokeExact(handle, option.handle());
        } catch (Throwable t) {
            throw new NcnnException("Failed to set net option", t);
        }
    }

    public void setVulkanDevice(int deviceIndex) {
        ensureOpen();
        if (NcnnNative.ncnn_net_set_vulkan_device == null) {
            throw new NcnnException("Loaded ncnn library was compiled without Vulkan support");
        }
        try {
            NcnnNative.ncnn_net_set_vulkan_device.invokeExact(handle, deviceIndex);
        } catch (Throwable t) {
            throw new NcnnException("Failed to set Vulkan device index " + deviceIndex, t);
        }
    }

    public void loadParam(Path paramPath) {
        ensureOpen();
        Path abs = paramPath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(abs)) {
            throw new NcnnException("Model param file not found: " + abs);
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pathSeg = arena.allocateFrom(abs.toString());
            int rc = (int) NcnnNative.ncnn_net_load_param.invokeExact(handle, pathSeg);
            if (rc != 0) {
                throw new NcnnException("ncnn_net_load_param failed for " + abs + " with code " + rc);
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to load param file: " + abs, t);
        }
    }

    public void loadModel(Path modelPath) {
        ensureOpen();
        Path abs = modelPath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(abs)) {
            throw new NcnnException("Model weights file not found: " + abs);
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment pathSeg = arena.allocateFrom(abs.toString());
            int rc = (int) NcnnNative.ncnn_net_load_model.invokeExact(handle, pathSeg);
            if (rc != 0) {
                throw new NcnnException("ncnn_net_load_model failed for " + abs + " with code " + rc);
            }
        } catch (NcnnException e) {
            throw e;
        } catch (Throwable t) {
            throw new NcnnException("Failed to load model file: " + abs, t);
        }
    }

    public List<String> getInputNames() {
        ensureOpen();
        try {
            int count = (int) NcnnNative.ncnn_net_get_input_count.invokeExact(handle);
            List<String> names = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                MemorySegment ptr = (MemorySegment) NcnnNative.ncnn_net_get_input_name.invokeExact(handle, i);
                if (!MemorySegment.NULL.equals(ptr)) {
                    names.add(ptr.reinterpret(256).getString(0));
                }
            }
            return List.copyOf(names);
        } catch (Throwable t) {
            throw new NcnnException("Failed to query net input names", t);
        }
    }

    public List<String> getOutputNames() {
        ensureOpen();
        try {
            int count = (int) NcnnNative.ncnn_net_get_output_count.invokeExact(handle);
            List<String> names = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                MemorySegment ptr = (MemorySegment) NcnnNative.ncnn_net_get_output_name.invokeExact(handle, i);
                if (!MemorySegment.NULL.equals(ptr)) {
                    names.add(ptr.reinterpret(256).getString(0));
                }
            }
            return List.copyOf(names);
        } catch (Throwable t) {
            throw new NcnnException("Failed to query net output names", t);
        }
    }

    public NcnnExtractor createExtractor() {
        ensureOpen();
        return new NcnnExtractor(handle);
    }

    public void clear() {
        ensureOpen();
        try {
            NcnnNative.ncnn_net_clear.invokeExact(handle);
        } catch (Throwable t) {
            throw new NcnnException("Failed to clear ncnn_net_t", t);
        }
    }

    private void ensureOpen() {
        if (handle == null) {
            throw new IllegalStateException("NcnnNet has already been closed");
        }
    }

    @Override
    public void close() {
        if (handle != null) {
            MemorySegment toFree = handle;
            handle = null;
            try {
                NcnnNative.ncnn_net_destroy.invokeExact(toFree);
            } catch (Throwable t) {
                throw new NcnnException("Failed to destroy ncnn_net_t", t);
            }
        }
    }
}
