// Deliberately disconnected until an authenticated Colab bridge is implemented.
export function getTrainingStatus() {
  return {
    connected: false,
    provider: "google-colab",
    state: "not_configured",
    message: "Colab bridge has not been paired with this backend."
  };
}
