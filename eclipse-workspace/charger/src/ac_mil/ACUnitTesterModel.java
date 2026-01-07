package ac_mil;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import fr.sorbonne_u.components.cyphy.utils.tests.AbstractTestScenarioBasedAtomicModel;
import fr.sorbonne_u.components.cyphy.utils.tests.TestScenarioWithSimulation;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import ac_mil_events.Cool;
import ac_mil_events.DoNotCool;
import ac_mil_events.SetPowerAC;
import ac_mil_events.SwitchOffAC;
import ac_mil_events.SwitchOnAC;
// -----------------------------------------------------------------------------
/**
 * La classe <code>ACUnitTesterModel</code> définit un modèle utilisé pour
 * tester les modèles définissant le simulateur de l'AC.
 */
@ModelExternalEvents(exported = {SwitchOnAC.class,
								 SwitchOffAC.class,
								 Cool.class,
								 DoNotCool.class,
								 SetPowerAC.class})
// -----------------------------------------------------------------------------
public class			ACUnitTesterModel
extends		AbstractTestScenarioBasedAtomicModel
{
	// -------------------------------------------------------------------------
	// Constantes et variables
	// -------------------------------------------------------------------------

	private static final long serialVersionUID = 1L;
	/** URI du modèle. */
	public static final String	URI = ACUnitTesterModel.class.getSimpleName();
	/** Nom du paramètre de run pour le scénario de test. */
	public static final String	TEST_SCENARIO_RP_NAME = "TEST_SCENARIO";

	// -------------------------------------------------------------------------
	// Constructeurs
	// -------------------------------------------------------------------------

	public				ACUnitTesterModel(
		String uri,
		TimeUnit simulatedTimeUnit,
		AtomicSimulatorI simulationEngine
		) throws Exception
	{
		super(uri, simulatedTimeUnit, simulationEngine);
		this.getSimulationEngine().setLogger(new StandardLogger());
	}

	// -------------------------------------------------------------------------
	// Protocole de simulation DEVS
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.ModelI#setSimulationRunParameters(java.util.Map)
	 */
	@Override
	public void			setSimulationRunParameters(
		Map<String, Object> simParams
		) throws MissingRunParameterException
	{
		// On crée le nom complet du paramètre attendu (URI du modèle + nom du paramètre)
		String testScenarioName = ModelI.createRunParameterName(this.getURI(),
														TEST_SCENARIO_RP_NAME);

		// Vérification des préconditions
		assert	simParams != null :
				new MissingRunParameterException("simParams != null");
		assert	simParams.containsKey(testScenarioName) :
				new MissingRunParameterException(testScenarioName);

		// On injecte le scénario de test récupéré des paramètres
		this.setTestScenario((TestScenarioWithSimulation)
										simParams.get(testScenarioName));
	}

	// -------------------------------------------------------------------------
	// Protocole de simulation DEVS optionnel : rapport de simulation
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.ModelI#getFinalReport()
	 */
	@Override
	public SimulationReportI	getFinalReport()
	{
		return null;
	}
}
// -----------------------------------------------------------------------------