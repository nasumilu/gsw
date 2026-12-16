package io.nasumilu.gsw;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GSWTest {

    private static GSW gsw;

    @BeforeAll
    public static void setUpBeforeAll() {
        gsw = new GSW();
        new GSW();
    }

    private static boolean isInvalidOrNaN(double val) {
        return Double.isNaN(val) || Math.abs(val) >= GSW.GSW_INVALID_VALUE;
    }

    public static void assertFromCalculatedAbsolute(double expected, double results, double ca, double... inputs) {
        // 1. If any input is NaN/invalid, the C function must return NaN or GSW_INVALID_VALUE
        boolean anyInputInvalid = Arrays.stream(inputs).anyMatch(GSWTest::isInvalidOrNaN);
        if (anyInputInvalid) {
            assertTrue(
                    isInvalidOrNaN(results),
                    () -> "Expected NaN or GSW_INVALID_VALUE for invalid inputs, but got: " + results
            );
            return;
        }

        // 2. Match gsw_check_functions.c: skip reference entries that are NaN/unpopulated in the dataset
        if (isInvalidOrNaN(expected)) {
            return;
        }

        // 3. Scale float tolerance by the max magnitude of expected AND inputs
        double maxMagnitude = Math.abs(expected);
        for (double input : inputs) {
            maxMagnitude = Math.max(maxMagnitude, Math.abs(input));
        }
        double floatTolerance = Math.ulp((float) maxMagnitude) * 32.0;
        double effectiveTolerance = Math.max(ca, floatTolerance);
        double diff = Math.abs(expected - results);

        assertTrue(
                diff <= effectiveTolerance,
                () -> String.format(
                        "Difference: %s > %s (expected=%s, actual=%s, inputs=%s)",
                        diff, effectiveTolerance, expected, results, Arrays.toString(inputs)
                )
        );
    }



    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#soundSpeedArguments")
    @DisplayName("Sound Speed")
    public void soundSpeedTest(double expected, double sa, double ct, double p, double ca) {
        double ss = gsw.soundSpeed(sa, ct, p);
        assertFromCalculatedAbsolute(expected, ss, ca, sa, ct, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromTArguments")
    @DisplayName("Conservative Temperature (CT) from in-situ temperature (t)")
    public void ctFromTTest(double expected, double sa, double t, double p, double ca) {
        double sp = gsw.ctFromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, sp, ca, sa, t, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromCArguments")
    @DisplayName("Practical Salinity (SP) from conductivity (C)")
    public void spFromCTest(double expected, double c, double t, double p, double ca) {
        double sp = gsw.spFromC(c, t, p);
        assertFromCalculatedAbsolute(expected, sp, ca, c, t, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#cFromSpArguments")
    @DisplayName("Conductivity (C) from Practical Salinity (SP)")
    public void cFromSp(double expected, double c, double t, double p, double ca) {
        double results = gsw.cFromSp(c, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, c, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSkArguments")
    @DisplayName("Practical Salinity (SP) from Knudsen Salinity (SK)")
    public void spFromSk(double expected, double sk) {
        double sp = gsw.spFromSk(sk);
        assertEquals(expected, sp, 0.0001);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#pFromZArguments")
    @DisplayName("Pressure (dbar) from Height (m)")
    public void pFromZTest(double expected, double z, double lat, double ca) {
        double results = gsw.pFromZ(z, lat);
        assertFromCalculatedAbsolute(expected, results, ca, z, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#zFromPArguments")
    @DisplayName("Height (m) from Pressure (dbar)")
    public void zFromPTest(double expected, double p, double lat, double ca) {
        double results = gsw.zFromP(p, lat);
        assertFromCalculatedAbsolute(expected, results, ca, p, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sstarFromSaArguments")
    @DisplayName("Absolute Salinity (SA) from Preformed Salinity (Sstar)")
    public void sstarFromSaTest(double expected, double sa, double p, double lng, double lat, double ca) {
        double results = gsw.sstarFromSa(sa, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sa, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSalinometerArguments")
    @DisplayName("Practical Salinity (SP) from salinometer (Rt)")
    public void spFromSalinometer(double expected, double rt, double t, double ca) {
        double results = gsw.spFromSalinometer(rt, t);
        assertFromCalculatedAbsolute(expected, results, ca, rt, t);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#saFromSstarArguments")
    @DisplayName("Absolute Salinity (SA) from Preformed Salinity (Sstar)")
    public void saFromSstar(double expected, double sstar, double p, double lng, double lat, double ca) {
        double results = gsw.saFromSstar(sstar, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sstar, p);

    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSstarArguments")
    @DisplayName("Practical Salinity (SP) from Preformed Salinity (Sstar)")
    public void spFromSstar(double expected, double sstar, double p, double lng, double lat, double ca) {
        double results = gsw.spFromSstar(sstar, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sstar, p, lat, lng);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromCtArguments")
    @DisplayName("Potential temperature (pt) from Conservative Temperature (CT)")
    public void ptFromCt(double expected, double sa, double ct, double ca) {
        double pt = gsw.ptFromCt(sa, ct);
        assertFromCalculatedAbsolute(expected, pt, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#tFromCtArguments")
    @DisplayName("Temperature (t) from Conservative Temperature (CT)")
    public void tFromCt(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.tFromCt(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromPtArguments")
    @DisplayName("Conservative Temperature (CT) from Potential Temperature (pt)")
    public void ctFromPt(double expected, double sa, double pt, double ca) {
        double results = gsw.ctFromPt(sa, pt);
        assertFromCalculatedAbsolute(expected, results, ca, sa, pt);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#pt0FromTArguments")
    @DisplayName("Potential Temperature (t) from Temperature (T) at reference sea pressure 0")
    public void ptFromTAtZero(double expected, double sa, double t, double p, double ca) {
        double results = gsw.pt0FromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromTArguments")
    @DisplayName("Potential Temperature (pt) from Temperature (t)")
    public void ptFromT(double expected, double sa, double t, double p, double ca) {
        double results = gsw.ptFromT(sa, t, p, 0.0);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromEnthalpyArguments")
    @DisplayName("Conservative Temperature (t) from specific enthalpy (h)")
    public void ctFromEnthalpy(double expected, double sa, double h, double p, double ca) {
        double results = gsw.ctFromEnthalpy(sa, h, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, h, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromEntropyArguments")
    @DisplayName("Conservative Temperature (ct) from specific entropy")
    public void ctFromEntropy(double expected, double sa, double entropy, double ca) {
        double results = gsw.ctFromEntropy(sa, entropy);
        assertFromCalculatedAbsolute(expected, results, ca, sa, entropy);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#saFromRhoArguments")
    @DisplayName("Absolute Salinity (SA) from Density (rho)")
    public void saFromRho(double expected, double rho, double ct, double p, double ca) {
        double result = gsw.saFromRho(rho, ct, p);
        assertFromCalculatedAbsolute(expected, result, ca, rho, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSaArguments")
    @DisplayName("Practical Salinity (SP) from Absolute Salinity (SA)")
    public void spFromSa(double expected, double sa, double p, double lng, double lat, double ca) {
        double results = gsw.spFromSa(sa, p, lng, lat);
        IO.println("%s, %s, %s, %s, %s, %s".formatted(expected, sa, p, lng, lat, ca));
        assertFromCalculatedAbsolute(expected, results, ca, sa, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSrArguments")
    @DisplayName("Practical Salinity (SP) from Reference Salinity (SR)")
    public void spFromSr(double expected, double sr, double ca) {
        double results = gsw.spFromSr(sr);
        assertFromCalculatedAbsolute(expected, results, ca, sr);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#srFromSpArguments")
    @DisplayName("Reference salinity (SR) from Practical Salinity (SA)")
    public void srFromSP(double expected, double sp, double ca) {
        double results = gsw.srFromSP(sp);
        assertFromCalculatedAbsolute(expected, results, ca, sp);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sstarFromSpArguments")
    @DisplayName("Performed salinity (PS) from Practical Salinity (SA)")
    public void sstarFromSp(double expected, double sp, double p, double lng, double lat, double ca) {
        double results = gsw.sstarFromSp(sp, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sp, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#adiabaticLapseRateFromCtArguments")
    @DisplayName("Adiabatic lapse rate from conservative temperature (CT)")
    public void adiabaticLapseRateFromCt(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.adiabaticLapseRateFromCt(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#deltaSAFromSPArguments")
    @DisplayName("Absolute Salinity Anomaly From Practical Salinity")
    public void deltaSaFromSpTest(double expected, double sp, double p, double lng, double lat, double ca) {
        double results = gsw.deltaSaFromSp(sp, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sp, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#entropyFromPtArguments")
    @DisplayName("Specific Entropy From Potential Temperature")
    public void entropyFromPt(double expected, double sa, double pt, double ca) {
        double results = gsw.entropyFromPt(sa, pt);
        assertFromCalculatedAbsolute(expected, results, ca, sa, pt);

    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#entropyFromTArguments")
    @DisplayName("Specific Entropy From Temperature")
    public void entropyFromT(double expected, double sa, double t, double p, double ca) {
        double results = gsw.entropyFromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromEntropyArguments")
    @DisplayName("Potential Temperature From Specific Entropy")
    public void ptFromEntropy(double expected, double sa, double entropy, double ca) {
        double results = gsw.ptFromEntropy(sa, entropy);
        assertFromCalculatedAbsolute(expected, results, ca, sa, entropy);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#alphaArguments")
    @DisplayName("Thermal Expansion Coefficient with respect to Conservative Temperature")
    public void alpha(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.alpha(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#betaArguments")
    @DisplayName("Saline contraction coefficient at constant Conservative Temperature")
    public void beta(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.beta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckSpecVolArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (specvol check)")
    public void specvolAlphaBetaCheckSpecVol(double expected, double sa, double ct, double p, double ca) {
        double[] results = gsw.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results[0], ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckAlphaArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (alpha check)")
    public void specvolAlphaBetaCheckAlpaha(double expected, double sa, double ct, double p, double ca) {
        double[] results = gsw.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results[1], ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckBetaArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (beta check)")
    public void specvolAlphaBetaCheckBeta(double expected, double sa, double ct, double p, double ca) {
        double[] results = gsw.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results[2], ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAnomStandardArguments")
    @DisplayName("Specific volume anomaly (75-term equation)")
    public void specvolAnomStandard(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.specvolAnomStandard(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#rhoArguments")
    @DisplayName("In-situ density (75-term equation)")
    public void rho(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.rho(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma0Arguments")
    @DisplayName("Potential density anomaly, being potential density minus 1000 kg/m^3 (75-term equation)")
    public void sigma0(double expected, double sa, double ct, double ca) {
        double results = gsw.sigma0(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma1Arguments")
    @DisplayName("Potential density anomaly, being potential density minus 1000 kg/m^3 (75-term equation)")
    public void sigma1( double expected, double sa, double ct, double ca) {
        double results = gsw.sigma1(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma2Arguments")
    @DisplayName("""
            Potential density anomaly with reference pressure of 2000 dbar, \
            this being this particular potential density minus 1000 kg/m^3 (75-term equation)
            """)
    public void sigma2(double expected, double sa, double ct, double ca) {
        double results = gsw.sigma2(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma3Arguments")
    @DisplayName("""
            Potential density anomaly with reference pressure of 3000 dbar, \
            this being this particular potential density minus 1000 kg/m^3 (75-term equation)
            """)
    public void sigma3(double expected, double sa, double ct, double ca) {
        double results = gsw.sigma3(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma4Arguments")
    @DisplayName("""
            Potential density anomaly with reference pressure \
            of 4000 dbar, this being this particular potential \
            density minus 1000 kg/m^3 (75-term equation))
            """)
    public void sigma4(double expected, double sa, double ct, double ca) {
        double results = gsw.sigma4(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#cabbelingArguments")
    @DisplayName("cabbeling coefficient (75-term equation)")
    public void cabbeling(double expected, double sa, double ct, double p, double ca) {
        double results = gsw.cabbeling(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @Test
    @DisplayName("Gravitational acceleration")
    public void grav() {
        assertEquals(9.7822071333881464, gsw.grav(11, 0), 5.3290705182007514e-14);
    }

    @Test
    @DisplayName("Frazil properties from bulk potential enthalpy (polynomial)")
    public void frazilPropertiesPotentialPoly() {
        double[] result = gsw.frazilPropertiesPotentialPoly(27.614593517891905, -5979.8164238793161, 0);
        assertEquals(27.619462009144009, result[0], 3.6578029494194197e-10);
        assertEquals(-1.4834027127772813, result[1], 3.3237412822018086e-11);
        assertEquals(0.00017627031440708166, result[2], 7.1663030869716093e-12);
    }

    @Test
    @DisplayName("Linear interpolation of SA and CT")
    public void linearInterpSaCt() {
        double[][] result = gsw.linearInterpSaCt(
                new double[]{30, 35},
                new double[]{20, 2},
                new double[]{0, 1000},
                new double[]{0, 500, 1000, -10, 2000});
        assertEquals(30, result[0][0], 1e-12);
        assertEquals(20, result[1][0], 1e-12);
        assertEquals(32.5, result[0][1], 1e-12);
        assertEquals(11, result[1][1], 1e-12);
        assertEquals(35, result[0][2], 1e-12);
        assertEquals(2, result[1][2], 1e-12);
        assertEquals(30, result[0][3], 1e-12);
        assertEquals(20, result[1][3], 1e-12);
        assertEquals(35, result[0][4], 1e-12);
        assertEquals(2, result[1][4], 1e-12);
        assertThrows(IllegalArgumentException.class, () -> gsw.linearInterpSaCt(
                new double[]{30}, new double[]{20, 2}, new double[]{0, 1000}, new double[]{500}));
    }

    @Test
    @DisplayName("Reiniger and Ross (1968) interpolation of SA and CT")
    public void rr68InterpSaCt() {
        double[] sa = {30, 31, 32, 33};
        double[] ct = {15, 14, 12, 8};
        double[] p = {0, 10, 20, 30};
        double[][] result = gsw.rr68InterpSaCt(sa, ct, p, new double[]{0, 10, 15, 30});
        assertEquals(30, result[0][0], 1e-12);
        assertEquals(15, result[1][0], 1e-12);
        assertEquals(31, result[0][1], 1e-12);
        assertEquals(14, result[1][1], 1e-12);
        assertEquals(33, result[0][3], 1e-12);
        assertEquals(8, result[1][3], 1e-12);
        assertTrue(result[0][2] > 31 && result[0][2] < 32);
        assertTrue(result[1][2] < 14 && result[1][2] > 12);

        double[][] invalid = gsw.rr68InterpSaCt(
                new double[]{30, 31, 32},
                new double[]{15, 14, 12},
                new double[]{0, 10, 20},
                new double[]{5, 15});
        assertEquals(GSW.GSW_INVALID_VALUE, invalid[0][0]);
        assertEquals(GSW.GSW_INVALID_VALUE, invalid[0][1]);
        assertEquals(GSW.GSW_INVALID_VALUE, invalid[1][0]);
        assertEquals(GSW.GSW_INVALID_VALUE, invalid[1][1]);
    }

}
