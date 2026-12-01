
function descuentoBoleta(importe, dinero) {
  return (importe > 0 ? "− " : "") + dinero(importe);
}

function obtenerValorPromocion(detalle, dinero) {
  const tipo = detalle.promocionTipo;
  const valor = detalle.promocionValor;

  if (tipo === "PORCENTAJE" && valor != null) {
    return `${valor} %`;
  }

  if (tipo === "MONTO_FIJO" && valor != null) {
    return dinero(valor);
  }

  if (tipo && valor != null) {
    return `${tipo}: ${valor}`;
  }

  if (tipo) {
    return tipo;
  }

  return "—";
}

function obtenerDescripcionPromocion(detalle, dinero) {
  const tienePromocion =
    detalle.promocionId != null ||
    Boolean(detalle.promocionNombre);

  if (!tienePromocion) {
    return "Sin promoción aplicada";
  }

  const nombre = detalle.promocionNombre || "Promoción aplicada";
  const valor = obtenerValorPromocion(detalle, dinero);

  return `${nombre} (${valor})`;
}

function pintarDetallesBoleta(tabla, detalles, dinero) {
  if (!tabla) return;

  tabla.replaceChildren();

  if (!detalles?.length) {
    const celda = tabla.insertRow().insertCell();
    celda.colSpan = 5;
    celda.textContent = "No se recibieron detalles del pedido.";
    return;
  }

  for (const detalle of detalles) {
    const fila = tabla.insertRow();

    const valores = [
      detalle.nombre ?? "Artículo",
      (detalle.cantidad ?? 0) + " × " + dinero(detalle.precioUnitario ?? 0),
      obtenerDescripcionPromocion(detalle, dinero),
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
      jsPDF: {
        unit: "mm",
        format: "a4",
        orientation: "portrait"
      },
      html2canvas: {
        scale: 2,
        backgroundColor: "#ffffff",
        logging: false
      },
      image: {
        type: "png"
      },
      pagebreak: {
        mode: ["css"],
        avoid: [".boleta-cabecera", ".boleta-datos", "tr"]
      }
    }).from(papel).save();

  } catch {
    mostrarError("No se pudo guardar el PDF. Inténtalo nuevamente.");

  } finally {
    boton.disabled = false;
    boton.textContent = "Guardar PDF";
  }
}
