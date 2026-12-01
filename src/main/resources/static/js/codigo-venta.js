function formatearCodigoVenta(id) {
  return id == null ? "—" : "SK-" + String(id).padStart(3, "0");
}
