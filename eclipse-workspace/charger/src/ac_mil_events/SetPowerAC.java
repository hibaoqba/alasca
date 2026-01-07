package ac_mil_events;

import ac.AC;
import ac.AC.ACState;
import ac_mil.ACElectricityModel;
import ac_mil.ACEventI;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;

public class SetPowerAC extends Event implements ACEventI {
    private static final long serialVersionUID = 1L;

    // --- Inner Class PowerValue ---
    public static class PowerValue implements EventInformationI {
        private static final long serialVersionUID = 1L;
        protected final double power;

        public PowerValue(double power) {
            assert power >= 0.0 && power <= AC.MAX_POWER_LEVEL.getData();
            this.power = power;
        }
        public double getPower() { return this.power; }
    }

    protected final PowerValue powerValue;

    public SetPowerAC(Time timeOfOccurrence, EventInformationI content) {
        super(timeOfOccurrence, content);
        assert content instanceof PowerValue;
        this.powerValue = (PowerValue) content;
    }

    @Override
    public boolean hasPriorityOver(EventI e) {
        if (e instanceof SwitchOffAC) {
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void executeOn(AtomicModelI model) {
        assert model instanceof ACElectricityModel;
        ACElectricityModel acModel = (ACElectricityModel)model;
        
        assert acModel.getState() != ACState.OFF : 
               new NeoSim4JavaException("Cannot set power when AC is OFF");
               
        // Cette méthode sera définie dans ton ACElectricityModel
        acModel.setCurrentCoolingPower(this.powerValue.getPower(), 
                                      this.getTimeOfOccurrence());
    }
}