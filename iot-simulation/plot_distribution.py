# plot_distribution.py  ── NB-IoT project version
import pandas as pd
import matplotlib.pyplot as plt

CSV = "nbiot_vital_telemetry.csv"
VITAL = "TEMP"          # choose HR, BP, SPO2 or TEMP

df = pd.read_csv(CSV, parse_dates=["timestamp"])
vital_df = df[df["vitalType"] == VITAL]

plt.figure(figsize=(8, 5))
plt.hist(vital_df["value"], bins=10, edgecolor="black")
plt.title(f"Distribution of {VITAL} values")
plt.xlabel("Value")
plt.ylabel("Frequency")
plt.tight_layout()
plt.savefig(f"{VITAL.lower()}_distribution.png")
plt.show()
