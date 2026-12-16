# GSW Java

This repository provides high-performance, type-safe Java bindings for the [TEOS-10](https://www.teos-10.org/) Gibbs SeaWater (GSW) 
[C-library](https://github.com/TEOS-10/GSW-C) using the native [Java Foreign Function & Memory (FFM) API](https://openjdk.org/jeps/454). 
It bundles the official C source code as a Git submodule, allowing developers to execute precise oceanographic 
thermodynamic calculations directly in Java without JNI overhead.

This project uses Java 25 and `jextract` to export a single wrapper class. A list of provided GSW functions can be 
found in the `jextract.args` file.

## Usage

```java
import io.nasumilu.gsw.GSW;

void main(String[] args) {
    var gsw = new GSW();
    double sp = 36.2;  // Practical Salinity
    double t = 26.5;  // in-situ temperature
    double z = -100;   // Depth in meters (m)
    double lng = -85.0;// Longitude
    double lat = 25.0; // Latitude

    double p = gsw.pFromZ(z, lat); // Sea Pressure
    double sa = gsw.saFromSP(sp, p, lng, lat); // Absolute Salinity
    double ct = gsw.ctFromT(sa, t, p); // Conservative Temperature
    double ssp = gsw.soundSpeed(sa, ct, p); // Sound Speed

    IO.println("Sound Speed: %.2f m/s".formatted(ssp));
    // Output: Sound Speed: 1540.68 m/s
}
```

Because native binaries are bundled, the first `GSW` constructor extracts and loads the shared library for the current
operating system and CPU architecture (`linux`, `windows`, or `macos`, and `x86_64` or `aarch64`). Later instances
reuse that load. A JVM shutdown hook deletes the extracted temporary file. 

