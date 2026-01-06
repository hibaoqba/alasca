package fr.sorbonne_u.components.hem2025e3.equipments.charger;

import fr.sorbonne_u.components.AbstractComponent;
import fr.sorbonne_u.components.cvm.AbstractCVM;
import fr.sorbonne_u.components.cyphy.ExecutionMode;
import fr.sorbonne_u.components.cyphy.utils.aclocks.ClocksServerWithSimulation;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.components.exceptions.BCMException;
import fr.sorbonne_u.components.exceptions.BCMRuntimeException;
import fr.sorbonne_u.components.utils.tests.TestScenario;
import fr.sorbonne_u.components.utils.tests.TestStep;
import fr.sorbonne_u.components.utils.tests.TestStepI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.models.time.TimeUtils;
import fr.sorbonne_u.exceptions.VerboseException;
import fr.sorbonne_u.utils.aclocks.ClocksServer;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

/**
 * The class <code>CVMUnitTest</code> performs unit tests on the charger
 * component in SIL simulation mode.
 */
public class CVMUnitTest extends AbstractCVM {
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	public static long DELAY_TO_START = 3000L;
	public static long END_SLEEP_DURATION = 10000L;

	public static TimeUnit SIMULATION_TIME_UNIT = TimeUnit.HOURS;
	public static Time SIMULATION_START_TIME = new Time(0.0, SIMULATION_TIME_UNIT);
	public static Duration SIMULATION_DURATION = new Duration(0.5, SIMULATION_TIME_UNIT);
	public static double ACCELERATION_FACTOR = 360.0;
	
	public static long EXECUTION_DURATION = DELAY_TO_START +
				TimeUnit.NANOSECONDS.toMillis(
						TimeUtils.toNanos(
								SIMULATION_DURATION.getSimulatedDuration()/ACCELERATION_FACTOR,
								SIMULATION_DURATION.getTimeUnit()));

	public static ExecutionMode CHARGER_EXECUTION_MODE = ExecutionMode.UNIT_TEST_WITH_SIL_SIMULATION;
	public static ExecutionMode CHARGER_TESTER_EXECUTION_MODE = ExecutionMode.UNIT_TEST;

	public static String CLOCK_URI = "charger-test-clock";
	public static String START_INSTANT = "2025-11-22T08:00:00.00Z";

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	public CVMUnitTest() throws Exception {
		ChargerTesterCyPhy.VERBOSE = true;
		ChargerTesterCyPhy.X_RELATIVE_POSITION = 0;
		ChargerTesterCyPhy.Y_RELATIVE_POSITION = 1;
		ChargerCyPhy.VERBOSE = true;
		
	}

	// -------------------------------------------------------------------------
	// CVM life-cycle
	// -------------------------------------------------------------------------

	@Override
	public void deploy() throws Exception {
		long current = System.currentTimeMillis();
		long unixEpochStartTimeInMillis = current + DELAY_TO_START;
		Instant startInstant = Instant.parse(START_INSTANT);

		if (CHARGER_EXECUTION_MODE.isSILTest()) {
			TestScenario testScenario = unitTestScenarioWithSimulation();

			// 1. Create the Charger Component
			AbstractComponent.createComponent(
					ChargerCyPhy.class.getCanonicalName(),
					new Object[]{
							ChargerCyPhy.REFLECTION_INBOUND_PORT_URI,
							ChargerCyPhy.INBOUND_PORT_URI,
							CHARGER_EXECUTION_MODE,
							testScenario,
							ChargerCyPhy.UNIT_TEST_ARCHITECTURE_URI,
							ACCELERATION_FACTOR
					});

			// 2. Create the Tester Component
			AbstractComponent.createComponent(
					ChargerTesterCyPhy.class.getCanonicalName(),
					new Object[]{
							ChargerCyPhy.INBOUND_PORT_URI,
							CHARGER_TESTER_EXECUTION_MODE,
							testScenario
					});

			// 3. Create the Clock Server with Simulation
			AbstractComponent.createComponent(
					ClocksServerWithSimulation.class.getCanonicalName(),
					new Object[]{
							CLOCK_URI,
							TimeUnit.MILLISECONDS.toNanos(unixEpochStartTimeInMillis),
							startInstant,
							ACCELERATION_FACTOR,
							DELAY_TO_START,
							SIMULATION_START_TIME,
							SIMULATION_DURATION
					});
		}
		super.deploy();
	}

	public static void main(String[] args) {
		try {
			CVMUnitTest cvm = new CVMUnitTest();
			cvm.startStandardLifeCycle(EXECUTION_DURATION);
			Thread.sleep(END_SLEEP_DURATION);
			System.exit(0);
		} catch (Throwable e) {
			e.printStackTrace();
		}
	}

	// -------------------------------------------------------------------------
	// Test scenarios
	// -------------------------------------------------------------------------

	public static TestScenarioWithSimulation unitTestScenarioWithSimulation() throws VerboseException {
		Instant startInstant = Instant.parse(START_INSTANT);
		
		// Instants des étapes de test (en secondes réelles accélérées)
		Instant pluginInstant = startInstant.plusSeconds(300);
		Instant plugoutInstant = startInstant.plusSeconds(1200);

		return new TestScenarioWithSimulation(
			CLOCK_URI,
			startInstant,
			startInstant.plusSeconds(TimeUnit.NANOSECONDS.toSeconds(TimeUtils.toNanos(SIMULATION_DURATION))),
			"charger-global-archi",
			SIMULATION_START_TIME,
			(ts, simParams) -> { },
			new TestStepI[] {
				new TestStep(
					CLOCK_URI,
					ChargerTesterCyPhy.REFLECTION_INBOUND_PORT_URI,
					pluginInstant,
					owner -> {
						try {
							((ChargerTesterCyPhy)owner).pluginCharger();
						} catch (Exception e) {
							throw new BCMRuntimeException(e);
						}
					}),
				new TestStep(
					CLOCK_URI,
					ChargerTesterCyPhy.REFLECTION_INBOUND_PORT_URI,
					plugoutInstant,
					owner -> {
						try {
							((ChargerTesterCyPhy)owner).plugoutCharger();
						} catch (Exception e) {
							throw new BCMRuntimeException(e);
						}
					})
			});
	}
}