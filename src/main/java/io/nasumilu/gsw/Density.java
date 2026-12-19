/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

package io.nasumilu.gsw;

import static io.nasumilu.gsw.internal.NativeBinding.*;

import java.lang.foreign.*;
import java.util.Arrays;
import java.util.stream.Stream;


/**
 * Density, specific volume, sound speed, and the thermodynamic
 * derivatives of seawater from the Gibbs SeaWater Oceanographic Toolbox.
 *
 * <p>
 * The methods are static. The first call loads the bundled GSW-C library.
 * Argument units and
 * the catalogue of every public method are in the
 * {@linkplain io.nasumilu.gsw package description}. Salinity conversions are
 * on {@link Salinity}, temperature and entropy on {@link Temperature}, and
 * pressure and height on {@link Pressure}.
 *
 * <p>
 * Density, specific volume, sound speed, the thermal expansion and saline
 * contraction coefficients, cabbeling, and the thermobaric coefficient use
 * the 75-term expression for specific volume (Roquet et al., 2015). That
 * expression is most accurate inside the oceanographic funnel described in
 * McDougall et al. (2003).
 *
 * <p>
 * {@link SpecVolAlphaBeta} and {@link SpecVolFirstDerivatives} carry the
 * multi-value results. Calls may run on any thread. Each call that needs off-heap memory allocates a confined
 * {@link java.lang.foreign.Arena} for that call and releases it before returning.
 * Start the JVM with {@code --enable-native-access=nasumilu.gsw}.
 *
 * @see Salinity
 * @see Temperature
 * @see Pressure
 * @see <a href="https://www.teos-10.org">TEOS-10</a>
 * @since 1.0
 */
public final class Density {

    private Density() {}

    /**
     * Specific volume, thermal expansion coefficient, and saline contraction coefficient
     * of seawater evaluated from Absolute Salinity (SA), Conservative Temperature (CT),
     * and sea pressure ({@code p}) using the 75-term specific volume expression
     * (Roquet et al., 2015).
     *
     * @param specvol specific volume (m³/kg)
     * @param alpha   thermal expansion coefficient with respect to Conservative Temperature (1/K)
     * @param beta    saline contraction coefficient at constant Conservative Temperature (kg/g)
     */
    public record SpecVolAlphaBeta(double specvol, double alpha, double beta) {

        public static SpecVolAlphaBeta fromArray(double[] values) {
            if (values.length < 3) {
                throw new IllegalArgumentException("Expected at least 3 elements [specvol, alpha, beta], got " + values.length);
            }
            return new SpecVolAlphaBeta(values[0], values[1], values[2]);
        }
    }

    /**
     * First-order partial derivatives of specific volume with respect to Absolute Salinity (SA),
     * Conservative Temperature (CT), and sea pressure (in Pascals), evaluated from the
     * 75-term specific volume expression (Roquet et al., 2015).
     *
     * @param vSa partial derivative of specific volume with respect to Absolute Salinity,
     *            {@code v_SA} ((m³/kg)/(g/kg))
     * @param vCt partial derivative of specific volume with respect to Conservative Temperature,
     *            {@code v_CT} (m³/(kg·K))
     * @param vP  partial derivative of specific volume with respect to pressure in Pascals,
     *            {@code v_P} (m³/(kg·Pa))
     */
    public record SpecVolFirstDerivatives(double vSa, double vCt, double vP) {

        public static SpecVolFirstDerivatives fromArray(double[] values) {
            if (values.length < 3) {
                throw new IllegalArgumentException("Expected at least 3 elements [vSa, vCt, vP], got " + values.length);
            }
            return new SpecVolFirstDerivatives(values[0], values[1], values[2]);
        }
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
    public static double soundSpeed(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.SOUND_SPEED_HANDLE, sa, ct, p);
    }

    /**
     * Calculates the adiabatic lapse rate of seawater from Conservative Temperature (CT).
     *
     * @param sa Absolute Salinity (g/kg)
     * @param ct Conservative Temperature (°C)
     * @param p  sea pressure (dbar)
     * @return the adiabatic lapse rate (K/dbar)
     */
    public static double adiabaticLapseRateFromCt(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.ADIABATIC_LAPSE_RATE_FROM_CT_HANDLE, sa, ct, p);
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
    public static double alpha(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.ALPHA_HANDLE, sa, ct, p);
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
    public static double beta(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.BETA_HANDLE, sa, ct, p);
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
     * @return a {@link SpecVolAlphaBeta} record containing specific volume (m³/kg),
     * thermal expansion coefficient (1/K), and saline contraction coefficient (kg/g)
     */
    public static SpecVolAlphaBeta specvolAlphaBeta(double sa, double ct, double p) {
        double[] values = invokeConfined(DensityMethodHandles.SPECVOL_ALPHA_BETA_HANDLE, sa, ct, p);
        return SpecVolAlphaBeta.fromArray(values);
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
     * Each element is evaluated by {@link #specvolAlphaBeta(double, double, double)},
     * which allocates a confined arena for that call and releases it before
     * returning. The stream does not retain native memory.
     *
     * @param saCtP a stream of {@code double[]} arrays, where each element contains:
     *              <ul>
     *                <li>Index 0: Absolute Salinity (g/kg)</li>
     *                <li>Index 1: Conservative Temperature (°C)</li>
     *                <li>Index 2: sea pressure (dbar)</li>
     *              </ul>
     * @return a stream of {@link SpecVolAlphaBeta} results
     */
    public static Stream<SpecVolAlphaBeta> specvolAlphaBeta(Stream<double[]> saCtP) {

        return saCtP.map(row -> {
            if (row.length < 3) {
                throw new IllegalArgumentException("Each row in saCtP must contain at least 3 elements [sa, ct, p]");
            }
            return specvolAlphaBeta(row[0], row[1], row[2]);
        });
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
     * @param saCtP a 2D array matrix of shape [n][3], where each nested row contains {@code [sa, ct, p]}
     * @return an array of {@link SpecVolAlphaBeta} results of length {@code n}
     */
    public static SpecVolAlphaBeta[] specvolAlphaBeta(double[][] saCtP) {
        return specvolAlphaBeta(Arrays.stream(saCtP)).toArray(SpecVolAlphaBeta[]::new);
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
     * @return a {@link SpecVolFirstDerivatives} record of {@code v_SA}, {@code v_CT}, and {@code v_P}
     */
    public static SpecVolFirstDerivatives specvolFirstDerivatives(double sa, double ct, double p) {
        double[] values = invokeConfined(DensityMethodHandles.SPECVOL_FIRST_DERIVATIVES_HANDLE, sa, ct, p);
        return SpecVolFirstDerivatives.fromArray(values);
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
    public static double specvolAnomStandard(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.SPECVOL_ANOM_STANDARD_HANDLE, sa, ct, p);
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
    public static double rho(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.RHO_HANDLE, sa, ct, p);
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
    public static double sigma0(double sa, double ct) {
        return invoke(DensityMethodHandles.SIGMA0_HANDLE, sa, ct);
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
    public static double sigma1(double sa, double ct) {
        return invoke(DensityMethodHandles.SIGMA1_HANDLE, sa, ct);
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
    public static double sigma2(double sa, double ct) {
        return invoke(DensityMethodHandles.SIGMA2_HANDLE, sa, ct);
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
    public static double sigma3(double sa, double ct) {
        return invoke(DensityMethodHandles.SIGMA3_HANDLE, sa, ct);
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
    public static double sigma4(double sa, double ct) {
        return invoke(DensityMethodHandles.SIGMA4_HANDLE, sa, ct);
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
    public static double cabbeling(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.CABBELING_HANDLE, sa, ct, p);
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
    public static double thermobaric(double sa, double ct, double p) {
        return invoke(DensityMethodHandles.THERMOBARIC_HANDLE, sa, ct, p);
    }

}

