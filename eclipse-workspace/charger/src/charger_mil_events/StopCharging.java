package charger_mil_events;

import Charger.ChargerImplementation.ChargerState;
import charger_mil.ChargerElectricityModel;
import charger_mil.ChargerOperationI;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class StopCharging extends AbstractChargerEvent {
	private static final long serialVersionUID = 1L;
    public StopCharging(Time timeOfOccurrence) {
        super(timeOfOccurrence,null);
    }
    @Override
    public void executeOn(AtomicModelI model) {
    	assert model instanceof ChargerOperationI :
			new IllegalStateException("Model " + model.getURI() +
					" is not a ChargerOperationI model.");
    ChargerOperationI m = (ChargerOperationI) model;

        if (m.getState() == ChargerState.CHARGING) {
            m.setState(ChargerState.SUSPENDED);
        }
    }

}
