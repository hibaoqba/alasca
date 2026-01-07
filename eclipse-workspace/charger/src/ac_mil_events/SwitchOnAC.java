package ac_mil_events;

import ac.AC.ACState;
import ac_mil.ACEventI;
import ac_mil.ACOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SwitchOnAC extends ES_Event implements ACEventI {
    private static final long serialVersionUID = 1L;

    public SwitchOnAC(Time timeOfOccurrence) {
        super(timeOfOccurrence, null);
    }

    @Override
    public boolean hasPriorityOver(EventI e) {
        return true; // Priorité maximale comme le Heater
    }

    @Override
    public void executeOn(AtomicModelI model) {
        assert model instanceof ACOperationI;
        ACOperationI ac = (ACOperationI)model;
        assert ac.getState() == ACState.OFF;
        ac.setState(ACState.ON);
    }
}