/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

import org.jspecify.annotations.NullMarked;

/**
 * Java Foreign Function &amp; Memory bindings for the
 * <a href="https://www.teos-10.org/">Gibbs SeaWater (GSW) Oceanographic Toolbox</a>.
 *
 * <p>
 * The toolbox implements the Thermodynamic Equation of Seawater 2010 (TEOS-10).
 * This module publishes the seawater and frazil-ice routines as
 * {@link io.nasumilu.gsw.GSW}. Downcalls to the native {@code gsw_*} symbols
 * stay inside that class and are not exported. Humid-air routines from the
 * upstream toolbox are not part of this module.
 *
 * <h2>Required modules</h2>
 *
 * <ul>
 *   <li>{@code java.logging} — {@code io.nasumilu.gsw.GSW} logs native-library
 *       extraction and shutdown cleanup at {@code INFO}.</li>
 *   <li>{@code org.jspecify} — this module is
 *       {@link org.jspecify.annotations.NullMarked null-marked}. Reference
 *       arguments and return values of the exported API do not accept or
 *       produce {@code null}.</li>
 * </ul>
 *
 * <h2>Native library</h2>
 *
 * <p>
 * The first {@link io.nasumilu.gsw.GSW#GSW() GSW} constructor extracts the
 * bundled GSW-C shared library for the running operating system and CPU
 * architecture and loads it with {@link System#load(String)}. Later
 * constructors reuse that load. A JVM shutdown hook deletes the extracted
 * temporary file.
 *
 * <p>
 * The library is a classpath resource under {@code /native/gsw/}. The directory
 * name is the operating system, a hyphen, and the architecture:
 * {@code linux-x86_64}, {@code linux-aarch64}, {@code windows-x86_64},
 * {@code windows-aarch64}, {@code macos-x86_64}, or {@code macos-aarch64}.
 * The file name is {@code libgswteos-10.so} on Linux,
 * {@code libgswteos-10.dylib} on macOS, and {@code gswteos-10.dll} on Windows.
 * Any other operating system or architecture fails with
 * {@link UnsatisfiedLinkError}.
 *
 * <h2>Running</h2>
 *
 * <p>
 * Grant this module native access when starting the JVM:
 *
 * <pre>{@code
 * java --enable-native-access=nasumilu.gsw ...
 * }</pre>
 *
 * <h2>Example</h2>
 *
 * <pre>{@code
 * var gsw = new GSW();
 * double sp = 36.2;   // Practical Salinity
 * double t = 26.5;    // in-situ temperature (°C, ITS-90)
 * double z = -100;    // height (m); negative in the ocean
 * double lng = -85.0; // longitude (decimal degrees)
 * double lat = 25.0;  // latitude (decimal degrees, north positive)
 *
 * double p = gsw.pFromZ(z, lat);          // sea pressure (dbar)
 * double sa = gsw.saFromSP(sp, p, lng, lat); // Absolute Salinity (g/kg)
 * double ct = gsw.ctFromT(sa, t, p);      // Conservative Temperature (°C)
 * double ssp = gsw.soundSpeed(sa, ct, p); // sound speed (m/s)
 * }</pre>
 *
 * <p>
 * Units, the {@link io.nasumilu.gsw.GSW#GSW_INVALID_VALUE invalid-value sentinel},
 * and a catalogue of every public method are in the
 * {@link io.nasumilu.gsw package description}.
 *
 * <h2>Licenses</h2>
 *
 * <p>
 * This binding is released under the MIT License. The bundled GSW-C library is
 * Copyright (c) 2011, SCOR/IAPSO WG127, under a 3-clause BSD-style license.
 *
 * @see io.nasumilu.gsw.GSW
 * @see <a href="https://www.teos-10.org/software.htm">GSW Oceanographic Toolbox</a>
 * @since 1.0
 */
@NullMarked
module nasumilu.gsw {
    requires java.logging;
    requires org.jspecify;
    exports io.nasumilu.gsw;
}