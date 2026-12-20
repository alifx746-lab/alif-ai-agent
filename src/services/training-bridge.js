let latest = {
  connected: false,
  provider: "google-colab",
  state: "not_configured",
  lastSeen: null,
  gpu: null,
  runtime: null
};

export function recordHeartbeat(payload) {
  latest = {
    connected: true,
    provider: "google-colab",
    state: "connected",
    lastSeen: new Date().toISOString(),
    gpu: typeof payload.gpu === "string" ? payload.gpu.slice(0, 120) : null,
    runtime: typeof payload.runtime === "string" ? payload.runtime.slice(0, 80) : null
  };
  return latest;
}

export function getTrainingStatus() {
  if (latest.lastSeen && Date.now() - Date.parse(latest.lastSeen) > 90000) {
    return { ...latest, connected: false, state: "disconnected" };
  }
  return latest;
}
