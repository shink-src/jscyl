# jscyl

A Java (Maven) library for AI-based image upscaling (compatible with [Upscayl](https://github.com/upscayl/upscayl) / Real-ESRGAN `.param` + `.bin` models) via a thin [Project Panama (FFM API)](https://openjdk.org/jeps/454) wrapper around `ncnn`.

## Requirements

- Java 22+ (Project Panama Foreign Function & Memory API)
- Maven 3.9+
- JVM flag: `--enable-native-access=ALL-UNNAMED` (or the respective module name)

Native `ncnn` libraries for `windows-x86_64` (`src/main/resources/natives/windows-x86_64/ncnn.dll`) and `linux-x86_64` (`src/main/resources/natives/linux-x86_64/libncnn.so`) are bundled and loaded automatically. Alternatively, you can specify a custom path via `-Djscyl.ncnn.path=/path/to/ncnn.dll` (or `libncnn.so` / `libncnn.dylib`).

## Build & Test

```bash
mvn test
mvn install
```

The test suite upscales `src/test/resources/images/sample.png` (64×64) by 4× to 256×256 using the Real-ESRGAN `realesr-animevideov3-x4` model and writes the result to `target/test-output/sample-4x.png`.

## Maven Dependency

```xml
<dependency>
    <groupId>io.github.jscyl</groupId>
    <artifactId>jscyl</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Usage

```java
import io.github.jscyl.ImageUpscaler;
import io.github.jscyl.UpscaleOptions;
import java.nio.file.Path;

UpscaleOptions options = UpscaleOptions.builder()
        .tileSize(200)
        .tilePad(10)
        .useVulkan(false) // set to true for Vulkan GPU acceleration
        .build();

try (ImageUpscaler upscaler = ImageUpscaler.create(
        Path.of("models/realesr-animevideov3-x4.param"),
        Path.of("models/realesr-animevideov3-x4.bin"),
        options)) {
    upscaler.upscale(Path.of("input.png"), Path.of("output-4x.png"));
}
```

## Licenses

- This project is licensed under the [Apache License 2.0](LICENSE).
- Bundled third-party components have their own licenses (`ncnn` and `Real-ESRGAN` models under the BSD-3-Clause License; `4x_SGI` under GPL-3.0-only); see [THIRD-PARTY-LICENSES.md](THIRD-PARTY-LICENSES.md) for details.
