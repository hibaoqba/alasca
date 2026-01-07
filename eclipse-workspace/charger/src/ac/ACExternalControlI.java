package ac;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.alasca.physical_data.SignalData;

public interface ACExternalControlI extends ACTemperatureI {
	
	public static final MeasurementUnit	POWER_UNIT = MeasurementUnit.WATTS;
	/** measurement unit for tension used in this appliance.				*/
	public static final MeasurementUnit	TENSION_UNIT = MeasurementUnit.VOLTS;

    public Measure<Double> getMaxPowerLevel() throws Exception;
    public void setCurrentPowerLevel(Measure<Double> powerLevel) throws Exception;
    public SignalData<Double> getCurrentPowerLevel() throws Exception;
}