# sensors.py ---------------------------------------------------------
import random, uuid
from datetime import datetime

# NB-IoT project vitals
VITAL_TYPES = ["HR", "BP", "SPO2", "TEMP"]

def simulate_vital_reading(gateway, wearable, vital):
    """Return a dict with a single vital-sign measurement."""
    if vital == "HR":                 # beats-per-minute
        value = random.gauss(75, 8)
    elif vital == "BP":               # systolic mmHg (simple demo)
        value = random.gauss(120, 12)
    elif vital == "SPO2":             # %
        value = random.uniform(92, 100)
    elif vital == "TEMP":             # skin temp °C
        value = random.uniform(32.0, 37.5)
    else:
        value = None

    return {
        "id":        str(uuid.uuid4()),
        "timestamp": datetime.utcnow()
                         .isoformat(timespec="milliseconds") + "Z",
        "deviceId":  f"sensor-{gateway}-{wearable}",
        "gatewayId": f"g-{gateway}",
        "vitalType": vital,
        "value":     round(value, 2)
    }
