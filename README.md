# GSW Java

Java bindings for the [Gibbs SeaWater (GSW) Oceanographic Toolbox](https://www.teos-10.org/software.htm), the reference implementation of the [Thermodynamic Equation of Seawater 2010 (TEOS-10)](https://www.teos-10.org/). A Java program calls one type, `io.nasumilu.gsw.GSW`, and that type calls the official [GSW-C](https://github.com/TEOS-10/GSW-C) library through the [Foreign Function & Memory API](https://openjdk.org/jeps/454).

The Maven coordinates are `io.nasumilu:gsw:3.06.16-0`. The version matches the bundled GSW-C release, Git tag `v3.06.16-0`.

## Purpose

`GSW` evaluates TEOS-10 seawater properties: salinity conversions, temperature, enthalpy, entropy, sea pressure and height, density and specific volume, sound speed, stability, frazil ice, and vertical interpolation of a cast. The native routines run in-process. The JAR carries a prebuilt shared library for Linux, Windows, and macOS on x86_64 and aarch64.

Units, the invalid-value sentinel, and a catalogue of every public method are in the `io.nasumilu.gsw` package description. `mvn verify` writes the same documentation to `docs/apidocs`.

## Contents

The module name is `nasumilu.gsw`. It exports the package `io.nasumilu.gsw`. That package has one public type, `GSW`. jextract generates the `gsw_*` declarations into `io.nasumilu.gsw.ffm` from the allow-list in `native/includes.txt`. Those declarations stay inside the module.

`GSW` provides:

- **Salinity.** Practical Salinity (PSS-78), Absolute Salinity, Reference Salinity, Preformed Salinity, Absolute Salinity Anomaly, Knudsen Salinity, conductivity (mS/cm), and a laboratory salinometer conductivity ratio.
- **Temperature, enthalpy, and entropy.** In-situ temperature (ITS-90), Conservative Temperature, potential temperature, specific enthalpy (J/kg), and specific entropy (J/(kg·K)).
- **Pressure and height.** Sea pressure (dbar) from height (m, positive upward) and the reverse, with or without a dynamic height anomaly and sea-surface geopotential. Gravitational acceleration from latitude and pressure.
- **Density, specific volume, and stability.** In-situ density, potential-density anomalies σ₀ through σ₄, specific volume and its first derivatives, thermal expansion, haline contraction, sound speed, adiabatic lapse rate, cabbeling, the thermobaric coefficient, and buoyancy frequency N².
- **Ice and casts.** Adiabatic frazil-ice ratios and the equilibrium state after frazil-ice formation. Linear interpolation of a cast, and Reiniger and Ross (1968) interpolation.

Density, specific volume, sound speed, the expansion and contraction coefficients, cabbeling, the thermobaric coefficient, and the pressure–height conversions use the 75-term expression for specific volume (Roquet et al., 2015). That expression is most accurate inside the oceanographic funnel described by McDougall et al. (2003).

`GSW.GSW_INVALID_VALUE` (`9e15`) is the finite sentinel the native library returns when a result is undefined. Absolute Salinity conversions that miss the Absolute Salinity Anomaly Ratio atlas return it. `rr68InterpSaCt` fills both output rows with it when the Reiniger and Ross preconditions are not met. Other routines report bad input as NaN.

A `GSW` instance may be shared across threads. Each call that needs off-heap memory uses a confined arena for that call. The stream returned by `specvolAlphaBeta(Stream)` owns an arena, so close that stream when the caller is done with it.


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

- JDK 25
- Maven
- [Zig](https://ziglang.org/) on `PATH`, or `-Dzig.bin=` pointing at the executable
- `jextract` on `PATH`, or `-Djextract.bin=` pointing at the executable

GSW-C is the Git submodule `native/gsw-c` ([TEOS-10/GSW-C](https://github.com/TEOS-10/GSW-C), tag `v3.06.16-0`). Initialize it after a clone that omitted submodules:

```bash
git submodule update --init native/gsw-c
```

## Build

```bash
mvn package   # cross-compile the six libraries, run jextract, build the JAR
mvn test      # compile the libraries and bindings, then the check-data suite
mvn verify    # tests, then Javadoc at docs/apidocs
mvn install   # install io.nasumilu:gsw:3.06.16-0 into the local repository
```

`generate-sources` runs two tools from `native/`:

1. `zig build --prefix target/native-out` writes a ReleaseFast shared library under `target/native-out/<os>-<arch>/` for every row in the table above.
2. `jextract` reads `native/gsw-c/gswteos-10.h` and `native/includes.txt` and writes `io.nasumilu.gsw.ffm` to `target/generated-sources/jextract`.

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

Grant the module native access:

```text
java --enable-native-access=nasumilu.gsw
```

```java
import io.nasumilu.gsw.GSW;

void main() {
    var gsw = new GSW();
    double sp = 36.2;   // Practical Salinity (PSS-78)
    double t = 26.5;    // in-situ temperature (°C, ITS-90)
    double z = -100;    // height (m); negative in the ocean
    double lng = -85.0; // longitude (decimal degrees)
    double lat = 25.0;  // latitude (decimal degrees, north positive)

    double p = gsw.pFromZ(z, lat);             // sea pressure (dbar)
    double sa = gsw.saFromSP(sp, p, lng, lat); // Absolute Salinity (g/kg)
    double ct = gsw.ctFromT(sa, t, p);         // Conservative Temperature (°C)
    double ssp = gsw.soundSpeed(sa, ct, p);    // sound speed (m/s)

    IO.println("Sound Speed: %.2f m/s".formatted(ssp));
    // Output: Sound Speed: 1540.68 m/s
}
```

## Tests

`mvn test` runs `GSWTest` against the reference values in `gsw_data_v3_0.nc` (check-data version 3.06.16). The POM copies that file from `native/gsw-c` onto the test classpath, and the tests read it with Unidata `cdm-core` (test scope). A scalar result passes when the absolute difference is at most the dataset tolerance, or at most 32 times the unit in the last place of the largest magnitude among the expected value and the inputs, with that unit taken from Java `float`. Rows whose reference value is NaN or `GSW_INVALID_VALUE` are skipped. Separate cases cover gravitational acceleration, frazil properties, linear interpolation, and Reiniger and Ross interpolation, including the sentinel both output rows receive when a cast is too short for Reiniger and Ross.

## License

This binding is released under the MIT License, Copyright (c) 2026 Nasumilu, LLC. The bundled GSW-C library is Copyright (c) 2011, SCOR/IAPSO WG127, under the 3-clause BSD-style license reproduced in [`LICENSE`](LICENSE) and in [`native/gsw-c/LICENSE`](native/gsw-c/LICENSE).
