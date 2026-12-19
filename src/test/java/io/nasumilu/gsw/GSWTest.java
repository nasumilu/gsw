package io.nasumilu.gsw;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GSWTest {

    public static void assertFromCalculatedAbsolute(double expected, double results, double ca, double... inputs) {
        if (Double.isNaN(expected)) {
            boolean allInputsNaN = inputs.length > 0 && Arrays.stream(inputs).allMatch(Double::isNaN);
            if (allInputsNaN) {
                assertTrue(Double.isNaN(results), () -> "Expected NaN for NaN inputs: " + Arrays.toString(inputs));
                return;
            }
            Assumptions.abort("No GSW reference value in NetCDF for inputs=" + Arrays.toString(inputs));
        }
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
        double ss = Density.soundSpeed(sa, ct, p);
        assertFromCalculatedAbsolute(expected, ss, ca, sa, ct, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromTArguments")
    @DisplayName("Conservative Temperature (CT) from in-situ temperature (t)")
    public void ctFromTTest(double expected, double sa, double t, double p, double ca) {
        double sp = Temperature.ctFromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, sp, ca, sa, t, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromCArguments")
    @DisplayName("Practical Salinity (SP) from conductivity (C)")
    public void spFromCTest(double expected, double c, double t, double p, double ca) {
        double sp = Salinity.spFromC(c, t, p);
        assertFromCalculatedAbsolute(expected, sp, ca, c, t, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#cFromSpArguments")
    @DisplayName("Conductivity (C) from Practical Salinity (SP)")
    public void cFromSp(double expected, double sp, double t, double p, double ca) {
        double results = Salinity.cFromSp(sp, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, sp, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSkArguments")
    @DisplayName("Practical Salinity (SP) from Knudsen Salinity (SK)")
    public void spFromSk(double expected, double sk) {
        double sp = Salinity.spFromSk(sk);
        assertEquals(expected, sp, 0.0001);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#pFromZArguments")
    @DisplayName("Pressure (dbar) from Height (m)")
    public void pFromZTest(double expected, double z, double lat, double ca) {
        double results = Pressure.pFromZ(z, lat);
        assertFromCalculatedAbsolute(expected, results, ca, z, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#zFromPArguments")
    @DisplayName("Height (m) from Pressure (dbar)")
    public void zFromPTest(double expected, double p, double lat, double ca) {
        double results = Pressure.zFromP(p, lat);
        assertFromCalculatedAbsolute(expected, results, ca, p, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sstarFromSaArguments")
    @DisplayName("Absolute Salinity (SA) from Preformed Salinity (Sstar)")
    public void sstarFromSaTest(double expected, double sa, double p, double lng, double lat, double ca) {
        double results = Salinity.sstarFromSa(sa, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sa, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSalinometerArguments")
    @DisplayName("Practical Salinity (SP) from salinometer (Rt)")
    public void spFromSalinometer(double expected, double rt, double t, double ca) {
        double results = Salinity.spFromSalinometer(rt, t);
        assertFromCalculatedAbsolute(expected, results, ca, rt, t);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#saFromSstarArguments")
    @DisplayName("Absolute Salinity (SA) from Preformed Salinity (Sstar)")
    public void saFromSstar(double expected, double sstar, double p, double lng, double lat, double ca) {
        double results = Salinity.saFromSstar(sstar, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sstar, p);

    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSstarArguments")
    @DisplayName("Practical Salinity (SP) from Preformed Salinity (Sstar)")
    public void spFromSstar(double expected, double sstar, double p, double lng, double lat, double ca) {
        double results = Salinity.spFromSstar(sstar, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sstar, p, lat, lng);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromCtArguments")
    @DisplayName("Potential temperature (pt) from Conservative Temperature (CT)")
    public void ptFromCt(double expected, double sa, double ct, double ca) {
        double pt = Temperature.ptFromCt(sa, ct);
        assertFromCalculatedAbsolute(expected, pt, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#tFromCtArguments")
    @DisplayName("Temperature (t) from Conservative Temperature (CT)")
    public void tFromCt(double expected, double sa, double ct, double p, double ca) {
        double results = Temperature.tFromCt(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromPtArguments")
    @DisplayName("Conservative Temperature (CT) from Potential Temperature (pt)")
    public void ctFromPt(double expected, double sa, double pt, double ca) {
        double results = Temperature.ctFromPt(sa, pt);
        assertFromCalculatedAbsolute(expected, results, ca, sa, pt);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#pt0FromTArguments")
    @DisplayName("Potential Temperature (t) from Temperature (T) at reference sea pressure 0")
    public void ptFromTAtZero(double expected, double sa, double t, double p, double ca) {
        double results = Temperature.pt0FromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromTArguments")
    @DisplayName("Potential Temperature (pt) from Temperature (t)")
    public void ptFromT(double expected, double sa, double t, double p, double ca) {
        double results = Temperature.ptFromT(sa, t, p, 0.0);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromEnthalpyArguments")
    @DisplayName("Conservative Temperature (t) from specific enthalpy (h)")
    public void ctFromEnthalpy(double expected, double sa, double h, double p, double ca) {
        double results = Temperature.ctFromEnthalpy(sa, h, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, h, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ctFromEntropyArguments")
    @DisplayName("Conservative Temperature (ct) from specific entropy")
    public void ctFromEntropy(double expected, double sa, double entropy, double ca) {
        double results = Temperature.ctFromEntropy(sa, entropy);
        assertFromCalculatedAbsolute(expected, results, ca, sa, entropy);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#saFromRhoArguments")
    @DisplayName("Absolute Salinity (SA) from Density (rho)")
    public void saFromRho(double expected, double rho, double ct, double p, double ca) {
        double result = Salinity.saFromRho(rho, ct, p);
        assertFromCalculatedAbsolute(expected, result, ca, rho, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSaArguments")
    @DisplayName("Practical Salinity (SP) from Absolute Salinity (SA)")
    public void spFromSa(double expected, double sa, double p, double lng, double lat, double ca) {
        double results = Salinity.spFromSa(sa, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sa, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#spFromSrArguments")
    @DisplayName("Practical Salinity (SP) from Reference Salinity (SR)")
    public void spFromSr(double expected, double sr, double ca) {
        double results = Salinity.spFromSr(sr);
        assertFromCalculatedAbsolute(expected, results, ca, sr);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#srFromSpArguments")
    @DisplayName("Reference salinity (SR) from Practical Salinity (SA)")
    public void srFromSP(double expected, double sp, double ca) {
        double results = Salinity.srFromSP(sp);
        assertFromCalculatedAbsolute(expected, results, ca, sp);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sstarFromSpArguments")
    @DisplayName("Performed salinity (PS) from Practical Salinity (SA)")
    public void sstarFromSp(double expected, double sp, double p, double lng, double lat, double ca) {
        double results = Salinity.sstarFromSp(sp, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sp, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#adiabaticLapseRateFromCtArguments")
    @DisplayName("Adiabatic lapse rate from conservative temperature (CT)")
    public void adiabaticLapseRateFromCt(double expected, double sa, double ct, double p, double ca) {
        double results = Density.adiabaticLapseRateFromCt(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#deltaSAFromSPArguments")
    @DisplayName("Absolute Salinity Anomaly From Practical Salinity")
    public void deltaSaFromSpTest(double expected, double sp, double p, double lng, double lat, double ca) {
        double results = Salinity.deltaSaFromSp(sp, p, lng, lat);
        assertFromCalculatedAbsolute(expected, results, ca, sp, p, lng, lat);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#entropyFromPtArguments")
    @DisplayName("Specific Entropy From Potential Temperature")
    public void entropyFromPt(double expected, double sa, double pt, double ca) {
        double results = Temperature.entropyFromPt(sa, pt);
        assertFromCalculatedAbsolute(expected, results, ca, sa, pt);

    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#entropyFromTArguments")
    @DisplayName("Specific Entropy From Temperature")
    public void entropyFromT(double expected, double sa, double t, double p, double ca) {
        double results = Temperature.entropyFromT(sa, t, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, t, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#ptFromEntropyArguments")
    @DisplayName("Potential Temperature From Specific Entropy")
    public void ptFromEntropy(double expected, double sa, double entropy, double ca) {
        double results = Temperature.ptFromEntropy(sa, entropy);
        assertFromCalculatedAbsolute(expected, results, ca, sa, entropy);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#alphaArguments")
    @DisplayName("Thermal Expansion Coefficient with respect to Conservative Temperature")
    public void alpha(double expected, double sa, double ct, double p, double ca) {
        double results = Density.alpha(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#betaArguments")
    @DisplayName("Saline contraction coefficient at constant Conservative Temperature")
    public void beta(double expected, double sa, double ct, double p, double ca) {
        double results = Density.beta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }


    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckSpecVolArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (specvol check)")
    public void specvolAlphaBetaCheckSpecVol(double expected, double sa, double ct, double p, double ca) {
        Density.SpecVolAlphaBeta results = Density.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results.specvol(), ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckAlphaArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (alpha check)")
    public void specvolAlphaBetaCheckAlpaha(double expected, double sa, double ct, double p, double ca) {
        Density.SpecVolAlphaBeta results = Density.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results.alpha(), ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAlphaBetaCheckBetaArguments")
    @DisplayName("Specific volume, thermal expansion & saline contraction coefficient (beta check)")
    public void specvolAlphaBetaCheckBeta(double expected, double sa, double ct, double p, double ca) {
        Density.SpecVolAlphaBeta results = Density.specvolAlphaBeta(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results.beta(), ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#specvolAnomStandardArguments")
    @DisplayName("Specific volume anomaly (75-term equation)")
    public void specvolAnomStandard(double expected, double sa, double ct, double p, double ca) {
        double results = Density.specvolAnomStandard(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#rhoArguments")
    @DisplayName("In-situ density (75-term equation)")
    public void rho(double expected, double sa, double ct, double p, double ca) {
        double results = Density.rho(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma0Arguments")
    @DisplayName("Potential density anomaly, being potential density minus 1000 kg/m^3 (75-term equation)")
    public void sigma0(double expected, double sa, double ct, double ca) {
        double results = Density.sigma0(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma1Arguments")
    @DisplayName("Potential density anomaly, being potential density minus 1000 kg/m^3 (75-term equation)")
    public void sigma1( double expected, double sa, double ct, double ca) {
        double results = Density.sigma1(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma2Arguments")
    @DisplayName("""
            Potential density anomaly with reference pressure of 2000 dbar, \
            this being this particular potential density minus 1000 kg/m^3 (75-term equation)
            """)
    public void sigma2(double expected, double sa, double ct, double ca) {
        double results = Density.sigma2(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#sigma3Arguments")
    @DisplayName("""
            Potential density anomaly with reference pressure of 3000 dbar, \
            this being this particular potential density minus 1000 kg/m^3 (75-term equation)
            """)
    public void sigma3(double expected, double sa, double ct, double ca) {
        double results = Density.sigma3(sa, ct);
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
        double results = Density.sigma4(sa, ct);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct);
    }

    @ParameterizedTest
    @MethodSource("io.nasumilu.gsw.GSWTestData#cabbelingArguments")
    @DisplayName("cabbeling coefficient (75-term equation)")
    public void cabbeling(double expected, double sa, double ct, double p, double ca) {
        double results = Density.cabbeling(sa, ct, p);
        assertFromCalculatedAbsolute(expected, results, ca, sa, ct, p);
    }

    @Test
    @DisplayName("Gravitational acceleration")
    public void grav() {
        assertEquals(9.7822071333881464, Pressure.grav(11, 0), 5.3290705182007514e-14);
    }


}
