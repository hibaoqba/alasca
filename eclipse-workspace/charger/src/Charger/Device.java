package Charger;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.alasca.physical_data.SignalData;

public class Device {

    protected SignalData<Double> chargeLevel;
    protected Measure<Double> maxChargingPower;

    public Device(Double initialChargeLevel) {
        this.chargeLevel =
            new SignalData<>(new Measure<>(50.0, MeasurementUnit.RAW));
        this.maxChargingPower =
            new Measure<>(45.0, MeasurementUnit.WATTS);
    }

    public boolean shouldCharge() {
        return chargeLevel.getMeasure().getData() < 100.0;
    }

    public Measure<Double> decideRequestedPower() {
        double level = chargeLevel.getMeasure().getData();

        if (level < 20.0)
            return maxChargingPower;
        if (level < 80.0)
            return new Measure<>(30.0, MeasurementUnit.WATTS);
        return new Measure<>(10.0, MeasurementUnit.WATTS);
    }
}
