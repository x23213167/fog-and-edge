# devices.py ---------------------------------------------------------
# Creates one simulation module, one IoT Edge gateway (g-0)
# and 4 wearable-sensor devices (sensor-0-0 … sensor-0-3).

from azure.iot.hub import IoTHubRegistryManager

SERVICE_CONNECTION_STRING = "HostName=x23424427.azure-devices.net;SharedAccessKeyName=iothubowner;SharedAccessKey=JAlOqOTsNR/f27plsHTbQKHkdz2scnizoAIoTDolRCI="

NUM_GATEWAYS      = 1        # g-0
WEARABLES_PER_GW  = 4        # sensor-0-0 … sensor-0-3

registry = IoTHubRegistryManager(SERVICE_CONNECTION_STRING)

def create_device(device_id, edge=False):
    try:
        registry.get_device(device_id)
        print(f"{device_id} exists.")
    except Exception:
        registry.create_device_with_sas(device_id, None, None, "enabled")
        print(f"{device_id} created.")

    if edge:                                # mark as IoT Edge
        twin = { "properties": { "desired": { "capabilities": { "iotEdge": True }}}}
        registry.update_twin(device_id, twin, "*")

def tag_parent(child_id, parent_id):
    twin_patch = { "tags": { "parent": parent_id }}
    registry.update_twin(child_id, twin_patch, "*")

# 1) simulation control module (for convenience)
create_device("simulateModule"); tag_parent("simulateModule", "none")

# 2) edge gateway
create_device("g-0", edge=True)

# 3) wearable sensors
for idx in range(WEARABLES_PER_GW):
    dev_id = f"sensor-0-{idx}"
    create_device(dev_id)
    tag_parent(dev_id, "g-0")
