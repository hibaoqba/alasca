package ac;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.alasca.physical_data.SignalData;

public interface ACTemperatureI {
	public static final MeasurementUnit	TEMPERATURE_UNIT =
			MeasurementUnit.CELSIUS;

/** minimal target temperature for the heater in celsius.				*/
public static final Measure<Double>	MIN_TARGET_TEMPERATURE =
		new Measure<>(
				-50.0,
				TEMPERATURE_UNIT);
/** maximal target temperature for the heater in celsius.				*/
public static final Measure<Double>	MAX_TARGET_TEMPERATURE =
		new Measure<>(
				50.0,
				TEMPERATURE_UNIT);

    public Measure<Double> getTargetTemperature() throws Exception;
    public SignalData<Double> getCurrentTemperature() throws Exception;
}