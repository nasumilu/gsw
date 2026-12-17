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
 * {@link GSW} is the only public top-level type in this package. Construct one
 * and call its methods; each call evaluates the Thermodynamic Equation of
 * Seawater 2010 (TEOS-10) through the bundled GSW-C library. Downcalls to the
 * native {@code gsw_*} routines stay inside {@code GSW} and are not exported.
 * The nested records {@link GSW.SpecVolAlphaBeta},
 * {@link GSW.SpecVolFirstDerivatives}, and
 * {@link GSW.FrazilRatiosAdiabaticPoly} are part of the public API.
 *
 * <h2>Quantities and units</h2>
 *
 * <p>
 * Names and symbols below match the arguments of {@link GSW}. Practical
 * Salinity is on the Practical Salinity Scale of 1978 (PSS-78). In-situ
 * temperature is on the International Temperature Scale of 1990 (ITS-90).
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
 *   <li><b>Specific enthalpy (h)</b> — J/kg</li>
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
 * contraction coefficients, cabbeling, the thermobaric coefficient, and the
 * pressure–height conversions use the 75-term expression for specific volume
 * in terms of SA, CT, and p (Roquet et al., 2015). That expression was fitted
 * in a restricted range of parameter space and is most accurate inside the
 * "oceanographic funnel" described in McDougall et al. (2003).
 *
 * <h2>Invalid results</h2>
 *
 * <p>
 * {@link GSW#GSW_INVALID_VALUE} ({@code 9e15}) is the finite sentinel the
 * native library returns when a result is undefined. It is not
 * {@link Double#NaN}. Absolute Salinity conversions that consult the Absolute
 * Salinity Anomaly Ratio atlas use the sentinel when the lookup cannot be
 * evaluated. {@link GSW#rr68InterpSaCt(double[], double[], double[], double[])}
 * fills both output rows with it when the Reiniger and Ross (1968)
 * preconditions are not met. Other routines report bad input as NaN.
 *
 * <h2>Thread safety and native memory</h2>
 *
 * <p>
 * A {@link GSW} instance may be shared across threads. Inputs are passed by
 * value, and each call that needs off-heap memory allocates a confined arena
 * for that call and releases it before the call returns. The native routines
 * are reentrant.
 *
 * <p>
 * {@link GSW#specvolAlphaBeta(java.util.stream.Stream)} maps each triple
 * through the scalar method. The returned stream does not retain native
 * memory.
 *
 * <h2>Salinity</h2>
 *
 * <ul>
 *   <li>{@link GSW#saFromSP(double, double, double, double)} — Absolute Salinity from Practical Salinity</li>
 *   <li>{@link GSW#spFromSa(double, double, double, double)} — Practical Salinity from Absolute Salinity</li>
 *   <li>{@link GSW#srFromSP(double)} — Reference Salinity from Practical Salinity</li>
 *   <li>{@link GSW#spFromSr(double)} — Practical Salinity from Reference Salinity</li>
 *   <li>{@link GSW#sstarFromSa(double, double, double, double)} — Preformed Salinity from Absolute Salinity</li>
 *   <li>{@link GSW#saFromSstar(double, double, double, double)} — Absolute Salinity from Preformed Salinity</li>
 *   <li>{@link GSW#sstarFromSp(double, double, double, double)} — Preformed Salinity from Practical Salinity</li>
 *   <li>{@link GSW#spFromSstar(double, double, double, double)} — Practical Salinity from Preformed Salinity</li>
 *   <li>{@link GSW#deltaSaFromSp(double, double, double, double)} — Absolute Salinity Anomaly from Practical Salinity</li>
 *   <li>{@link GSW#spFromC(double, double, double)} — Practical Salinity from conductivity</li>
 *   <li>{@link GSW#cFromSp(double, double, double)} — conductivity from Practical Salinity</li>
 *   <li>{@link GSW#spFromSalinometer(double, double)} — Practical Salinity from a salinometer conductivity ratio</li>
 *   <li>{@link GSW#spFromSk(double)} — Practical Salinity from Knudsen Salinity</li>
 *   <li>{@link GSW#saFromRho(double, double, double)} — Absolute Salinity from density, CT, and pressure</li>
 * </ul>
 *
 * <h2>Temperature, enthalpy, and entropy</h2>
 *
 * <ul>
 *   <li>{@link GSW#ctFromT(double, double, double)} — Conservative Temperature from in-situ temperature</li>
 *   <li>{@link GSW#tFromCt(double, double, double)} — in-situ temperature from Conservative Temperature</li>
 *   <li>{@link GSW#ctFromPt(double, double)} — Conservative Temperature from potential temperature at 0 dbar</li>
 *   <li>{@link GSW#ptFromCt(double, double)} — potential temperature at 0 dbar from Conservative Temperature</li>
 *   <li>{@link GSW#ptFromT(double, double, double, double)} — potential temperature at a caller-supplied reference pressure</li>
 *   <li>{@link GSW#pt0FromT(double, double, double)} — potential temperature at 0 dbar from in-situ temperature</li>
 *   <li>{@link GSW#ctFromEnthalpy(double, double, double)} — Conservative Temperature from specific enthalpy</li>
 *   <li>{@link GSW#ctFromEntropy(double, double)} — Conservative Temperature from specific entropy</li>
 *   <li>{@link GSW#entropyFromT(double, double, double)} — specific entropy from in-situ temperature</li>
 *   <li>{@link GSW#entropyFromPt(double, double)} — specific entropy from potential temperature</li>
 *   <li>{@link GSW#ptFromEntropy(double, double)} — potential temperature at 0 dbar from specific entropy</li>
 * </ul>
 *
 * <h2>Pressure and height</h2>
 *
 * <ul>
 *   <li>{@link GSW#pFromZ(double, double)} — sea pressure from height and latitude</li>
 *   <li>{@link GSW#pFromZ(double, double, double, double)} — the same conversion with dynamic height anomaly and sea-surface geopotential</li>
 *   <li>{@link GSW#zFromP(double, double)} — height from sea pressure and latitude</li>
 *   <li>{@link GSW#zFromP(double, double, double, double)} — the same conversion with dynamic height anomaly and sea-surface geopotential</li>
 *   <li>{@link GSW#grav(double, double)} — gravitational acceleration from latitude and sea pressure</li>
 * </ul>
 *
 * <h2>Density, specific volume, and stability</h2>
 *
 * <ul>
 *   <li>{@link GSW#rho(double, double, double)} — in-situ density. Potential density at {@code pRef} is {@code rho(sa, ct, pRef)}</li>
 *   <li>{@link GSW#sigma0(double, double)} — potential density anomaly at 0 dbar, ρ − 1000 kg/m³</li>
 *   <li>{@link GSW#sigma1(double, double)} — potential density anomaly at 1000 dbar</li>
 *   <li>{@link GSW#sigma2(double, double)} — potential density anomaly at 2000 dbar</li>
 *   <li>{@link GSW#sigma3(double, double)} — potential density anomaly at 3000 dbar</li>
 *   <li>{@link GSW#sigma4(double, double)} — potential density anomaly at 4000 dbar</li>
 *   <li>{@link GSW#alpha(double, double, double)} — thermal expansion coefficient with respect to CT (1/K)</li>
 *   <li>{@link GSW#beta(double, double, double)} — saline contraction coefficient at constant CT (kg/g)</li>
 *   <li>{@link GSW#specvolAlphaBeta(double, double, double)} — specific volume, alpha, and beta for one sample</li>
 *   <li>{@link GSW#specvolAlphaBeta(double[][])} — the same three quantities for each row of an {@code [n][3]} matrix</li>
 *   <li>{@link GSW#specvolAlphaBeta(java.util.stream.Stream)} — the same three quantities for a stream of {@code [sa, ct, p]} triples. Each element uses its own confined arena</li>
 *   <li>{@link GSW#specvolFirstDerivatives(double, double, double)} — partial derivatives of specific volume. The pressure derivative is per pascal, not per decibar</li>
 *   <li>{@link GSW#specvolAnomStandard(double, double, double)} — specific-volume anomaly relative to SA = 35.16504 g/kg and CT = 0 °C</li>
 *   <li>{@link GSW#soundSpeed(double, double, double)} — speed of sound (m/s)</li>
 *   <li>{@link GSW#adiabaticLapseRateFromCt(double, double, double)} — adiabatic lapse rate (K/dbar)</li>
 *   <li>{@link GSW#cabbeling(double, double, double)} — cabbeling coefficient (1/K²)</li>
 *   <li>{@link GSW#thermobaric(double, double, double)} — thermobaric coefficient (1/(K·Pa))</li>
 *   <li>{@link GSW#nsquared(double[], double[], double[], double[])} — buoyancy frequency squared (N²) between bottles. Pass one latitude per bottle. {@code gsw_nsquared} reads a latitude at every level</li>
 *   <li>{@link GSW#nsquared(double[], double[], double[], double)} — passes that latitude as a one-element array. A longer cast reads past that buffer</li>
 *   <li>{@link GSW#nsquared(double[], double[], double[])} — passes an empty latitude array, which the native routine reads past. GSW-C does not apply a constant gravitational acceleration when latitude is omitted</li>
 * </ul>
 *
 * <h2>Ice and vertical interpolation</h2>
 *
 * <ul>
 *   <li>{@link GSW#frazilRatiosAdiabaticPoly(double, double, double)} — SA/CT, SA/p, and CT/p ratios along the freezing surface during adiabatic frazil-ice formation</li>
 *   <li>{@link GSW#frazilPropertiesPotentialPoly(double, double, double)} — equilibrium SA, CT, and ice mass fraction after frazil-ice formation. Dissolved air is taken to be absent</li>
 *   <li>{@link GSW#linearInterpSaCt(double[], double[], double[], double[])} — linear interpolation of a cast onto new pressures</li>
 *   <li>{@link GSW#rr68InterpSaCt(double[], double[], double[], double[])} — Reiniger and Ross (1968) interpolation of a cast</li>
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
 *   <li>Reiniger and Ross (1968): <i>A method of interpolation with application to oceanographic data</i></li>
 * </ul>
 *
 * @see GSW
 * @since 1.0
 */
package io.nasumilu.gsw;
