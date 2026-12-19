/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

/**
 * Java API for the Gibbs SeaWater (GSW) Oceanographic Toolbox.
 *
 * <p>
 * The public types are {@link Salinity}, {@link Temperature}, {@link Pressure},
 * and {@link Density}. Each method is static and evaluates the Thermodynamic
 * Equation of Seawater 2010 (TEOS-10) through the bundled GSW-C library.
 * The first call into any of the four types loads that library.
 * Humid-air routines from the upstream toolbox are outside this module.
 *
 * <p>
 * {@link Density.SpecVolAlphaBeta} and {@link Density.SpecVolFirstDerivatives}
 * carry multi-value density results.
 *
 * <h2>Quantities and units</h2>
 *
 * <p>
 * Practical Salinity is on the Practical Salinity Scale of 1978 (PSS-78).
 * In-situ temperature is on the International Temperature Scale of 1990 (ITS-90).
 *
 * <ul>
 *   <li><b>Practical Salinity (SP)</b> — PSS-78, unitless</li>
 *   <li><b>Absolute Salinity (SA)</b> — g/kg</li>
 *   <li><b>Reference Salinity (SR)</b> — g/kg</li>
 *   <li><b>Preformed Salinity (S*)</b> — g/kg</li>
 *   <li><b>Absolute Salinity Anomaly (delta SA)</b> — g/kg</li>
 *   <li><b>Knudsen Salinity (SK)</b> — ppt</li>
 *   <li><b>Conductivity (C)</b> — mS/cm</li>
 *   <li><b>Conductivity ratio (Rt)</b> — unitless, from a laboratory salinometer</li>
 *   <li><b>In-situ temperature (t)</b> — °C, ITS-90</li>
 *   <li><b>Conservative Temperature (CT)</b> — °C</li>
 *   <li><b>Potential temperature (pt, pt0)</b> — °C. {@code pt0} is referenced
 *       to 0 dbar; {@code pt} uses the reference pressure passed by the caller</li>
 *   <li><b>Sea pressure (p)</b> — dbar. The reference pressure {@code pRef} uses
 *       the same unit</li>
 *   <li><b>Height (z)</b> — m, positive upward. {@code z = 0} at sea level, so
 *       height is negative in the ocean. Depth is {@code -z} and is not an
 *       argument of this API</li>
 *   <li><b>Latitude (lat)</b> — decimal degrees, −90 to 90, north positive</li>
 *   <li><b>Longitude (lng)</b> — decimal degrees, either 0 to 360 or −180 to 180</li>
 *   <li><b>Density (rho)</b> — kg/m³, full density, not a density anomaly</li>
 *   <li><b>Specific enthalpy (h)</b> — J/kg. {@link Temperature#ctFromEnthalpy}
 *       accepts enthalpy and returns Conservative Temperature</li>
 *   <li><b>Specific entropy</b> — J/(kg·K)</li>
 *   <li><b>Sound speed</b> — m/s</li>
 *   <li><b>Gravitational acceleration</b> — m/s²</li>
 *   <li><b>Dynamic height anomaly and sea-surface geopotential</b> — m²/s²</li>
 * </ul>
 *
 * <h2>75-term expression</h2>
 *
 * <p>
 * Density, specific volume, sound speed, the thermal expansion and saline
 * contraction coefficients, cabbeling, the thermobaric coefficient,
 * {@link Salinity#saFromRho}, and the pressure–height conversions use the
 * 75-term expression for specific volume in terms of SA, CT, and p
 * (Roquet et al., 2015). That expression was fitted in a restricted range of
 * parameter space and is most accurate inside the "oceanographic funnel"
 * described in McDougall et al. (2003).
 *
 * <h2>Invalid results</h2>
 *
 * <p>
 * GSW-C returns the finite sentinel {@code 9e15} when a result is undefined,
 * including when {@code gsw_saar} cannot evaluate the Absolute Salinity Anomaly
 * Ratio. The sentinel is not {@link Double#NaN}. {@link Salinity#spFromSa},
 * {@link Salinity#spFromSr}, {@link Salinity#sstarFromSa},
 * {@link Salinity#saFromSstar}, {@link Salinity#sstarFromSp},
 * {@link Salinity#spFromSstar}, and {@link Salinity#cFromSp} return
 * {@link Double#NaN} for that sentinel. The other methods return the native
 * value unchanged, so {@link Salinity#saFromSP} and
 * {@link Salinity#deltaSaFromSp} can return {@code 9e15}.
 *
 * <h2>Thread safety and native memory</h2>
 *
 * <p>
 * The static methods may be called from any thread. Inputs are passed by
 * value, and each call that needs off-heap memory allocates a confined arena
 * for that call and releases it before the call returns. The native routines
 * are reentrant. The shared library is loaded once for the JVM.
 *
 * <p>
 * {@link Density#specvolAlphaBeta(java.util.stream.Stream)} maps each triple
 * through the scalar method. The returned stream does not retain native
 * memory.
 *
 * <h2>Salinity</h2>
 *
 * <ul>
 *   <li>{@link Salinity#saFromSP(double, double, double, double)} — Absolute Salinity from Practical Salinity</li>
 *   <li>{@link Salinity#spFromSa(double, double, double, double)} — Practical Salinity from Absolute Salinity</li>
 *   <li>{@link Salinity#srFromSP(double)} — Reference Salinity from Practical Salinity</li>
 *   <li>{@link Salinity#spFromSr(double)} — Practical Salinity from Reference Salinity</li>
 *   <li>{@link Salinity#sstarFromSa(double, double, double, double)} — Preformed Salinity from Absolute Salinity</li>
 *   <li>{@link Salinity#saFromSstar(double, double, double, double)} — Absolute Salinity from Preformed Salinity</li>
 *   <li>{@link Salinity#sstarFromSp(double, double, double, double)} — Preformed Salinity from Practical Salinity</li>
 *   <li>{@link Salinity#spFromSstar(double, double, double, double)} — Practical Salinity from Preformed Salinity</li>
 *   <li>{@link Salinity#deltaSaFromSp(double, double, double, double)} — Absolute Salinity Anomaly from Practical Salinity</li>
 *   <li>{@link Salinity#spFromC(double, double, double)} — Practical Salinity from conductivity</li>
 *   <li>{@link Salinity#cFromSp(double, double, double)} — conductivity from Practical Salinity</li>
 *   <li>{@link Salinity#spFromSalinometer(double, double)} — Practical Salinity from a salinometer conductivity ratio</li>
 *   <li>{@link Salinity#spFromSk(double)} — Practical Salinity from Knudsen Salinity</li>
 *   <li>{@link Salinity#saFromRho(double, double, double)} — Absolute Salinity from density, CT, and pressure</li>
 * </ul>
 *
 * <h2>Temperature, enthalpy, and entropy</h2>
 *
 * <ul>
 *   <li>{@link Temperature#ctFromT(double, double, double)} — Conservative Temperature from in-situ temperature</li>
 *   <li>{@link Temperature#tFromCt(double, double, double)} — in-situ temperature from Conservative Temperature</li>
 *   <li>{@link Temperature#ctFromPt(double, double)} — Conservative Temperature from potential temperature at 0 dbar</li>
 *   <li>{@link Temperature#ptFromCt(double, double)} — potential temperature at 0 dbar from Conservative Temperature</li>
 *   <li>{@link Temperature#ptFromT(double, double, double, double)} — potential temperature at a caller-supplied reference pressure</li>
 *   <li>{@link Temperature#pt0FromT(double, double, double)} — potential temperature at 0 dbar from in-situ temperature</li>
 *   <li>{@link Temperature#ctFromEnthalpy(double, double, double)} — Conservative Temperature from specific enthalpy</li>
 *   <li>{@link Temperature#ctFromEntropy(double, double)} — Conservative Temperature from specific entropy</li>
 *   <li>{@link Temperature#entropyFromT(double, double, double)} — specific entropy from in-situ temperature</li>
 *   <li>{@link Temperature#entropyFromPt(double, double)} — specific entropy from potential temperature</li>
 *   <li>{@link Temperature#ptFromEntropy(double, double)} — potential temperature at 0 dbar from specific entropy</li>
 * </ul>
 *
 * <h2>Pressure and height</h2>
 *
 * <ul>
 *   <li>{@link Pressure#pFromZ(double, double)} — sea pressure from height and latitude</li>
 *   <li>{@link Pressure#pFromZ(double, double, double, double)} — the same conversion with dynamic height anomaly and sea-surface geopotential</li>
 *   <li>{@link Pressure#zFromP(double, double)} — height from sea pressure and latitude</li>
 *   <li>{@link Pressure#zFromP(double, double, double, double)} — the same conversion with dynamic height anomaly and sea-surface geopotential</li>
 *   <li>{@link Pressure#grav(double, double)} — gravitational acceleration from latitude and sea pressure</li>
 * </ul>
 *
 * <h2>Density, specific volume, and stability</h2>
 *
 * <ul>
 *   <li>{@link Density#rho(double, double, double)} — in-situ density. Potential density at {@code pRef} is {@code rho(sa, ct, pRef)}</li>
 *   <li>{@link Density#sigma0(double, double)} — potential density anomaly at 0 dbar, ρ − 1000 kg/m³</li>
 *   <li>{@link Density#sigma1(double, double)} — potential density anomaly at 1000 dbar</li>
 *   <li>{@link Density#sigma2(double, double)} — potential density anomaly at 2000 dbar</li>
 *   <li>{@link Density#sigma3(double, double)} — potential density anomaly at 3000 dbar</li>
 *   <li>{@link Density#sigma4(double, double)} — potential density anomaly at 4000 dbar</li>
 *   <li>{@link Density#alpha(double, double, double)} — thermal expansion coefficient with respect to CT (1/K)</li>
 *   <li>{@link Density#beta(double, double, double)} — saline contraction coefficient at constant CT (kg/g)</li>
 *   <li>{@link Density#specvolAlphaBeta(double, double, double)} — specific volume, alpha, and beta for one sample</li>
 *   <li>{@link Density#specvolAlphaBeta(double[][])} — the same three quantities for each row of an {@code [n][3]} matrix</li>
 *   <li>{@link Density#specvolAlphaBeta(java.util.stream.Stream)} — the same three quantities for a stream of {@code [sa, ct, p]} triples. Each element uses its own confined arena</li>
 *   <li>{@link Density#specvolFirstDerivatives(double, double, double)} — partial derivatives of specific volume. The pressure derivative is per pascal, not per decibar</li>
 *   <li>{@link Density#specvolAnomStandard(double, double, double)} — specific-volume anomaly relative to SA = 35.16504 g/kg and CT = 0 °C</li>
 *   <li>{@link Density#soundSpeed(double, double, double)} — speed of sound (m/s)</li>
 *   <li>{@link Density#adiabaticLapseRateFromCt(double, double, double)} — adiabatic lapse rate (K/dbar)</li>
 *   <li>{@link Density#cabbeling(double, double, double)} — cabbeling coefficient (1/K²)</li>
 *   <li>{@link Density#thermobaric(double, double, double)} — thermobaric coefficient (1/(K·Pa))</li>
 * </ul>
 *
 * <h2>References</h2>
 *
 * <ul>
 *   <li><a href="https://www.teos-10.org">TEOS-10</a></li>
 *   <li><a href="https://www.teos-10.org/software.htm">GSW Oceanographic Toolbox</a></li>
 *   <li>IOC, SCOR and IAPSO (2010): <i>The international thermodynamic equation of seawater – 2010</i></li>
 *   <li>McDougall et al. (2003): <i>The interpretation of temperature and salinity variables in numerical ocean model output</i></li>
 *   <li>Roquet et al. (2015): <i>Accurate polynomial expressions for the density and specific volume of seawater using the TEOS-10 standard</i></li>
 * </ul>
 *
 * @see Salinity
 * @see Temperature
 * @see Pressure
 * @see Density
 * @since 1.0
 */
package io.nasumilu.gsw;
