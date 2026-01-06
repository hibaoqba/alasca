package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import charger_mil.ChargerElectricityModel;
import Charger.ChargerImplementation.ChargerState;
import charger_mil.ChargerOperationI;
import Charger.ChargerImplementation;
import charger_mil_events.AbstractChargerEvent;
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.components.cyphy.plugins.devs.AtomicSimulatorPlugin;
import fr.sorbonne_u.components.hem2025e2.GlobalReportI;
import fr.sorbonne_u.components.hem2025e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

@ModelExternalEvents(imported = {
    PluginCharger.class,
    PlugoutCharger.class,
    StartCharging.class,
    StopCharging.class
})
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
public class ChargerElectricitySILModel extends AtomicHIOA 
implements ChargerOperationI
{

    private static final long serialVersionUID = 1L;
    public static boolean VERBOSE = true;
    public static boolean DEBUG = false;
    public static final String URI = ChargerElectricitySILModel.class.getSimpleName();

    protected ChargerState currentState = ChargerState.OFF;
    protected boolean consumptionHasChanged = false;
    protected double targetPower; 
    protected double tension;
    protected double totalConsumption;

    @ExportedVariable(type = Double.class)
    protected final Value<Double> currentIntensity = new Value<Double>(this);

    // Run parameters names
    public static final String TARGET_POWER_RPNAME = "TARGET_POWER";
    public static final String TENSION_RPNAME = "TENSION";

    public ChargerElectricitySILModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine) throws Exception {
        super(uri, simulatedTimeUnit, simulationEngine);
        this.targetPower = ChargerImplementation.MAX_POWER.getData();
        this.tension = 230.0;

        if (VERBOSE || DEBUG) {
            this.getSimulationEngine().setLogger(new StandardLogger());
        }
    }

    // --- Invariants ---

    protected static boolean implementationInvariants(ChargerElectricitySILModel instance) {
        boolean ret = true;
        ret &= AssertionChecking.checkImplementationInvariant(instance.targetPower > 0.0, ChargerElectricitySILModel.class, instance, "targetPower > 0.0");
        ret &= AssertionChecking.checkImplementationInvariant(instance.tension > 0.0, ChargerElectricitySILModel.class, instance, "tension > 0.0");
        ret &= AssertionChecking.checkImplementationInvariant(instance.currentState != null, ChargerElectricitySILModel.class, instance, "currentState != null");
        return ret;
    }

    // --- State Accessors for Events ---

    public ChargerState getState() { return this.currentState; }
    
    public void setState(ChargerState s) {
        this.currentState = s;
        this.toggleConsumptionHasChanged();
    }

    public void toggleConsumptionHasChanged() {
        this.consumptionHasChanged = !this.consumptionHasChanged;
    }

    // --- DEVS Protocol ---

    @Override
    public void initialiseState(Time startTime) {
        super.initialiseState(startTime);
        this.currentState = ChargerState.OFF;
        this.consumptionHasChanged = false;
        this.totalConsumption = 0.0;
        this.currentIntensity.initialise(0.0);
    }

    @Override
    public void initialiseVariables() {
        super.initialiseVariables();
        this.currentIntensity.initialise(0.0);
    }

    @Override
    public Duration timeAdvance() {
        if (this.consumptionHasChanged) {
            this.toggleConsumptionHasChanged();
            return new Duration(0.0, this.getSimulatedTimeUnit());
        }
        return Duration.INFINITY;
    }

    @Override
    public void userDefinedInternalTransition(Duration elapsedTime) {
        super.userDefinedInternalTransition(elapsedTime);
        Time t = this.getCurrentStateTime();
        
        if (this.currentState == ChargerState.CHARGING) {
            // Intensity = Power / Tension
            this.currentIntensity.setNewValue(this.targetPower / this.tension, t);
        } else {
            this.currentIntensity.setNewValue(0.0, t);
        }

        if (VERBOSE) {
            this.logMessage("Charger internal transition: currentIntensity = " + this.currentIntensity.getValue() + " at " + t);
        }
    }

    @Override
    public void userDefinedExternalTransition(Duration elapsedTime) {
        super.userDefinedExternalTransition(elapsedTime);
        ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
        assert currentEvents != null && currentEvents.size() == 1;
        Event ce = (Event) currentEvents.get(0);

        // Update consumption before changing state
        this.totalConsumption += Electricity.computeConsumption(elapsedTime, this.currentIntensity.getValue() * this.tension);

        assert ce instanceof AbstractChargerEvent;
        ce.executeOn(this);
    }

    @Override
    public void endSimulation(Time endTime) {
        Duration d = endTime.subtract(this.getCurrentStateTime());
        this.totalConsumption += Electricity.computeConsumption(d, this.currentIntensity.getValue() * this.tension);
        super.endSimulation(endTime);
    }

    @Override
    public void setSimulationRunParameters(Map<String, Object> simParams) throws MissingRunParameterException {
        super.setSimulationRunParameters(simParams);

        String tgtName = ModelI.createRunParameterName(getURI(), TARGET_POWER_RPNAME);
        if (simParams.containsKey(tgtName)) {
            this.targetPower = (double) simParams.get(tgtName);
        }

        String tensionName = ModelI.createRunParameterName(getURI(), TENSION_RPNAME);
        if (simParams.containsKey(tensionName)) {
            this.tension = (double) simParams.get(tensionName);
        }

        if (simParams.containsKey(AtomicSimulatorPlugin.OWNER_RUNTIME_PARAMETER_NAME)) {
            this.getSimulationEngine().setLogger(AtomicSimulatorPlugin.createComponentLogger(simParams));
        }
    }

    @Override
    public SimulationReportI getFinalReport() {
        return new ChargerElectricityReport(this.getURI(), this.totalConsumption);
    }

    // --- Report Class ---

    public static class ChargerElectricityReport implements SimulationReportI, GlobalReportI {
        private static final long serialVersionUID = 1L;
        protected String modelURI;
        protected double totalConsumption;

        public ChargerElectricityReport(String modelURI, double totalConsumption) {
            this.modelURI = modelURI;
            this.totalConsumption = totalConsumption;
        }

        @Override public String getModelURI() { return this.modelURI; }
        @Override public String printout(String indent) {
            return indent + "---\n" + indent + "|" + modelURI + " report: total consumption = " + totalConsumption + " kWh\n" + indent + "---\n";
        }
    }
}