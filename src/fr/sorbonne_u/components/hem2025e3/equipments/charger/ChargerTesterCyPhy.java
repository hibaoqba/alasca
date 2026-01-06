package fr.sorbonne_u.components.hem2025e3.equipments.charger;

import fr.sorbonne_u.components.annotations.RequiredInterfaces;
import fr.sorbonne_u.components.cyphy.AbstractCyPhyComponent;
import fr.sorbonne_u.components.cyphy.ExecutionMode;
import fr.sorbonne_u.components.cyphy.utils.aclocks.ClocksServerWithSimulation;
import fr.sorbonne_u.components.exceptions.BCMException;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.components.exceptions.ComponentStartException;
import fr.sorbonne_u.components.utils.tests.TestScenario;
import fr.sorbonne_u.components.utils.tests.TestsStatistics;
import fr.sorbonne_u.exceptions.ImplementationInvariantException;
import fr.sorbonne_u.exceptions.AssertionChecking;
import fr.sorbonne_u.exceptions.InvariantException;
import fr.sorbonne_u.exceptions.PreconditionException;
import fr.sorbonne_u.utils.aclocks.ClocksServer;
import fr.sorbonne_u.components.AbstractPort;

// Imports Charger
import Charger.ChargerUserCI;
import Charger.ChargerUserOutboundPort;
import Charger_connections.ChargerUserConnector;
import Charger.ChargerImplementation.ChargerState;

// -----------------------------------------------------------------------------
/**
 * The class <code>ChargerTesterCyPhy</code> implements the cyber-physical
 * component performing tests for the class <code>ChargerCyPhy</code>.
 */
@RequiredInterfaces(required = {ChargerUserCI.class})
public class ChargerTesterCyPhy
extends AbstractCyPhyComponent
{
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	public static boolean VERBOSE = false;
	public static int X_RELATIVE_POSITION = 0;
	public static int Y_RELATIVE_POSITION = 0;

	public static final String REFLECTION_INBOUND_PORT_URI = "charger-unit-tester-RIP-URI";

	protected ChargerUserOutboundPort cuop;
	protected String chargerUserInboundPortURI;

	protected static int NUMBER_OF_STANDARD_THREADS = 1;
	protected static int NUMBER_OF_SCHEDULABLE_THREADS = 1;

	protected TestsStatistics statistics;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	protected static boolean implementationInvariants(ChargerTesterCyPhy c) {
		assert c != null : new PreconditionException("c != null");
		return AssertionChecking.checkImplementationInvariant(
				c.chargerUserInboundPortURI != null && !c.chargerUserInboundPortURI.isEmpty(),
				ChargerTesterCyPhy.class, c, "chargerUserInboundPortURI != null");
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	protected ChargerTesterCyPhy(String chargerUserInboundPortURI) throws Exception {
		super(REFLECTION_INBOUND_PORT_URI, NUMBER_OF_STANDARD_THREADS, NUMBER_OF_SCHEDULABLE_THREADS);
		this.initialise(chargerUserInboundPortURI);
	}

	protected ChargerTesterCyPhy(
		String chargerUserInboundPortURI,
		ExecutionMode executionMode,
		TestScenario testScenario
	) throws Exception {
		super(REFLECTION_INBOUND_PORT_URI, NUMBER_OF_STANDARD_THREADS, NUMBER_OF_SCHEDULABLE_THREADS,
			  AssertionChecking.assertTrueAndReturnOrThrow(
				executionMode != null && !executionMode.isStandard(),
				executionMode, () -> new PreconditionException("!isStandard")),
			  AssertionChecking.assertTrueAndReturnOrThrow(
				testScenario != null, testScenario.getClockURI(), () -> new PreconditionException("testScenario != null")),
			  testScenario);

		this.initialise(chargerUserInboundPortURI);
	}

	protected void initialise(String chargerUserInboundPortURI) throws Exception {
		this.chargerUserInboundPortURI = chargerUserInboundPortURI;
		this.cuop = new ChargerUserOutboundPort(this);
		this.cuop.publishPort();

		if (VERBOSE) {
			this.tracer.get().setTitle("Charger tester component");
			this.tracer.get().setRelativePosition(X_RELATIVE_POSITION, Y_RELATIVE_POSITION);
			this.toggleTracing();
		}

		if (this.getExecutionMode().isTestWithoutSimulation()) {
			this.statistics = new TestsStatistics();
		}
	}

	// -------------------------------------------------------------------------
	// Test action methods (Scenarios)
	// -------------------------------------------------------------------------

	public void pluginCharger() throws Exception {
		this.cuop.plugin();
	}

	public void plugoutCharger() throws Exception {
		this.cuop.plugout();
	}

	// -------------------------------------------------------------------------
	// Tests implementations (Gherkin style)
	// -------------------------------------------------------------------------

	public void testIsPluggedIn() {
		this.logMessage("Feature: Getting the plugged-in status");
		this.logMessage("  Scenario: checking status when new");
		try {
			boolean result = this.cuop.isPluggedIn();
			if (result == false) {
				this.logMessage("    Then charger is correctly unplugged.");
			} else {
				this.statistics.incorrectResult();
				this.logMessage("    FAILED: charger should be unplugged.");
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("    FAILED: exception " + e);
		}
		this.statistics.updateStatistics();
	}

	public void testPluginPlugout() {
		this.logMessage("Feature: Plugging and unplugging the charger");
		try {
			this.logMessage("  Scenario: plugging in");
			this.cuop.plugin();
			if (this.cuop.isPluggedIn()) {
				this.logMessage("    Then charger is plugged in.");
			}
			
			this.logMessage("  Scenario: unplugging");
			this.cuop.plugout();
			if (!this.cuop.isPluggedIn()) {
				this.logMessage("    Then charger is unplugged.");
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
		}
		this.statistics.updateStatistics();
	}

	protected void runAllUnitTests() {
		this.testIsPluggedIn();
		this.testPluginPlugout();
		this.statistics.statisticsReport(this);
	}

	// -------------------------------------------------------------------------
	// Component life-cycle
	// -------------------------------------------------------------------------

	@Override
	public synchronized void start() throws ComponentStartException {
		super.start();
		try {
			this.doPortConnection(this.cuop.getPortURI(), chargerUserInboundPortURI, ChargerUserConnector.class.getCanonicalName());
		} catch (Throwable e) {
			throw new ComponentStartException(e);
		}
	}

	@Override
	public synchronized void execute() throws Exception {
		this.traceMessage("Charger Tester begins execution.\n");

		switch (this.getExecutionMode()) {
		case UNIT_TEST:
		case INTEGRATION_TEST:
			this.initialiseClock(ClocksServer.STANDARD_INBOUNDPORT_URI, this.clockURI);
			this.executeTestScenario(testScenario);
			break;
		case UNIT_TEST_WITH_SIL_SIMULATION:
		case INTEGRATION_TEST_WITH_SIL_SIMULATION:
			this.initialiseClock4Simulation(ClocksServerWithSimulation.STANDARD_INBOUNDPORT_URI, this.clockURI);
			this.executeTestScenario(testScenario);
			break;
		case STANDARD:
			this.statistics = new TestsStatistics();
			this.runAllUnitTests();
			break;
		default:
		}
	}

	@Override
	public synchronized void finalise() throws Exception {
		this.doPortDisconnection(this.cuop.getPortURI());
		super.finalise();
	}

	@Override
	public synchronized void shutdown() throws ComponentShutdownException {
		try {
			this.cuop.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e);
		}
		super.shutdown();
	}
}