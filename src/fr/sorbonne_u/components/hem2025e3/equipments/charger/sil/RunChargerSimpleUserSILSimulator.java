package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;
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
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.architectures.RTArchitecture;
import fr.sorbonne_u.devs_simulation.hioa.architectures.RTAtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AbstractAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.CoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTCoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.SimulationEngine;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;


public class RunChargerSimpleUserSILSimulator {

	/** the acceleration factor used in the real time simulations. */
	public static final double ACCELERATION_FACTOR = 3600.0;

	public static final Time START_TIME = 
			new Time(0.0, ChargerSimulationConfigurationI.TIME_UNIT);
	public static final Duration SIMULATION_DURATION = 
			new Duration(24.0, ChargerSimulationConfigurationI.TIME_UNIT);

	public static void main(String[] args) {
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			// map containing the atomic model descriptors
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
					ChargerSimpleUserSILModel.URI,
					RTAtomicModelDescriptor.create(
							ChargerSimpleUserSILModel.class,
							ChargerSimpleUserSILModel.URI,
							ChargerSimulationConfigurationI.TIME_UNIT,
							null,
							ACCELERATION_FACTOR));

			// map containing the coupled model descriptors
			Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();

			Set<String> submodels = new HashSet<String>();
			submodels.add(ChargerStateSILModel.URI);
			submodels.add(ChargerElectricitySILModel.URI);
			submodels.add(ChargerSimpleUserSILModel.URI);

			Map<EventSource, EventSink[]> connections = new HashMap<EventSource, EventSink[]>();

			// --- Connections: SimpleUser -> State ---
			connections.put(
				new EventSource(ChargerSimpleUserSILModel.URI, PluginCharger.class),
				new EventSink[] { new EventSink(ChargerStateSILModel.URI, PluginCharger.class) });
			
			connections.put(
				new EventSource(ChargerSimpleUserSILModel.URI, PlugoutCharger.class),
				new EventSink[] { new EventSink(ChargerStateSILModel.URI, PlugoutCharger.class) });
			
			connections.put(
				new EventSource(ChargerSimpleUserSILModel.URI, StartCharging.class),
				new EventSink[] { new EventSink(ChargerStateSILModel.URI, StartCharging.class) });
			
			connections.put(
				new EventSource(ChargerSimpleUserSILModel.URI, StopCharging.class),
				new EventSink[] { new EventSink(ChargerStateSILModel.URI, StopCharging.class) });

			// --- Connections: State -> Electricity ---
			connections.put(
				new EventSource(ChargerStateSILModel.URI, PluginCharger.class),
				new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, PluginCharger.class) });
			
			connections.put(
				new EventSource(ChargerStateSILModel.URI, PlugoutCharger.class),
				new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, PlugoutCharger.class) });
			
			connections.put(
				new EventSource(ChargerStateSILModel.URI, StartCharging.class),
				new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, StartCharging.class) });
			
			connections.put(
				new EventSource(ChargerStateSILModel.URI, StopCharging.class),
				new EventSink[] { new EventSink(ChargerElectricitySILModel.URI, StopCharging.class) });

			// coupled model descriptor
			coupledModelDescriptors.put(
					ChargerCoupledModel.URI,
					new RTCoupledModelDescriptor(
							ChargerCoupledModel.class,
							ChargerCoupledModel.URI,
							submodels,
							null,
							null,
							connections,
							null,
							ACCELERATION_FACTOR));

			// simulation architecture
			ArchitectureI architecture = new RTArchitecture(
							ChargerCoupledModel.URI,
							atomicModelDescriptors,
							coupledModelDescriptors,
							ChargerSimulationConfigurationI.TIME_UNIT);

			// create the simulator
			SimulatorI se = architecture.constructSimulator();
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			System.out.println("test begins.");
			long realTimeStart = System.currentTimeMillis() + 200;
			se.startRTSimulation(realTimeStart,
								 START_TIME.getSimulatedTime(),
								 SIMULATION_DURATION.getSimulatedDuration());
			
			long executionDuration = (long) (ChargerSimulationConfigurationI.TIME_UNIT.toMillis(1) 
									* (SIMULATION_DURATION.getSimulatedDuration() / ACCELERATION_FACTOR));
			
			Thread.sleep(executionDuration + 2000L);
			SimulationReportI sr = se.getSimulatedModel().getFinalReport();
			System.out.println(sr);
			System.out.println("test ends.");
			System.exit(0);

		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}
}