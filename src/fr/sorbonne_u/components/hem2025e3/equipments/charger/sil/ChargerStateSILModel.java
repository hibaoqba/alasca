package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import fr.sorbonne_u.components.cyphy.plugins.devs.AtomicSimulatorPlugin;
import charger_mil_events.AbstractChargerEvent;
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.AtomicModel;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;


@ModelExternalEvents(
	imported = {PluginCharger.class, PlugoutCharger.class,
				StartCharging.class, StopCharging.class},
	exported = {PluginCharger.class, PlugoutCharger.class,
				StartCharging.class, StopCharging.class}
)
// -----------------------------------------------------------------------------
public class ChargerStateSILModel
extends AtomicModel
{
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	private static final long serialVersionUID = 1L;
	public static final String URI = ChargerStateSILModel.class.getSimpleName();

	/** when true, leaves a trace of the execution of the model. */
	public static boolean VERBOSE = true;
	/** last received event to be re-exported. */
	protected AbstractChargerEvent lastReceived;

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	public ChargerStateSILModel(
		String uri,
		TimeUnit simulatedTimeUnit,
		AtomicSimulatorI simulationEngine
	) throws Exception
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		if (VERBOSE) {
			this.getSimulationEngine().setLogger(new StandardLogger());
		}
	}

	// -------------------------------------------------------------------------
	// DEVS simulation protocol
	// -------------------------------------------------------------------------

	@Override
	public void initialiseState(Time initialTime)
	{
		super.initialiseState(initialTime);
		this.lastReceived = null;

		if (VERBOSE) {
			this.logMessage("ChargerStateSILModel simulation begins.");
		}
	}

	@Override
	public Duration timeAdvance()
	{
		if (this.lastReceived != null) {
			// Trigger an immediate internal transition to output the event
			return Duration.zero(this.getSimulatedTimeUnit());
		} else {
			// Wait for the next external event from the software component
			return Duration.INFINITY;
		}
	}

	@Override
	public void userDefinedExternalTransition(Duration elapsedTime)
	{
		super.userDefinedExternalTransition(elapsedTime);

		ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
		assert currentEvents != null && currentEvents.size() == 1 :
				new NeoSim4JavaException("Exactly one event expected.");

		// Store the received event to re-export it via output()
		this.lastReceived = (AbstractChargerEvent) currentEvents.get(0);

		if (VERBOSE) {
			this.logMessage(this.uri + " receives " + this.lastReceived);
		}
	}

	@Override
	public ArrayList<EventI> output()
	{
		assert this.lastReceived != null : new NeoSim4JavaException("lastReceived != null");

		ArrayList<EventI> ret = new ArrayList<EventI>();
		ret.add(this.lastReceived);
		this.lastReceived = null;
		return ret;
	}

	@Override
	public void endSimulation(Time endTime)
	{
		if (VERBOSE) {
			this.logMessage("ChargerStateSILModel simulation ends.");
		}
		super.endSimulation(endTime);
	}

	// -------------------------------------------------------------------------
	// Optional DEVS simulation protocol: simulation run parameters
	// -------------------------------------------------------------------------

	@Override
	public void setSimulationRunParameters(
		Map<String, Object> simParams
	) throws MissingRunParameterException
	{
		super.setSimulationRunParameters(simParams);

		if (simParams.containsKey(AtomicSimulatorPlugin.OWNER_RUNTIME_PARAMETER_NAME)) {
			this.getSimulationEngine().setLogger(
						AtomicSimulatorPlugin.createComponentLogger(simParams));
		}
	}
}