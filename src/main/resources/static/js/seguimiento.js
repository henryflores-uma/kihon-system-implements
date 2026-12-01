document.addEventListener("DOMContentLoaded", () => {
  "use strict";

  const formulario = document.getElementById("formSeguimiento");
  const ventaId = document.getElementById("ventaIdSeguimiento");
  const documento = document.getElementById("documentoSeguimiento");

  const errorCaja = document.getElementById("errorSeguimiento");
  const resultado = document.getElementById("resultadoSeguimiento");

  const botonGuardar = document.getElementById("guardarBoletaSeguimiento");
  const papel = resultado?.querySelector(".boleta-papel");
  let pedidoConsultado;
  let consultaActual = 0;

  const URL_ESTADO = "/api/checkout/estado";

  const formatoMoneda = new Intl.NumberFormat("es-PE", {
    style: "currency",
    currency: "PEN",
    minimumFractionDigits: 2
  });

  function dinero(valor) {
    const numero = Number(valor);
    return formatoMoneda.format(Number.isFinite(numero) ? numero : 0);
  }

  function mostrarError(mensaje) {
    if (!errorCaja) return;
    errorCaja.textContent = mensaje;
    errorCaja.hidden = false;
  }

  function limpiarError() {
    if (!errorCaja) return;
    errorCaja.textContent = "";
    errorCaja.hidden = true;
  }

  function formatearFecha(valor) {
    if (!valor) return "No definido";
    const fecha = new Date(valor);
    if (Number.isNaN(fecha.getTime())) return String(valor);
    return fecha.toLocaleString("es-PE", {
      dateStyle: "short",
      timeStyle: "short"
    });
  }

  function claseEstado(estado) {
    const normalizado = String(estado ?? "").toUpperCase();

    if (normalizado.includes("COMPLET") || normalizado.includes("CONFIRM")) {
      return "estado-confirmado";
    }

    if (normalizado.includes("ANUL") || normalizado.includes("CANCEL")) {
      return "estado-anulado";
    }

    return "estado-pendiente";
  }

  function pintarEstado(datos) {
    if (!resultado) return;

    resultado.hidden = false;

    const badge = document.getElementById("seguimientoBadge");
    const numero = document.getElementById("seguimientoNumero");
    const datosCaja = document.getElementById("seguimientoDatos");
    const detalles = document.getElementById("seguimientoDetalles");
    const instrucciones = document.getElementById("seguimientoInstrucciones");

    numero.textContent = `Pedido ${formatearCodigoVenta(datos.ventaId)}`;

    const estadoVenta = datos.estadoVenta ?? "PENDIENTE";
    const estadoPago = datos.estadoPago ?? "PENDIENTE";

    badge.textContent = estadoPago === "CONFIRMADO"
      ? "Pago confirmado"
      : "Pago pendiente";

    badge.className = "estado-badge " + claseEstado(estadoPago);

    const tarjetas = [
      { etiqueta: "Comprador", valor: datos.comprador },
      { etiqueta: "Estado del pedido", valor: estadoVenta },
      { etiqueta: "Estado del pago", valor: estadoPago },
      { etiqueta: "Forma de pago", valor: datos.formaPago ?? "No definida" },
      { etiqueta: "Total del pedido", valor: dinero(datos.total) },
      { etiqueta: "Total pagado", valor: dinero(datos.totalPagado) },
      { etiqueta: "Saldo pendiente", valor: dinero(datos.saldoPendiente) },
      { etiqueta: "Fecha del pedido", valor: formatearFecha(datos.fechaVenta) },
      { etiqueta: "Fecha límite de pago", valor: formatearFecha(datos.fechaLimitePago) }
    ];

    datosCaja.replaceChildren();

    tarjetas.forEach(info => {
      const columna = document.createElement("div");
      columna.className = "col-md-6";

      const bloque = document.createElement("div");
      bloque.style.color = "#9ca3af";
      bloque.style.fontSize = "0.8rem";

      const valor = document.createElement("div");
      valor.style.color = "#e5e7eb";
      valor.style.fontSize = "0.95rem";
      valor.style.fontWeight = "600";

      bloque.textContent = info.etiqueta;
      valor.textContent = info.valor;

      columna.append(bloque, valor);
      datosCaja.appendChild(columna);
    });

    detalles.replaceChildren();

    const items = Array.isArray(datos.detalles) ? datos.detalles : [];

    if (items.length === 0) {
      const fila = document.createElement("tr");
      const celda = document.createElement("td");
      celda.colSpan = 3;
      celda.textContent = "Sin detalles.";
      fila.appendChild(celda);
      detalles.appendChild(fila);
    } else {
      items.forEach(item => {
        const fila = document.createElement("tr");

        const concepto = document.createElement("td");
        concepto.textContent = item.nombre ?? "Artículo";

        const cantidad = document.createElement("td");
        cantidad.textContent = item.cantidad ?? 0;

        const importe = document.createElement("td");
        importe.textContent = dinero(item.subtotal);

        fila.append(concepto, cantidad, importe);
        detalles.appendChild(fila);
      });
    }

    instrucciones.textContent = datos.instruccionesPago ?? "";
    pedidoConsultado = datos;
  }

  async function consultarPedido(evento) {
    evento.preventDefault();
    const consulta = ++consultaActual;
    pedidoConsultado = null;

    limpiarError();

    if (resultado) {
      resultado.hidden = true;
    }

    const codigo = ventaId.value.trim().toUpperCase();
    const pedido = /^SK-0*([1-9][0-9]*)$/.exec(codigo)?.[1];
    const doc = String(documento.value ?? "").trim();

    if (!pedido) {
      mostrarError("Ingresa un código de pedido válido, por ejemplo SK-001.");
      return;
    }

    if (!doc) {
      mostrarError("Ingresa tu número de documento.");
      return;
    }

    const parametros = new URLSearchParams({
      ventaId: pedido,
      numeroDocumento: doc
    });

    try {
      const respuesta = await fetch(
        `${URL_ESTADO}?${parametros.toString()}`,
        {
          method: "GET",
          headers: { Accept: "application/json" },
          credentials: "same-origin"
        }
      );

      const texto = await respuesta.text();
      if (consulta !== consultaActual) return;

      let datos = null;

      if (texto) {
        try {
          datos = JSON.parse(texto);
        } catch {
          datos = null;
        }
      }

      if (!respuesta.ok) {
        const mensaje =
          datos?.message ||
          datos?.mensaje ||
          datos?.error ||
          "No se encontró el pedido. Verifica los datos ingresados.";

        mostrarError(mensaje);
        return;
      }

      pintarEstado(datos);
    } catch (error) {
      if (consulta !== consultaActual) return;
      mostrarError(
        "No fue posible consultar tu pedido. Inténtalo nuevamente."
      );
    }
  }

  botonGuardar?.addEventListener("click", () => {
    if (!pedidoConsultado || resultado.hidden || botonGuardar.disabled) return;

    const datos = pedidoConsultado;
    const valores = {
      confirmacionReferenciaProductos: "Pedido " + formatearCodigoVenta(datos.ventaId),
      confirmacionCompradorProductos: datos.comprador,
      confirmacionEstadoProductos: datos.estadoVenta,
      confirmacionFechaLimiteProductos: formatearFecha(datos.fechaLimitePago),
      confirmacionAbonoProductos: dinero(datos.totalPagado),
      confirmacionSaldoProductos: dinero(datos.saldoPendiente),
      confirmacionSubtotalProductos: dinero(datos.subtotal),
      confirmacionDescuentoProductos: descuentoBoleta(datos.descuento, dinero),
      confirmacionTotalProductos: dinero(datos.total),
      mensajeBoletaProductos: "Estado del pago: " + datos.estadoPago + "."
    };

    for (const [id, valor] of Object.entries(valores)) {
      document.getElementById(id).textContent = valor;
    }

    pintarDetallesBoleta(document.getElementById("detalleBoletaProductos"), datos.detalles, dinero);
    guardarBoletaPedido(botonGuardar, papel, formatearCodigoVenta(datos.ventaId), mostrarError);
  });

  formulario?.addEventListener("submit", consultarPedido);

  // Pre-llenar el código de pedido si viene en la URL.
  const parametrosUrl = new URLSearchParams(window.location.search);
  const pedidoUrl = parametrosUrl.get("pedido");

  if (pedidoUrl && ventaId) {
    ventaId.value = /^\d+$/.test(pedidoUrl) ? formatearCodigoVenta(pedidoUrl) : pedidoUrl;
  }
});
