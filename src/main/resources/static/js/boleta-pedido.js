function descuentoBoleta(importe, dinero) {
  return (importe > 0 ? "− " : "") + dinero(importe);
}

function pintarDetallesBoleta(tabla, detalles, dinero) {
  tabla.replaceChildren();

  if (!detalles?.length) {
    const celda = tabla.insertRow().insertCell();
    celda.colSpan = 4;
    celda.textContent = "No se recibieron detalles del pedido.";
    return;
  }

  for (const detalle of detalles) {
    const fila = tabla.insertRow();
    const valores = [
      detalle.nombre ?? "Artículo",
      (detalle.cantidad ?? 0) + " × " + dinero(detalle.precioUnitario ?? 0),
      descuentoBoleta(detalle.descuento ?? 0, dinero),
      dinero(detalle.subtotal ?? 0)
    ];

    for (const valor of valores) {
      fila.insertCell().textContent = valor;
    }
  }
}

async function guardarBoletaPedido(boton, papel, codigoPedido, mostrarError) {
  if (!papel || boton.disabled) return;

  boton.disabled = true;
  boton.textContent = "Preparando PDF…";

  try {
    await document.fonts.ready;
    await window.html2pdf().set({
      filename: "boleta-pedido-" + codigoPedido + ".pdf",
      margin: 12,
      jsPDF: { unit: "mm", format: "a4", orientation: "portrait" },
      html2canvas: { scale: 2, backgroundColor: "#ffffff", logging: false },
      image: { type: "png" },
      pagebreak: { mode: ["css"], avoid: [".boleta-cabecera", ".boleta-datos", "tr"] }
    }).from(papel).save();
  } catch {
    mostrarError("No se pudo guardar el PDF. Inténtalo nuevamente.");
  } finally {
    boton.disabled = false;
    boton.textContent = "Guardar PDF";
  }
}
