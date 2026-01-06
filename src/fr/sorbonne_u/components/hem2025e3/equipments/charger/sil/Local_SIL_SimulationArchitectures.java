package fr.sorbonne_u.components.hem2025e3.equipments.charger.sil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import charger_mil.ChargerCoupledModel;
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;
import fr.sorbonne_u.devs_simulation.architectures.RTArchitecture;
import fr.sorbonne_u.devs_simulation.hioa.architectures.RTAtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AbstractAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.CoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.RTCoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.exceptions.PreconditionException;


public abstract class Local_SIL_SimulationArchitectures {

	
	public static RTArchitecture createChargerSIL_Architecture4UnitTest(
		String architectureURI,
		String rootModelURI,
		TimeUnit simulatedTimeUnit,
		double accelerationFactor
	) throws Exception {
		assert	architectureURI != null && !architectureURI.isEmpty() :
				new PreconditionException("architectureURI != null && !architectureURI.isEmpty()");
		assert	rootModelURI != null && !rootModelURI.isEmpty() :
				new PreconditionException("rootModelURI != null && !rootModelURI.isEmpty()");
		assert	simulatedTimeUnit != null :
				new PreconditionException("simulatedTimeUnit != null");
		assert	accelerationFactor > 0.0 :
				new PreconditionException("accelerationFactor > 0.0");

		Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();

		// 1. Modèle électrique (HIOA car variable continue currentIntensity)
		atomicModelDescriptors.put(
				ChargerElectricitySILModel.URI,
				RTAtomicHIOA_Descriptor.create(
						ChargerElectricitySILModel.class,
						ChargerElectricitySILModel.URI,
						simulatedTimeUnit,
						null,
						accelerationFactor));

		// 2. Modèle d'état (AtomicModel simple)
		atomicModelDescriptors.put(
				ChargerStateSILModel.URI,
				RTAtomicModelDescriptor.create(
						ChargerStateSILModel.class,
						ChargerStateSILModel.URI,
						simulatedTimeUnit,
						null,
						accelerationFactor));

		Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();

		Set<String> submodels = new HashSet<String>();
		submodels.add(ChargerElectricitySILModel.URI);
		submodels.add(ChargerStateSILModel.URI);

		// Connexions pour propager les événements du modèle d'état vers le modèle électrique
		Map<EventSource, EventSink[]> connections = new HashMap<EventSource, EventSink[]>();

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

		// Modèle couplé englobant les deux
		coupledModelDescriptors.put(
				rootModelURI,
				new RTCoupledModelDescriptor(
						ChargerCoupledModel.class,
						rootModelURI,
						submodels,
						null,
						null,
						connections,
						null,
						accelerationFactor));

		return new RTArchitecture(
				architectureURI,
				rootModelURI,
				atomicModelDescriptors,
				coupledModelDescriptors,
				simulatedTimeUnit,
				accelerationFactor);
	}

	
	public static RTArchitecture createChargerSIL_Architecture4IntegrationTest(
		String architectureURI,
		String rootModelURI,
		TimeUnit simulatedTimeUnit,
		double accelerationFactor
	) throws Exception {
		assert	architectureURI != null && !architectureURI.isEmpty() :
				new PreconditionException("architectureURI != null && !architectureURI.isEmpty()");
		assert	rootModelURI != null && !rootModelURI.isEmpty() :
				new PreconditionException("rootModelURI != null && !rootModelURI.isEmpty()");
		assert	simulatedTimeUnit != null :
				new PreconditionException("simulatedTimeUnit != null");
		assert	accelerationFactor > 0.0 :
				new PreconditionException("accelerationFactor > 0.0");

		Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
		atomicModelDescriptors.put(
				rootModelURI,
				RTAtomicModelDescriptor.create(
						ChargerStateSILModel.class,
						rootModelURI,
						simulatedTimeUnit,
						null,
						accelerationFactor));

		Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();

		return new RTArchitecture(
				architectureURI,
				rootModelURI,
				atomicModelDescriptors,
				coupledModelDescriptors,
				simulatedTimeUnit,
				accelerationFactor);
	}
}