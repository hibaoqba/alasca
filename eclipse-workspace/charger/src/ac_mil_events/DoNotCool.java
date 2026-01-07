package ac_mil_events;

import ac.AC.ACState;
import ac_mil.ACEventI;
import ac_mil.ACOperationI;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class DoNotCool extends Event implements ACEventI {
    private static final long serialVersionUID = 1L;

    public DoNotCool(Time timeOfOccurrence) {
        super(timeOfOccurrence, null);
    }

    @Override
    public boolean hasPriorityOver(EventI e) {
        if (e instanceof SwitchOnAC) {
            return false;
        } else {
            return true;
        }
    }

    @Override
    public void executeOn(AtomicModelI model) {
        ACOperationI ac = (ACOperationI)model;
        assert ac.getState() == ACState.COOLING;
        ac.setState(ACState.ON);
    }
}