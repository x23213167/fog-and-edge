# plot_data.py  ── NB-IoT project version
import pandas as pd
import matplotlib.pyplot as plt

CSV      = "nbiot_vital_telemetry.csv"
DEVICEID = "sensor-0-0"   # pick the wearable you want
VITAL    = "BP"           # HR, BP, SPO2, TEMP

df = pd.read_csv(CSV, parse_dates=["timestamp"])
mask = (df["deviceId"] == DEVICEID) & (df["vitalType"] == VITAL)
series = df.loc[mask].sort_values("timestamp")

plt.figure(figsize=(10, 5))
plt.plot(series["timestamp"], series["value"], marker="o")
plt.title(f"{VITAL} readings – {DEVICEID}")
plt.xlabel("Timestamp")
plt.ylabel("Value")
plt.xticks(rotation=45)
plt.grid(True)
plt.tight_layout()
plt.savefig(f"{DEVICEID}_{VITAL}.png")
plt.show()
