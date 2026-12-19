# GSW Java

Java bindings for the [Gibbs SeaWater (GSW) Oceanographic Toolbox](https://www.teos-10.org/software.htm), the reference implementation of the [Thermodynamic Equation of Seawater 2010 (TEOS-10)](https://www.teos-10.org/). A Java program calls static methods on `Salinity`, `Temperature`, `Pressure`, and `Density` in `io.nasumilu.gsw`. Those methods call the official [GSW-C](https://github.com/TEOS-10/GSW-C) library through the [Foreign Function & Memory API](https://openjdk.org/jeps/454).

The Maven coordinates are `io.nasumilu:gsw:4.0.0`. That version is the version of this binding. The bundled GSW-C library is Git tag `v3.06.16-0`.

## Purpose

The four types evaluate TEOS-10 seawater properties. `Salinity` converts salinity and conductivity. `Temperature` converts in-situ temperature, Conservative Temperature, potential temperature, specific enthalpy, and specific entropy. `Pressure` converts sea pressure and height and evaluates gravitational acceleration. `Density` evaluates density, specific volume, sound speed, and the related thermodynamic derivatives. The native routines run in-process. The JAR carries a prebuilt shared library for Linux, Windows, and macOS on x86_64 and aarch64.

Units and a catalogue of every public method are in the `io.nasumilu.gsw` package description. `mvn verify` writes the same documentation to `docs/apidocs`.

## Contents

The module name is `nasumilu.gsw`. It exports the package `io.nasumilu.gsw`.

Call these static methods:

- **`Salinity`.** Practical Salinity (PSS-78), Absolute Salinity, Reference Salinity, Preformed Salinity, Absolute Salinity Anomaly, Knudsen Salinity, conductivity (mS/cm), and a laboratory salinometer conductivity ratio.
- **`Temperature`.** In-situ temperature (ITS-90), Conservative Temperature, potential temperature, and specific entropy (J/(kg·K)). `ctFromEnthalpy` accepts specific enthalpy (J/kg). This binding returns Conservative Temperature from that enthalpy. It has no method that returns enthalpy.
- **`Pressure`.** Sea pressure (dbar) from height (m, positive upward) and the reverse, with or without a dynamic height anomaly and sea-surface geopotential. Gravitational acceleration from latitude and pressure.
- **`Density`.** In-situ density, potential-density anomalies σ₀ through σ₄, specific volume and its first derivatives, thermal expansion, saline contraction, sound speed, adiabatic lapse rate, cabbeling, and the thermobaric coefficient. `SpecVolAlphaBeta` and `SpecVolFirstDerivatives` carry the multi-value results.

The first call into any of the four types extracts the bundled shared library for the running platform and loads it. Later calls reuse that library. A JVM shutdown hook deletes the extracted temporary file. Extraction and cleanup are logged at `INFO`.

The module requires `java.logging` and `org.jspecify`. The exported API is null-marked: reference arguments and return values do not accept or produce null. Humid-air routines from the upstream toolbox are outside this module.

Density, specific volume, sound speed, the expansion and contraction coefficients, cabbeling, the thermobaric coefficient, Absolute Salinity from density, and the pressure–height conversions use the 75-term expression for specific volume (Roquet et al., 2015). That expression is most accurate inside the oceanographic funnel described by McDougall et al. (2003).

GSW-C uses `9e15` as a finite sentinel when a result is undefined, including when an Absolute Salinity Anomaly Ratio lookup cannot be evaluated. `Salinity.spFromSa`, `spFromSr`, `sstarFromSa`, `saFromSstar`, `sstarFromSp`, `spFromSstar`, and `cFromSp` return NaN for that sentinel. The other methods return the native value unchanged, so `saFromSP` and `deltaSaFromSp` can return `9e15`.

The static methods may be called from any thread. Each call that needs off-heap memory uses a confined arena for that call and releases it before the call returns. `Density.specvolAlphaBeta(Stream)` maps each triple through the scalar method, so the stream does not hold native memory.

### Native library

Zig compiles `gsw_oceanographic_toolbox.c` and `gsw_saar.c` from the GSW-C submodule into `libgswteos-10`. Absolute Salinity Anomaly Ratio tables are linked into that library. The JAR contains one shared library for each of these targets:

| System | Resource directory | File |
| --- | --- | --- |
| Linux x86_64 | `native/gsw/linux-x86_64` | `libgswteos-10.so` |
| Linux aarch64 | `native/gsw/linux-aarch64` | `libgswteos-10.so` |
| Windows x86_64 | `native/gsw/windows-x86_64` | `gswteos-10.dll` |
| Windows aarch64 | `native/gsw/windows-aarch64` | `gswteos-10.dll` |
| macOS x86_64 | `native/gsw/macos-x86_64` | `libgswteos-10.dylib` |
| macOS aarch64 | `native/gsw/macos-aarch64` | `libgswteos-10.dylib` |


## Requirements

- JDK 22 or newer. The POM sets `maven.compiler.release` to 22. GitHub Actions builds the docs with Temurin 25.
- Maven
- [Zig](https://ziglang.org/) 0.16 on `PATH`, or `-Dzig.bin=` pointing at the executable. The docs workflow pins Zig 0.16.0.

GSW-C is the Git submodule `native/gsw-c` ([TEOS-10/GSW-C](https://github.com/TEOS-10/GSW-C), tag `v3.06.16-0`). Initialize it after a clone that omitted submodules:

```bash
git submodule update --init native/gsw-c
```

## Build

```bash
mvn package   # cross-compile the six libraries and build the JAR
mvn test      # compile the libraries, then the check-data suite
mvn verify    # tests, then Javadoc at docs/apidocs
mvn install   # install io.nasumilu:gsw:4.0.0 into the local repository
```

`generate-sources` runs `zig build --prefix target/native-out` from `native/`. That writes a ReleaseFast shared library under `target/native-out/<os>-<arch>/` for every row in the table above.

`process-resources` copies each `*.so`, `*.dylib`, and `*.dll` into the JAR at `native/gsw/<os>-<arch>/`.

To build or check the C library on its own, from `native/`:

```bash
zig build --prefix ../target/native-out
zig build test    # upstream gsw_check on the host
```

## Usage

```xml
<dependency>
    <groupId>io.nasumilu</groupId>
    <artifactId>gsw</artifactId>
    <version>4.0.0</version> <!-- or latest release -->
</dependency>
```

The snippet below is a Java 25 compact source file (`void main` and `java.lang.IO`). On JDK 22 or 23, call the same methods from a class with a `main` method and print with `System.out`.

Grant the module native access:

```text
java --enable-native-access=nasumilu.gsw
```

```java
import io.nasumilu.gsw.Density;
import io.nasumilu.gsw.Pressure;
import io.nasumilu.gsw.Salinity;
import io.nasumilu.gsw.Temperature;

void main() {
    double sp = 36.2;   // Practical Salinity (PSS-78)
    double t = 26.5;    // in-situ temperature (°C, ITS-90)
    double z = -100;    // height (m); negative in the ocean
    double lng = -85.0; // longitude (decimal degrees)
    double lat = 25.0;  // latitude (decimal degrees, north positive)

    double p = Pressure.pFromZ(z, lat);             // sea pressure (dbar)
    double sa = Salinity.saFromSP(sp, p, lng, lat); // Absolute Salinity (g/kg)
    double ct = Temperature.ctFromT(sa, t, p);      // Conservative Temperature (°C)
    double ssp = Density.soundSpeed(sa, ct, p);     // sound speed (m/s)

    IO.println("Sound Speed: %.2f m/s".formatted(ssp));
    // Output: Sound Speed: 1540.68 m/s
}
```

## Tests

`mvn test` runs `GSWTest` against the reference values in `gsw_data_v3_0.nc` (check-data version 3.06.16). The POM copies that file from `native/gsw-c` onto the test classpath, and the tests read it with Unidata `cdm-core` (test scope). A scalar result passes when the absolute difference is at most the larger of the dataset tolerance and 32 times the unit in the last place of the largest magnitude among the expected value and the inputs, with that unit taken from Java `float`. When the reference value is NaN and every input is NaN, the result must be NaN. When the reference value is NaN and an input is finite, that row is skipped. A separate case checks `Pressure.grav`.

## License

This binding is released under the MIT License, Copyright (c) 2026 Nasumilu, LLC. The bundled GSW-C library is Copyright (c) 2011, SCOR/IAPSO WG127, under the 3-clause BSD-style license reproduced in [`LICENSE`](LICENSE) and in [`native/gsw-c/LICENSE`](native/gsw-c/LICENSE).
