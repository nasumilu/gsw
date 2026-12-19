/*
 * Copyright (c) 2026 Nasumilu, LLC. Licensed under the MIT License.
 *
 * This file contains bindings for the Gibbs SeaWater (GSW) Oceanographic Toolbox,
 * which is Copyright (c) 2011, SCOR/IAPSO WG127 under a 3-clause BSD-style license.
 * See the root LICENSE file for full license terms.
 */

/**
 * Foreign function binding for the bundled GSW-C library.
 *
 * <p>
 * {@link NativeBinding} extracts and loads {@code libgswteos-10} and invokes
 * the native {@code gsw_*} symbols. Seawater calculations are the static
 * methods on {@link io.nasumilu.gsw.Salinity}, {@link io.nasumilu.gsw.Temperature},
 * {@link io.nasumilu.gsw.Pressure}, and {@link io.nasumilu.gsw.Density}.
 *
 * @see NativeBinding
 * @since 4.0
 */
package io.nasumilu.gsw.internal;
