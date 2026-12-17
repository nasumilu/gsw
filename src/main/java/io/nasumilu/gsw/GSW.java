/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

package io.nasumilu.gsw;

//import io.nasumilu.gsw.ffm.gswteos_10_h;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.stream.Stream;


/**
 * GSW - Gibbs SeaWater Oceanographic Toolbox for Java.
 *
 * <p>
 * Java bindings for the <b>Gibbs SeaWater (GSW) Oceanographic Toolbox</b>, providing access to
 * the Thermodynamic Equation Of Seawater - 2010 (TEOS-10) standard for the properties of
 * seawater, ice, and humid air.
 *
 * <h2>Overview</h2>
 *
 * <p>
 * This class provides a Java interface to the native GSW C library, enabling oceanographic
 * calculations including:
 *
 * <ul>
 *   <li><b>Salinity conversions</b>: Practical Salinity (SP), Absolute Salinity (SA), Reference Salinity (SR)</li>
 *   <li><b>Temperature conversions</b>: Conservative Temperature (CT), in-situ temperature, potential temperature</li>
 *   <li><b>Density calculations</b>: in-situ density, potential density, sigma values</li>
 *   <li><b>Thermodynamic properties</b>: specific volume, sound speed, thermal expansion, haline contraction</li>
 *   <li><b>Vertical stability</b>: buoyancy frequency (N²), adiabatic lapse rate</li>
 *   <li><b>Pressure-depth conversions</b>: sea pressure from height and vice versa</li>
 * </ul>
 *
 * <p>
 * Argument units, the invalid-value sentinel, and a catalogue of every public
 * method are summarized in the {@linkplain io.nasumilu.gsw package description}.
 *
 * <h2>Usage</h2>
 *
 * <p>
 * Construct a {@code GSW} and call the thermodynamic methods:
 *
 * <pre>{@code
 * var gsw = new GSW();
 * double sp = 36.2;  // Practical Salinity
 * double t = 26.5;  // in-situ temperature
 * double z = -100;   // Depth in meters (m)
 * double lng = -85.0;// Longitude
 * double lat = 25.0; // Latitude
 *
 * double p = gsw.pFromZ(z, lat);  // Sea Pressure
 * double sa = gsw.saFromSP(sp, p, lng, lat); // Absolute Salinity
 * double ct = gsw.ctFromT(sa, t, p); // Conservative Temperature
 * double ssp = gsw.soundSpeed(sa, ct, p); // Sound Speed
 *
 * IO.println("Sound Speed: %.2f m/s".formatted(ssp));
 * // Output: Sound Speed: 1540.68 m/s
 * }</pre>
 *
 * <h2>Native Library Loading</h2>
 *
 * <p>
 * The first constructor extracts the bundled GSW-C library for the running
 * operating system and CPU architecture and loads it with
 * {@link System#load(String)}. The library is a classpath resource under
 * {@code /native/gsw/}, in one of {@code linux-x86_64}, {@code linux-aarch64},
 * {@code windows-x86_64}, {@code windows-aarch64}, {@code macos-x86_64}, or
 * {@code macos-aarch64}. The file name is {@code libgswteos-10.so} on Linux,
 * {@code libgswteos-10.dylib} on macOS, and {@code gswteos-10.dll} on Windows.
 *
 * <p>
 * Extraction and {@code System.load} run once per JVM. Later {@code GSW}
 * instances reuse the loaded library. A JVM shutdown hook deletes the
 * extracted temporary file. Start the JVM with
 * {@code --enable-native-access=nasumilu.gsw}.
 *
 * <h2>Oceanographic Funnel</h2>
 *
 * <p>
 * Many functions use the computationally efficient <b>75-term expression</b> for a specific volume
 * (Roquet et al., 2015), which is most accurate inside the "oceanographic funnel" described in
 * McDougall et al. (2003).
 *
 * <h2>Invalid Values</h2>
 *
 * <p>
 * The constant {@link #GSW_INVALID_VALUE} (9e15) is used to indicate invalid or out-of-range results.
 *
 * <h2>References</h2>
 *
 * <ul>
 *   <li><b>TEOS-10</b>: <a href="https://www.teos-10.org">www.teos-10.org</a></li>
 *   <li><b>GSW Software</b>: <a href="https://www.teos-10.org/software.htm">www.teos-10.org/software.htm</a></li>
 *   <li>Roquet et al. (2015): <i>Accurate polynomial expressions for the density and specific volume of seawater using the TEOS-10 standard</i></li>
 *   <li>McDougall et al. (2003): <i>The interpretation of temperature and salinity variables in numerical ocean model output</i></li>
 *   <li>IOC, SCOR and IAPSO (2010): <i>The international thermodynamic equation of seawater – 2010</i></li>
 * </ul>
 *
 * <h2>Thread Safety</h2>
 *
 * <p>
 * Instances are safe to share between threads for computational method
 * calls: all inputs are passed by value and each method that needs
 * off-heap memory allocates a confined {@link java.lang.foreign.Arena} for the
 * duration of a single call. The underlying native {@code gsw_*} routines are
 * reentrant. The native library remains loaded for the life of the JVM,
 * and additional instances do not extract or load it again.
 *
 * @see <a href="https://www.teos-10.org">TEOS-10 Official Website</a>
 * @since 1.0
 */
public final class GSW {

    private static final Logger LOG = Logger.getLogger(GSW.class.getName());

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LOOKUP = SymbolLookup.loaderLookup();


    /**
     * Sentinel returned when the native library cannot evaluate a result.
     *
     * <p>
     * The value is {@code 9e15}, the same marker as {@code GSW_INVALID_VALUE}
     * in the GSW-C header. It is a finite number, not {@link Double#NaN}.
     * The C library uses it as the error return from the Absolute Salinity
     * Anomaly Ratio (SAAR) routines, so Absolute Salinity conversions that
     * consult that atlas yield this value when the lookup cannot be evaluated.
     * {@link #rr68InterpSaCt(double[], double[], double[], double[])} also fills
     * both output rows with this sentinel when the cast is too short, the
     * bottle pressures are not strictly increasing, or the interpolation
     * pressures do not cover the shallow, central, and deep intervals required
     * by Reiniger and Ross (1968).
     *
     * @see #rr68InterpSaCt(double[], double[], double[], double[])
     */
    public static final double GSW_INVALID_VALUE = 9e15;

    /**
     * Libraries already extracted and passed to {@link System#load} in this JVM.
     */
    private static final Set<String> LOADED = ConcurrentHashMap.newKeySet();

    /**
     * Creates a toolbox and ensures the bundled GSW-C library is loaded.
     *
     * <p>
     * The first call in a JVM extracts the shared library for the running
     * operating system and CPU architecture from the classpath and passes that
     * file to {@link System#load(String)}. The resource directory is
     * {@code /native/gsw/}, then a name such as {@code linux-x86_64} or
     * {@code macos-aarch64}. The file name is {@code libgswteos-10.so} on
     * Linux, {@code libgswteos-10.dylib} on macOS, and {@code gswteos-10.dll}
     * on Windows. Later calls reuse the loaded library and do not extract it
     * again. A shutdown hook deletes the extracted file.
     *
     * <p>
     * Supported systems are Linux, Windows, and macOS, each on {@code x86_64}
     * ({@code amd64} or {@code x64}) or {@code aarch64} ({@code arm64}).
     * The JVM must be started with {@code --enable-native-access=nasumilu.gsw}.
     * Instances are safe to share across threads; see the class documentation.
     *
     * @throws UnsatisfiedLinkError        if the operating system or architecture is
     *                                     not supported, the bundled library resource is missing, or
     *                                     {@link System#load(String)} rejects the extracted file
     * @throws ExceptionInInitializerError if the bundled library cannot be
     *                                     copied to a temporary file
     */
    public GSW() {
        loadLib(GSW.class, "/native/gsw", "gswteos-10", System::load);
    }

    /**
     * Extracts the bundled native library for this operating system and architecture
     * and passes its absolute path to {@code loader}. A second call with the same
     * {@code basePath} and {@code libraryName} returns without loading again.
     */
    private static void loadLib(Class<?> ownerClass, String basePath, String libraryName, Consumer<String> loader) {
        String key = basePath + "/" + libraryName;
        synchronized (LOADED) {
            LOG.info(() -> "Loading native library %s".formatted(key));
            if (!LOADED.add(key)) {
                return;
            }
            try {
                String os = normalizeOs(System.getProperty("os.name", ""));
                String arch = normalizeArch(System.getProperty("os.arch", ""));
                String fileName = switch (os) {
                    case "windows" -> libraryName + ".dll";
                    case "macos" -> "lib" + libraryName + ".dylib";
                    default -> "lib" + libraryName + ".so";
                };

                String resourcePath = basePath + "/" + os + "-" + arch + "/" + fileName;
                Path tempFile;
                try (InputStream in = ownerClass.getResourceAsStream(resourcePath)) {
                    if (in == null) {
                        throw new UnsatisfiedLinkError("Bundled native library not found at " + resourcePath);
                    }
                    tempFile = Files.createTempFile(libraryName + "-ffm-", "-" + fileName);
                    Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
                }

                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    try {
                        LOG.info(() -> "Deleting temporary native library file %s".formatted(tempFile));
                        Files.deleteIfExists(tempFile);
                    } catch (IOException ignored) {
                    }
                }, libraryName + "-native-cleanup"));

                loader.accept(tempFile.toAbsolutePath().toString());
            } catch (IOException e) {
                LOADED.remove(key);
                throw new ExceptionInInitializerError(e);
            } catch (RuntimeException | Error e) {
                LOADED.remove(key);
                throw e;
            }
        }
    }

    private static String normalizeOs(String osName) {
        String os = osName.toLowerCase();
        if (os.contains("win")) {
            return "windows";
        }
        if (os.contains("mac")) {
            return "macos";
        }
        if (os.contains("nux")) {
            return "linux";
        }
        throw new UnsatisfiedLinkError("Unsupported operating system: " + osName);
    }

    private static String normalizeArch(String arch) {
        return switch (arch.toLowerCase()) {
            case "amd64", "x86_64", "x64" -> "x86_64";
            case "aarch64", "arm64" -> "aarch64";
            default -> throw new UnsatisfiedLinkError("Unsupported architecture: " + arch);
        };
    }

    private static MethodHandle downcall(String name, MemoryLayout ret, MemoryLayout... args) {
        return Linker.nativeLinker().downcallHandle(
                SymbolLookup.loaderLookup().findOrThrow(name),
                FunctionDescriptor.of(ret, args),
                Linker.Option.critical(false)
        );
    }

    private static MethodHandle voidDowncall(String name, MemoryLayout... args) {
        return Linker.nativeLinker().downcallHandle(
                SymbolLookup.loaderLookup().findOrThrow(name),
                FunctionDescriptor.ofVoid(args),
                Linker.Option.critical(false)
        );
    }

    /**
     * Calculates the speed of sound in seawater using the computationally
     * efficient 75-term expression for specific volume in terms of SA, CT, and
     * p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of
     * parameter space and is most accurate inside the "oceanographic funnel"
     * described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the speed of sound in seawater (m/s)
     */
    public double soundSpeed(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sound_speed",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Conservative Temperature of seawater from in-situ temperature (ITS-90).
     *
     * <p>
     * This function first forms potential temperature referenced to 0 dbar, and then uses that
     * to evaluate the potential enthalpy to compute Conservative Temperature.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the Conservative Temperature (°C)
     */
    public double ctFromT(double sa, double t, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_ct_from_t",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, t, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Absolute Salinity (SA) from Practical Salinity (SP).
     *
     * <p>
     * Since Practical Salinity is non-negative by definition, this function
     * changes any negative input values of {@code sp} to zero.
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity (g/kg)
     */
    public double saFromSP(double sp, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sa_from_sp",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sp, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity (SP) from conductivity (C), primarily using
     * the PSS-78 algorithm.
     *
     * <p>
     * The PSS-78 algorithm for Practical Salinity is only valid in the range 2 less than SP less than 42.
     * If the PSS-78 algorithm produces a Practical Salinity that is less than 2, then the
     * Practical Salinity is recalculated with a modified form of the Hill et al. (1986)
     * formula. The modification of the Hill et al. (1986) expression ensures that it is
     * exactly consistent with PSS-78 at SP = 2.
     *
     * <p>
     * <b>NOTE:</b> The input values of conductivity must be in units of mS/cm (not S/m).
     *
     * @param c conductivity (mS/cm)
     * @param t in-situ temperature (°C, ITS-90)
     * @param p sea pressure (dbar)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public double spFromC(double c, double t, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_from_c",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(c, t, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates conductivity (C) from Practical Salinity (SP), in-situ temperature (t),
     * and sea pressure (p) using PSS-78.
     *
     * <p>
     * The PSS-78 algorithm is applied in the range 2 less than SP less than 42. If the input Practical
     * Salinity is less than 2, then a modified form of the Hill et al. (1986) formula is used.
     * The modification of the Hill et al. (1986) expression ensures that it is exactly consistent
     * with PSS-78 at SP = 2.
     *
     * <p>
     * The conductivity ratio returned by this function is consistent with the input value of Practical
     * Salinity to 2x10^-14 psu over the full range of input parameters (from pure fresh water up to
     * SP = 42 psu). This error of 2x10^-14 psu is machine precision at typical seawater salinity.
     * This accuracy is achieved by having four different polynomials for the starting value of Rtx
     * (the square root of Rt) in four different ranges of SP, and by using one and a half iterations
     * of a computationally efficient modified Newton-Raphson technique (McDougall and Wotherspoon, 2013)
     * to find the root of the equation.
     *
     * <p>
     * <b>NOTE:</b> Strictly speaking, PSS-78 (Unesco, 1983) defines Practical Salinity in terms of the
     * conductivity ratio, R, without actually specifying the value of C(35,15,0) (which is taken
     * to be 42.9140 mS/cm).
     *
     * @param sp Practical Salinity (PSS-78, unitless)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the conductivity (mS/cm)
     */
    public double cFromSp(double sp, double t, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_c_from_sp",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sp, t, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity from Knudsen Salinity (SK).
     *
     * <p>
     * See <a href="https://www.teos-10.org/software.htm">Gibbs-SeaWater (GSW)</a> for more details.
     *
     * @param sk Knudsen Salinity (ppt)
     * @return practical salinity (unitless)
     */
    public double spFromSk(double sk) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_from_sk",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sk);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates sea pressure from height using a computationally efficient 75-term expression
     * for specific volume (Roquet et al., 2015).
     *
     * <p>
     * Dynamic height anomaly ({@code geoStrfDynHeight}), if provided, must be computed with its
     * reference pressure {@code p_ref = 0} (the surface). Also, if provided, {@code seaSurfaceGeopotential}
     * is the geopotential at zero sea pressure. This function solves Eqn. (3.32.3) of
     * IOC et al. (2010) iteratively for pressure.
     *
     * <p>
     * <b>NOTE:</b> Height ({@code z}) is <b>negative</b> in the ocean. Depth is {@code -z}. Depth is not used
     * in the GSW computer software library.
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param z                      height (m). At sea level {@code z = 0}. Since height is defined to be
     *                               positive upwards, it is positive in the atmosphere and <b>negative</b>
     *                               in the ocean.
     * @param lat                    latitude in decimal degrees north (-90 to 90)
     * @param geoStrfDynHeight       dynamic height anomaly (m²/s²)
     * @param seaSurfaceGeopotential geopotential at zero sea pressure (m²/s²)
     * @return the sea pressure (dbar)
     */
    public double pFromZ(double z, double lat, double geoStrfDynHeight, double seaSurfaceGeopotential) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_p_from_z",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(z, lat, geoStrfDynHeight, seaSurfaceGeopotential);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates sea pressure from height using a computationally efficient 75-term expression
     * for specific volume (Roquet et al., 2015).
     *
     * <p>
     * This is a convenience overload equivalent to calling {@code pFromZ(double, double, double, double)}
     * with {@code geoStrfDynHeight = 0} and {@code seaSurfaceGeopotential = 0}.
     *
     * <p>
     * <b>NOTE:</b> Height ({@code z}) is <b>negative</b> in the ocean. Depth is {@code -z}. Depth is not used
     * in the GSW computer software library.
     *
     * @param z   height (m). At sea level {@code z = 0}. Since height is defined to be positive
     *            upwards, it is positive in the atmosphere and <b>negative</b> in the ocean.
     * @param lat latitude in decimal degrees north (-90 to 90)
     * @return the sea pressure (dbar)
     */
    public double pFromZ(double z, double lat) {
        return pFromZ(z, lat, 0, 0);
    }

    /**
     * Calculates height from sea pressure using a computationally efficient 75-term expression
     * for specific volume (Roquet et al., 2015).
     *
     * <p>
     * Dynamic height anomaly ({@code geoStrfDynHeight}), if provided, must be computed with its
     * reference pressure {@code p_ref = 0} (the surface). Also, if provided, {@code seaSurfaceGeopotential}
     * is the geopotential at zero sea pressure. This function solves Eqn. (3.32.3) of
     * IOC et al. (2010).
     *
     * <p>
     * <b>NOTE:</b> Height ({@code z}) is <b>negative</b> in the ocean. Depth is {@code -z}. Depth is not used
     * in the GSW computer software library.
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param p                      sea pressure (dbar)
     * @param lat                    latitude in decimal degrees north (-90 to 90)
     * @param geoStrfDynHeight       dynamic height anomaly (m²/s²)
     * @param seaSurfaceGeopotential geopotential at zero sea pressure (m²/s²)
     * @return the height (m), which is <b>negative</b> in the ocean
     */
    public double zFromP(double p, double lat, double geoStrfDynHeight, double seaSurfaceGeopotential) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_z_from_p",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(p, lat, geoStrfDynHeight, seaSurfaceGeopotential);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates height from sea pressure using a computationally efficient 75-term expression
     * for specific volume (Roquet et al., 2015).
     *
     * <p>
     * This is a convenience overload equivalent to calling {@code zFromP(double, double, double, double)}
     * with {@code geoStrfDynHeight = 0} and {@code seaSurfaceGeopotential = 0}.
     *
     * <p>
     * <b>NOTE</b> Height ({@code z}) is <b>negative</b> in the ocean. Depth is {@code -z}. Depth is not used
     * in the GSW computer software library.
     *
     * @param p   sea pressure (dbar)
     * @param lat latitude in decimal degrees north (-90 to 90)
     * @return the height (m), which is <b>negative</b> in the ocean
     */
    public double zFromP(double p, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_z_from_p",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(p, lat, 0.0, 0.0);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Preformed Salinity (S*) from Absolute Salinity (SA).
     *
     * @param sa  Absolute Salinity (g/kg)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Preformed Salinity (g/kg)
     */
    public double sstarFromSa(double sa, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sstar_from_sa",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity (SP) from a salinometer conductivity ratio (Rt) using the
     * PSS-78 algorithm.
     *
     * <p>
     * The PSS-78 algorithm for Practical Salinity is only valid in the range 2 less than SP less than 42.
     * The output, SP, of this function is constrained to be non-negative.
     *
     * @param rt conductivity ratio (unitless)
     * @param t  in-situ temperature (°C, ITS-90)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public double spFromSalinometer(double rt, double t) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_salinometer",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(rt, t);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Absolute Salinity (SA) from Preformed Salinity (S*).
     *
     * @param sstar preformed Salinity (g/kg)
     * @param p     sea pressure (dbar)
     * @param lng   longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat   latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity (g/kg)
     */
    public double saFromSstar(double sstar, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sa_from_sstar",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sstar, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity (SP) from Preformed Salinity (S*).
     *
     * @param sstar preformed Salinity (g/kg)
     * @param p     sea pressure (dbar)
     * @param lng   longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat   latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public double spFromSstar(double sstar, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_from_sstar",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sstar, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential temperature (with reference sea pressure of zero dbar)
     * from Conservative Temperature (CT).
     *
     * <p>
     * This function uses 1.5 iterations through a modified Newton-Raphson (N-R) iterative
     * solution procedure, starting from a rational-function-based initial condition for both
     * pt and dCT_dpt (McDougall and Wotherspoon, 2013).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential temperature (°C)
     */
    public double ptFromCt(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_pt_from_ct",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates in-situ temperature from Conservative Temperature (CT) of seawater.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the in-situ temperature (°C, ITS-90)
     */
    public double tFromCt(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_t_from_ct",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Conservative Temperature (CT) of seawater from potential
     * temperature (whose reference sea pressure is zero dbar).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param pt potential temperature (°C)
     * @return the Conservative Temperature (°C)
     */
    public double ctFromPt(double sa, double pt) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_ct_from_pt",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, pt);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential temperature with a general reference pressure ({@code pRef}) from in-situ temperature ({@code t}).
     *
     * <p>
     * This function calls {@code gsw_entropy_part} which evaluates entropy, except for the parts
     * which are a function of Absolute Salinity alone.
     *
     * @param sa   Absolute Salinity (g/kg)
     * @param t    in-situ temperature (°C, ITS-90)
     * @param p    sea pressure (dbar)
     * @param pRef reference pressure (dbar)
     * @return the potential temperature (°C)
     */
    public double ptFromT(double sa, double t, double p, double pRef) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_pt_from_t",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, t, p, pRef);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential temperature with a reference pressure of 0 dbar.
     *
     * <p>
     * The present routine is computationally faster than the more general function
     * {@code ptFromT(double, double, double, double)} which can be used for any reference pressure value.
     * This routine calls the library functions {@code gsw_entropy_part(SA,t,p)},
     * {@code gsw_entropy_part_zerop(SA,pt0)}, and {@code gsw_gibbs_pt0_pt0(SA,pt0)}.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the potential temperature (°C)
     */
    public double pt0FromT(double sa, double t, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_pt0_from_t",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, t, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Conservative Temperature (CT) of seawater from Absolute Salinity (SA),
     * specific enthalpy (h), and sea pressure (p).
     *
     * <p>
     * The specific enthalpy input must be the one calculated from the computationally efficient
     * 75-term expression for specific volume in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param h  specific enthalpy (J/kg)
     * @param p  sea pressure (dbar)
     * @return the Conservative Temperature (°C, ITS-90)
     */
    public double ctFromEnthalpy(double sa, double h, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_ct_from_enthalpy",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, h, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Conservative Temperature (CT) with entropy as an input variable.
     *
     * @param sa      Absolute Salinity (g/kg)
     * @param entropy specific entropy (J/(kg·K))
     * @return the Conservative Temperature (°C)
     */
    public double ctFromEntropy(double sa, double entropy) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_ct_from_entropy",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, entropy);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Absolute Salinity (SA) from density (rho), Conservative Temperature (CT),
     * and sea pressure (p).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param rho density (kg/m³). This is full density, not density anomaly (i.e., do not subtract 1000 kg/m³).
     * @param ct  Conservative Temperature (°C)
     * @param p   sea pressure (dbar)
     * @return the Absolute Salinity (g/kg)
     */
    public double saFromRho(double rho, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sa_from_rho",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(rho, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity (SP) from Absolute Salinity (SA).
     *
     * @param sa  Absolute Salinity (g/kg)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public double spFromSa(double sa, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_from_sa",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Practical Salinity (SP) from Reference Salinity (SR).
     *
     * <p>
     * Since SP is non-negative by definition, this function constrains the output
     * value to be zero if the calculated value would otherwise be negative.
     *
     * @param sr Reference Salinity (g/kg)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public double spFromSr(double sr) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sp_from_sr",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sr);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Reference Salinity (SR) from Practical Salinity (SP).
     *
     * <p>
     * Since SP is non-negative by definition, this function changes any negative
     * input values of SP to be zero.
     *
     * @param sp Practical Salinity (PSS-78, unitless)
     * @return the Reference Salinity (g/kg)
     */
    public double srFromSP(double sp) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sr_from_sp",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sp);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Preformed Salinity (S*) from Practical Salinity (SP).
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Preformed Salinity (g/kg)
     */
    public double sstarFromSp(double sp, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sstar_from_sp",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sp, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the adiabatic lapse rate of seawater from Conservative Temperature (CT).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the adiabatic lapse rate (K/dbar)
     */
    public double adiabaticLapseRateFromCt(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_adiabatic_lapse_rate_from_ct",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates Absolute Salinity Anomaly (δSA) from Practical Salinity (SP).
     *
     * <p>
     * See <a href="https://www.teos-10.org/software.htm">Gibbs-SeaWater (GSW)</a> for more details.
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity Anomaly (g/kg)
     */
    public double deltaSaFromSp(double sp, double p, double lng, double lat) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_deltasa_from_sp",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sp, p, lng, lat);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates specific entropy of seawater from potential temperature.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param pt potential temperature (°C)
     * @return the specific entropy (J/(kg·K))
     */
    public double entropyFromPt(double sa, double pt) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_entropy_from_pt",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, pt);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates specific entropy of seawater from in-situ temperature.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the specific entropy (J/(kg·K))
     */
    public double entropyFromT(double sa, double t, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_entropy_from_t",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, t, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential temperature with a reference pressure of 0 dbar from entropy.
     *
     * @param sa      Absolute Salinity (g/kg)
     * @param entropy specific entropy (J/(kg·K))
     * @return the potential temperature (°C)
     */
    public double ptFromEntropy(double sa, double entropy) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_pt_from_entropy",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, entropy);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the thermal expansion coefficient of seawater with respect to
     * Conservative Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the thermal expansion coefficient with respect to Conservative Temperature (1/K)
     */
    public double alpha(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_alpha",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the saline (haline) contraction coefficient of seawater at constant
     * Conservative Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the saline contraction coefficient at constant Conservative Temperature (kg/g)
     */
    public double beta(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_beta",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates specific volume, the thermal expansion coefficient, and the saline contraction
     * coefficient of seawater from Absolute Salinity (SA) and Conservative Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return a double array containing:
     * <ul>
     *   <li>Index 0: specific volume (m³/kg)</li>
     *   <li>Index 1: thermal expansion coefficient (1/K)</li>
     *   <li>Index 2: saline contraction coefficient (kg/g)</li>
     * </ul>
     */
    public double[] specvolAlphaBeta(double sa, double ct, double p) {

        final class Holder {
            static final MethodHandle MH = voidDowncall(
                    "gsw_specvol_alpha_beta",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS
            );
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment specvolSeg = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment alphaSeg = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment betaSeg = arena.allocate(ValueLayout.JAVA_DOUBLE);
            Holder.MH.invokeExact(sa, ct, p, specvolSeg, alphaSeg, betaSeg);
            return new double[]{specvolSeg.get(ValueLayout.JAVA_DOUBLE, 0), alphaSeg.get(ValueLayout.JAVA_DOUBLE, 0), betaSeg.get(ValueLayout.JAVA_DOUBLE, 0)};
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates a stream of specific volume, thermal expansion coefficient, and saline
     * contraction coefficient values from a stream of Absolute Salinity (SA), Conservative
     * Temperature (CT), and sea pressure (p) arrays.
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The underlying 75-term equation has been fitted in a restricted range of parameter
     * space and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * <p>
     * <b>NOTE:</b> This method binds an internal {@code Arena} lifecycle to the returned stream. To prevent
     * native memory leaks, consumers <b>must</b> ensure the returned stream is closed via a
     * try-with-resources block or an explicit {@code .close()} invocation.
     *
     * @param saCtP a stream of {@code double[]} arrays, where each array element contains:
     *              <ul>
     *                <li>Index 0: Absolute Salinity (g/kg)</li>
     *                <li>Index 1: Conservative Temperature (°C)</li>
     *                <li>Index 2: sea pressure (dbar)</li>
     *              </ul>
     * @return a stream of computed {@code double[]} result arrays, where each array contains:
     * <ul>
     *   <li>Index 0: specific volume (m³/kg)</li>
     *   <li>Index 1: thermal expansion coefficient (1/K)</li>
     *   <li>Index 2: saline contraction coefficient (kg/g)</li>
     * </ul>
     */
    public Stream<double[]> specvolAlphaBeta(Stream<double[]> saCtP) {

        return saCtP.map(value -> this.specvolAlphaBeta(value[0], value[1], value[2]));
    }


    /**
     * Calculates specific volume, thermal expansion coefficient, and saline contraction
     * coefficient values from a 2D array matrix containing Absolute Salinity (SA),
     * Conservative Temperature (CT), and sea pressure (p) profiles.
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The underlying 75-term equation has been fitted in a restricted range of parameter
     * space and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param saCtP a 2D array matrix of shape [n][3], where each nested row element contains:
     *              <ul>
     *                <li>Index 0: Absolute Salinity (g/kg)</li>
     *                <li>Index 1: Conservative Temperature (°C)</li>
     *                <li>Index 2: sea pressure (dbar)</li>
     *              </ul>
     * @return a 2D result matrix of shape [n][3], where each nested row contains:
     * <ul>
     *   <li>Index 0: specific volume (m³/kg)</li>
     *   <li>Index 1: thermal expansion coefficient (1/K)</li>
     *   <li>Index 2: saline contraction coefficient (kg/g)</li>
     * </ul>
     */
    public double[][] specvolAlphaBeta(double[][] saCtP) {
        Stream<double[]> stream = this.specvolAlphaBeta(Arrays.stream(saCtP));
        return stream.toArray(double[][]::new);
    }

    /**
     * Calculates the three partial derivatives of specific volume with respect to Absolute Salinity (SA),
     * Conservative Temperature (CT), and pressure (p).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The pressure derivative is computed with respect to pressure in <b>Pascals (Pa)</b>, not decibars (dbar).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return a double array containing the partial derivatives:
     * <ul>
     *   <li>Index 0: derivative w.r.t. Absolute Salinity ((m³/kg)/(g/kg))</li>
     *   <li>Index 1: derivative w.r.t. Conservative Temperature (m³/(kg·K))</li>
     *   <li>Index 2: derivative w.r.t. pressure (m³/(kg·Pa))</li>
     * </ul>
     */
    public double[] specvolFirstDerivatives(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = voidDowncall(
                    "gsw_specvol_first_derivatives",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS
            );
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment vSA = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment vCT = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment vP = arena.allocate(ValueLayout.JAVA_DOUBLE);
            Holder.MH.invokeExact(sa, ct, p, vSA, vCT, vP);
            return new double[]{vSA.get(ValueLayout.JAVA_DOUBLE, 0), vCT.get(ValueLayout.JAVA_DOUBLE, 0), vP.get(ValueLayout.JAVA_DOUBLE, 0)};
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates standard-specific volume anomaly from Absolute Salinity (SA),
     * Conservative Temperature (CT), and pressure (p).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015). The reference value of Absolute
     * Salinity is SSO (35.16504 g/kg), and the reference value of Conservative Temperature
     * is 0 °C.
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the standard-specific volume anomaly (m³/kg)
     */
    public double specvolAnomStandard(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_specvol_anom_standard",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates in-situ density from Absolute Salinity (SA) and Conservative Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> Potential density with respect to a reference pressure, {@code p_ref}, is obtained by
     * calling this function with the pressure argument set to {@code p_ref} (i.e., {@code rho(sa, ct, p_ref)}).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the in-situ density (kg/m³)
     */
    public double rho(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_rho",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential density anomaly with a reference pressure of 0 dbar.
     *
     * <p>
     * The potential density anomaly (σ₀) is equal to the potential density minus 1000 kg/m³.
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential density anomaly (kg/m³)
     */
    public double sigma0(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sigma0",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential density anomaly with a reference pressure of 1000 dbar.
     *
     * <p>
     * The potential density anomaly (σ₁) is equal to the potential density minus 1000 kg/m³.
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential density anomaly (kg/m³)
     */
    public double sigma1(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sigma1",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential density anomaly with a reference pressure of 2000 dbar.
     *
     * <p>
     * The potential density anomaly (σ₂) is equal to the potential density minus 1000 kg/m³.
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential density anomaly (kg/m³)
     */
    public double sigma2(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sigma2",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential density anomaly with a reference pressure of 3000 dbar.
     *
     * <p>
     * The potential density anomaly (σ₃) is equal to the potential density minus 1000 kg/m³.
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential density anomaly (kg/m³)
     */
    public double sigma3(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sigma3",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates potential density anomaly with a reference pressure of 4000 dbar.
     *
     * <p>
     * The potential density anomaly (σ₄) is equal to the potential density minus 1000 kg/m³.
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @return the potential density anomaly (kg/m³)
     */
    public double sigma4(double sa, double ct) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_sigma4",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the cabbeling coefficient of seawater with respect to Conservative Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the cabbeling coefficient of seawater with respect to Conservative Temperature (1/K²)
     */
    public double cabbeling(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_cabbeling",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the thermobaric coefficient of seawater with respect to Conservative
     * Temperature (CT).
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific
     * volume in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of parameter space
     * and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the thermobaric coefficient with respect to Conservative Temperature (1/(K·Pa))
     */
    public double thermobaric(double sa, double ct, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_thermobaric",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(sa, ct, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the buoyancy frequency squared (N²) (i.e., the Brunt-Väisälä
     * frequency squared) at the mid-pressure points between input bottles.
     *
     * <p>
     * It uses the following equation:
     * <i>N2</i> = <i>g2</i> · (β · d(SA) − α · d(CT)) / (specvol_local · dP)
     *
     * <p>
     * <b>NOTE:</b> This routine uses specific volume from {@code gsw_specvol}, which is the
     * computationally efficient 75-term expression for specific volume in
     * terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE</b>: The pressure increment, {@code dP}, in the above formula is in
     * Pascals (Pa), which is 10^4 times the pressure increment {@code dp} in dbar.
     *
     * <p>
     * <b>NOTE:</b> The 75-term equation has been fitted in a restricted range of
     * parameter space, and is most accurate inside the "oceanographic funnel"
     * described in McDougall et al. (2003).
     *
     * @param sa  array of Absolute Salinity values (g/kg), size [n]
     * @param ct  array of Conservative Temperature values (°C), size [n]
     * @param p   array of sea pressure values (dbar), size [n]
     * @param lat latitude in decimal degrees (north is positive)
     * @return a two-element array containing:
     * <ul>
     *   <li>{@code n2}: the buoyancy frequency squared (1/s²), size [n-1]</li>
     *   <li>{@code p_mid}: the mid-pressure between bottles (dbar)</li>
     * </ul>
     */
    public double[][] nsquared(double[] sa, double[] ct, double[] p, double[] lat) {
        final class Holder {
            static final MethodHandle MH = voidDowncall(
                    "gsw_nsquared",
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS
            );
        }
        if (sa.length != ct.length || sa.length != p.length) {
            throw new IllegalArgumentException("sa, ct, and p must have the same length");
        }
        if (lat.length != 0 && lat.length != 1 && lat.length != sa.length) {
            throw new IllegalArgumentException("lat must be empty, a single scalar element, or match the length of sa");
        }

        int nz = sa.length;
        double[] n2Result = new double[nz - 1];
        double[] pMidResult = new double[nz - 1];

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment saSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, sa);
            MemorySegment ctSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, ct);
            MemorySegment pSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, p);
            MemorySegment latSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, lat);

            MemorySegment n2Seg = arena.allocate(ValueLayout.JAVA_DOUBLE, nz - 1);
            MemorySegment pMidSeg = arena.allocate(ValueLayout.JAVA_DOUBLE, nz - 1);
            Holder.MH.invokeExact(saSeg, ctSeg, pSeg, latSeg, nz, n2Seg, pMidSeg);
            MemorySegment.copy(n2Seg, ValueLayout.JAVA_DOUBLE, 0, n2Result, 0, nz - 1);
            MemorySegment.copy(pMidSeg, ValueLayout.JAVA_DOUBLE, 0, pMidResult, 0, nz - 1);
            return new double[][]{n2Result, pMidResult};
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }


    /**
     * Calculates the buoyancy frequency squared (N²) and associated vertical midpoints
     * from hydrographic profiles at a constant sea surface latitude.
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> The underlying 75-term equation has been fitted in a restricted range of parameter
     * space and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa  an array of Absolute Salinity profile values (g/kg), length <i>n</i>
     * @param ct  an array of Conservative Temperature profile values (°C), length <i>n</i>
     * @param p   an array of sea pressure profile values (dbar), length <i>n</i>
     * @param lat sea surface latitude (degrees North, −90 ≤ lat ≤ 90)
     * @return a 2D array matrix containing two nested rows, each of length <i>n</i> - 1:
     * <ul>
     *   <li>Index 0: buoyancy frequency squared, N² (1/s²)</li>
     *   <li>Index 1: midpoints of sea pressure, <i>p</i><sub>mid</sub> (dbar)</li>
     * </ul>
     */
    public double[][] nsquared(double[] sa, double[] ct, double[] p, double lat) {
        return nsquared(sa, ct, p, new double[]{lat});
    }

    /**
     * Calculates the buoyancy frequency squared (N²) and associated vertical midpoints
     * from hydrographic profiles, using a default or omitted latitude configuration.
     *
     * <p>
     * This function uses the computationally efficient 75-term expression for specific volume
     * in terms of SA, CT, and p (Roquet et al., 2015).
     *
     * <p>
     * <b>NOTE:</b> Passing an empty latitude array triggers the internal calculation to assume a constant
     * gravitational acceleration (<i>g</i> = 9.8 m/s²), bypassing latitude-dependent
     * Coriolis or local gravity modifications.
     *
     * <p>
     * <b>NOTE:</b> The underlying 75-term equation has been fitted in a restricted range of parameter
     * space and is most accurate inside the "oceanographic funnel" described in McDougall et al. (2003).
     *
     * @param sa an array of Absolute Salinity profile values (g/kg), length <i>n</i>
     * @param ct an array of Conservative Temperature profile values (°C), length <i>n</i>
     * @param p  an array of sea pressure profile values (dbar), length <i>n</i>
     * @return a 2D array matrix containing two nested rows, each of length <i>n</i> - 1:
     * <ul>
     *   <li>Index 0: buoyancy frequency squared, N² (1/s²)</li>
     *   <li>Index 1: midpoints of sea pressure, <i>p</i><sub>mid</sub> (dbar)</li>
     * </ul>
     */
    public double[][] nsquared(double[] sa, double[] ct, double[] p) {
        return nsquared(sa, ct, p, new double[0]);
    }

    /**
     * Calculates the ratios of Absolute Salinity (SA) to Conservative Temperature (CT),
     * SA to pressure (p), and CT to pressure during adiabatic frazil ice formation.
     *
     * <p>
     * This function uses computationally efficient polynomial expressions to calculate thermodynamic
     * changes along the freezing thermodynamic surface under adiabatic conditions.
     *
     * @param sa  Absolute Salinity (g/kg)
     * @param p   sea pressure (dbar)
     * @param wIh mass fraction of ice Ih (dimensionless, between 0.0 and 1.0)
     * @return a double array containing the adiabatic frazil ratios:
     * <ul>
     *   <li>Index 0: ratio of SA change to CT change, dSA/dCT<sub>frazil</sub> ((g/kg)/°C)</li>
     *   <li>Index 1: ratio of SA change to pressure change, dSA/d<i>p</i><sub>frazil</sub> ((g/kg)/dbar)</li>
     *   <li>Index 2: ratio of CT change to pressure change, dCT/d<i>p</i><sub>frazil</sub> (°C/dbar)</li>
     * </ul>
     */
    public double[] frazilRatiosAdiabaticPoly(double sa, double p, double wIh) {

        final class Holder {
            static final MethodHandle MH = voidDowncall(
                    "gsw_frazil_ratios_adiabatic_poly",
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS
            );
        }

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment dsaDctFrazil = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment dsaDpFrazil = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment dctDpFrazil = arena.allocate(ValueLayout.JAVA_DOUBLE);
            Holder.MH.invokeExact(sa, p, wIh, dsaDctFrazil, dsaDpFrazil, dctDpFrazil);
            return new double[]{
                    dsaDctFrazil.get(ValueLayout.JAVA_DOUBLE, 0),
                    dsaDpFrazil.get(ValueLayout.JAVA_DOUBLE, 0),
                    dctDpFrazil.get(ValueLayout.JAVA_DOUBLE, 0)
            };
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates the ice mass fraction and the equilibrium seawater properties
     * after frazil ice formation, using polynomial expressions.
     *
     * <p>
     * Given the bulk Absolute Salinity, bulk potential enthalpy, and sea pressure
     * of a seawater and ice mixture, this returns the final Absolute Salinity and
     * Conservative Temperature of the interstitial seawater and the mass fraction
     * of ice. Dissolved air is assumed to be absent (the saturation fraction is zero).
     *
     * <p>
     * When the ice mass fraction is positive, the mixture is at thermodynamic
     * equilibrium. When it is zero, the bulk enthalpy is warm enough that the final
     * state is seawater only, warmer than the freezing temperature.
     *
     * @param saBulk   bulk Absolute Salinity of the seawater and ice mixture (g/kg)
     * @param hPotBulk bulk potential enthalpy of the seawater and ice mixture (J/kg)
     * @param p        sea pressure (dbar)
     * @return a double array containing:
     * <ul>
     *   <li>Index 0: final Absolute Salinity, SA<sub>final</sub> (g/kg)</li>
     *   <li>Index 1: final Conservative Temperature, CT<sub>final</sub> (°C)</li>
     *   <li>Index 2: final ice mass fraction, w<sub>Ih</sub> (unitless)</li>
     * </ul>
     */
    public double[] frazilPropertiesPotentialPoly(double saBulk, double hPotBulk, double p) {
        final class Holder {
            static final MethodHandle MH = voidDowncall(
                    "gsw_frazil_properties_potential_poly",
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS
            );
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment saFinal = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment ctFinal = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment wIhFinal = arena.allocate(ValueLayout.JAVA_DOUBLE);
            Holder.MH.invokeExact(saBulk, hPotBulk, p, saFinal, ctFinal, wIhFinal);
            return new double[]{
                    saFinal.get(ValueLayout.JAVA_DOUBLE, 0),
                    ctFinal.get(ValueLayout.JAVA_DOUBLE, 0),
                    wIhFinal.get(ValueLayout.JAVA_DOUBLE, 0)
            };
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Calculates gravitational acceleration as a function of latitude and sea pressure.
     *
     * @param lat latitude in decimal degrees north (-90 to 90)
     * @param p   sea pressure (dbar)
     * @return gravitational acceleration (m/s²)
     */
    public double grav(double lat, double p) {
        final class Holder {
            static final MethodHandle MH = downcall(
                    "gsw_grav",
                    ValueLayout.JAVA_DOUBLE,
                    ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE
            );
        }
        try {
            return (double) Holder.MH.invokeExact(lat, p);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
    }

    /**
     * Linearly interpolates Absolute Salinity and Conservative Temperature
     * onto the pressures in {@code pI}.
     *
     * <p>
     * Pressures outside the range of {@code p} take the Absolute Salinity and
     * Conservative Temperature of the bottle at the minimum or maximum pressure.
     *
     * @param sa Absolute Salinity of the observed cast (g/kg)
     * @param ct Conservative Temperature of the observed cast (°C)
     * @param p  sea pressure of the observed cast (dbar)
     * @param pI sea pressures to interpolate to (dbar)
     * @return a two-element array whose rows have the same length as {@code pI}:
     * <ul>
     *   <li>Index 0: interpolated Absolute Salinity (g/kg)</li>
     *   <li>Index 1: interpolated Conservative Temperature (°C)</li>
     * </ul>
     * @throws IllegalArgumentException if {@code sa}, {@code ct}, and {@code p}
     *                                  do not have the same length, or if that length is zero
     */
    public double[][] linearInterpSaCt(double[] sa, double[] ct, double[] p, double[] pI) {
        return interpSaCt(sa, ct, p, pI, false);
    }

    /**
     * Interpolates Absolute Salinity and Conservative Temperature onto the
     * pressures in {@code pI} using the Reiniger and Ross (1968) scheme.
     *
     * <p>
     * The cast must contain at least four bottles, and {@code p} must be strictly
     * increasing. At least one interpolation pressure must fall in each of the
     * shallow interval from the first bottle to the second, the central interval
     * from the second bottle to the second-to-last, and the deep interval from
     * the second-to-last bottle to the last. When those conditions are not met,
     * every returned value is {@link #GSW_INVALID_VALUE}.
     *
     * @param sa Absolute Salinity of the observed cast (g/kg)
     * @param ct Conservative Temperature of the observed cast (°C)
     * @param p  sea pressure of the observed cast (dbar), strictly increasing
     * @param pI sea pressures to interpolate to (dbar)
     * @return a two-element array whose rows have the same length as {@code pI}:
     * <ul>
     *   <li>Index 0: interpolated Absolute Salinity (g/kg)</li>
     *   <li>Index 1: interpolated Conservative Temperature (°C)</li>
     * </ul>
     * @throws IllegalArgumentException if {@code sa}, {@code ct}, and {@code p}
     *                                  do not have the same length, or if that length is zero
     */
    public double[][] rr68InterpSaCt(double[] sa, double[] ct, double[] p, double[] pI) {
        return interpSaCt(sa, ct, p, pI, true);
    }

    private double[][] interpSaCt(double[] sa, double[] ct, double[] p, double[] pI, boolean rr68) {

        final class Holder {
            static final MethodHandle RR68 = voidDowncall(
                    "gsw_rr68_interp_sa_ct",
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS
            );

            static final MethodHandle LINEAR = voidDowncall(
                    "gsw_linear_interp_sa_ct",
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS
            );
        }

        if (sa.length != ct.length || sa.length != p.length) {
            throw new IllegalArgumentException("sa, ct, and p must have the same length");
        }
        if (sa.length == 0) {
            throw new IllegalArgumentException("sa, ct, and p must not be empty");
        }
        double[] saI = new double[pI.length];
        double[] ctI = new double[pI.length];
        if (pI.length == 0) {
            return new double[][]{saI, ctI};
        }
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment saSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, sa);
            MemorySegment ctSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, ct);
            MemorySegment pSeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, p);
            MemorySegment pISeg = arena.allocateFrom(ValueLayout.JAVA_DOUBLE, pI);
            MemorySegment saISeg = arena.allocate(ValueLayout.JAVA_DOUBLE, pI.length);
            MemorySegment ctISeg = arena.allocate(ValueLayout.JAVA_DOUBLE, pI.length);
            if (rr68) {
                Holder.RR68.invokeExact(saSeg, ctSeg, pSeg, sa.length, pISeg, pI.length, saISeg, ctISeg);
            } else {
                Holder.LINEAR.invokeExact(saSeg, ctSeg, pSeg, sa.length, pISeg, pI.length, saISeg, ctISeg);
            }
            MemorySegment.copy(saISeg, ValueLayout.JAVA_DOUBLE, 0, saI, 0, pI.length);
            MemorySegment.copy(ctISeg, ValueLayout.JAVA_DOUBLE, 0, ctI, 0, pI.length);
        } catch (Throwable ex) {
            throw new AssertionError("Native call failed", ex);
        }
        if (rr68 && saI[0] == GSW_INVALID_VALUE) {
            Arrays.fill(saI, GSW_INVALID_VALUE);
            Arrays.fill(ctI, GSW_INVALID_VALUE);
        }
        return new double[][]{saI, ctI};
    }
}

