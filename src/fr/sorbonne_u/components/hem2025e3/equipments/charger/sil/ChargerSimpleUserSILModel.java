package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.apache.commons.math3.random.RandomDataGenerator;
import fr.sorbonne_u.components.cyphy.plugins.devs.AtomicSimulatorPlugin;
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.devs_simulation.es.events.ES_EventI;
import fr.sorbonne_u.devs_simulation.es.models.AtomicES_Model;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

// -----------------------------------------------------------------------------
/**
 * The class <code>ChargerSimpleUserSILModel</code> defines a simple user
 * model for the charger simulator, generating events randomly.
 */
@ModelExternalEvents(exported = {
    PluginCharger.class,
    PlugoutCharger.class,
    StartCharging.class,
    StopCharging.class
})
// -----------------------------------------------------------------------------
public class ChargerSimpleUserSILModel extends AtomicES_Model {
    private static final long serialVersionUID = 1L;
    public static final String URI = ChargerSimpleUserSILModel.class.getSimpleName();

    public static boolean VERBOSE = true;
    protected static double STEP_MEAN_DURATION = 10.0/60.0; // 10 minutes entre actions
    protected static double DELAY_MEAN_DURATION = 8.0;      // 8 heures entre utilisations
    protected final RandomDataGenerator rg;

    // -------------------------------------------------------------------------
    // Invariants
    // -------------------------------------------------------------------------

    protected static boolean staticImplementationInvariants() {
        return STEP_MEAN_DURATION > 0.0 && DELAY_MEAN_DURATION > 0.0;
    }

    protected static boolean implementationInvariants(ChargerSimpleUserSILModel instance) {
        assert instance != null : new NeoSim4JavaException("instance != null");
        return staticImplementationInvariants() && instance.rg != null;
    }

    // -------------------------------------------------------------------------
    // Constructors
    // -------------------------------------------------------------------------

    public ChargerSimpleUserSILModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine) throws Exception {
        super(uri, simulatedTimeUnit, simulationEngine);
        this.rg = new RandomDataGenerator();
        this.getSimulationEngine().setLogger(new StandardLogger());

        assert ChargerSimpleUserSILModel.implementationInvariants(this);
    }

    // -------------------------------------------------------------------------
    // Methods
    // -------------------------------------------------------------------------

    protected void generateNextEvent() {
        EventI current = this.eventList.peek();
        ES_EventI nextEvent = null;

        if (current instanceof PlugoutCharger) {
            // Après avoir débranché, on attend la prochaine utilisation
            Time t = this.computeTimeOfNextUsage(current.getTimeOfOccurrence());
            nextEvent = new PluginCharger(t);
        } else {
            // Cycle de charge : Plugin -> StartCharging -> StopCharging -> Plugout
            Time t = this.computeTimeOfNextEvent(current.getTimeOfOccurrence());
            if (current instanceof PluginCharger) {
                nextEvent = new StartCharging(t);
            } else if (current instanceof StartCharging) {
                nextEvent = new StopCharging(t);
            } else if (current instanceof StopCharging) {
                nextEvent = new PlugoutCharger(t);
            }
        }
        this.scheduleEvent(nextEvent);
    }

    protected Time computeTimeOfNextEvent(Time from) {
        double delay = Math.max(this.rg.nextGaussian(STEP_MEAN_DURATION, STEP_MEAN_DURATION/2.0), 0.1);
        return from.add(new Duration(delay, this.getSimulatedTimeUnit()));
    }

    protected Time computeTimeOfNextUsage(Time from) {
        double delay = Math.max(this.rg.nextGaussian(DELAY_MEAN_DURATION, DELAY_MEAN_DURATION/10.0), 0.1);
        return from.add(new Duration(delay, this.getSimulatedTimeUnit()));
    }

    // -------------------------------------------------------------------------
    // DEVS protocol
    // -------------------------------------------------------------------------

    @Override
    public void initialiseState(Time initialTime) {
        super.initialiseState(initialTime);
        this.rg.reSeedSecure();

        // Le premier événement est le branchement du chargeur
        Time t = this.computeTimeOfNextEvent(this.getCurrentStateTime());
        this.scheduleEvent(new PluginCharger(t));
        
        this.nextTimeAdvance = this.timeAdvance();
        this.timeOfNextEvent = this.getCurrentStateTime().add(this.getNextTimeAdvance());

        if (VERBOSE) this.logMessage("Charger User SIL model simulation begins.");
    }

    @Override
    public ArrayList<EventI> output() {
        if (this.eventList.peek() != null) {
            this.generateNextEvent();
        }
        return super.output();
    }

    @Override
    public void endSimulation(Time endTime) {
        if (VERBOSE) this.logMessage("Charger User SIL model simulation ends.");
        super.endSimulation(endTime);
    }

    // -------------------------------------------------------------------------
    // Simulation run parameters
    // -------------------------------------------------------------------------

    public static final String MEAN_STEP_RPNAME = "STEP_MEAN_DURATION";
    public static final String MEAN_DELAY_RPNAME = "DELAY_MEAN_DURATION";

    @Override
    public void setSimulationRunParameters(Map<String, Object> simParams) throws MissingRunParameterException {
        super.setSimulationRunParameters(simParams);

        if (simParams.containsKey(AtomicSimulatorPlugin.OWNER_RUNTIME_PARAMETER_NAME)) {
            this.getSimulationEngine().setLogger(AtomicSimulatorPlugin.createComponentLogger(simParams));
        }

        String stepName = ModelI.createRunParameterName(getURI(), MEAN_STEP_RPNAME);
        if (simParams.containsKey(stepName)) {
            STEP_MEAN_DURATION = (double) simParams.get(stepName);
        }
        String delayName = ModelI.createRunParameterName(getURI(), MEAN_DELAY_RPNAME);
        if (simParams.containsKey(delayName)) {
            DELAY_MEAN_DURATION = (double) simParams.get(delayName);
        }
    }

    @Override
    public SimulationReportI getFinalReport() { return null; }
}