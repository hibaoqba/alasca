package charger_mil;
// Copyright Jacques Malenfant, Sorbonne Universite.

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.components.cyphy.utils.tests.SimulationTestStep;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.devs_simulation.architectures.Architecture;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.hioa.architectures.AtomicHIOA_Descriptor;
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
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;
import fr.sorbonne_u.exceptions.VerboseException;

/**
 * La classe <code>RunChargerUnitaryMILSimulation</code> lance la simulation MIL 
 * du chargeur en isolation avec un scénario de test.
 */
public class RunChargerUnitaryMILSimulation {

	public static boolean staticInvariants() {
		return ChargerSimulationConfigurationI.staticInvariants();
	}

	public static void main(String[] args) {
		staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();

			// Modèle électrique (HIOA)
			atomicModelDescriptors.put(
					ChargerElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							ChargerElectricityModel.class,
							ChargerElectricityModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null));

			// Modèle de test unitaire (injecteur de scénario)
			atomicModelDescriptors.put(
					ChargerUnitTesterModel.URI,
					AtomicModelDescriptor.create(
							ChargerUnitTesterModel.class,
							ChargerUnitTesterModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null));

			Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();

			Set<String> submodels = new HashSet<>();
			submodels.add(ChargerElectricityModel.URI);
			submodels.add(ChargerUnitTesterModel.URI);

			Map<EventSource, EventSink[]> connections = new HashMap<>();

			// Connexions des événements du testeur vers le modèle électrique
			connections.put(
					new EventSource(ChargerUnitTesterModel.URI, PluginCharger.class),
					new EventSink[] { new EventSink(ChargerElectricityModel.URI, PluginCharger.class) });
			connections.put(
					new EventSource(ChargerUnitTesterModel.URI, PlugoutCharger.class),
					new EventSink[] { new EventSink(ChargerElectricityModel.URI, PlugoutCharger.class) });
			connections.put(
					new EventSource(ChargerUnitTesterModel.URI, StartCharging.class),
					new EventSink[] { new EventSink(ChargerElectricityModel.URI, StartCharging.class) });
			connections.put(
					new EventSource(ChargerUnitTesterModel.URI, StopCharging.class),
					new EventSink[] { new EventSink(ChargerElectricityModel.URI, StopCharging.class) });

			coupledModelDescriptors.put(
					ChargerCoupledModel.URI,
					new CoupledModelDescriptor(
							ChargerCoupledModel.class,
							ChargerCoupledModel.URI,
							submodels,
							null, null, connections, null));

			ArchitectureI architecture = new Architecture(
					ChargerCoupledModel.URI,
					atomicModelDescriptors,
					coupledModelDescriptors,
					ChargerSimulationConfigurationI.TIME_UNIT);

			SimulatorI se = architecture.constructSimulator();
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// Exécution du scénario classique
			TestScenarioWithSimulation classical = classical();
			Map<String, Object> simParams = new HashMap<>();
			classical.addToRunParameters(simParams);
			se.setSimulationRunParameters(simParams);

			Time startTime = classical.getStartTime();
			Duration d = classical.getEndTime().subtract(startTime);

			((Consumer<String>) (m -> { if (m != null) System.out.println(m); })).accept(classical.beginMessage());
			
			se.doStandAloneSimulation(startTime.getSimulatedTime(), d.getSimulatedDuration());
			
			SimulationReportI sr = se.getSimulatedModel().getFinalReport();
			System.out.println(sr);
			
			((Consumer<String>) (m -> { if (m != null) System.out.println(m); })).accept(classical.endMessage());
			
			System.exit(0);
		} catch (Throwable e) {
			throw new RuntimeException(e);
		}
	}

	// -------------------------------------------------------------------------
	// Scénarios de test
	// -------------------------------------------------------------------------

	protected static Instant START_INSTANT = Instant.parse("2025-10-20T12:00:00.00Z");
	protected static Instant END_INSTANT = Instant.parse("2025-10-20T18:00:00.00Z");
	protected static Time START_TIME = new Time(0.0, TimeUnit.HOURS);

	protected static TestScenarioWithSimulation classical() throws VerboseException {
		return new TestScenarioWithSimulation(
			"-----------------------------------------------------\n" +
			"Charger Classical Scenario\n\n" +
			"  Gherkin specification\n\n" +
			"    Feature: charger operation\n\n" +
			"      Scenario: basic charging cycle\n" +
			"        Given a charger that is off\n" +
			"        When it is plugged in\n" +
			"        And charging is started\n" +
			"        Then it consumes electricity\n" +
			"        When charging is stopped\n" +
			"        And it is plugged out\n" +
			"        Then it is off\n" +
			"-----------------------------------------------------\n",
			"\n-----------------------------------------------------\n" +
			"End Charger Classical Scenario\n" +
			"-----------------------------------------------------",
			"fake-clock",
			START_INSTANT,
			END_INSTANT,
			ChargerCoupledModel.URI,
			START_TIME,
			(ts, simParams) -> {
				simParams.put(
					ModelI.createRunParameterName(
						ChargerUnitTesterModel.URI,
						ChargerUnitTesterModel.TEST_SCENARIO_RP_NAME),
					ts);
			},
			new SimulationTestStep[]{
				new SimulationTestStep(
					ChargerUnitTesterModel.URI,
					Instant.parse("2025-10-20T13:00:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new PluginCharger(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterModel.URI,
					Instant.parse("2025-10-20T13:30:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new StartCharging(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterModel.URI,
					Instant.parse("2025-10-20T15:30:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new StopCharging(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterModel.URI,
					Instant.parse("2025-10-20T16:00:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new PlugoutCharger(t));
						return ret;
					}, (m, t) -> {})
			});
	}
}