# plot_all.py  ── NB-IoT project version
import pandas as pd
import matplotlib.pyplot as plt

CSV = "nbiot_vital_telemetry.csv"

df = pd.read_csv(CSV, parse_dates=["timestamp"])
vitals = df["vitalType"].unique()

plt.figure(figsize=(12, 6))
for v in vitals:
    subset = df[df["vitalType"] == v].sort_values("timestamp")
    plt.plot(subset["timestamp"], subset["value"],
             marker="o", linestyle="-", label=v)

plt.title("All vital signs over time")
plt.xlabel("Timestamp")
plt.ylabel("Value")
plt.xticks(rotation=45)
plt.legend()
plt.grid(True)
plt.tight_layout()
plt.savefig("all_sensors.png")
plt.show()
