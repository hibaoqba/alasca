package ac_mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.Pair;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;
import ac_mil.ACSimulationConfigurationI;
/**
 * The class <code>ExternalTemperatureModel</code> defines a simulation model
 * for the environment, namely the external temperature of the house.
 */
@ModelExportedVariable(name = "externalTemperature", type = Double.class)
public class ExternalTemperatureModel extends AtomicHIOA {
	private static final long serialVersionUID = 1L;
	public static final String URI = ExternalTemperatureModel.class.getSimpleName();

	public static boolean VERBOSE = true;
	public static boolean DEBUG = false;

	// Cycle parameters (Summer cycle for AC testing)
	protected static double MIN_EXTERNAL_TEMPERATURE = 20.0;
	protected static double MAX_EXTERNAL_TEMPERATURE = 35.0;
	protected static double PERIOD = 24.0;
	protected static double STEP = 60.0/3600.0;

	protected final Duration evaluationStep;
	protected double cycleTime;

	@ExportedVariable(type = Double.class)
	protected final Value<Double> externalTemperature = new Value<Double>(this);

	public ExternalTemperatureModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine) throws Exception {
		super(uri, simulatedTimeUnit, simulationEngine);
		this.evaluationStep = new Duration(STEP, this.getSimulatedTimeUnit());
		this.getSimulationEngine().setLogger(new StandardLogger());
	}

	@Override
	public void initialiseState(Time initialTime) {
		super.initialiseState(initialTime);
		this.cycleTime = 0.0;
	}

	@Override
	public Pair<Integer, Integer> fixpointInitialiseVariables() {
	    if (!this.externalTemperature.isInitialised()) {
	        this.externalTemperature.initialise(MIN_EXTERNAL_TEMPERATURE);
	        return new Pair<>(1, 0); // 1 variable initialisée, 0 en attente
	    }
	    return new Pair<>(0, 0);
	}
	@Override
	public boolean useFixpointInitialiseVariables() { return true; }

	
	@Override
	public ArrayList<EventI> output() { return null; }

	@Override
	public Duration timeAdvance() { return this.evaluationStep; }

	@Override
	public void userDefinedInternalTransition(Duration elapsedTime) {
		super.userDefinedInternalTransition(elapsedTime);

		this.cycleTime += elapsedTime.getSimulatedDuration();
		if (this.cycleTime > PERIOD) {
			this.cycleTime -= PERIOD;
		}
		
		// Cosine variation to simulate day/night temperature swings
		double c = Math.cos((1.0 + this.cycleTime/(PERIOD/2.0))*Math.PI);
		double newTemp = MIN_EXTERNAL_TEMPERATURE + 
						 (MAX_EXTERNAL_TEMPERATURE - MIN_EXTERNAL_TEMPERATURE)*((1.0 + c)/2.0);
		
		this.externalTemperature.setNewValue(newTemp, this.getCurrentStateTime());

		if (VERBOSE) {
			this.logMessage("Current external temperature: " + newTemp + " at " + this.getCurrentStateTime());
		}
	}

	@Override
	public SimulationReportI getFinalReport() { return null; }
}