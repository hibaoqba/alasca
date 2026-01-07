package ac_mil;

import java.util.concurrent.TimeUnit;

import ac.AC;
import ac.ACExternalControlI;
import ac.ACTemperatureI;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2025e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2025e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

// -----------------------------------------------------------------------------
/**
 * L'interface <code>ACSimulationConfigurationI</code> définit les constantes
 * et les paramètres de configuration communs pour le simulateur de l'AC.
 * Calqué sur le modèle de J. Malenfant pour le Heater.
 */
public interface ACSimulationConfigurationI
{
	// -------------------------------------------------------------------------
	// Constantes
	// -------------------------------------------------------------------------

	/** Unité de temps utilisée dans le simulateur AC (Heures). */
	public static final TimeUnit	TIME_UNIT = TimeUnit.HOURS;

	// -------------------------------------------------------------------------
	// Invariants statiques
	// -------------------------------------------------------------------------

	/**
	 * Retourne vrai si les invariants statiques sont observés.
	 */
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		
		// Vérification des invariants des interfaces de base
		
		
		// Vérification de la cohérence des unités électriques (Ampères/Volts)
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.AMPERES.equals(
									ElectricMeterImplementationI.POWER_UNIT),
				ACSimulationConfigurationI.class,
				"MeasurementUnit.AMPERES.equals(ElectricMeterImplementationI.POWER_UNIT)");
		
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.VOLTS.equals(
									ElectricMeterImplementationI.TENSION_UNIT),
				ACSimulationConfigurationI.class,
				"MeasurementUnit.VOLTS.equals(ElectricMeterImplementationI.TENSION_UNIT)");

		// Vérification de la tension standard (220V)
		ret &= AssertionChecking.checkStaticInvariant(
				(new Measure<Double>(220.0,
									 ElectricMeterImplementationI.TENSION_UNIT)).
						equals(ElectricMeter.TENSION),
				ACSimulationConfigurationI.class,
				"Tension du compteur doit être 220V");

		// Vérification des unités thermiques (Celsius) et de puissance (Watts)
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.CELSIUS.equals(
										ACTemperatureI.TEMPERATURE_UNIT),
				ACSimulationConfigurationI.class,
				"L'unité de température doit être CELSIUS");

		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.WATTS.equals(ACExternalControlI.POWER_UNIT),
				ACSimulationConfigurationI.class,
				"L'unité de puissance doit être WATTS");

		

		ret &= AssertionChecking.checkStaticInvariant(
				TIME_UNIT != null,
				ACSimulationConfigurationI.class,
				"TIME_UNIT != null");
				
		return ret;
	}
}