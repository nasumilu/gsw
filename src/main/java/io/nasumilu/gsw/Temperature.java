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
 * In-situ temperature, Conservative Temperature, potential temperature, and
 * specific entropy from the Gibbs SeaWater Oceanographic Toolbox.
 *
 * <p>
 * The methods are static. They take Absolute Salinity, not Practical Salinity.
 * Units are in the {@linkplain io.nasumilu.gsw package description}.
 * {@link #ctFromEnthalpy} accepts specific enthalpy (J/kg) and returns
 * Conservative Temperature. This class has no method that returns enthalpy.
 *
 * @see Salinity
 * @see Pressure
 * @see Density
 * @since 4.0
 */
public class Temperature {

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
    public static double ctFromT(double sa, double t, double p) {
        return invoke(TemperatureMethodHandles.CT_FROM_T_HANDLE, sa, t, p);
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
    public static double ptFromCt(double sa, double ct) {
        return invoke(TemperatureMethodHandles.PT_FROM_CT_HANDLE, sa, ct);
    }

    /**
     * Calculates in-situ temperature from Conservative Temperature (CT) of seawater.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the in-situ temperature (°C, ITS-90)
     */
    public static double tFromCt(double sa, double ct, double p) {
        return invoke(TemperatureMethodHandles.T_FROM_CT_HANDLE, sa, ct, p);
    }

    /**
     * Calculates Conservative Temperature (CT) of seawater from potential
     * temperature (whose reference sea pressure is zero dbar).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param pt potential temperature (°C)
     * @return the Conservative Temperature (°C)
     */
    public static double ctFromPt(double sa, double pt) {
        return invoke(TemperatureMethodHandles.CT_FROM_PT_HANDLE, sa, pt);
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
    public static double ptFromT(double sa, double t, double p, double pRef) {
        return invoke(TemperatureMethodHandles.PT_FROM_T_HANDLE, sa, t, p, pRef);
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
    public static double pt0FromT(double sa, double t, double p) {
        return invoke(TemperatureMethodHandles.PT0_FROM_T_HANDLE, sa, t, p);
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
     * @return the Conservative Temperature (°C)
     */
    public static double ctFromEnthalpy(double sa, double h, double p) {
        return invoke(TemperatureMethodHandles.CT_FROM_ENTHALPY_HANDLE, sa, h, p);
    }

    /**
     * Calculates Conservative Temperature (CT) with entropy as an input variable.
     *
     * @param sa      Absolute Salinity (g/kg)
     * @param entropy specific entropy (J/(kg·K))
     * @return the Conservative Temperature (°C)
     */
    public static double ctFromEntropy(double sa, double entropy) {
        return invoke(TemperatureMethodHandles.CT_FROM_ENTROPY_HANDLE, sa, entropy);
    }

    /**
     * Calculates specific entropy of seawater from in-situ temperature.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param t  in-situ temperature (°C, ITS-90)
     * @param p  sea pressure (dbar)
     * @return the specific entropy (J/(kg·K))
     */
    public static double entropyFromT(double sa, double t, double p) {
        return invoke(TemperatureMethodHandles.ENTROPY_FROM_T_HANDLE, sa, t, p);
    }

    /**
     * Calculates specific entropy of seawater from potential temperature.
     *
     * @param sa Absolute Salinity (g/kg)
     * @param pt potential temperature (°C)
     * @return the specific entropy (J/(kg·K))
     */
    public static double entropyFromPt(double sa, double pt) {
        return invoke(TemperatureMethodHandles.ENTROPY_FROM_PT_HANDLE, sa, pt);
    }

    /**
     * Calculates potential temperature with a reference pressure of 0 dbar from entropy.
     *
     * @param sa      Absolute Salinity (g/kg)
     * @param entropy specific entropy (J/(kg·K))
     * @return the potential temperature (°C)
     */
    public static double ptFromEntropy(double sa, double entropy) {
        return invoke(TemperatureMethodHandles.PT_FROM_ENTROPY_HANDLE, sa, entropy);
    }
}
