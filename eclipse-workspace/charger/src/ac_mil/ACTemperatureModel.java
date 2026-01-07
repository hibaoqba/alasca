package ac_mil;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import fr.sorbonne_u.components.hem2025e2.GlobalReportI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.InternalVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.DerivableValue;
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
import ac_mil_events.SwitchOffAC;


@ModelExternalEvents(imported = {SwitchOffAC.class, Cool.class, DoNotCool.class})
@ModelImportedVariable(name = "externalTemperature", type = Double.class)
@ModelImportedVariable(name = "currentCoolingPower", type = Double.class)
public class ACTemperatureModel extends AtomicHIOA implements ACOperationI {
    private static final long serialVersionUID = 1L;
    public static String URI = ACTemperatureModel.class.getSimpleName();
    public static boolean VERBOSE = true;

    // --- Paramètres de simulation (Analogie Heater) ---
    public static double INITIAL_TEMPERATURE = 24.0; 
    protected static double INSULATION_TRANSFER_CONSTANT = 12.5;
    protected static double MIN_COOLING_TRANSFER_CONSTANT = 5.0;
    protected static double STANDARD_COOLING_TEMP = 5.0; // Source froide
    protected static double STEP = 60.0/3600.0;

    protected ACState currentState = ACState.ON;
    protected final Duration integrationStep;
    protected double temperatureAcc;
    protected Time start;
    protected double meanTemperature;

    @ImportedVariable(type = Double.class)
    protected Value<Double> externalTemperature;
    @ImportedVariable(type = Double.class)
    protected Value<Double> currentCoolingPower;
    @InternalVariable(type = Double.class)
    protected final DerivableValue<Double> currentTemperature = new DerivableValue<Double>(this);

    public ACTemperatureModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine) throws Exception {
        super(uri, simulatedTimeUnit, simulationEngine);
        this.integrationStep = new Duration(STEP, simulatedTimeUnit);
        this.getSimulationEngine().setLogger(new StandardLogger());
    }

    @Override
    public void setState(ACState s) { this.currentState = s; }

    @Override
    public ACState getState() { return this.currentState; }

    protected double currentCoolingTransferConstant() {
        double c = 1.0/(MIN_COOLING_TRANSFER_CONSTANT * AC.MAX_POWER_LEVEL.getData());
        return 1.0/(c * this.currentCoolingPower.getValue());
    }

    
    protected double computeDerivatives(Double current) {
        double derivative = 0.0;
        if (this.currentState == ACState.COOLING) {
            
            derivative = (STANDARD_COOLING_TEMP - current) / this.currentCoolingTransferConstant();
        }
        Time t = this.getCurrentStateTime();
        derivative += (this.externalTemperature.evaluateAt(t) - current) / INSULATION_TRANSFER_CONSTANT;
        return derivative;
    }

    protected double computeNewTemperature(double deltaT) {
        Time t = this.currentTemperature.getTime();
        double oldTemp = this.currentTemperature.evaluateAt(t);
        double newTemp = oldTemp + this.currentTemperature.getFirstDerivative() * deltaT;
        this.temperatureAcc += ((oldTemp + newTemp)/2.0) * deltaT;
        return newTemp;
    }

    @Override
    public void initialiseState(Time initialTime) {
        this.temperatureAcc = 0.0;
        this.start = initialTime;
        super.initialiseState(initialTime);
    }
    @Override
    public Pair<Integer, Integer> fixpointInitialiseVariables() {
        int justInitialised = 0;
        int notInitialisedYet = 0;

        // On ne peut initialiser la température de la pièce QUE SI les entrées sont prêtes
        if (!this.currentTemperature.isInitialised() && 
             this.externalTemperature.isInitialised() && 
             this.currentCoolingPower.isInitialised()) {
            
            double derivative = this.computeDerivatives(INITIAL_TEMPERATURE);
            this.currentTemperature.initialise(INITIAL_TEMPERATURE, derivative);
            justInitialised++;
        } else if (!this.currentTemperature.isInitialised()) {
            // On signale au coordinateur qu'on attend encore des variables
            notInitialisedYet++;
        }

        return new Pair<>(justInitialised, notInitialisedYet);
    }

    @Override
    public boolean useFixpointInitialiseVariables() { return true; }

   

    @Override
    public Duration timeAdvance() { return this.integrationStep; }

    @Override
    public void userDefinedInternalTransition(Duration elapsedTime) {
        double newTemp = this.computeNewTemperature(elapsedTime.getSimulatedDuration());
        this.currentTemperature.setNewValue(newTemp, this.computeDerivatives(newTemp), this.getCurrentStateTime());
        
        if (VERBOSE) {
            String mark = this.currentState == ACState.COOLING ? " (c)" : " (-)";
            this.logMessage(this.getCurrentStateTime().getSimulatedTime() + mark + " : " + newTemp);
        }
        super.userDefinedInternalTransition(elapsedTime);
    }

    @Override
    public void userDefinedExternalTransition(Duration elapsedTime) {
        ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
        Event ce = (Event) currentEvents.get(0);
        
        double newTemp = this.computeNewTemperature(elapsedTime.getSimulatedDuration());
        ce.executeOn(this);
        
        this.currentTemperature.setNewValue(newTemp, this.computeDerivatives(newTemp), this.getCurrentStateTime());
        super.userDefinedExternalTransition(elapsedTime);
    }

    @Override
    public void endSimulation(Time endTime) {
        this.meanTemperature = this.temperatureAcc / endTime.subtract(this.start).getSimulatedDuration();
        super.endSimulation(endTime);
    }

    @Override
    public SimulationReportI getFinalReport() {
        return new ACTemperatureReport(this.getURI(), this.meanTemperature);
    }

    public static class ACTemperatureReport implements SimulationReportI, GlobalReportI {
        private static final long serialVersionUID = 1L;
        protected String modelURI;
        protected double meanTemperature;
        public ACTemperatureReport(String uri, double mean) { this.modelURI = uri; this.meanTemperature = mean; }
        @Override public String getModelURI() { return modelURI; }
        @Override public String printout(String indent) { return indent + modelURI + " mean temp = " + meanTemperature + ".\n"; }
    }
}