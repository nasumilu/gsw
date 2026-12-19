/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

package io.nasumilu.gsw.internal;

import io.nasumilu.gsw.Density;

import java.io.IOException;
import java.io.InputStream;
import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.logging.Logger;

/**
 * Loads the bundled GSW-C library and invokes its {@code gsw_*} symbols.
 *
 * <p>
 * Class initialization extracts the shared library for the running operating
 * system and CPU architecture from the classpath resource
 * {@code /native/gsw/} and loads it with {@link System#load(String)}.
 * The directory name is the operating system, a hyphen, and the architecture.
 * The file name is
 * {@code libgswteos-10.so} on Linux, {@code libgswteos-10.dylib} on macOS,
 * and {@code gswteos-10.dll} on Windows. A missing resource, or an operating
 * system or architecture outside {@code linux}, {@code macos}, and
 * {@code windows} on {@code x86_64} and {@code aarch64}, fails with
 * {@link UnsatisfiedLinkError}. A JVM shutdown hook deletes the extracted
 * temporary file. Extraction and cleanup are logged at {@code INFO} on
 * {@code io.nasumilu.gsw.internal.NativeBinding}.
 *
 * <p>
 * Seawater calculations are the static methods on
 * {@link io.nasumilu.gsw.Salinity}, {@link io.nasumilu.gsw.Temperature},
 * {@link io.nasumilu.gsw.Pressure}, and {@link io.nasumilu.gsw.Density}.
 * The nested handle classes hold the downcalls those methods use.
 * Start the JVM with {@code --enable-native-access=nasumilu.gsw}.
 *
 * @since 4.0
 */
public class NativeBinding {
    private static final Logger LOG = Logger.getLogger(NativeBinding.class.getName());

    private static final Linker LINKER = Linker.nativeLinker();
    private static final SymbolLookup LOOKUP = SymbolLookup.loaderLookup();

    static {
        try {
            String os = normalizeOs(System.getProperty("os.name", ""));
            String arch = normalizeArch(System.getProperty("os.arch", ""));
            String fileName = switch (os) {
                case "windows" -> "gswteos-10.dll";
                case "macos" -> "libgswteos-10.dylib";
                default -> "libgswteos-10.so";
            };

            String resourcePath = "/native/gsw/" + os + "-" + arch + "/" + fileName;
            Path tempFile;
            try (InputStream in = Density.class.getResourceAsStream(resourcePath)) {
                if (in == null) {
                    throw new UnsatisfiedLinkError("Bundled native library not found at " + resourcePath);
                }
                tempFile = Files.createTempFile("gswteos-10-ffm-", "-" + fileName);
                Files.copy(in, tempFile, StandardCopyOption.REPLACE_EXISTING);
            }
            LOG.info(() -> "Loaded native library %s".formatted(resourcePath));
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    LOG.info(() -> "Deleting temporary native library file %s".formatted(tempFile));
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }, "gswteos-10-native-cleanup"));

            System.load(tempFile.toAbsolutePath().toString());
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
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


    /**
     * Binds a native function that takes {@code doubleArgCount} doubles and returns a double.
     *
     * @param symbol         exported {@code gsw_*} symbol
     * @param doubleArgCount number of {@code double} arguments
     * @return a downcall handle for {@code symbol}
     * @throws UnsatisfiedLinkError when {@code symbol} is absent from the loaded library
     */
    public static MethodHandle downcall(String symbol, int doubleArgCount) {
        MemoryLayout[] args = new MemoryLayout[doubleArgCount];
        Arrays.fill(args, ValueLayout.JAVA_DOUBLE);
        return LINKER.downcallHandle(LOOKUP.find(symbol).orElseThrow(() -> new UnsatisfiedLinkError(symbol)), FunctionDescriptor.of(ValueLayout.JAVA_DOUBLE, args), Linker.Option.critical(false));
    }

    private static MethodHandle voidDowncall(String name, MemoryLayout... args) {
        return LINKER.downcallHandle(LOOKUP.find(name).orElseThrow(() -> new NoSuchElementException("Symbol not found: " + name)), FunctionDescriptor.ofVoid(args), Linker.Option.critical(false));
    }

    /**
     * Invokes a one-argument downcall.
     *
     * @param mh the downcall handle
     * @param a  the argument
     * @return the native {@code double} result
     * @throws IllegalStateException when the native call fails
     */
    public static double invoke(MethodHandle mh, double a) {
        try {
            return (double) mh.invokeExact(a);
        } catch (Throwable ex) {
            throw new IllegalStateException("Native call failed", ex);
        }
    }

    /**
     * Invokes a two-argument downcall.
     *
     * @param mh the downcall handle
     * @param a  the first argument
     * @param b  the second argument
     * @return the native {@code double} result
     * @throws IllegalStateException when the native call fails
     */
    public static double invoke(MethodHandle mh, double a, double b) {
        try {
            return (double) mh.invokeExact(a, b);
        } catch (Throwable ex) {
            throw new IllegalStateException("Native call failed", ex);
        }
    }

    /**
     * Invokes a three-argument downcall.
     *
     * @param mh the downcall handle
     * @param a  the first argument
     * @param b  the second argument
     * @param c  the third argument
     * @return the native {@code double} result
     * @throws IllegalStateException when the native call fails
     */
    public static double invoke(MethodHandle mh, double a, double b, double c) {
        try {
            return (double) mh.invokeExact(a, b, c);
        } catch (Throwable ex) {
            throw new IllegalStateException("Native call failed", ex);
        }
    }

    /**
     * Invokes a four-argument downcall.
     *
     * @param mh the downcall handle
     * @param a  the first argument
     * @param b  the second argument
     * @param c  the third argument
     * @param d  the fourth argument
     * @return the native {@code double} result
     * @throws IllegalStateException when the native call fails
     */
    public static double invoke(MethodHandle mh, double a, double b, double c, double d) {
        try {
            return (double) mh.invokeExact(a, b, c, d);
        } catch (Throwable ex) {
            throw new IllegalStateException("Native call failed", ex);
        }
    }

    /**
     * Invokes a void downcall that writes three doubles through pointer arguments.
     *
     * <p>
     * The pointers are allocated in a confined arena that is closed before this
     * method returns.
     *
     * @param mh a void downcall with three input doubles and three output addresses
     * @param a  the first input
     * @param b  the second input
     * @param c  the third input
     * @return the three native outputs, in order
     * @throws IllegalStateException when the native call fails
     */
    public static double[] invokeConfined(MethodHandle mh, double a, double b, double c) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment o0 = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment o1 = arena.allocate(ValueLayout.JAVA_DOUBLE);
            MemorySegment o2 = arena.allocate(ValueLayout.JAVA_DOUBLE);
            mh.invokeExact(a, b, c, o0, o1, o2);
            return new double[]{o0.get(ValueLayout.JAVA_DOUBLE, 0), o1.get(ValueLayout.JAVA_DOUBLE, 0), o2.get(ValueLayout.JAVA_DOUBLE, 0)};
        } catch (RuntimeException | Error ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IllegalStateException("Native call failed", ex);
        }
    }

    /**
     * Downcall handles for {@link io.nasumilu.gsw.Salinity}.
     */
    public static final class SalinityMethodHandles {
        public static final MethodHandle SA_FROM_SP_HANDLE = downcall("gsw_sa_from_sp", 4);
        public static final MethodHandle SP_FROM_SA_HANDLE = downcall("gsw_sp_from_sa", 4);
        public static final MethodHandle SR_FROM_SP_HANDLE = downcall("gsw_sr_from_sp", 1);
        public static final MethodHandle SP_FROM_SR_HANDLE = downcall("gsw_sp_from_sr", 1);
        public static final MethodHandle SSTAR_FROM_SA_HANDLE = downcall("gsw_sstar_from_sa", 4);
        public static final MethodHandle SA_FROM_SSTAR_HANDLE = downcall("gsw_sa_from_sstar", 4);
        public static final MethodHandle SSTAR_FROM_SP_HANDLE = downcall("gsw_sstar_from_sp", 4);
        public static final MethodHandle SP_FROM_SSTAR_HANDLE = downcall("gsw_sp_from_sstar", 4);
        public static final MethodHandle DELTA_SA_FROM_SP_HANDLE = downcall("gsw_deltasa_from_sp", 4);
        public static final MethodHandle SP_FROM_C_HANDLE = downcall("gsw_sp_from_c", 3);
        public static final MethodHandle C_FROM_SP_HANDLE = downcall("gsw_c_from_sp", 3);
        public static final MethodHandle SP_SALINOMETER_HANDLE = downcall("gsw_sp_salinometer", 2);
        public static final MethodHandle SP_FROM_SK_HANDLE = downcall("gsw_sp_from_sk", 1);
        public static final MethodHandle SA_FROM_RHO_HANDLE = downcall("gsw_sa_from_rho", 3);
    }

    /**
     * Downcall handles for {@link io.nasumilu.gsw.Temperature}.
     */
    public static final class TemperatureMethodHandles {
        public static final MethodHandle CT_FROM_T_HANDLE = downcall("gsw_ct_from_t", 3);
        public static final MethodHandle T_FROM_CT_HANDLE = downcall("gsw_t_from_ct", 3);
        public static final MethodHandle CT_FROM_PT_HANDLE = downcall("gsw_ct_from_pt", 2);
        public static final MethodHandle PT_FROM_CT_HANDLE = downcall("gsw_pt_from_ct", 2);
        public static final MethodHandle PT_FROM_T_HANDLE = downcall("gsw_pt_from_t", 4);
        public static final MethodHandle PT0_FROM_T_HANDLE = downcall("gsw_pt0_from_t", 3);
        public static final MethodHandle CT_FROM_ENTHALPY_HANDLE = downcall("gsw_ct_from_enthalpy", 3);
        public static final MethodHandle CT_FROM_ENTROPY_HANDLE = downcall("gsw_ct_from_entropy", 2);
        public static final MethodHandle ENTROPY_FROM_T_HANDLE = downcall("gsw_entropy_from_t", 3);
        public static final MethodHandle ENTROPY_FROM_PT_HANDLE = downcall("gsw_entropy_from_pt", 2);
        public static final MethodHandle PT_FROM_ENTROPY_HANDLE = downcall("gsw_pt_from_entropy", 2);
    }

    /**
     * Downcall handles for {@link io.nasumilu.gsw.Pressure}.
     */
    public static final class PressureMethodHandles {
        public static final MethodHandle P_FROM_Z_HANDLE = downcall("gsw_p_from_z", 4);
        public static final MethodHandle Z_FROM_P_HANDLE = downcall("gsw_z_from_p", 4);
        public static final MethodHandle GRAV_HANDLE = downcall("gsw_grav", 2);
    }

    /**
     * Downcall handles for {@link io.nasumilu.gsw.Density}.
     */
    public static final class DensityMethodHandles {

        public static final MethodHandle SOUND_SPEED_HANDLE = downcall("gsw_sound_speed", 3);
        public static final MethodHandle ALPHA_HANDLE = downcall("gsw_alpha", 3);
        public static final MethodHandle BETA_HANDLE = downcall("gsw_beta", 3);

        public static final MethodHandle SPECVOL_ALPHA_BETA_HANDLE = voidDowncall("gsw_specvol_alpha_beta", ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS);
        public static final MethodHandle SPECVOL_FIRST_DERIVATIVES_HANDLE = voidDowncall("gsw_specvol_first_derivatives", ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.JAVA_DOUBLE, ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS);
        public static final MethodHandle SPECVOL_ANOM_STANDARD_HANDLE = downcall("gsw_specvol_anom_standard", 3);
        public static final MethodHandle RHO_HANDLE = downcall("gsw_rho", 3);
        public static final MethodHandle SIGMA0_HANDLE = downcall("gsw_sigma0", 2);
        public static final MethodHandle SIGMA1_HANDLE = downcall("gsw_sigma1", 2);
        public static final MethodHandle SIGMA2_HANDLE = downcall("gsw_sigma2", 2);
        public static final MethodHandle SIGMA3_HANDLE = downcall("gsw_sigma3", 2);
        public static final MethodHandle SIGMA4_HANDLE = downcall("gsw_sigma4", 2);
        public static final MethodHandle CABBELING_HANDLE = downcall("gsw_cabbeling", 3);
        public static final MethodHandle THERMOBARIC_HANDLE = downcall("gsw_thermobaric", 3);
        public static final MethodHandle ADIABATIC_LAPSE_RATE_FROM_CT_HANDLE = downcall("gsw_adiabatic_lapse_rate_from_ct", 3);


    }
}
