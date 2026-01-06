package Charger;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.SignalData;

public interface ChargerControlI {
    boolean isCharging() throws Exception;
    void startCharging(Measure <Double> requestedPower ) throws Exception;
    void stopCharging() throws Exception;
    Measure<Double> getMaxChargingPower() throws Exception;
    Measure<Double> getCurrentPower() throws Exception;
}