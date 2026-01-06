package Charger;

import Charger_connections.ChargerControlConnector;
import Charger_connections.ChargerControlOutboundPort;
import Charger_connections.ChargerUserConnector;
import Charger.Device;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.components.AbstractComponent;
import fr.sorbonne_u.components.annotations.RequiredInterfaces;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.components.exceptions.ComponentStartException;

@RequiredInterfaces(required = {
        ChargerControlCI.class,
        ChargerUserCI.class
})
public class ChargerUnitTester extends AbstractComponent {

    protected ChargerControlOutboundPort controlPort;
    protected ChargerUserOutboundPort userPort;

    protected Device device;

    protected ChargerUnitTester() throws Exception {
        super(1, 0);

        this.tracer.get().setTitle("SmartCharger Tester");
        this.tracer.get().setRelativePosition(2, 1);
        this.toggleTracing();
    }

    @Override
    public synchronized void start() throws ComponentStartException {
        super.start();
        try {
            this.controlPort = new ChargerControlOutboundPort(this);
            this.userPort = new ChargerUserOutboundPort(this);

            this.controlPort.publishPort();
            this.userPort.publishPort();

            this.doPortConnection(
                    this.controlPort.getPortURI(),
                    Charger.CONTROL_INBOUND_PORT_URI,
                    ChargerControlConnector.class.getCanonicalName());

            this.doPortConnection(
                    this.userPort.getPortURI(),
                    Charger.USER_INBOUND_PORT_URI,
                    ChargerUserConnector.class.getCanonicalName());

            this.device = new Device(50.0);

        } catch (Exception e) {
            throw new ComponentStartException(e);
        }
    }

    @Override
    public synchronized void execute() throws Exception {
        super.execute();

        this.traceMessage("\n=== Début du test SmartCharger ===\n");

        // Test 1 : état initial
        if (!this.userPort.isPluggedIn() && !this.controlPort.isCharging()) {
            this.traceMessage("Test 1 OK : chargeur OFF au démarrage.\n");
        } else {
            this.traceMessage("Test 1 ERREUR : état initial incorrect.\n");
        }

        // Test 2 : tentative de charge sans branchement
        this.traceMessage("Test 2 : startCharging sans plug-in...\n");
        try {
            this.controlPort.startCharging(
                    new Measure<>(30.0));
            this.traceMessage("Test 2 ERREUR : aucune exception.\n");
        } catch (Exception e) {
            this.traceMessage("Test 2 OK : exception attendue.\n");
        }

        // Test 3 : branchement
        this.traceMessage("Test 3 : branchement du chargeur...\n");
        this.userPort.plugin();

        if (this.userPort.isPluggedIn()) {
            this.traceMessage("Test 3 OK : chargeur branché.\n");
        } else {
            this.traceMessage("Test 3 ERREUR : plug-in échoué.\n");
        }

        // Test 4 : décision du device + démarrage de la charge
        this.traceMessage("Test 4 : décision de l’appareil utilisateur...\n");
        if (this.device.shouldCharge()) {
            Measure<Double> requested =
                    this.device.decideRequestedPower();
            this.controlPort.startCharging(requested);
        }

        if (this.controlPort.isCharging()) {
            this.traceMessage("Test 4 OK : charge démarrée.\n");
        } else {
            this.traceMessage("Test 4 ERREUR : charge non démarrée.\n");
        }

        // Test 5 : arrêt de la charge
        this.traceMessage("Test 5 : arrêt de la charge...\n");
        this.controlPort.stopCharging();

        if (!this.controlPort.isCharging()) {
            this.traceMessage("Test 5 OK : charge arrêtée.\n");
        } else {
            this.traceMessage("Test 5 ERREUR : charge encore active.\n");
        }

        // Test 6 : reprise via décision du device
        this.traceMessage("Test 6 : reprise de la charge...\n");
        if (this.device.shouldCharge()) {
            Measure<Double> requested =
                    this.device.decideRequestedPower();
            this.controlPort.startCharging(requested);
        }

        if (this.controlPort.isCharging()) {
            this.traceMessage("Test 6 OK : reprise réussie.\n");
        } else {
            this.traceMessage("Test 6 ERREUR : reprise échouée.\n");
        }

        // Test 7 : débranchement
        this.traceMessage("Test 7 : débranchement du chargeur...\n");
        this.userPort.plugout();

        if (!this.userPort.isPluggedIn()
                && !this.controlPort.isCharging()) {
            this.traceMessage("Test 7 OK : arrêt et débranchement.\n");
        } else {
            this.traceMessage("Test 7 ERREUR : état incohérent.\n");
        }

        this.traceMessage("Test 8 : puissance en cours de charge...\n");

        this.userPort.plugin();

        if (this.device.shouldCharge()) {
            Measure<Double> requested = this.device.decideRequestedPower();
            this.controlPort.startCharging(requested);
        }

        Measure<Double> power = this.controlPort.getCurrentPower();
        this.traceMessage(
            "Test 8 OK : puissance pendant charge = "
            + power.getData() + " W\n");
		this.traceMessage("=== Fin du test Charger ===\n");
    }

    @Override
    public synchronized void finalise() throws Exception {
        try {
            this.doPortDisconnection(this.controlPort.getPortURI());
            this.doPortDisconnection(this.userPort.getPortURI());
        } catch (Exception e) {
            this.traceMessage(
                    "Erreur de déconnexion : "
                    + e.getMessage() + "\n");
        }
        super.finalise();
    }

    @Override
    public synchronized void shutdown()
            throws ComponentShutdownException {
        try {
            if (this.controlPort.isPublished())
                this.controlPort.unpublishPort();
            if (this.userPort.isPublished())
                this.userPort.unpublishPort();
        } catch (Exception e) {
            throw new ComponentShutdownException(e);
        }
        super.shutdown();
    }
}
