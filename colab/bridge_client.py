"""Minimal Colab heartbeat client. Reports runtime/GPU metadata only."""
import os
import time
import requests
import torch

BACKEND_URL = os.environ.get("NEXORA_BACKEND_URL", "").rstrip("/")
BRIDGE_TOKEN = os.environ.get("NEXORA_BRIDGE_TOKEN", "")

if not BACKEND_URL or not BRIDGE_TOKEN:
    raise RuntimeError("Set NEXORA_BACKEND_URL and NEXORA_BRIDGE_TOKEN in the Colab runtime environment.")

def report_once():
    gpu = torch.cuda.get_device_name(0) if torch.cuda.is_available() else "CPU"
    payload = {"gpu": gpu, "runtime": "Google Colab"}
    response = requests.post(
        f"{BACKEND_URL}/api/bridge/heartbeat",
        json=payload,
        headers={"Authorization": f"Bearer {BRIDGE_TOKEN}"},
        timeout=15,
    )
    response.raise_for_status()
    return response.json()

if __name__ == "__main__":
    while True:
        try:
            print(report_once())
        except Exception as exc:
            print("Bridge heartbeat failed:", str(exc))
        time.sleep(30)
