package fr.sorbonne_u.components.hem2025e3.equipments.charger;

import fr.sorbonne_u.components.annotations.OfferedInterfaces;
import fr.sorbonne_u.components.cyphy.AbstractCyPhyComponent;
import fr.sorbonne_u.components.cyphy.ExecutionMode;
import fr.sorbonne_u.components.cyphy.annotations.LocalArchitecture;
import fr.sorbonne_u.components.cyphy.annotations.SIL_Simulation_Architectures;
import fr.sorbonne_u.components.cyphy.interfaces.CyPhyReflectionCI;
import fr.sorbonne_u.components.cyphy.plugins.devs.AtomicSimulatorPlugin;
import fr.sorbonne_u.components.cyphy.plugins.devs.RTAtomicSimulatorPlugin;
import fr.sorbonne_u.components.cyphy.utils.aclocks.ClocksServerWithSimulation;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.components.exceptions.BCMException;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.components.exceptions.ComponentStartException;
import fr.sorbonne_u.components.hem2025e3.equipments.charger.sil.ChargerStateSILModel;
import fr.sorbonne_u.components.hem2025e3.equipments.charger.sil.Local_SIL_SimulationArchitectures;
import fr.sorbonne_u.components.utils.tests.TestScenario;
import fr.sorbonne_u.devs_simulation.architectures.RTArchitecture;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.components.AbstractPort;
import fr.sorbonne_u.exceptions.AssertionChecking;
import fr.sorbonne_u.exceptions.ImplementationInvariantException;
import fr.sorbonne_u.exceptions.InvariantException;
import fr.sorbonne_u.exceptions.PostconditionException;
import fr.sorbonne_u.exceptions.PreconditionException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

// Imports des interfaces et ports Charger
import Charger.ChargerUserCI;
import Charger.ChargerUserI;
import Charger.ChargerUserInboundPort;
import Charger.ChargerImplementation;
import Charger.ChargerImplementation.ChargerState;

// Imports des événements Charger
import charger_mil_events.PluginCharger;
import charger_mil_events.PlugoutCharger;
import charger_mil_events.StartCharging;
import charger_mil_events.StopCharging;

@SIL_Simulation_Architectures({
	@LocalArchitecture(
		uri = "silUnitTests",
		rootModelURI = "ChargerCoupledModel",
		simulatedTimeUnit = TimeUnit.HOURS,
		externalEvents = @ModelExternalEvents()
	),
	@LocalArchitecture(
		uri = "silIntegrationTests",
		rootModelURI = "ChargerStateSILModel",
		simulatedTimeUnit = TimeUnit.HOURS,
		externalEvents = @ModelExternalEvents(
			imported = {},
			exported = {PluginCharger.class,
						PlugoutCharger.class,
						StartCharging.class,
						StopCharging.class}
		)
	)
})
@OfferedInterfaces(offered = {ChargerUserCI.class})
public class ChargerCyPhy
extends AbstractCyPhyComponent
implements ChargerUserI
{
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	public static final String REFLECTION_INBOUND_PORT_URI = "CHARGER-RIP-URI";	
	public static final String INBOUND_PORT_URI = "CHARGER-INBOUND-PORT-URI";
	public static final String UNIT_TEST_ARCHITECTURE_URI = "silUnitTests";
	public static final String INTEGRATION_TEST_ARCHITECTURE_URI = "silIntegrationTests";

	protected ChargerImplementation implementation;
	protected ChargerUserInboundPort cuip;

	public static boolean VERBOSE = false;
	public static boolean DEBUG = false;
	protected static int NUMBER_OF_STANDARD_THREADS = 2;
	protected static int NUMBER_OF_SCHEDULABLE_THREADS = 0;

	protected AtomicSimulatorPlugin asp;
	protected final String localArchitectureURI;
	protected final double accelerationFactor;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	public static boolean staticImplementationInvariants() {
		return NUMBER_OF_STANDARD_THREADS >= 0 && NUMBER_OF_SCHEDULABLE_THREADS >= 0;
	}

	protected static boolean implementationInvariants(ChargerCyPhy c) {
		assert c != null : new PreconditionException("c != null");
		boolean ret = staticImplementationInvariants();
		ret &= AssertionChecking.checkInvariant(
				c.localArchitectureURI == null || (!c.localArchitectureURI.isEmpty() && c.accelerationFactor > 0.0),
				ChargerCyPhy.class, c, "localArchitectureURI invariant");
		return ret;
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	protected ChargerCyPhy(
		String reflectionInboundPortURI,
		String chargerUserInboundPortURI,
		ExecutionMode executionMode,
		TestScenario testScenario,
		String localArchitectureURI,
		double accelerationFactor
	) throws Exception {
		super(reflectionInboundPortURI, NUMBER_OF_STANDARD_THREADS, NUMBER_OF_SCHEDULABLE_THREADS, executionMode,
			  AssertionChecking.assertTrueAndReturnOrThrow(testScenario != null,
			  testScenario.getClockURI(), () -> new PreconditionException("testScenario != null")),
			  testScenario,
			  ((Supplier<Set<String>>)() -> { 
				  HashSet<String> hs = new HashSet<>();
				  hs.add(UNIT_TEST_ARCHITECTURE_URI);
				  hs.add(INTEGRATION_TEST_ARCHITECTURE_URI);
				  return hs;
			  }).get(),
			  accelerationFactor);

		this.implementation = new ChargerImplementation();
		this.localArchitectureURI = localArchitectureURI;
		this.accelerationFactor = accelerationFactor;
		this.initialise(chargerUserInboundPortURI);

		assert ChargerCyPhy.implementationInvariants(this) : new ImplementationInvariantException("ChargerCyPhy implementationInvariants");
	}

	protected void initialise(String chargerUserInboundPortURI) throws Exception {
		this.cuip = new ChargerUserInboundPort(chargerUserInboundPortURI, this);
		this.cuip.publishPort();

		if (ChargerCyPhy.VERBOSE || ChargerCyPhy.DEBUG) {
			this.tracer.get().setTitle("Charger component");
			this.toggleTracing();
		}
	}

	@Override
	protected RTArchitecture createLocalSimulationArchitecture(
		String architectureURI, String rootModelURI, TimeUnit simulatedTimeUnit, double accelerationFactor
	) throws Exception {
		RTArchitecture ret = null;
		if (architectureURI.equals(UNIT_TEST_ARCHITECTURE_URI)) {
			ret = Local_SIL_SimulationArchitectures.createChargerSIL_Architecture4UnitTest(
						architectureURI, rootModelURI, simulatedTimeUnit, accelerationFactor);
		} else if (architectureURI.equals(INTEGRATION_TEST_ARCHITECTURE_URI)) {
			ret = Local_SIL_SimulationArchitectures.createChargerSIL_Architecture4IntegrationTest(
						architectureURI, rootModelURI, simulatedTimeUnit, accelerationFactor);
		} else {
			throw new BCMException("Unknown local simulation architecture URI: " + architectureURI);
		}
		return ret;
	}

	// -------------------------------------------------------------------------
	// Component life-cycle
	// -------------------------------------------------------------------------

	@Override
	public synchronized void start() throws ComponentStartException {
		super.start();
		try {
			if (this.getExecutionMode().isSILTest()) {
				RTArchitecture architecture = (RTArchitecture) this.localSimulationArchitectures.get(this.localArchitectureURI);
				this.asp = new RTAtomicSimulatorPlugin();
				this.asp.setPluginURI(architecture.getRootModelURI());
				this.asp.setSimulationArchitecture(architecture);
				this.installPlugin(this.asp);
				this.asp.createSimulator();
				this.asp.setSimulationRunParameters((TestScenarioWithSimulation) this.testScenario, new HashMap<>());
			}
		} catch (Exception e) {
			throw new ComponentStartException(e);
		}
	}

	@Override
	public void execute() throws Exception {
		if (this.getExecutionMode().equals(ExecutionMode.UNIT_TEST_WITH_SIL_SIMULATION)) {
			this.initialiseClock4Simulation(ClocksServerWithSimulation.STANDARD_INBOUNDPORT_URI, this.clockURI);
			this.asp.initialiseSimulation(this.getClock4Simulation().getSimulatedStartTime(), this.getClock4Simulation().getSimulatedDuration());
			
			this.asp.startRTSimulation(
					TimeUnit.NANOSECONDS.toMillis(this.getClock4Simulation().getStartEpochNanos()),
					this.getClock4Simulation().getSimulatedStartTime().getSimulatedTime(),
					this.getClock4Simulation().getSimulatedDuration().getSimulatedDuration());
			
			this.getClock4Simulation().waitUntilEnd();
			Thread.sleep(200L);
			this.logMessage(this.asp.getFinalReport().toString());
		}
	}

	@Override
	public synchronized void shutdown() throws ComponentShutdownException {
		try {
			this.cuip.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e);
		}
		super.shutdown();
	}

	// -------------------------------------------------------------------------
	// Component services implementation
	// -------------------------------------------------------------------------

	@Override
	public boolean isPluggedIn() throws Exception {
		return this.implementation.isPluggedIn();
	}

	@Override
	public void plugin() throws Exception {
		if (VERBOSE) this.traceMessage("Charger is plugged in.\n");
		
		this.implementation.plugin();

		if (this.getExecutionMode().isSILTest()) {
			((RTAtomicSimulatorPlugin)this.asp).triggerExternalEvent(
												ChargerStateSILModel.URI,
												t -> new PluginCharger(t));
		}
	}

	@Override
	public void plugout() throws Exception {
		if (VERBOSE) this.traceMessage("Charger is plugged out.\n");
		
		this.implementation.plugout();

		if (this.getExecutionMode().isSILTest()) {
			((RTAtomicSimulatorPlugin)this.asp).triggerExternalEvent(
												ChargerStateSILModel.URI,
												t -> new PlugoutCharger(t));
		}
	}
	
	// Services de contrôle (startCharging/stopCharging) calqués sur le même modèle
	public void startCharging(Measure<Double> requestedPower) throws Exception {
		this.implementation.startCharging(requestedPower);
		if (this.getExecutionMode().isSILTest()) {
			((RTAtomicSimulatorPlugin)this.asp).triggerExternalEvent(
												ChargerStateSILModel.URI,
												t -> new StartCharging(t));
		}
	}

	public void stopCharging() throws Exception {
		this.implementation.stopCharging();
		if (this.getExecutionMode().isSILTest()) {
			((RTAtomicSimulatorPlugin)this.asp).triggerExternalEvent(
												ChargerStateSILModel.URI,
												t -> new StopCharging(t));
		}
	}
}