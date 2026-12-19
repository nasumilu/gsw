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
 * Sea pressure, height, and gravitational acceleration from the Gibbs SeaWater
 * Oceanographic Toolbox.
 *
 * <p>
 * The methods are static. Height is positive upward and negative in the ocean.
 * {@link #pFromZ(double, double)} and {@link #zFromP(double, double)} pass zero
 * for the dynamic height anomaly and the sea-surface geopotential. Units and
 * the 75-term expression are described in the
 * {@linkplain io.nasumilu.gsw package description}.
 *
 * @see Salinity
 * @see Temperature
 * @see Density
 * @since 4.0
 */
public final class Pressure {

    private Pressure() {}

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
    public static double pFromZ(double z, double lat, double geoStrfDynHeight, double seaSurfaceGeopotential) {
        return invoke(PressureMethodHandles.P_FROM_Z_HANDLE, z, lat, geoStrfDynHeight, seaSurfaceGeopotential);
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
    public static double pFromZ(double z, double lat) {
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
    public static double zFromP(double p, double lat, double geoStrfDynHeight, double seaSurfaceGeopotential) {
        return invoke(PressureMethodHandles.Z_FROM_P_HANDLE, p, lat, geoStrfDynHeight, seaSurfaceGeopotential);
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
     * <b>NOTE:</b> Height ({@code z}) is <b>negative</b> in the ocean. Depth is {@code -z}. Depth is not used
     * in the GSW computer software library.
     *
     * @param p   sea pressure (dbar)
     * @param lat latitude in decimal degrees north (-90 to 90)
     * @return the height (m), which is <b>negative</b> in the ocean
     */
    public static double zFromP(double p, double lat) {
        return zFromP(p, lat, 0.0, 0.0);
    }

    /**
     * Calculates gravitational acceleration as a function of latitude and sea pressure.
     *
     * @param lat latitude in decimal degrees north (-90 to 90)
     * @param p   sea pressure (dbar)
     * @return gravitational acceleration (m/s²)
     */
    public static double grav(double lat, double p) {
        return invoke(PressureMethodHandles.GRAV_HANDLE, lat, p);
    }


}
