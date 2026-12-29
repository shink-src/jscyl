package io.github.jscyl.ncnn;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.Arena;
import java.lang.foreign.SymbolLookup;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * Resolves and loads the native ncnn shared library for Panama (FFM API).
 */
public final class NcnnLoader {

    public static final String LIBRARY_PATH_PROPERTY = "jscyl.ncnn.path";

    private static volatile SymbolLookup loadedLookup;

    private NcnnLoader() {
    }

    /**
     * Explicitly loads the native ncnn library from the given filesystem path.
     */
    public static synchronized SymbolLookup load(Path libraryPath) {
        if (loadedLookup != null) {
            return loadedLookup;
        }
        Path absolute = libraryPath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolute)) {
            throw new NcnnException("Native ncnn library not found at: " + absolute);
        }
        loadedLookup = SymbolLookup.libraryLookup(absolute, Arena.global());
        return loadedLookup;
    }

    /**
     * Loads the native ncnn library using the default resolution order:
     * <ol>
     *   <li>System property {@code jscyl.ncnn.path}</li>
     *   <li>Bundled native resource under {@code /natives/<os>-<arch>/<lib>}</li>
     *   <li>System library path via {@link SymbolLookup#libraryLookup(String, Arena)}</li>
     * </ol>
     */
    public static synchronized SymbolLookup loadDefault() {
        if (loadedLookup != null) {
            return loadedLookup;
        }

        String configuredPath = System.getProperty(LIBRARY_PATH_PROPERTY);
        if (configuredPath != null && !configuredPath.isBlank()) {
            return load(Path.of(configuredPath));
        }

        String platformDir = detectPlatformDir();
        String libFileName = detectLibraryFileName();
        String resourcePath = "/natives/" + platformDir + "/" + libFileName;

        try (InputStream in = NcnnLoader.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                Path extracted = extractBundledLibrary(in, platformDir, libFileName);
                loadedLookup = SymbolLookup.libraryLookup(extracted, Arena.global());
                return loadedLookup;
            }
        } catch (IOException e) {
            throw new NcnnException("Failed to extract bundled native library " + resourcePath, e);
        }

        try {
            loadedLookup = SymbolLookup.libraryLookup(libFileName, Arena.global());
            return loadedLookup;
        } catch (IllegalArgumentException e) {
            if ("libncnn.so".equals(libFileName)) {
                try {
                    loadedLookup = SymbolLookup.libraryLookup("libncnn.so.1", Arena.global());
                    return loadedLookup;
                } catch (IllegalArgumentException ignored) {
                    // Fall through to report the primary error below.
                }
            }
            throw new NcnnException(
                    "Could not load ncnn native library '" + libFileName
                            + "' from classpath (" + resourcePath + ") or system path. "
                            + "Set -D" + LIBRARY_PATH_PROPERTY + "=/path/to/" + libFileName,
                    e);
        }
    }

    private static Path extractBundledLibrary(InputStream in, String platformDir, String libFileName)
            throws IOException {
        Path tempDir = Files.createTempDirectory("jscyl-ncnn-" + platformDir + "-");
        tempDir.toFile().deleteOnExit();
        Path target = tempDir.resolve(libFileName);
        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        target.toFile().setExecutable(true, true);
        target.toFile().deleteOnExit();
        return target;
    }

    static String detectPlatformDir() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);

        String normalizedOs;
        if (os.contains("win")) {
            normalizedOs = "windows";
        } else if (os.contains("mac") || os.contains("darwin")) {
            normalizedOs = "macos";
        } else if (os.contains("linux")) {
            normalizedOs = "linux";
        } else {
            normalizedOs = os.replaceAll("[^a-z0-9]", "");
        }

        String normalizedArch;
        if (arch.equals("amd64") || arch.equals("x86_64")) {
            normalizedArch = "x86_64";
        } else if (arch.equals("aarch64") || arch.equals("arm64")) {
            normalizedArch = "aarch64";
        } else {
            normalizedArch = arch;
        }

        return normalizedOs + "-" + normalizedArch;
    }

    static String detectLibraryFileName() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return "ncnn.dll";
        } else if (os.contains("mac") || os.contains("darwin")) {
            return "libncnn.dylib";
        } else {
            return "libncnn.so";
        }
    }
}
