package ac_mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import fr.sorbonne_u.components.hem2025e2.GlobalReportI;
import fr.sorbonne_u.components.hem2025e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.Pair;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;
import ac.AC;
import ac.AC.ACState;
import ac_mil_events.Cool;
import ac_mil_events.DoNotCool;
import ac_mil_events.SetPowerAC;
import ac_mil_events.SwitchOffAC;
import ac_mil_events.SwitchOnAC;


@ModelExternalEvents(imported = {SwitchOnAC.class,
								 SwitchOffAC.class,
								 SetPowerAC.class,
								 Cool.class,
								 DoNotCool.class})
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
@ModelExportedVariable(name = "currentCoolingPower", type = Double.class)
public class ACElectricityModel extends AtomicHIOA implements ACOperationI {

	private static final long serialVersionUID = 1L;
	public static final String URI = ACElectricityModel.class.getSimpleName();
	public static boolean VERBOSE = true;

	protected ACState currentState = ACState.OFF;
	protected boolean consumptionHasChanged = false;
	protected double totalConsumption;

	@ExportedVariable(type = Double.class)
	protected final Value<Double> currentCoolingPower = new Value<Double>(this);

	@ExportedVariable(type = Double.class)
	protected final Value<Double> currentIntensity = new Value<Double>(this);

	public ACElectricityModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine) throws Exception {
		super(uri, simulatedTimeUnit, simulationEngine);
		this.getSimulationEngine().setLogger(new StandardLogger());
	}

	@Override
	public void setState(ACState s) {
		ACState old = this.currentState;
		this.currentState = s;
		if (old != s) { this.consumptionHasChanged = true; }
	}

	@Override
	public ACState getState() { return this.currentState; }

	public void setCurrentCoolingPower(double newPower, Time t) {
		double oldPower = this.currentCoolingPower.getValue();
		this.currentCoolingPower.setNewValue(newPower, t);
		if (newPower != oldPower) { this.consumptionHasChanged = true; }
	}

	@Override
	public void initialiseState(Time initialTime) {
		super.initialiseState(initialTime);
		this.currentState = ACState.OFF;
		this.consumptionHasChanged = false;
		this.totalConsumption = 0.0;
	}

	

	@Override
	public Pair<Integer, Integer> fixpointInitialiseVariables()
	{
	    int justInitialised = 0;
	    int notInitialisedYet = 0;

	    // On doit initialiser les DEUX variables exportées
	    if (!this.currentIntensity.isInitialised()) {
	        this.currentIntensity.initialise(0.0);
	        justInitialised++;
	    }
	    if (!this.currentCoolingPower.isInitialised()) {
	        // IMPORTANT : initialise avec la puissance max par défaut
	        this.currentCoolingPower.initialise(AC.MAX_POWER_LEVEL.getData());
	        justInitialised++;
	    }

	    return new Pair<>(justInitialised, notInitialisedYet);
	}

	@Override
	public Duration timeAdvance() {
		if (this.consumptionHasChanged) {
			this.consumptionHasChanged = false;
			return Duration.zero(this.getSimulatedTimeUnit());
		}
		return Duration.INFINITY;
	}

	@Override
	public void userDefinedInternalTransition(Duration elapsedTime) {
		super.userDefinedInternalTransition(elapsedTime);
		Time t = this.getCurrentStateTime();
		double tension = 220.0; 
		
		if (this.currentState == ACState.ON) {
			this.currentIntensity.setNewValue(2.2 / tension, t); // Veille identique heater
		} else if (this.currentState == ACState.COOLING) {
			this.currentIntensity.setNewValue(this.currentCoolingPower.getValue() / tension, t);
		} else {
			this.currentIntensity.setNewValue(0.0, t);
		}
	}

	@Override
	public void userDefinedExternalTransition(Duration elapsedTime) {
		super.userDefinedExternalTransition(elapsedTime);
		ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
		assert currentEvents != null && currentEvents.size() == 1;

		Event ce = (Event) currentEvents.get(0);
		this.totalConsumption += Electricity.computeConsumption(elapsedTime, 
				220.0 * this.currentIntensity.getValue());

		ce.executeOn(this);
	}

	@Override
	public SimulationReportI getFinalReport() {
		return new ACElectricityReport(this.getURI(), this.totalConsumption);
	}

	public static class ACElectricityReport implements SimulationReportI, GlobalReportI {
		private static final long serialVersionUID = 1L;
		protected String modelURI;
		protected double totalConsumption;
		public ACElectricityReport(String modelURI, double totalConsumption) {
			this.modelURI = modelURI;
			this.totalConsumption = totalConsumption;
		}
		@Override public String getModelURI() { return this.modelURI; }
		@Override public String printout(String indent) {
			return indent + "--- " + modelURI + " total consumption: " + totalConsumption + " kwh ---\n";
		}
	}
}