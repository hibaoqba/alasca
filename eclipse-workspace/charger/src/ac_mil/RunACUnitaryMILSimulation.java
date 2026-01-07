package ac_mil;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.time.Instant;
import java.util.ArrayList;
import fr.sorbonne_u.components.cyphy.utils.tests.SimulationTestStep;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.devs_simulation.architectures.Architecture;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.hioa.architectures.AtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.hioa.architectures.CoupledHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSink;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSource;
import fr.sorbonne_u.devs_simulation.models.architectures.AbstractAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.CoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.SimulationEngine;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;
import fr.sorbonne_u.exceptions.VerboseException;
import ac_mil_events.DoNotCool;
import ac_mil_events.Cool;
import ac_mil_events.SetPowerAC;
import ac_mil_events.SetPowerAC.PowerValue;
import ac_mil_events.SwitchOffAC;
import ac_mil_events.SwitchOnAC;



public class RunACUnitaryMILSimulation {

    public static boolean staticInvariants() {
        return ACSimulationConfigurationI.staticInvariants();
    }

    public static void main(String[] args) {
        staticInvariants();

        try {
            // 1. Descripteurs des modèles atomiques
            Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();

            atomicModelDescriptors.put(ACElectricityModel.URI,
                AtomicHIOA_Descriptor.create(ACElectricityModel.class, ACElectricityModel.URI,
                    ACSimulationConfigurationI.TIME_UNIT, null));
            
            atomicModelDescriptors.put(ACTemperatureModel.URI,
                AtomicHIOA_Descriptor.create(ACTemperatureModel.class, ACTemperatureModel.URI,
                    ACSimulationConfigurationI.TIME_UNIT, null));
            
            atomicModelDescriptors.put(ExternalTemperatureModel.URI,
                AtomicHIOA_Descriptor.create(ExternalTemperatureModel.class, ExternalTemperatureModel.URI,
                    ACSimulationConfigurationI.TIME_UNIT, null));
            
            atomicModelDescriptors.put(ACUnitTesterModel.URI,
                AtomicModelDescriptor.create(ACUnitTesterModel.class, ACUnitTesterModel.URI,
                    ACSimulationConfigurationI.TIME_UNIT, null));

            // 2. Définition du modèle couplé
            Set<String> submodels = new HashSet<>();
            submodels.add(ACElectricityModel.URI);
            submodels.add(ACTemperatureModel.URI);
            submodels.add(ExternalTemperatureModel.URI);
            submodels.add(ACUnitTesterModel.URI);

            // 3. Connexions d'événements (Tester -> Modèles)
            Map<EventSource, EventSink[]> connections = new HashMap<>();

            connections.put(new EventSource(ACUnitTesterModel.URI, SetPowerAC.class),
                new EventSink[]{new EventSink(ACElectricityModel.URI, SetPowerAC.class)});
            
            connections.put(new EventSource(ACUnitTesterModel.URI, SwitchOnAC.class),
                new EventSink[]{new EventSink(ACElectricityModel.URI, SwitchOnAC.class)});
            
            connections.put(new EventSource(ACUnitTesterModel.URI, SwitchOffAC.class),
                new EventSink[]{
                    new EventSink(ACElectricityModel.URI, SwitchOffAC.class),
                    new EventSink(ACTemperatureModel.URI, SwitchOffAC.class)
                });
            
            connections.put(new EventSource(ACUnitTesterModel.URI, Cool.class),
                new EventSink[]{
                    new EventSink(ACElectricityModel.URI, Cool.class),
                    new EventSink(ACTemperatureModel.URI, Cool.class)
                });
            
            connections.put(new EventSource(ACUnitTesterModel.URI, DoNotCool.class),
                new EventSink[]{
                    new EventSink(ACElectricityModel.URI, DoNotCool.class),
                    new EventSink(ACTemperatureModel.URI, DoNotCool.class)
                });

            // 4. Bindings de variables (HIOA)
            Map<VariableSource, VariableSink[]> bindings = new HashMap<>();

            bindings.put(new VariableSource("externalTemperature", Double.class, ExternalTemperatureModel.URI),
                new VariableSink[]{new VariableSink("externalTemperature", Double.class, ACTemperatureModel.URI)});
            
            bindings.put(new VariableSource("currentCoolingPower", Double.class, ACElectricityModel.URI),
                new VariableSink[]{new VariableSink("currentCoolingPower", Double.class, ACTemperatureModel.URI)});

            // 5. Descripteur du modèle couplé
            Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
            coupledModelDescriptors.put(ACCoupledModel.URI,
                new CoupledHIOA_Descriptor(ACCoupledModel.class, ACCoupledModel.URI, submodels,
                    null, null, connections, null, null, null, bindings));

            // 6. Création de l'architecture et lancement
            ArchitectureI architecture = new Architecture(ACCoupledModel.URI, atomicModelDescriptors, 
                coupledModelDescriptors, ACSimulationConfigurationI.TIME_UNIT);

            SimulatorI se = architecture.constructSimulator();
            SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

            TestScenarioWithSimulation scenario = classical();
            Map<String, Object> params = new HashMap<>();
            scenario.addToRunParameters(params);
            se.setSimulationRunParameters(params);
            
            se.doStandAloneSimulation(0.0, 6.0); // 6 heures de simulation
            System.exit(0);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // --- Scénario de test ---
    protected static Instant START_INSTANT = Instant.parse("2025-10-20T12:00:00.00Z");
    protected static Instant END_INSTANT = Instant.parse("2025-10-20T18:00:00.00Z");

    protected static TestScenarioWithSimulation classical() throws VerboseException {
        return new TestScenarioWithSimulation("AC Classical Scenario", "End AC Classical",
            "fake-clock-URI", START_INSTANT, END_INSTANT, ACCoupledModel.URI, new Time(0.0, TimeUnit.HOURS),
            (ts, simParams) -> {
            	simParams.put(ModelI.createRunParameterName(ACUnitTesterModel.URI, ACUnitTesterModel.TEST_SCENARIO_RP_NAME), ts);            },
            new SimulationTestStep[]{
                new SimulationTestStep(ACUnitTesterModel.URI, Instant.parse("2025-10-20T12:30:00.00Z"),
                    (m, t) -> { ArrayList<EventI> r = new ArrayList<>(); r.add(new SwitchOnAC(t)); return r; }, (m, t) -> {}),
                new SimulationTestStep(ACUnitTesterModel.URI, Instant.parse("2025-10-20T13:00:00.00Z"),
                    (m, t) -> { ArrayList<EventI> r = new ArrayList<>(); r.add(new Cool(t)); return r; }, (m, t) -> {}),
                new SimulationTestStep(ACUnitTesterModel.URI, Instant.parse("2025-10-20T14:30:00.00Z"),
                    (m, t) -> { ArrayList<EventI> r = new ArrayList<>(); r.add(new SetPowerAC(t, new PowerValue(1000.0))); return r; }, (m, t) -> {}),
                new SimulationTestStep(ACUnitTesterModel.URI, Instant.parse("2025-10-20T16:30:00.00Z"),
                    (m, t) -> { ArrayList<EventI> r = new ArrayList<>(); r.add(new SwitchOffAC(t)); return r; }, (m, t) -> {})
            });
    }
}