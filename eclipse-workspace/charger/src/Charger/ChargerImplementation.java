package Charger;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.alasca.physical_data.SignalData;

public class ChargerImplementation
        implements ChargerControlI, ChargerUserI {

    public static enum ChargerState {
        OFF, IDLE, CHARGING, SUSPENDED
    }

    protected ChargerState currentState;
    protected double currentPower;

    public static final Measure<Double> MAX_POWER =
            new Measure<>(65.0, MeasurementUnit.WATTS);

    public ChargerImplementation() {
        this.currentState = ChargerState.OFF;
        this.currentPower = 0.0;
    }


    @Override
    public boolean isCharging() throws Exception {
        return this.currentState == ChargerState.CHARGING;
    }

    @Override
    public void startCharging(Measure <Double> requestedPower) throws Exception {
        if (!this.isPluggedIn())
            throw new Exception("Cannot start charging: charger is unplugged.");

        this.currentState = ChargerState.CHARGING;
        this.currentPower = Math.min(requestedPower.getData(), MAX_POWER.getData());
        this.trace("[HEM] Démarrage de la charge à " + this.currentPower + " W\n");
    }

    @Override
    public void stopCharging() throws Exception {
        if (this.currentState == ChargerState.CHARGING) {
            this.currentState = ChargerState.SUSPENDED;
            this.currentPower = 0.0;
            this.trace("[HEM] Charge suspendue.\n");
        }
    }

    @Override
    public Measure<Double> getMaxChargingPower() throws Exception {
        return MAX_POWER;
    }

    

    @Override
    public Measure<Double> getCurrentPower() throws Exception {
        return new Measure<>(this.currentPower, MeasurementUnit.WATTS);
    }

    
   

    
    // Utilisateur 

    @Override
    public boolean isPluggedIn() throws Exception {
        return this.currentState != ChargerState.OFF;
    }

    @Override
    public void plugin() throws Exception {
        if (!this.isPluggedIn()) {
            this.currentState = ChargerState.IDLE;
            this.trace("[USER] Chargeur branché.\n");
        }
    }

    @Override
    public void plugout() throws Exception {
        if (this.isPluggedIn()) {
            this.currentState = ChargerState.OFF;
            this.currentPower = 0.0;
            this.trace("[USER] Chargeur débranché.\n");
        }
    }

    
    protected void trace(String msg) {
        System.out.print("[SmartCharger] " + msg);
    }
}
