# jscyl

Eine Java-Library (Maven) für KI-basiertes Bild-Upscaling (kompatibel mit [Upscayl](https://github.com/upscayl/upscayl) / Real-ESRGAN `.param` + `.bin` Modellen) über einen dünnen [Project Panama (FFM API)](https://openjdk.org/jeps/454)-Wrapper um `ncnn`.

## Voraussetzungen

- Java 22+ (Project Panama Foreign Function & Memory API)
- Maven 3.9+
- Beim Start der JVM: `--enable-native-access=ALL-UNNAMED` (oder den jeweiligen Modulnamen)

Die native `ncnn.dll` für `windows-x86_64` ist in `src/main/resources/natives/windows-x86_64/ncnn.dll` gebündelt und wird automatisch geladen. Alternativ kann ein eigener Pfad über `-Djscyl.ncnn.path=/pfad/zu/ncnn.dll` (bzw. `libncnn.so` / `libncnn.dylib`) angegeben werden.

## Installation & Test

```bash
mvn test
mvn install
```

Der Test skaliert `src/test/resources/images/sample.png` (64×64) mit dem Real-ESRGAN-Modell `realesr-animevideov3-x4` auf 4-fache Größe (256×256) und speichert das Ergebnis unter `target/test-output/sample-4x.png`.

## Einbindung per Maven

```xml
<dependency>
    <groupId>io.github.jscyl</groupId>
    <artifactId>jscyl</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

## Verwendung

```java
import io.github.jscyl.ImageUpscaler;
import io.github.jscyl.UpscaleOptions;
import java.nio.file.Path;

UpscaleOptions options = UpscaleOptions.builder()
        .tileSize(200)
        .tilePad(10)
        .useVulkan(false) // true für GPU-Beschleunigung über Vulkan
        .build();

try (ImageUpscaler upscaler = ImageUpscaler.create(
        Path.of("models/realesr-animevideov3-x4.param"),
        Path.of("models/realesr-animevideov3-x4.bin"),
        options)) {
    upscaler.upscale(Path.of("input.png"), Path.of("output-4x.png"));
}
```

## Lizenzen

- Dieses Projekt steht unter der [Apache License 2.0](LICENSE).
- Enthaltene Drittkomponenten (`ncnn` und `Real-ESRGAN`-Modelle) stehen unter der BSD-3-Clause-Lizenz; Details siehe [THIRD-PARTY-LICENSES.md](THIRD-PARTY-LICENSES.md).
