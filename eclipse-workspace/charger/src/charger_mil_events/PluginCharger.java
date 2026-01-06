package charger_mil_events;

import charger_mil.ChargerElectricityModel; // On cast vers la classe de base MIL
import charger_mil.ChargerOperationI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class PluginCharger extends AbstractChargerEvent {
    private static final long serialVersionUID = 1L;

    public PluginCharger(Time timeOfOccurrence) {
        super(timeOfOccurrence, null);
    }

    @Override
    public void executeOn(AtomicModelI model) {
        assert model instanceof ChargerOperationI :
				new IllegalStateException("Model " + model.getURI() +
						" is not a ChargerOperationI model.");
        ChargerOperationI m = (ChargerOperationI) model;
        m.setState(Charger.ChargerImplementation.ChargerState.IDLE);
    }
}