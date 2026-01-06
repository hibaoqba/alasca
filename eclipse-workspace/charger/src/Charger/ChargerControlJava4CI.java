package Charger;

import fr.sorbonne_u.components.interfaces.OfferedCI;
import fr.sorbonne_u.components.interfaces.RequiredCI;

public interface ChargerControlJava4CI 
extends     OfferedCI, RequiredCI 
{
    public double getMaxChargingPowerJava4() throws Exception;

    
    public double getCurrentPowerJava4() throws Exception;
    
}