package io.nasumilu.gsw;

import org.junit.jupiter.params.provider.Arguments;
import ucar.nc2.NetcdfFile;
import ucar.nc2.NetcdfFiles;

import java.io.IOException;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Stream;

public class GSWTestData {

    private static final Logger LOG = Logger.getLogger(GSWTestData.class.getName());

    /// Test data for [Temperature#ptFromCt(double, double)]
    public static Stream<Arguments> ptFromCtArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("pt_from_CT")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));

    }

    /// Test data for [Salinity#spFromC(double, double, double)]
    public static Stream<Arguments> spFromCArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_from_C")
                .withInputs("C_from_SP", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    /// Test data for [Density#soundSpeed(double, double, double)]
    public static Stream<Arguments> soundSpeedArguments() {

        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sound_speed")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    /// Test data for [Temperature#ctFromT(double, double, double)]
    public static Stream<Arguments> ctFromTArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("CT_from_t")
                .withInputs("SA_chck_cast", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    /// Test data for [Salinity#deltaSaFromSp(double, double, double, double)]
    public static Stream<Arguments> deltaSAFromSPArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("deltaSA_from_SP")
                .withInputs("SP_chck_cast", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    /// Test data for [Salinity#cFromSp(double, double, double)]
    public static Stream<Arguments> cFromSpArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("C_from_SP")
                .withInputs("SP_chck_cast", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    /// Test data for [Salinity#spFromSk(double)]
    public static Stream<Arguments> spFromSkArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_from_SK")
                .withInputs("SK_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> pFromZArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("p_from_z")
                .withInputs("z_from_p")
                .withLatitude()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> zFromPArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("z_from_p")
                .withInputs("p_chck_cast")
                .withLatitude()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sstarFromSaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("Sstar_from_SA")
                .withInputs("SA_chck_cast", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> spFromSalinometerArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_salinometer")
                .withInputs("Rt_chck_cast", "t_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> saFromSstarArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SA_from_Sstar")
                .withInputs("Sstar_from_SA", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> spFromSstarArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_from_Sstar")
                .withInputs("Sstar_from_SP", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> tFromCtArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("t_from_CT")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> ctFromPtArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("CT_from_pt")
                .withInputs("SA_chck_cast", "pt_from_CT")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> pt0FromTArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("pt0_from_t")
                .withInputs("SA_chck_cast", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> ptFromTArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("pt_from_t")
                .withInputs("SA_chck_cast", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> ctFromEnthalpyArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("CT_from_enthalpy")
                .withInputs("SA_chck_cast", "enthalpy", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> ctFromEntropyArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("CT_from_entropy")
                .withInputs("SA_chck_cast", "entropy_from_CT")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> saFromRhoArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SA_from_rho")
                .withInputs("rho", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> spFromSaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_from_SA")
                .withInputs("SA_chck_cast", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> spFromSrArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SP_from_SR")
                .withInputs("SR_from_SP")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> srFromSpArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("SR_from_SP")
                .withInputs("SP_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sstarFromSpArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("Sstar_from_SP")
                .withInputs("SP_from_Sstar", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> entropyFromPtArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("entropy_from_pt")
                .withInputs("SA_chck_cast", "pt_from_entropy")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> entropyFromTArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("entropy_from_t")
                .withInputs("SA_chck_cast", "t_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> adiabaticLapseRateFromCtArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("adiabatic_lapse_rate_from_CT")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .withLongitudeAndLatitudes()
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> ptFromEntropyArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("pt_from_entropy")
                .withInputs("SA_chck_cast", "entropy_from_pt")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> alphaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("alpha")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> betaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("beta")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> specvolAlphaBetaCheckSpecVolArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("specvol")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> specvolAlphaBetaCheckAlphaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("alpha")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> specvolAlphaBetaCheckBetaArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("beta")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> specvolAnomStandardArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("specvol_anom_standard")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> rhoArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("rho")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sigma0Arguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sigma0")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sigma1Arguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sigma1")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sigma2Arguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sigma2")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> sigma3Arguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sigma3")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }
    public static Stream<Arguments> sigma4Arguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("sigma4")
                .withInputs("SA_chck_cast", "CT_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }

    public static Stream<Arguments> cabbelingArguments() {
        var data = open();
        return new GSWTestDataSpliterator.Builder(data)
                .withExpected("cabbeling")
                .withInputs("SA_chck_cast", "CT_chck_cast", "p_chck_cast")
                .build()
                .onClose(() -> closer(data));
    }


    private static NetcdfFile open() {
        var path = Objects.requireNonNull(GSWTestData.class.getClassLoader().getResource("gsw_data_v3_0.nc")).toExternalForm();
        try {
            LOG.info(() -> "Opening file: %s".formatted(path));
            return NetcdfFiles.open(path);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    private static void closer(NetcdfFile data) {
        try {
            LOG.info(() -> "Closing file: %s".formatted(data.getLocation()));
            data.close();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

}
