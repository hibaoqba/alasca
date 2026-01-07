package ac_mil_events;

import ac.AC.ACState;
import ac_mil.ACEventI;
import ac_mil.ACOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;

public class SwitchOffAC extends ES_Event implements ACEventI {
    private static final long serialVersionUID = 1L;

    public SwitchOffAC(Time timeOfOccurrence) {
        super(timeOfOccurrence, null);
    }

    @Override
    public boolean hasPriorityOver(EventI e) {
        // Comme pour le Heater, l'extinction est traitée après les autres événements
        // se produisant au même instant simulé.
        return false;
    }

    @Override
    public void executeOn(AtomicModelI model) {
        assert model instanceof ACOperationI : 
               new NeoSim4JavaException("model must be ACOperationI");
        
        ACOperationI ac = (ACOperationI)model;
        assert ac.getState() != ACState.OFF : 
               new NeoSim4JavaException("AC is already OFF");
               
        ac.setState(ACState.OFF);
    }
}