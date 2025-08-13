# main.py ------------------------------------------------------------
import time, json, csv, os
from azure.iot.device import IoTHubDeviceClient, Message
from sensors import simulate_vital_reading, VITAL_TYPES

CONNECTION_STRING = "HostName=x23424427.azure-devices.net;DeviceId=simulateModule;SharedAccessKey=M3aJ/IACcLhThntdvqA9dVtkP55nKfUPZCMIMLDcrWk="

NUM_GATEWAYS      = 1          # matches devices.py
WEARABLES_PER_GW  = 4          # four sensors per gateway
CSV_FILE          = "nbiot_vital_telemetry.csv"

def init_csv():
    if not os.path.exists(CSV_FILE):
        with open(CSV_FILE, "w", newline="") as f:
            csv.writer(f).writerow(
                ["timestamp","deviceId","vitalType","gatewayId","value"])

def append_csv(rec):
    with open(CSV_FILE, "a", newline="") as f:
        csv.writer(f).writerow(
            [rec["timestamp"], rec["deviceId"],
             rec["vitalType"], rec["gatewayId"], rec["value"]])

def main():
    client = IoTHubDeviceClient.create_from_connection_string(CONNECTION_STRING)
    init_csv()
    print("NB-IoT telemetry simulation started…  Ctrl-C to stop.")

    try:
        while True:
            for g in range(NUM_GATEWAYS):
                for w in range(WEARABLES_PER_GW):
                    for vital in VITAL_TYPES:
                        reading = simulate_vital_reading(g, w, vital)
                        append_csv(reading)
                        msg = Message(json.dumps(reading))

                        # example custom property for tachycardia
                        if vital == "HR" and reading["value"] > 110:
                            msg.custom_properties["tachycardia"] = "true"
                        client.send_message(msg)
            time.sleep(0.5)   # 0.5-second sensor cadence
    except KeyboardInterrupt:
        print("Cancelled by user.")
    finally:
        client.shutdown()

if __name__ == "__main__":
    main()
