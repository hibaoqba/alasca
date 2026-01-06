
package Charger_connections;


import Charger.ChargerControlCI;
import Charger.ChargerControlI;
import fr.sorbonne_u.alasca.physical_data.Measure;

import fr.sorbonne_u.alasca.physical_data.SignalData;
import fr.sorbonne_u.components.ComponentI;

import fr.sorbonne_u.components.ports.AbstractInboundPort;

public class ChargerControlInboundPort
extends     AbstractInboundPort
implements  ChargerControlCI
{
    private static final long serialVersionUID = 1L;

    public ChargerControlInboundPort(String uri, ComponentI owner) throws Exception {
        super(uri, ChargerControlCI.class, owner);
    }

    @Override
    public boolean isCharging() throws Exception {
        return this.getOwner().handleRequest(o -> ((ChargerControlI)o).isCharging());
    }

    @Override
    public void startCharging(Measure <Double> requestedPower) throws Exception {
        this.getOwner().handleRequest(o -> { ((ChargerControlI)o).startCharging(requestedPower); return null; });
    }

    @Override
    public void stopCharging() throws Exception {
        this.getOwner().handleRequest(o -> { ((ChargerControlI)o).stopCharging(); return null; });
    }

    @Override
    public Measure<Double> getMaxChargingPower() throws Exception {
        return this.getOwner().handleRequest(o -> ((ChargerControlI)o).getMaxChargingPower());
    }

    


    @Override
    public Measure<Double> getCurrentPower() throws Exception {
        return this.getOwner().handleRequest(o -> ((ChargerControlI)o).getCurrentPower());
    }

   
}
