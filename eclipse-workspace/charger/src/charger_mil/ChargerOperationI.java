package charger_mil;

import Charger.ChargerImplementation.ChargerState;

public interface ChargerOperationI {
    public void setState(ChargerState s);
    public ChargerState getState();
}