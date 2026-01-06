package Charger_connections;


import Charger.ChargerControlCI;
import fr.sorbonne_u.alasca.physical_data.Measure;

import fr.sorbonne_u.alasca.physical_data.SignalData;
import fr.sorbonne_u.components.connectors.AbstractConnector;

public class ChargerControlConnector extends AbstractConnector implements ChargerControlCI {

    @Override
    public boolean isCharging() throws Exception {
        return ((ChargerControlCI) this.offering).isCharging();
    }

    @Override
    public void startCharging(Measure<Double> requestedPower) throws Exception {
        ((ChargerControlCI) this.offering).startCharging(requestedPower);
    }

    @Override
    public void stopCharging() throws Exception {
        ((ChargerControlCI) this.offering).stopCharging();
    }

    @Override
    public Measure<Double> getMaxChargingPower() throws Exception {
        return ((ChargerControlCI) this.offering).getMaxChargingPower();
    }

    

    @Override
    public Measure<Double> getCurrentPower() throws Exception {
        return ((ChargerControlCI) this.offering).getCurrentPower();
    }

    
}
