package io.github.jscyl.ncnn;

import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.Optional;

/**
 * Low-level Project Panama (FFM API) bindings to ncnn's official C API ({@code c_api.h}).
 */
final class NcnnNative {

    // Pixel format constants from ncnn/c_api.h
    static final int NCNN_MAT_PIXEL_RGB = 1;
    static final int NCNN_MAT_PIXEL_BGR = 2;
    static final int NCNN_MAT_PIXEL_GRAY = 3;
    static final int NCNN_MAT_PIXEL_RGBA = 4;
    static final int NCNN_MAT_PIXEL_BGRA = 5;

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LOOKUP = NcnnLoader.loadDefault();

    // Version
    static final MethodHandle ncnn_version = downcall("ncnn_version",
            FunctionDescriptor.of(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_version_number = downcall("ncnn_version_number",
            FunctionDescriptor.of(ValueLayout.JAVA_INT));

    // Option API
    static final MethodHandle ncnn_option_create = downcall("ncnn_option_create",
            FunctionDescriptor.of(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_option_destroy = downcall("ncnn_option_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_option_get_num_threads = downcall("ncnn_option_get_num_threads",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_option_set_num_threads = downcall("ncnn_option_set_num_threads",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_option_get_use_vulkan_compute = downcall("ncnn_option_get_use_vulkan_compute",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_option_set_use_vulkan_compute = downcall("ncnn_option_set_use_vulkan_compute",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_option_set_use_fp16_packed = downcall("ncnn_option_set_use_fp16_packed",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_option_set_use_fp16_storage = downcall("ncnn_option_set_use_fp16_storage",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_option_set_use_fp16_arithmetic = downcall("ncnn_option_set_use_fp16_arithmetic",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    // Net API
    static final MethodHandle ncnn_net_create = downcall("ncnn_net_create",
            FunctionDescriptor.of(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_destroy = downcall("ncnn_net_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_set_option = downcall("ncnn_net_set_option",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_set_vulkan_device = optionalDowncall("ncnn_net_set_vulkan_device",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_net_load_param = downcall("ncnn_net_load_param",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_load_model = downcall("ncnn_net_load_model",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_clear = downcall("ncnn_net_clear",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_get_input_count = downcall("ncnn_net_get_input_count",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_get_output_count = downcall("ncnn_net_get_output_count",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_net_get_input_name = downcall("ncnn_net_get_input_name",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_net_get_output_name = downcall("ncnn_net_get_output_name",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

    // Extractor API
    static final MethodHandle ncnn_extractor_create = downcall("ncnn_extractor_create",
            FunctionDescriptor.of(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_extractor_destroy = downcall("ncnn_extractor_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_extractor_set_option = downcall("ncnn_extractor_set_option",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_extractor_input = downcall("ncnn_extractor_input",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_extractor_extract = downcall("ncnn_extractor_extract",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));

    // Mat API
    static final MethodHandle ncnn_mat_destroy = downcall("ncnn_mat_destroy",
            FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_get_dims = downcall("ncnn_mat_get_dims",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_get_w = downcall("ncnn_mat_get_w",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_get_h = downcall("ncnn_mat_get_h",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_get_c = downcall("ncnn_mat_get_c",
            FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_from_pixels = downcall("ncnn_mat_from_pixels",
            FunctionDescriptor.of(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS));
    static final MethodHandle ncnn_mat_to_pixels = downcall("ncnn_mat_to_pixels",
            FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_INT));
    static final MethodHandle ncnn_mat_substract_mean_normalize = downcall("ncnn_mat_substract_mean_normalize",
            FunctionDescriptor.ofVoid(
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS));

    private NcnnNative() {
    }

    static String version() {
        try {
            MemorySegment ptr = (MemorySegment) ncnn_version.invokeExact();
            return ptr.reinterpret(64).getString(0);
        } catch (Throwable t) {
            throw new NcnnException("Failed to query ncnn version", t);
        }
    }

    static int versionNumber() {
        try {
            return (int) ncnn_version_number.invokeExact();
        } catch (Throwable t) {
            throw new NcnnException("Failed to query ncnn version number", t);
        }
    }

    private static MethodHandle downcall(String name, FunctionDescriptor descriptor) {
        MemorySegment symbol = LOOKUP.find(name)
                .orElseThrow(() -> new NcnnException("Native symbol not found in ncnn library: " + name));
        return LINKER.downcallHandle(symbol, descriptor);
    }

    private static MethodHandle optionalDowncall(String name, FunctionDescriptor descriptor) {
        Optional<MemorySegment> symbol = LOOKUP.find(name);
        return symbol.map(memorySegment -> LINKER.downcallHandle(memorySegment, descriptor)).orElse(null);
    }
}
