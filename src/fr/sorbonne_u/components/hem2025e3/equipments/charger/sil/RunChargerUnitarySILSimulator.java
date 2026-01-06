package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;

// Copyright Jacques Malenfant, Sorbonne Universite.
// Jacques.Malenfant@lip6.fr

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import charger_mil.ChargerCoupledModel;
import charger_mil.ChargerSimulationConfigurationI;
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.components.cyphy.utils.tests.SimulationTestStep;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.architectures.RTArchitecture;
import fr.sorbonne_u.devs_simulation.hioa.architectures.RTAtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AbstractAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.CoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTCoupledModelDescriptor;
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
 * The class <code>RunChargerUnitarySILSimulator</code> runs real-time simulations
 * for the charger based on a deterministic test scenario.
 */
public class RunChargerUnitarySILSimulator {
	
	public static final double ACCELERATION_FACTOR = 3600.0;

	public static void main(String[] args) {
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();

			atomicModelDescriptors.put(
					ChargerElectricitySILModel.URI,
					RTAtomicHIOA_Descriptor.create(
							ChargerElectricitySILModel.class,
							ChargerElectricitySILModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null,
							ACCELERATION_FACTOR));
			
			atomicModelDescriptors.put(
					ChargerStateSILModel.URI,
					RTAtomicModelDescriptor.create(
							ChargerStateSILModel.class,
							ChargerStateSILModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null,
							ACCELERATION_FACTOR));
			
			atomicModelDescriptors.put(
					ChargerUnitTesterSILModel.URI,
					RTAtomicModelDescriptor.create(
							ChargerUnitTesterSILModel.class,
							ChargerUnitTesterSILModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null,
							ACCELERATION_FACTOR));

			Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();

			Set<String> submodels = new HashSet<>();
			submodels.add(ChargerElectricitySILModel.URI);
			submodels.add(ChargerStateSILModel.URI);
			submodels.add(ChargerUnitTesterSILModel.URI);

			Map<EventSource, EventSink[]> connections = new HashMap<>();

			// Connections: UnitTester -> State
			connections.put(new EventSource(ChargerUnitTesterSILModel.URI, PluginCharger.class),
					new EventSink[] { new EventSink(ChargerStateSILModel.URI, PluginCharger.class) });
			connections.put(new EventSource(ChargerUnitTesterSILModel.URI, PlugoutCharger.class),
					new EventSink[] { new EventSink(ChargerStateSILModel.URI, PlugoutCharger.class) });
			connections.put(new EventSource(ChargerUnitTesterSILModel.URI, StartCharging.class),
					new EventSink[] { new EventSink(ChargerStateSILModel.URI, StartCharging.class) });
			connections.put(new EventSource(ChargerUnitTesterSILModel.URI, StopCharging.class),
					new EventSink[] { new EventSink(ChargerStateSILModel.URI, StopCharging.class) });

			// Connections: State -> Electricity
			connections.put(new EventSource(ChargerStateSILModel.URI, PluginCharger.class),
					new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, PluginCharger.class) });
			connections.put(new EventSource(ChargerStateSILModel.URI, PlugoutCharger.class),
					new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, PlugoutCharger.class) });
			connections.put(new EventSource(ChargerStateSILModel.URI, StartCharging.class),
					new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, StartCharging.class) });
			connections.put(new EventSource(ChargerStateSILModel.URI, StopCharging.class),
					new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, StopCharging.class) });

			coupledModelDescriptors.put(
					ChargerCoupledModel.URI,
					new RTCoupledModelDescriptor(
							ChargerCoupledModel.class,
							ChargerCoupledModel.URI,
							submodels,
							null, null, connections, null,
							ACCELERATION_FACTOR));

			ArchitectureI architecture = new RTArchitecture(
							ChargerCoupledModel.URI,
							atomicModelDescriptors,
							coupledModelDescriptors,
							ChargerSimulationConfigurationI.TIME_UNIT);

			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			ChargerElectricitySILModel.VERBOSE = true;
			ChargerStateSILModel.VERBOSE = true;
			ChargerUnitTesterSILModel.VERBOSE = true;

			SimulatorI se = architecture.constructSimulator();

			// Run the scenario
			TestScenarioWithSimulation scenario = classical();
			System.out.println(scenario.beginMessage());
			
			Map<String, Object> simParams = new HashMap<>();
			scenario.addToRunParameters(simParams);
			se.setSimulationRunParameters(simParams);

			Time startTime = scenario.getStartTime();
			Duration d = scenario.getEndTime().subtract(startTime);
			long realTimeStart = System.currentTimeMillis() + 200L;
			
			se.startRTSimulation(realTimeStart, startTime.getSimulatedTime(), d.getSimulatedDuration());

			long executionDuration = (long) (ChargerSimulationConfigurationI.TIME_UNIT.toMillis(1) 
									* (d.getSimulatedDuration() / ACCELERATION_FACTOR));
			
			Thread.sleep(executionDuration + 2000L);
			
			SimulationReportI sr = se.getSimulatedModel().getFinalReport();
			System.out.println(sr);
			System.out.println(scenario.endMessage());
			System.exit(0);

		} catch (Throwable e) {
			throw new RuntimeException(e);
		}
	}

	// -------------------------------------------------------------------------
	// Test scenarios
	// -------------------------------------------------------------------------

	protected static Instant START_INSTANT = Instant.parse("2025-10-20T12:00:00.00Z");
	protected static Instant END_INSTANT = Instant.parse("2025-10-20T18:00:00.00Z");
	protected static Time START_TIME = new Time(0.0, TimeUnit.HOURS);

	protected static TestScenarioWithSimulation classical() throws VerboseException {
		return new TestScenarioWithSimulation(
			"Charger Classical Scenario Begin\n",
			"Charger Classical Scenario End\n",
			"fake-clock-URI",
			START_INSTANT,
			END_INSTANT,
			ChargerCoupledModel.URI,
			START_TIME,
			(ts, simParams) -> {
				simParams.put(
					ModelI.createRunParameterName(
						ChargerUnitTesterSILModel.URI,
						"TEST_SCENARIO"),
					ts);
			},
			new SimulationTestStep[]{
				new SimulationTestStep(
					ChargerUnitTesterSILModel.URI,
					Instant.parse("2025-10-20T13:00:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new PluginCharger(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterSILModel.URI,
					Instant.parse("2025-10-20T14:00:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new StartCharging(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterSILModel.URI,
					Instant.parse("2025-10-20T15:30:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new StopCharging(t));
						return ret;
					}, (m, t) -> {}),
				new SimulationTestStep(
					ChargerUnitTesterSILModel.URI,
					Instant.parse("2025-10-20T16:00:00.00Z"),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new PlugoutCharger(t));
						return ret;
					}, (m, t) -> {})
			});
	}
}