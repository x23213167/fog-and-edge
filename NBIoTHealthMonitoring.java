package org.fog.test.perfeval;

import java.util.*;
import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.power.PowerHost;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;
import org.cloudbus.cloudsim.sdn.overbooking.*;
import org.fog.application.*;
import org.fog.application.selectivity.FractionalSelectivity;
import org.fog.entities.*;
import org.fog.placement.*;
import org.fog.policy.AppModuleAllocationPolicy;
import org.fog.scheduler.StreamOperatorScheduler;
import org.fog.utils.*;
import org.fog.utils.distribution.DeterministicDistribution;

public class NBIoTHealthMonitoring {                       

    static List<FogDevice> fogDevices = new ArrayList<>();
    static List<Sensor> sensors       = new ArrayList<>();
    static List<Actuator> actuators   = new ArrayList<>();

    /* new sensor set (4 items) ------------------------------------ */
    static String[] sensorTypes = {"HR", "BP", "SPO2", "TEMP"};
    static int      numSensors  = sensorTypes.length;

    private static boolean CLOUD = false;  // unchanged toggle

    /* -------------------------------------------------------------- */
    public static void main(String[] args) {
        Log.printLine("Starting NB-IoT Health-Monitoring Simulation...");
        try {
            Log.disable();
            CloudSim.init(1, Calendar.getInstance(), false);

            FogBroker broker = new FogBroker("broker");
            String appId = "nbiot_health";

            Application app = createApplication(appId, broker.getId());
            app.setUserId(broker.getId());

            createFogDevices(broker.getId(), appId);

            ModuleMapping map = ModuleMapping.createModuleMapping();
            for (FogDevice d : fogDevices)
                if (d.getName().startsWith("m-"))
                    map.addModuleToDevice("edge_classifier", d.getName());  // ← renamed

            if (!CLOUD)
                for (FogDevice d : fogDevices)
                    if (d.getName().startsWith("d-"))
                        map.addModuleToDevice("fog_aggregator", d.getName()); // ← renamed

            map.addModuleToDevice("ui", "cloud");                           // ← renamed

            if (CLOUD) {                                   // unchanged logic
                map.addModuleToDevice("edge_classifier", "cloud");
                map.addModuleToDevice("fog_aggregator", "cloud");
            }

            Controller controller = new Controller("master-controller",
                    fogDevices, sensors, actuators);

            if (CLOUD)
                controller.submitApplication(
                        app, new ModulePlacementMapping(fogDevices, app, map));
            else
                controller.submitApplication(
                        app, new ModulePlacementEdgewards(
                                fogDevices, sensors, actuators, app, map));

            TimeKeeper.getInstance().setSimulationStartTime(
                    Calendar.getInstance().getTimeInMillis());

            CloudSim.startSimulation();
            CloudSim.stopSimulation();

            Log.printLine("NB-IoT Health-Monitoring Simulation finished!");
        } catch (Exception e) {
            e.printStackTrace();
            Log.printLine("Error in simulation");
        }
    }

    /* ---------- physical topology (unchanged except sensor loop) ------------ */
    private static void createFogDevices(int userId, String appId) {

        FogDevice cloud = createFogDevice("cloud", 44800, 40000,
                10000, 10000, 0, 0.01, 1648, 1332);
        cloud.setParentId(-1); fogDevices.add(cloud);

        FogDevice proxy = createFogDevice("proxy-server", 2800, 4000,
                10000, 10000, 1, 0, 107.339, 83.4333);
        proxy.setParentId(cloud.getId());
        proxy.setUplinkLatency(100); fogDevices.add(proxy);

        FogDevice router = createFogDevice("d-0", 2800, 4000,
                10000, 10000, 2, 0, 107.339, 83.4333);
        router.setParentId(proxy.getId());
        router.setUplinkLatency(2);  fogDevices.add(router);

        /* loop over new 4-element sensorTypes array ---------------- */
        for (int i = 0; i < numSensors; i++) {
            String id   = "0-" + i;
            FogDevice w = createFogDevice("m-" + id, 500, 1000,
                    10000, 10000, 3, 0, 87.53, 82.44);
            w.setParentId(router.getId());
            w.setUplinkLatency(2); fogDevices.add(w);

            Sensor s = new Sensor("s-" + id, sensorTypes[i],
                    userId, appId, new DeterministicDistribution(5));
            s.setGatewayDeviceId(w.getId());
            s.setLatency(1.0); sensors.add(s);

            Actuator a = new Actuator("alert-" + id, userId, appId, "ALERT_CONTROL");
            a.setGatewayDeviceId(w.getId());
            a.setLatency(1); actuators.add(a);
        }
    }

    /* ---------- application DAG (module names adjusted) ---------------------- */
    private static Application createApplication(String appId, int userId) {

        Application app = Application.createApplication(appId, userId);

        app.addAppModule("edge_classifier", 10);   // ← renamed
        app.addAppModule("fog_aggregator",  10);   // ← renamed
        app.addAppModule("ui",              10);   // ← renamed

        for (String st : sensorTypes) {
            app.addAppEdge(st, "edge_classifier",
                    100, 200, st, Tuple.UP, AppEdge.SENSOR);
            app.addTupleMapping("edge_classifier", st,
                    "PROCESSED_DATA", new FractionalSelectivity(1.0));
        }

        app.addAppEdge("edge_classifier", "fog_aggregator",
                50, 100, "PROCESSED_DATA", Tuple.UP, AppEdge.MODULE);
        app.addTupleMapping("fog_aggregator", "PROCESSED_DATA",
                "ANALYSIS_REPORT", new FractionalSelectivity(1.0));
        app.addTupleMapping("fog_aggregator", "PROCESSED_DATA",
                "ANOMALY_ALERT",   new FractionalSelectivity(0.1));

        app.addAppEdge("fog_aggregator", "ui",
                10, 50, "ANALYSIS_REPORT", Tuple.UP,   AppEdge.MODULE);
        app.addAppEdge("fog_aggregator", "ALERT_CONTROL",
                10, 50, "ANOMALY_ALERT",   Tuple.DOWN, AppEdge.ACTUATOR);

        List<AppLoop> loops = new ArrayList<>();
        loops.add(new AppLoop(Arrays.asList(
                "edge_classifier", "fog_aggregator", "ui")));
        loops.add(new AppLoop(Arrays.asList(
                "fog_aggregator", "ALERT_CONTROL")));
        app.setLoops(loops);

        return app;
    }

    /* ---------- helper identical to original --------------------------------- */
    private static FogDevice createFogDevice(String name,long mips,int ram,
            long upBw,long downBw,int level,double rate,double busy,double idle) {

        List<Pe> peList = new ArrayList<>();
        peList.add(new Pe(0, new PeProvisionerOverbooking(mips)));

        int hostId = FogUtils.generateEntityId();
        PowerHost host = new PowerHost(
                hostId, new RamProvisionerSimple(ram),
                new BwProvisionerOverbooking(10000),
                1000000, peList,
                new StreamOperatorScheduler(peList),
                new FogLinearPowerModel(busy, idle));

        List<Host> hostList = new ArrayList<>(); hostList.add(host);

        FogDeviceCharacteristics ch = new FogDeviceCharacteristics(
                "x86","Linux","Xen",host,10.0,3.0,0.05,0.001,0);

        try {
            return new FogDevice(name, ch,
                    new AppModuleAllocationPolicy(hostList),
                    new LinkedList<Storage>(),
                    10, upBw, downBw, 0, rate);
        } catch (Exception e) { e.printStackTrace(); return null; }
    }
}
