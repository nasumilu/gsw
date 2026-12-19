/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

package io.nasumilu.gsw;


import static io.nasumilu.gsw.internal.NativeBinding.*;

/**
 * Practical Salinity, Absolute Salinity, Reference Salinity, Preformed Salinity,
 * conductivity, and Knudsen Salinity from the Gibbs SeaWater Oceanographic Toolbox.
 *
 * <p>
 * The methods are static, and this class cannot be instantiated. Units are in
 * the {@linkplain io.nasumilu.gsw package description}.
 *
 * <p>
 * GSW-C returns {@code 9e15} when a result is undefined, including when the
 * Absolute Salinity Anomaly Ratio lookup cannot be evaluated.
 * {@link #spFromSa}, {@link #spFromSr}, {@link #sstarFromSa}, {@link #saFromSstar},
 * {@link #sstarFromSp}, {@link #spFromSstar}, and {@link #cFromSp} return
 * {@link Double#NaN} for that sentinel. The other methods return the native
 * value unchanged, so {@link #saFromSP} and {@link #deltaSaFromSp} can return
 * {@code 9e15}.
 *
 * @see Temperature
 * @see Pressure
 * @see Density
 * @since 4.0
 */
public final class Salinity {

    private static final double GSW_INVALID_VALUE = 9e15;


    private Salinity() {
    }

    /**
     * Calculates Absolute Salinity (SA) from Practical Salinity (SP).
     *
     * <p>
     * The native result is returned unchanged. When the Absolute Salinity
     * Anomaly Ratio lookup cannot be evaluated, that result is the sentinel
     * {@code 9e15}.
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity (g/kg)
     */
    public static double saFromSP(double sp, double p, double lng, double lat) {
        return invoke(SalinityMethodHandles.SA_FROM_SP_HANDLE, sp, p, lng, lat);
    }

    /**
     * Calculates Practical Salinity (SP) from Absolute Salinity (SA).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sa  Absolute Salinity (g/kg)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public static double spFromSa(double sa, double p, double lng, double lat) {
        double value = invoke(SalinityMethodHandles.SP_FROM_SA_HANDLE, sa, p, lng, lat);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }

    /**
     * Calculates Reference Salinity (SR) from Practical Salinity (SP).
     *
     * @param sp Practical Salinity (PSS-78, unitless)
     * @return the Reference Salinity (g/kg)
     */
    public static double srFromSP(double sp) {
        return invoke(SalinityMethodHandles.SR_FROM_SP_HANDLE, sp);
    }

    /**
     * Calculates Practical Salinity (SP) from Reference Salinity (SR).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sr Reference Salinity (g/kg)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public static double spFromSr(double sr) {
        double value = invoke(SalinityMethodHandles.SP_FROM_SR_HANDLE, sr);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }

    /**
     * Calculates Preformed Salinity (S*) from Absolute Salinity (SA).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sa  Absolute Salinity (g/kg)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Preformed Salinity (g/kg)
     */
    public static double sstarFromSa(double sa, double p, double lng, double lat) {
        double value = invoke(SalinityMethodHandles.SSTAR_FROM_SA_HANDLE, sa, p, lng, lat);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }


    /**
     * Calculates Absolute Salinity (SA) from Preformed Salinity (S*).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sstar preformed Salinity (g/kg)
     * @param p     sea pressure (dbar)
     * @param lng   longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat   latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity (g/kg)
     */
    public static double saFromSstar(double sstar, double p, double lng, double lat) {
        double value = invoke(SalinityMethodHandles.SA_FROM_SSTAR_HANDLE, sstar, p, lng, lat);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }

    /**
     * Calculates Preformed Salinity (S*) from Practical Salinity (SP).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Preformed Salinity (g/kg)
     */
    public static double sstarFromSp(double sp, double p, double lng, double lat) {
        double value = invoke(SalinityMethodHandles.SSTAR_FROM_SP_HANDLE, sp, p, lng, lat);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }

    /**
     * Calculates Practical Salinity (SP) from Preformed Salinity (S*).
     *
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sstar preformed Salinity (g/kg)
     * @param p     sea pressure (dbar)
     * @param lng   longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat   latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Practical Salinity (PSS-78, unitless)
     */
    public static double spFromSstar(double sstar, double p, double lng, double lat) {
        double value = invoke(SalinityMethodHandles.SP_FROM_SSTAR_HANDLE, sstar, p, lng, lat);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
    }

    /**
     * Calculates Absolute Salinity Anomaly (δSA) from Practical Salinity (SP).
     *
     * <p>
     * See <a href="https://www.teos-10.org/software.htm">Gibbs-SeaWater (GSW)</a> for more details.
     *
     * <p>
     * The native result is returned unchanged. When the Absolute Salinity
     * Anomaly Ratio lookup cannot be evaluated, that result is the sentinel
     * {@code 9e15}.
     *
     * @param sp  Practical Salinity (PSS-78, unitless)
     * @param p   sea pressure (dbar)
     * @param lng longitude in decimal degrees (0 to 360) or (-180 to 180)
     * @param lat latitude in decimal degrees (-90 to 90, north is positive)
     * @return the Absolute Salinity Anomaly (g/kg)
     */
    public static double deltaSaFromSp(double sp, double p, double lng, double lat) {
        return invoke(SalinityMethodHandles.DELTA_SA_FROM_SP_HANDLE, sp, p, lng, lat);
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
    public static double spFromC(double c, double t, double p) {
        return invoke(SalinityMethodHandles.SP_FROM_C_HANDLE, c, t, p);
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
     * <p>
     * A native result of {@code 9e15} is returned as {@link Double#NaN}.
     *
     * @param sp Practical Salinity (PSS-78, unitless)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the conductivity (mS/cm)
     */
    public static double cFromSp(double sp, double t, double p) {
        double value = invoke(SalinityMethodHandles.C_FROM_SP_HANDLE, sp, t, p);
        return GSW_INVALID_VALUE == value ? Double.NaN : value;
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
    public static double spFromSalinometer(double rt, double t) {
        return invoke(SalinityMethodHandles.SP_SALINOMETER_HANDLE, rt, t);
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
    public static double spFromSk(double sk) {
        return invoke(SalinityMethodHandles.SP_FROM_SK_HANDLE, sk);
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
    public static double saFromRho(double rho, double ct, double p) {
        return invoke(SalinityMethodHandles.SA_FROM_RHO_HANDLE, rho, ct, p);
    }

}
