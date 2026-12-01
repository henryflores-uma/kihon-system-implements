
document.addEventListener("DOMContentLoaded", () => {
  "use strict";

  // =========================================================
  // ELEMENTOS DEL DOM
  // =========================================================

  const dialogo = document.getElementById("compraProductos");
  const botonAbrir = document.getElementById("abrirCompraProductos");
  const botonesCerrar = document.querySelectorAll("[data-cerrar-carrito]");

  const listaCarrito = document.getElementById("listaCompraProductos");
  const itemsCarrito = document.getElementById("itemsCompraProductos");
  const carritoVacio = document.getElementById("carritoProductosVacio");
  const plantillaItem = document.getElementById("plantillaItemCompra");

  const formulario = document.getElementById("datosCompraProductos");
  const botonContinuar = document.getElementById("continuarCompraProductos");
  const botonVolver = document.getElementById("volverCompraProductos");
  const botonFinalizar = document.getElementById("finalizarCompraProductos");

  const contadorCarrito = document.querySelector(".carrito-contador");
  const unidadesCarrito = document.getElementById("unidadesCompraProductos");
  const subtotalCarrito = document.getElementById("subtotalCompraProductos");
  const descuentoCarrito = document.getElementById("descuentoCompraProductos");
  const totalCarrito = document.getElementById("totalCompraProductos");
  const estadoCotizacionCarrito = document.getElementById("estadoCotizacionCarrito");

  const resumenCarrito = document.getElementById("resumenCarritoProductos");
  const promocionesCarrito = document.getElementById(
    "promocionesCarritoProductos"
  );

  const paso = document.getElementById("pasoCompraProductos");
  const titulo = document.getElementById("tituloCompraProductos");

  const seccionParticipantes = document.getElementById(
    "seccionParticipantesCompraProductos"
  );

  const contenedorParticipantes = document.getElementById(
    "participantesCompraProductos"
  );

  const montoPago = document.getElementById("montoPagoProductos");
  const errorCheckout = document.getElementById("errorCheckoutProductos");

  // Resumen del pedido en el paso de pago
  const resumenItems = document.getElementById("resumenItemsProductos");
  const resumenSubtotal = document.getElementById("resumenSubtotalProductos");
  const resumenPedido = document.getElementById("resumenPedidoProductos");
  const resumenDescuento = document.getElementById("resumenDescuentoProductos");
  const resumenTotal = document.getElementById("resumenTotalProductos");
  const enlaceSeguimiento = document.getElementById("enlaceSeguimientoProductos");

  // Comprobante
  const confirmacion = document.getElementById("boletaCompraProductos");
  const botonImprimir = document.getElementById("imprimirBoletaProductos");
  const botonGuardarBoleta = document.getElementById("guardarBoletaProductos");

  const confirmacionReferencia = document.getElementById(
    "confirmacionReferenciaProductos"
  );

  const confirmacionEstado = document.getElementById(
    "confirmacionEstadoProductos"
  );

  const confirmacionFechaLimite = document.getElementById(
    "confirmacionFechaLimiteProductos"
  );

  const confirmacionSubtotal = document.getElementById("confirmacionSubtotalProductos");
  const confirmacionDescuento = document.getElementById("confirmacionDescuentoProductos");
  const confirmacionTotal = document.getElementById(
    "confirmacionTotalProductos"
  );

  const confirmacionAbono = document.getElementById(
    "confirmacionAbonoProductos"
  );

  const confirmacionSaldo = document.getElementById(
    "confirmacionSaldoProductos"
  );

  const detalleConfirmacion = document.getElementById(
    "detalleBoletaProductos"
  );

  const mensajeConfirmacion = document.getElementById(
    "mensajeBoletaProductos"
  );

  const camposComprador = {
    tipoDocumento: document.getElementById("tipoDocumentoComprador"),
    numeroDocumento: document.getElementById("numeroDocumentoComprador"),
    nombre: document.getElementById("nombreComprador"),
    apellido: document.getElementById("apellidoComprador"),
    fechaNacimiento: document.getElementById("fechaNacimientoComprador"),
    correo: document.getElementById("correoComprador"),
    telefono: document.getElementById("telefonoComprador")
  };

  // =========================================================
  // CONFIGURACIÓN
  // =========================================================

  const carrito = new Map();
  const controlesParticipantes = new Map();

  const URL_CHECKOUT = "/api/checkout";
  const URL_COTIZAR = "/api/checkout/cotizar";
  const URL_TIPOS_DOCUMENTO = "/api/tipos-documento";
  const URL_BUSCAR_PERSONA = "/api/personas/buscar-documento";

  let tiposDocumento = [];
  let enviando = false;
  let pasoActual = 1;
  let cotizacionActual = null;
  let claveCotizacionActual = "";

  // Control centralizado de las solicitudes de cotización.
  let solicitudCotizacion = null;
  let controladorCotizacion = null;
  let claveSolicitudCotizacion = "";
  let identificadorCotizacion = 0;

  // Identifica las solicitudes de búsqueda de cada campo.
  const solicitudesPersona = new WeakMap();

  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;

  const csrfHeader = document.querySelector(
    'meta[name="_csrf_header"]'
  )?.content;

  const formatoMoneda = new Intl.NumberFormat("es-PE", {
    style: "currency",
    currency: "PEN",
    minimumFractionDigits: 2
  });

  // =========================================================
  // UTILIDADES
  // =========================================================

  function normalizarTexto(valor) {
    return String(valor ?? "").trim().replace(/\s+/g, " ");
  }

  function obtenerPrecio(valor) {
    const numero = Number(valor);

    return Number.isFinite(numero) && numero >= 0
      ? numero
      : 0;
  }

  function dinero(valor) {
    return formatoMoneda.format(obtenerPrecio(valor));
  }

  function mostrarError(mensaje) {
    if (!errorCheckout) return;

    errorCheckout.textContent = mensaje;
    errorCheckout.hidden = false;
  }

  function limpiarError() {
    if (!errorCheckout) return;

    errorCheckout.textContent = "";
    errorCheckout.hidden = true;
  }

  function mostrarAviso(mensaje) {
    window.alert(mensaje);
  }

  function invalidarCotizacion() {
    identificadorCotizacion++;

    controladorCotizacion?.abort();

    controladorCotizacion = null;
    solicitudCotizacion = null;
    claveSolicitudCotizacion = "";

    cotizacionActual = null;
    claveCotizacionActual = "";
  }

  function obtenerDescripcionPromocion(item) {
    const tienePromocion =
      item.promocionId != null ||
      Boolean(item.promocionNombre);

    if (!tienePromocion) {
      return "Sin promoción aplicada";
    }

    const nombre = item.promocionNombre || "Promoción aplicada";
    const tipo = String(item.promocionTipo ?? "").toUpperCase();
    const valor = item.promocionValor;

    let descripcion = nombre;

    if (tipo === "PORCENTAJE" && valor != null) {
      descripcion += ` (${valor} %)`;
    } else if (tipo === "MONTO_FIJO" && valor != null) {
      descripcion += ` (${dinero(valor)})`;
    } else if (tipo && valor != null) {
      descripcion += ` (${tipo}: ${valor})`;
    } else if (tipo) {
      descripcion += ` (${tipo})`;
    }

    return descripcion;
  }

  // =========================================================
  // PASOS DEL CHECKOUT
  // =========================================================

  function mostrarPaso(numero) {
    pasoActual = numero;

    if (listaCarrito) {
      listaCarrito.hidden = numero !== 1;
    }

    if (formulario) {
      formulario.hidden = numero !== 2;
    }

    if (resumenCarrito) {
      resumenCarrito.hidden = numero !== 1;
    }

    if (resumenPedido) {
      resumenPedido.hidden = numero !== 2;
    }

    if (confirmacion) {
      confirmacion.hidden = numero !== 3;
    }

    if (paso) {
      paso.textContent = `Paso ${numero} de 3`;
    }

    if (titulo) {
      const titulos = {
        1: "Carrito de compras",
        2: "Datos del comprador y pago",
        3: "Pedido registrado"
      };

      titulo.textContent = titulos[numero];
    }

    limpiarError();

    if (numero === 2) {
      actualizarParticipantes();
      actualizarResumenPedido(true).catch(error => {
        mostrarError(
          error.message ||
          "No fue posible calcular el total del pedido."
        );
      });
    }

    if (numero === 3) {
      if (botonFinalizar) {
        botonFinalizar.disabled = true;
      }
    } else if (!enviando && botonFinalizar) {
      botonFinalizar.disabled = false;
      botonFinalizar.textContent = "Registrar pedido";
    }
  }

  // =========================================================
  // TIPOS DE DOCUMENTO
  // =========================================================

  function obtenerTipoDocumento(id) {
    return tiposDocumento.find(
      tipo => Number(tipo.id) === Number(id)
    );
  }

  function normalizarNombreTipo(nombre) {
    return String(nombre ?? "")
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .trim()
      .toUpperCase();
  }

  function poblarSelectDocumento(select) {
    if (!select) return;

    const valorAnterior = select.value;

    select.replaceChildren();

    const opcionInicial = document.createElement("option");
    opcionInicial.value = "";
    opcionInicial.textContent = "Selecciona un documento";

    select.appendChild(opcionInicial);

    tiposDocumento.forEach(tipo => {
      const opcion = document.createElement("option");

      opcion.value = String(tipo.id);
      opcion.textContent = tipo.nombre;

      select.appendChild(opcion);
    });

    if (
      tiposDocumento.some(
        tipo => String(tipo.id) === valorAnterior
      )
    ) {
      select.value = valorAnterior;
    }

    select.disabled = tiposDocumento.length === 0;
  }

  async function cargarTiposDocumento() {
    const respuesta = await fetch(URL_TIPOS_DOCUMENTO, {
      method: "GET",
      headers: {
        Accept: "application/json"
      },
      credentials: "same-origin"
    });

    if (!respuesta.ok) {
      throw new Error(
        "No fue posible cargar los tipos de documento."
      );
    }

    const datos = await respuesta.json();

    if (!Array.isArray(datos)) {
      throw new Error(
        "La respuesta de tipos de documento no es válida."
      );
    }

    tiposDocumento = datos
      .filter(tipo =>
        tipo &&
        Number.isInteger(Number(tipo.id)) &&
        Number(tipo.id) > 0 &&
        normalizarTexto(tipo.nombre)
      )
      .sort((a, b) => Number(a.id) - Number(b.id));

    if (tiposDocumento.length === 0) {
      throw new Error(
        "No existen tipos de documento registrados."
      );
    }

    poblarSelectDocumento(camposComprador.tipoDocumento);

    controlesParticipantes.forEach(control => {
      poblarSelectDocumento(control.tipoDocumento);
    });

    actualizarConfiguracionDocumento(
      camposComprador.tipoDocumento,
      camposComprador.numeroDocumento,
      true
    );

    controlesParticipantes.forEach(control => {
      actualizarConfiguracionDocumento(
        control.tipoDocumento,
        control.numeroDocumento,
        true
      );
    });
  }

  // =========================================================
  // VALIDACIÓN DE DOCUMENTOS
  // =========================================================

  function validarDocumento(tipoId, numero) {
    const documento = normalizarTexto(numero).toUpperCase();
    const tipo = obtenerTipoDocumento(tipoId);

    if (!tipo || !documento) return false;

    const nombreTipo = normalizarNombreTipo(tipo.nombre);

    if (nombreTipo === "DNI") {
      return /^\d{8}$/.test(documento);
    }

    if (nombreTipo.includes("EXTRANJERIA")) {
      return /^\d{9,12}$/.test(documento);
    }

    if (nombreTipo === "PASAPORTE") {
      return /^[A-Z0-9]{6,12}$/.test(documento);
    }

    if (nombreTipo === "RUC") {
      return /^\d{11}$/.test(documento);
    }

    return /^[A-Z0-9-]{4,30}$/.test(documento);
  }

  function actualizarConfiguracionDocumento(
    tipoSelect,
    numeroInput,
    permitirRuc = true
  ) {
    if (!tipoSelect || !numeroInput) return;

    const tipo = obtenerTipoDocumento(tipoSelect.value);
    const nombreTipo = normalizarNombreTipo(tipo?.nombre);

    numeroInput.maxLength = 30;
    numeroInput.inputMode = "text";
    numeroInput.placeholder = "Ingresa tu documento";

    if (nombreTipo === "DNI") {
      numeroInput.maxLength = 8;
      numeroInput.inputMode = "numeric";
      numeroInput.placeholder = "8 dígitos";
    } else if (nombreTipo.includes("EXTRANJERIA")) {
      numeroInput.maxLength = 12;
      numeroInput.inputMode = "numeric";
      numeroInput.placeholder = "9 a 12 dígitos";
    } else if (nombreTipo === "PASAPORTE") {
      numeroInput.maxLength = 12;
      numeroInput.inputMode = "text";
      numeroInput.placeholder = "6 a 12 caracteres";
    } else if (nombreTipo === "RUC" && permitirRuc) {
      numeroInput.maxLength = 11;
      numeroInput.inputMode = "numeric";
      numeroInput.placeholder = "11 dígitos";
    }

    numeroInput.setCustomValidity("");
  }

  // =========================================================
  // BÚSQUEDA DE PERSONAS POR DOCUMENTO
  // =========================================================

  async function buscarPersonaPorDocumento(
    tipoSelect,
    numeroInput,
    campos
  ) {
    const tipoDocumentoId = Number(tipoSelect.value);

    const numeroDocumento = normalizarTexto(
      numeroInput.value
    ).toUpperCase();

    if (
      !tipoDocumentoId ||
      !validarDocumento(tipoDocumentoId, numeroDocumento)
    ) {
      return;
    }

    const solicitudActual =
      (solicitudesPersona.get(numeroInput) ?? 0) + 1;

    solicitudesPersona.set(numeroInput, solicitudActual);

    const parametros = new URLSearchParams({
      tipoDocumentoId: String(tipoDocumentoId),
      numeroDocumento
    });

    try {
      const respuesta = await fetch(
        `${URL_BUSCAR_PERSONA}?${parametros.toString()}`,
        {
          method: "GET",
          headers: {
            Accept: "application/json"
          },
          credentials: "same-origin"
        }
      );

      if (
        solicitudesPersona.get(numeroInput) !== solicitudActual
      ) {
        return;
      }

      if (respuesta.status === 404) {
        return;
      }

      if (!respuesta.ok) {
        throw new Error(
          "No fue posible consultar el documento."
        );
      }

      const persona = await respuesta.json();

      if (
        solicitudesPersona.get(numeroInput) !== solicitudActual
      ) {
        return;
      }

      if (
        Number(tipoSelect.value) !== tipoDocumentoId ||
        normalizarTexto(numeroInput.value).toUpperCase() !==
        numeroDocumento
      ) {
        return;
      }

      if (campos.nombre) {
        campos.nombre.value = persona.nombre ?? "";
        campos.nombre.setCustomValidity("");
      }

      if (campos.apellido) {
        campos.apellido.value = persona.apellido ?? "";
        campos.apellido.setCustomValidity("");
      }

      if (campos.fechaNacimiento) {
        campos.fechaNacimiento.value =
          persona.fechaNacimiento ?? "";

        campos.fechaNacimiento.setCustomValidity("");
      }

      if (campos.telefono) {
        campos.telefono.value = String(
          persona.telefono ?? ""
        ).replace(/\D/g, "").slice(0, 15);

        campos.telefono.setCustomValidity("");
      }

      if (campos.correo) {
        campos.correo.value = persona.correo ?? "";
        campos.correo.setCustomValidity("");
      }

    } catch (error) {
      console.error("Error al buscar persona:", error);
    }
  }

  function configurarDocumento(
    tipoSelect,
    numeroInput,
    permitirRuc = true,
    camposPersona = {}
  ) {
    if (!tipoSelect || !numeroInput) return;

    tipoSelect.addEventListener("change", () => {
      solicitudesPersona.set(
        numeroInput,
        (solicitudesPersona.get(numeroInput) ?? 0) + 1
      );

      actualizarConfiguracionDocumento(
        tipoSelect,
        numeroInput,
        permitirRuc
      );
    });

    numeroInput.addEventListener("input", () => {
      const tipo = obtenerTipoDocumento(tipoSelect.value);
      const nombreTipo = normalizarNombreTipo(tipo?.nombre);

      solicitudesPersona.set(
        numeroInput,
        (solicitudesPersona.get(numeroInput) ?? 0) + 1
      );

      if (nombreTipo === "PASAPORTE") {
        numeroInput.value = numeroInput.value
          .toUpperCase()
          .replace(/[^A-Z0-9]/g, "");
      } else if (
        nombreTipo === "DNI" ||
        nombreTipo.includes("EXTRANJERIA") ||
        nombreTipo === "RUC"
      ) {
        numeroInput.value = numeroInput.value.replace(/\D/g, "");
      } else if (tipo) {
        numeroInput.value = numeroInput.value
          .toUpperCase()
          .replace(/[^A-Z0-9-]/g, "");
      }

      numeroInput.setCustomValidity("");
    });

    numeroInput.addEventListener("blur", async () => {
      const numero = normalizarTexto(numeroInput.value);

      if (!numero) return;

      if (!validarDocumento(tipoSelect.value, numero)) {
        numeroInput.setCustomValidity(
          "El número de documento no corresponde al tipo seleccionado."
        );

        return;
      }

      numeroInput.setCustomValidity("");

      await buscarPersonaPorDocumento(
        tipoSelect,
        numeroInput,
        camposPersona
      );
    });

    actualizarConfiguracionDocumento(
      tipoSelect,
      numeroInput,
      permitirRuc
    );
  }

  // =========================================================
  // VALIDACIONES DE CAMPOS
  // =========================================================

  function configurarCampoTexto(input) {
    if (!input) return;

    input.addEventListener("input", () => {
      input.value = input.value
        .replace(/[^A-Za-zÁÉÍÓÚáéíóúÑñÜü\s'-]/g, "")
        .replace(/\s{2,}/g, " ");

      input.setCustomValidity("");
    });

    input.addEventListener("blur", () => {
      input.value = normalizarTexto(input.value);

      if (input.value && input.value.length < 2) {
        input.setCustomValidity(
          "Ingresa al menos 2 caracteres."
        );
      } else {
        input.setCustomValidity("");
      }
    });
  }

  function configurarTelefono(input) {
    if (!input) return;

    input.addEventListener("input", () => {
      input.value = input.value.replace(/\D/g, "").slice(0, 15);
      input.setCustomValidity("");
    });

    input.addEventListener("blur", () => {
      if (
        input.value &&
        (input.value.length < 9 || input.value.length > 15)
      ) {
        input.setCustomValidity(
          "El teléfono debe contener entre 9 y 15 dígitos."
        );
      } else {
        input.setCustomValidity("");
      }
    });
  }

  function configurarFechaNacimiento(input) {
    if (!input) return;

    const hoy = new Date();

    const fechaLocal = new Date(
      hoy.getTime() - hoy.getTimezoneOffset() * 60000
    ).toISOString().slice(0, 10);

    input.max = fechaLocal;

    input.addEventListener("change", () => {
      if (input.value && input.value > fechaLocal) {
        input.setCustomValidity(
          "La fecha de nacimiento no puede ser futura."
        );
      } else {
        input.setCustomValidity("");
      }
    });
  }

  function configurarValidacionesComprador() {
    configurarDocumento(
      camposComprador.tipoDocumento,
      camposComprador.numeroDocumento,
      true,
      {
        nombre: camposComprador.nombre,
        apellido: camposComprador.apellido,
        fechaNacimiento: camposComprador.fechaNacimiento,
        telefono: camposComprador.telefono,
        correo: camposComprador.correo
      }
    );

    configurarCampoTexto(camposComprador.nombre);
    configurarCampoTexto(camposComprador.apellido);
    configurarTelefono(camposComprador.telefono);
    configurarFechaNacimiento(camposComprador.fechaNacimiento);
  }

  configurarValidacionesComprador();

  // =========================================================
  // CARRITO
  // =========================================================

  function obtenerClave(tipo, id) {
    return `${tipo}-${id}`;
  }

  function obtenerDatosTarjeta(tarjeta) {
    const tipo = tarjeta.dataset.tipo;
    const id = Number(tarjeta.dataset.itemId);
    const nombre = normalizarTexto(tarjeta.dataset.nombre);
    const precio = obtenerPrecio(tarjeta.dataset.precio);
    const descripcion = normalizarTexto(tarjeta.dataset.descripcion);
    const stock = Number(tarjeta.dataset.stock ?? 0);

    if (!["producto", "servicio"].includes(tipo)) {
      throw new Error("Tipo de artículo no válido.");
    }

    if (!Number.isInteger(id) || id <= 0) {
      throw new Error("El artículo no tiene un identificador válido.");
    }

    if (!nombre || precio <= 0) {
      throw new Error("El artículo no tiene información válida.");
    }

    if (
      tipo === "producto" &&
      (!Number.isInteger(stock) || stock <= 0)
    ) {
      throw new Error("Este producto no tiene stock disponible.");
    }

    const imagen = tarjeta.querySelector(".imagen img");

    return {
      id,
      tipo,
      nombre,
      descripcion,
      precio,
      stock,
      imagen: imagen?.getAttribute("src") || null,
      cantidad: 1,
      esServicio: tipo === "servicio"
    };
  }

  function agregarAlCarrito(tarjeta) {
    try {
      const item = obtenerDatosTarjeta(tarjeta);
      const clave = obtenerClave(item.tipo, item.id);

      if (carrito.has(clave)) {
        const existente = carrito.get(clave);

        if (existente.esServicio) {
          mostrarAviso(
            "Este servicio ya se encuentra en tu carrito."
          );

          return;
        }

        if (existente.cantidad >= existente.stock) {
          mostrarAviso(
            "No puedes superar el stock disponible."
          );

          return;
        }

        existente.cantidad++;
      } else {
        carrito.set(clave, item);
      }

      actualizarCarrito();
      mostrarPaso(1);

      if (dialogo && !dialogo.open) {
        dialogo.showModal();
      }

    } catch (error) {
      mostrarAviso(error.message);
    }
  }

  function cambiarCantidad(clave, cambio) {
    const item = carrito.get(clave);

    if (!item) return;

    const nuevaCantidad = item.cantidad + cambio;

    if (nuevaCantidad <= 0) {
      carrito.delete(clave);
    } else if (item.esServicio) {
      return;
    } else if (nuevaCantidad > item.stock) {
      mostrarAviso("Has alcanzado el stock disponible.");
      return;
    } else {
      item.cantidad = nuevaCantidad;
    }

    actualizarCarrito();
  }

  function quitarItem(clave) {
    carrito.delete(clave);
    actualizarCarrito();
  }

  function calcularTotalReferencial() {
    let total = 0;

    carrito.forEach(item => {
      total += item.precio * item.cantidad;
    });

    return Number(total.toFixed(2));
  }

  function calcularUnidades() {
    let unidades = 0;

    carrito.forEach(item => {
      unidades += item.cantidad;
    });

    return unidades;
  }

  function actualizarCarrito() {
    if (!itemsCarrito || !plantillaItem) return;

    invalidarCotizacion();

    itemsCarrito.replaceChildren();

    carrito.forEach((item, clave) => {
      const fragmento = plantillaItem.content.cloneNode(true);
      const elemento = fragmento.querySelector(".carrito-item");

      const nombre = fragmento.querySelector("[data-item-nombre]");
      const descripcion = fragmento.querySelector("[data-item-descripcion]");
      const precio = fragmento.querySelector("[data-item-precio]");
      const cantidad = fragmento.querySelector("[data-item-cantidad]");
      const total = fragmento.querySelector("[data-item-total]");

      const imagen = fragmento.querySelector(".carrito-foto img");
      const textoImagen = fragmento.querySelector(".carrito-foto span");

      nombre.textContent = item.nombre;
      descripcion.textContent = item.descripcion;
      descripcion.hidden = !item.descripcion;

      precio.textContent = `${dinero(item.precio)} por unidad`;
      cantidad.textContent = item.cantidad;
      total.textContent = dinero(item.precio * item.cantidad);

      if (item.imagen) {
        imagen.src = item.imagen;
        imagen.alt = item.nombre;
        imagen.hidden = false;
        textoImagen.hidden = true;
      }

      const botonMenos = fragmento.querySelector('[data-cantidad="-1"]');
      const botonMas = fragmento.querySelector('[data-cantidad="1"]');
      const botonQuitar = fragmento.querySelector("[data-quitar]");

      if (item.esServicio) {
        botonMenos.hidden = true;
        botonMas.hidden = true;
      } else {
        botonMenos.addEventListener("click", () => {
          cambiarCantidad(clave, -1);
        });

        botonMas.addEventListener("click", () => {
          cambiarCantidad(clave, 1);
        });
      }

      botonQuitar.addEventListener("click", () => {
        quitarItem(clave);
      });

      elemento.dataset.clave = clave;
      itemsCarrito.appendChild(fragmento);
    });

    const unidades = calcularUnidades();

    if (carritoVacio) {
      carritoVacio.hidden = carrito.size > 0;
    }

    if (contadorCarrito) {
      contadorCarrito.textContent = unidades;
    }

    if (unidadesCarrito) {
      unidadesCarrito.textContent = unidades;
    }

    if (botonContinuar) {
      botonContinuar.disabled = carrito.size === 0;
    }

    pintarResumenPedido();
    actualizarCotizacionCarrito();
  }


  // =========================================================
  // COTIZACIÓN DEL CARRITO
  // =========================================================

  function construirItemsCotizacion() {
    return Array.from(carrito.values()).map(item => ({
      tipo: item.tipo.toUpperCase(),
      itemId: item.id,
      cantidad: item.cantidad
    }));
  }

  function pintarCotizacionCarrito(cotizacion, mensaje = "") {
    const importePendiente = carrito.size ? "—" : dinero(0);

    if (subtotalCarrito) {
      subtotalCarrito.textContent = cotizacion
        ? dinero(cotizacion.subtotal)
        : importePendiente;
    }

    if (descuentoCarrito) {
      descuentoCarrito.textContent = cotizacion
        ? importeDescuento(cotizacion.descuento)
        : importePendiente;
    }

    if (totalCarrito) {
      totalCarrito.textContent = cotizacion
        ? dinero(cotizacion.total)
        : importePendiente;
    }

    if (estadoCotizacionCarrito) {
      estadoCotizacionCarrito.textContent = mensaje;
      estadoCotizacionCarrito.hidden = !mensaje;
    }
  }

  function pintarPromocionesCarrito(cotizacion) {
    if (!promocionesCarrito) return;

    promocionesCarrito.replaceChildren();

    if (!cotizacion) {
      if (carrito.size > 0) {
        const mensaje = document.createElement("p");
        mensaje.className = "small mb-0";
        mensaje.textContent = "Promociones pendientes de cotización.";

        promocionesCarrito.appendChild(mensaje);
      }

      return;
    }

    if (!Array.isArray(cotizacion.items)) return;

    cotizacion.items.forEach(item => {
      const fila = document.createElement("div");
      fila.className = "small py-2 border-bottom";

      const nombre = document.createElement("strong");
      nombre.className = "d-block text-break";
      nombre.textContent = item.nombre ?? "Artículo";

      const promocion = document.createElement("span");
      promocion.className = "d-block mt-1";
      promocion.textContent = obtenerDescripcionPromocion(item);

      const descuento = document.createElement("span");
      descuento.className = "d-block mt-1";

      descuento.textContent =
        `Descuento: ${importeDescuento(item.descuento ?? 0)}`;

      const importe = document.createElement("span");
      importe.className = "d-block";

      importe.textContent =
        `Importe neto: ${dinero(item.subtotal ?? 0)}`;

      fila.append(nombre, promocion, descuento, importe);
      promocionesCarrito.appendChild(fila);
    });
  }

  async function obtenerCotizacion(signal, items) {
    if (!items.length) return null;

    const headers = {
      "Content-Type": "application/json",
      Accept: "application/json"
    };

    if (csrfToken && csrfHeader) {
      headers[csrfHeader] = csrfToken;
    }

    const respuesta = await fetch(URL_COTIZAR, {
      method: "POST",
      headers,
      credentials: "same-origin",
      body: JSON.stringify({ items }),
      signal
    });

    const texto = await respuesta.text();

    let datos = null;

    if (texto) {
      try {
        datos = JSON.parse(texto);
      } catch {
        datos = null;
      }
    }

    if (!respuesta.ok) {
      throw new Error(
        obtenerMensajeError(datos, texto) ||
        "No fue posible calcular el total del pedido."
      );
    }

    if (
      !datos ||
      !Array.isArray(datos.items) ||
      !Number.isFinite(Number(datos.total))
    ) {
      throw new Error(
        "El servidor devolvió una cotización incompleta o inválida."
      );
    }

    return datos;
  }

  async function solicitarCotizacion(forzar = false) {
    const items = construirItemsCotizacion();
    const clave = JSON.stringify(items);

    if (!items.length) {
      return null;
    }

    // Reutilizar una cotización vigente del mismo carrito.
    if (
      !forzar &&
      cotizacionActual &&
      claveCotizacionActual === clave
    ) {
      return cotizacionActual;
    }

    // Compartir la solicitud si ya se está cotizando el mismo carrito.
    if (
      !forzar &&
      solicitudCotizacion &&
      claveSolicitudCotizacion === clave
    ) {
      return solicitudCotizacion;
    }

    // Cancelar la solicitud anterior.
    controladorCotizacion?.abort();

    const controlador = new AbortController();
    const identificador = ++identificadorCotizacion;

    controladorCotizacion = controlador;
    claveSolicitudCotizacion = clave;

    const promesa = obtenerCotizacion(
      controlador.signal,
      items
    ).then(cotizacion => {

      if (
        controlador.signal.aborted ||
        identificador !== identificadorCotizacion
      ) {
        throw new Error("La cotización fue reemplazada.");
      }

      const claveActual = JSON.stringify(
        construirItemsCotizacion()
      );

      if (claveActual !== clave) {
        throw new Error(
          "El carrito cambió. Vuelve a calcular la cotización."
        );
      }

      cotizacionActual = cotizacion;
      claveCotizacionActual = clave;

      return cotizacion;

    }).finally(() => {

      if (identificador === identificadorCotizacion) {
        controladorCotizacion = null;
        solicitudCotizacion = null;
        claveSolicitudCotizacion = "";
      }
    });

    solicitudCotizacion = promesa;

    return promesa;
  }

  async function actualizarCotizacionCarrito() {
    if (carrito.size === 0) {
      pintarCotizacionCarrito(null);
      pintarPromocionesCarrito(null);
      pintarResumenPedido();
      return;
    }

    pintarCotizacionCarrito(
      null,
      "Calculando el total…"
    );

    pintarPromocionesCarrito(null);

    try {
      const cotizacion = await solicitarCotizacion();

      if (!cotizacion) return;

      pintarCotizacionCarrito(cotizacion);
      pintarPromocionesCarrito(cotizacion);
      pintarResumenPedido();

    } catch (error) {
      if (
        error.name === "AbortError" ||
        error.message === "La cotización fue reemplazada."
      ) {
        return;
      }

      cotizacionActual = null;
      claveCotizacionActual = "";

      pintarCotizacionCarrito(
        null,
        error.message || "No fue posible calcular el total."
      );

      pintarPromocionesCarrito(null);
      pintarResumenPedido();
    }
  }

  function importeDescuento(importe) {
    return (
      obtenerPrecio(importe) > 0 ? "− " : ""
    ) + dinero(importe);
  }

  // =========================================================
  // RESUMEN DEL PEDIDO Y PROMOCIONES
  // =========================================================

  function pintarResumenPedido() {
    if (!resumenItems) return;

    const cotizacion = cotizacionActual;

    resumenItems.replaceChildren();

    if (cotizacion?.items) {
      cotizacion.items.forEach(item => {
        const fila = document.createElement("li");
        fila.className = "py-2 border-bottom border-secondary";

        const encabezado = document.createElement("div");
        encabezado.className =
          "d-flex justify-content-between align-items-start gap-2";

        const nombre = document.createElement("strong");
        nombre.className = "text-break";
        nombre.textContent = item.nombre ?? "Artículo";

        const importe = document.createElement("strong");
        importe.className = "text-nowrap";
        importe.textContent = dinero(item.subtotal ?? 0);

        const detalle = document.createElement("small");
        detalle.className = "d-block mt-1 opacity-75";

        detalle.textContent =
          `${item.cantidad} × ${dinero(item.precioUnitario ?? 0)}`;

        const promocion = document.createElement("small");
        promocion.className = "d-block mt-1";
        promocion.textContent = obtenerDescripcionPromocion(item);

        const descuento = document.createElement("small");
        descuento.className = "d-block mt-1";
        descuento.textContent =
          `Descuento aplicado: ${importeDescuento(item.descuento ?? 0)}`;

        encabezado.append(nombre, importe);
        fila.append(encabezado, detalle, promocion, descuento);

        resumenItems.appendChild(fila);
      });

    } else {
      carrito.forEach(item => {
        const fila = document.createElement("li");
        fila.className = "py-2 border-bottom border-secondary";

        const nombre = document.createElement("strong");
        nombre.textContent = item.nombre;

        const detalle = document.createElement("small");
        detalle.className = "d-block mt-1";
        detalle.textContent =
          `${item.cantidad} × ${dinero(item.precio)}`;

        const pendiente = document.createElement("small");
        pendiente.className = "d-block mt-1";
        pendiente.textContent = "Promoción pendiente de cotización.";

        const importe = document.createElement("strong");
        importe.className = "d-block mt-1";
        importe.textContent = "Importe neto: —";

        fila.append(nombre, detalle, pendiente, importe);

        resumenItems.appendChild(fila);
      });
    }

    if (resumenSubtotal) {
      resumenSubtotal.textContent = cotizacion
        ? dinero(cotizacion.subtotal)
        : "—";
    }

    if (resumenDescuento) {
      resumenDescuento.textContent = cotizacion
        ? importeDescuento(cotizacion.descuento)
        : "—";
    }

    if (resumenTotal) {
      resumenTotal.textContent = cotizacion
        ? dinero(cotizacion.total)
        : "—";
    }
  }

  async function actualizarResumenPedido(
    prefillMonto = false,
    forzarCotizacion = false
  ) {
    try {
      const cotizacion = await solicitarCotizacion(
        forzarCotizacion
      );

      if (!cotizacion) {
        throw new Error(
          "No hay artículos para calcular la cotización."
        );
      }

      pintarCotizacionCarrito(cotizacion);
      pintarPromocionesCarrito(cotizacion);
      pintarResumenPedido();

      const total = Number(cotizacion.total);

      if (!Number.isFinite(total)) {
        throw new Error(
          "El servidor devolvió un total inválido."
        );
      }

      if (montoPago) {
        montoPago.max = total.toFixed(2);

        if (prefillMonto) {
          montoPago.value = total.toFixed(2);
        }
      }

      return cotizacion;

    } catch (error) {
      if (error.name !== "AbortError") {
        cotizacionActual = null;
        claveCotizacionActual = "";

        pintarCotizacionCarrito(
          null,
          error.message || "No fue posible calcular el total."
        );

        pintarPromocionesCarrito(null);
        pintarResumenPedido();
      }

      throw error;
    }
  }


  // =========================================================
  // PARTICIPANTES DE SERVICIOS
  // =========================================================

  function crearCampoParticipante(item, indice) {
    const fieldset = document.createElement("fieldset");
    fieldset.className = "compra-campos participante-servicio";

    const legend = document.createElement("legend");
    legend.textContent = `Participante: ${item.nombre}`;

    fieldset.appendChild(legend);

    const identificador = `${item.tipo}-${item.id}-${indice}`;

    const contenedorRadios = document.createElement("div");
    contenedorRadios.className = "participante-opciones";

    const labelMismo = document.createElement("label");
    const radioMismo = document.createElement("input");

    radioMismo.type = "radio";
    radioMismo.name = `participante-${identificador}`;
    radioMismo.value = "mismo";
    radioMismo.checked = true;

    labelMismo.append(
      radioMismo,
      document.createTextNode(" Yo recibiré el servicio")
    );

    const labelOtro = document.createElement("label");
    const radioOtro = document.createElement("input");

    radioOtro.type = "radio";
    radioOtro.name = `participante-${identificador}`;
    radioOtro.value = "otro";

    labelOtro.append(
      radioOtro,
      document.createTextNode(" Registrar a otra persona")
    );

    contenedorRadios.append(labelMismo, labelOtro);
    fieldset.appendChild(contenedorRadios);

    const datosOtro = document.createElement("div");
    datosOtro.className = "datos-otro-participante";
    datosOtro.hidden = true;

    function crearLabel(texto, control) {
      const label = document.createElement("label");

      label.append(document.createTextNode(texto));
      label.appendChild(control);

      return label;
    }

    const tipoDocumento = document.createElement("select");
    tipoDocumento.required = true;

    poblarSelectDocumento(tipoDocumento);

    const numeroDocumento = document.createElement("input");
    numeroDocumento.type = "text";
    numeroDocumento.required = true;
    numeroDocumento.maxLength = 30;
    numeroDocumento.autocomplete = "off";

    const nombre = document.createElement("input");
    nombre.type = "text";
    nombre.required = true;
    nombre.maxLength = 150;
    nombre.autocomplete = "given-name";

    const apellido = document.createElement("input");
    apellido.type = "text";
    apellido.required = true;
    apellido.maxLength = 150;
    apellido.autocomplete = "family-name";

    const fechaNacimiento = document.createElement("input");
    fechaNacimiento.type = "date";

    const telefono = document.createElement("input");
    telefono.type = "tel";
    telefono.inputMode = "numeric";
    telefono.maxLength = 15;
    telefono.minLength = 9;

    const correo = document.createElement("input");
    correo.type = "email";
    correo.maxLength = 150;

    datosOtro.append(
      crearLabel("Tipo de documento", tipoDocumento),
      crearLabel("Número de documento", numeroDocumento),
      crearLabel("Nombre", nombre),
      crearLabel("Apellido", apellido),
      crearLabel("Fecha de nacimiento", fechaNacimiento),
      crearLabel("Teléfono", telefono),
      crearLabel("Correo electrónico", correo)
    );

    fieldset.appendChild(datosOtro);

    configurarDocumento(
      tipoDocumento,
      numeroDocumento,
      true,
      {
        nombre,
        apellido,
        fechaNacimiento,
        telefono,
        correo
      }
    );

    configurarCampoTexto(nombre);
    configurarCampoTexto(apellido);
    configurarTelefono(telefono);
    configurarFechaNacimiento(fechaNacimiento);

    const actualizarEstado = () => {
      const otro = radioOtro.checked;

      datosOtro.hidden = !otro;

      [
        tipoDocumento,
        numeroDocumento,
        nombre,
        apellido
      ].forEach(campo => {
        campo.required = otro;
        campo.disabled = !otro;
      });

      [
        fechaNacimiento,
        telefono,
        correo
      ].forEach(campo => {
        campo.disabled = !otro;
      });

      if (!otro) {
        datosOtro.querySelectorAll("input, select").forEach(campo => {
          campo.setCustomValidity("");
        });
      }
    };

    radioMismo.addEventListener("change", actualizarEstado);
    radioOtro.addEventListener("change", actualizarEstado);

    actualizarEstado();

    return {
      fieldset,
      tipoDocumento,
      numeroDocumento,

      obtenerDatos: () => {
        if (radioMismo.checked) {
          return {
            mismoComprador: true,
            tipoDocumentoId: null,
            numeroDocumento: null,
            nombre: null,
            apellido: null,
            telefono: null,
            correo: null,
            fechaNacimiento: null
          };
        }

        return {
          mismoComprador: false,
          tipoDocumentoId: Number(tipoDocumento.value),
          numeroDocumento: normalizarTexto(
            numeroDocumento.value
          ).toUpperCase(),
          nombre: normalizarTexto(nombre.value),
          apellido: normalizarTexto(apellido.value),
          telefono: telefono.value || null,
          correo: normalizarTexto(correo.value) || null,
          fechaNacimiento: fechaNacimiento.value || null
        };
      }
    };
  }

  function actualizarParticipantes() {
    if (!contenedorParticipantes || !seccionParticipantes) {
      return;
    }

    const clavesActuales = new Set();

    carrito.forEach(item => {
      if (!item.esServicio) return;

      const clave = obtenerClave(item.tipo, item.id);

      clavesActuales.add(clave);

      if (!controlesParticipantes.has(clave)) {
        controlesParticipantes.set(
          clave,
          crearCampoParticipante(item, 1)
        );
      }
    });

    for (const clave of controlesParticipantes.keys()) {
      if (!clavesActuales.has(clave)) {
        controlesParticipantes.delete(clave);
      }
    }

    contenedorParticipantes.replaceChildren();

    controlesParticipantes.forEach(control => {
      contenedorParticipantes.appendChild(control.fieldset);
    });

    seccionParticipantes.hidden =
      controlesParticipantes.size === 0;
  }

  function obtenerParticipantes(item) {
    const clave = obtenerClave(item.tipo, item.id);
    const control = controlesParticipantes.get(clave);

    if (!control) return [];

    return [control.obtenerDatos()];
  }

  // =========================================================
  // VALIDACIÓN DEL FORMULARIO
  // =========================================================

  function validarComprador() {
    const tipo = camposComprador.tipoDocumento.value;

    const numero = normalizarTexto(
      camposComprador.numeroDocumento.value
    );

    if (!tipo) {
      throw new Error(
        "Selecciona el tipo de documento del comprador."
      );
    }

    if (!validarDocumento(tipo, numero)) {
      throw new Error(
        "El documento del comprador no tiene un formato válido."
      );
    }

    if (normalizarTexto(camposComprador.nombre.value).length < 2) {
      throw new Error("Ingresa el nombre del comprador.");
    }

    if (normalizarTexto(camposComprador.apellido.value).length < 2) {
      throw new Error("Ingresa el apellido del comprador.");
    }

    const correo = normalizarTexto(camposComprador.correo.value);

    if (correo && !camposComprador.correo.validity.valid) {
      throw new Error("Ingresa un correo electrónico válido.");
    }

    const telefono = camposComprador.telefono.value;

    if (telefono && (telefono.length < 7 || telefono.length > 15)) {
      throw new Error(
        "El teléfono debe tener entre 7 y 15 dígitos."
      );
    }

    const fecha = camposComprador.fechaNacimiento.value;

    if (fecha) {
      const hoy = new Date();

      const fechaLocal = new Date(
        hoy.getTime() - hoy.getTimezoneOffset() * 60000
      ).toISOString().slice(0, 10);

      if (fecha > fechaLocal) {
        throw new Error(
          "La fecha de nacimiento no puede ser futura."
        );
      }
    }
  }

  function validarParticipantes() {
    const documentosUsados = new Set();

    controlesParticipantes.forEach(control => {
      const participante = control.obtenerDatos();

      if (participante.mismoComprador) return;

      if (
        !validarDocumento(
          participante.tipoDocumentoId,
          participante.numeroDocumento
        )
      ) {
        throw new Error(
          "Uno de los participantes tiene un documento inválido."
        );
      }

      if (
        participante.nombre.length < 2 ||
        participante.apellido.length < 2
      ) {
        throw new Error(
          "Completa el nombre y apellido de cada participante."
        );
      }

      const clave =
        `${participante.tipoDocumentoId}-${participante.numeroDocumento}`;

      if (documentosUsados.has(clave)) {
        throw new Error(
          "No puedes registrar dos veces al mismo participante."
        );
      }

      documentosUsados.add(clave);
    });
  }

  function obtenerFormaPago() {
    const seleccionado = formulario.querySelector(
      'input[name="metodoPago"]:checked'
    );

    return seleccionado
      ? Number(seleccionado.value)
      : null;
  }

  function validarPago() {
    const formaPagoId = obtenerFormaPago();

    if (!formaPagoId || formaPagoId < 1 || formaPagoId > 5) {
      throw new Error("Selecciona una forma de pago.");
    }

    // No se permite validar con el precio referencial del carrito.
    if (
      !cotizacionActual ||
      claveCotizacionActual !== JSON.stringify(construirItemsCotizacion())
    ) {
      throw new Error(
        "No hay una cotización vigente. Vuelve a calcular el pedido."
      );
    }

    const monto = Number(montoPago.value);
    const total = Number(cotizacionActual.total);

    if (!Number.isFinite(monto) || monto <= 0) {
      throw new Error(
        "El primer pago debe ser mayor que cero."
      );
    }

    if (monto > total) {
      throw new Error(
        "El primer pago no puede superar el total del pedido."
      );
    }

    return {
      formaPagoId,
      montoPago: Number(monto.toFixed(2))
    };
  }

  function validarFormularioCompleto() {
    validarComprador();
    validarParticipantes();
    validarPago();

    if (!formulario.checkValidity()) {
      formulario.reportValidity();
      return false;
    }

    return true;
  }

  // =========================================================
  // CONSTRUCCIÓN DEL CHECKOUT
  // =========================================================

  function construirSolicitud() {
    const pago = validarPago();

    const comprador = {
      tipoDocumentoId: Number(
        camposComprador.tipoDocumento.value
      ),
      numeroDocumento: normalizarTexto(
        camposComprador.numeroDocumento.value
      ).toUpperCase(),
      nombre: normalizarTexto(
        camposComprador.nombre.value
      ),
      apellido: normalizarTexto(
        camposComprador.apellido.value
      ),
      telefono: camposComprador.telefono.value || null,
      correo: normalizarTexto(
        camposComprador.correo.value
      ) || null,
      fechaNacimiento:
        camposComprador.fechaNacimiento.value || null
    };

    const items = Array.from(carrito.values()).map(item => ({
      tipo: item.tipo.toUpperCase(),
      itemId: item.id,
      cantidad: item.cantidad,
      participantes: item.esServicio
        ? obtenerParticipantes(item)
        : []
    }));

    return {
      comprador,
      items,
      formaPagoId: pago.formaPagoId,
      montoPago: pago.montoPago
    };
  }

  // =========================================================
  // RESPUESTA DEL BACKEND
  // =========================================================

  function formatearFecha(valor) {
    if (!valor) return "Pendiente de información";

    const fecha = new Date(valor);

    if (Number.isNaN(fecha.getTime())) {
      return String(valor);
    }

    return fecha.toLocaleString("es-PE", {
      dateStyle: "short",
      timeStyle: "short"
    });
  }

  function mostrarConfirmacion(respuesta) {
    if (!respuesta || typeof respuesta !== "object") {
      throw new Error(
        "La respuesta del servidor no contiene los datos del pedido."
      );
    }

    const total = Number(respuesta.total ?? 0);
    const abono = Number(respuesta.montoPago ?? 0);

    if (!Number.isFinite(total) || !Number.isFinite(abono)) {
      throw new Error(
        "El servidor devolvió importes inválidos."
      );
    }

    const saldoNoRegistrado = Math.max(0, total - abono);

    const compradorConfirmacion = document.getElementById(
      "confirmacionCompradorProductos"
    );

    if (compradorConfirmacion) {
      compradorConfirmacion.textContent =
        respuesta.comprador ?? "Comprador";
    }

    const codigoPedido = formatearCodigoVenta(respuesta.ventaId);

    if (confirmacionReferencia) {
      confirmacionReferencia.textContent =
        `Pedido ${codigoPedido}`;
    }

    if (botonGuardarBoleta) {
      botonGuardarBoleta.dataset.codigoPedido = codigoPedido;
    }

    if (enlaceSeguimiento) {
      enlaceSeguimiento.href =
        `/seguimiento?pedido=${encodeURIComponent(codigoPedido)}`;
    }

    if (confirmacionEstado) {
      confirmacionEstado.textContent =
        respuesta.estadoVenta ?? "PENDIENTE";
    }

    if (confirmacionFechaLimite) {
      confirmacionFechaLimite.textContent =
        formatearFecha(respuesta.fechaLimitePago);
    }

    if (confirmacionSubtotal) {
      confirmacionSubtotal.textContent =
        dinero(respuesta.subtotal ?? total);
    }

    if (confirmacionDescuento) {
      confirmacionDescuento.textContent =
        importeDescuento(respuesta.descuento ?? 0);
    }

    if (confirmacionTotal) {
      confirmacionTotal.textContent = dinero(total);
    }

    if (confirmacionAbono) {
      confirmacionAbono.textContent = dinero(abono);
    }

    if (confirmacionSaldo) {
      confirmacionSaldo.textContent =
        dinero(saldoNoRegistrado);
    }

    if (detalleConfirmacion) {
      pintarDetallesBoleta(
        detalleConfirmacion,
        respuesta.detalles,
        dinero
      );
    }

    if (mensajeConfirmacion) {
      mensajeConfirmacion.textContent =
        `Tu pedido se registró correctamente. Estado del pago: ${respuesta.estadoPago ?? "PENDIENTE"}. La academia deberá verificarlo.`;
    }

    mostrarPaso(3);
  }

  function obtenerMensajeError(respuesta, texto) {
    if (respuesta?.message) return respuesta.message;
    if (respuesta?.mensaje) return respuesta.mensaje;
    if (respuesta?.error) return respuesta.error;

    if (respuesta?.errors && Array.isArray(respuesta.errors)) {
      return respuesta.errors.join(" ");
    }

    if (respuesta?.detail) return respuesta.detail;

    return texto || "No fue posible registrar el pedido.";
  }

  // =========================================================
  // ENVÍO AL BACKEND
  // =========================================================

  async function registrarPedido(solicitud) {
    const headers = {
      "Content-Type": "application/json",
      Accept: "application/json"
    };

    if (csrfToken && csrfHeader) {
      headers[csrfHeader] = csrfToken;
    }

    const respuesta = await fetch(URL_CHECKOUT, {
      method: "POST",
      headers,
      credentials: "same-origin",
      body: JSON.stringify(solicitud)
    });

    const texto = await respuesta.text();

    let datos = null;

    if (texto) {
      try {
        datos = JSON.parse(texto);
      } catch {
        datos = null;
      }
    }

    if (!respuesta.ok) {
      throw new Error(
        obtenerMensajeError(datos, texto) ||
        `Error al registrar el pedido (${respuesta.status}).`
      );
    }

    if (!datos) {
      throw new Error(
        "El servidor registró una respuesta que no se pudo interpretar."
      );
    }

    return datos;
  }

  async function finalizarCompra(evento) {
    evento.preventDefault();

    if (enviando) return;

    limpiarError();

    try {
      if (carrito.size === 0) {
        throw new Error("Tu carrito está vacío.");
      }

      // Obtener una cotización nueva antes de validar el importe.
      await actualizarResumenPedido(false, true);

      // La cotización puede haber quedado invalidada por cambios.
      if (!cotizacionActual) {
        throw new Error(
          "No se pudo obtener una cotización válida. Inténtalo nuevamente."
        );
      }

      const formularioValido = validarFormularioCompleto();

      if (formularioValido === false) {
        return;
      }

      const solicitud = construirSolicitud();

      enviando = true;

      if (botonFinalizar) {
        botonFinalizar.disabled = true;
        botonFinalizar.textContent = "Registrando pedido...";
      }

      const respuesta = await registrarPedido(solicitud);

      mostrarConfirmacion(respuesta);

      carrito.clear();
      actualizarCarrito();

      formulario.reset();

      solicitudesPersona.set(
        camposComprador.numeroDocumento,
        (solicitudesPersona.get(
          camposComprador.numeroDocumento
        ) ?? 0) + 1
      );

      formulario.querySelectorAll("input, select").forEach(campo => {
        campo.setCustomValidity("");
      });

      actualizarConfiguracionDocumento(
        camposComprador.tipoDocumento,
        camposComprador.numeroDocumento,
        true
      );

    } catch (error) {
      mostrarError(
        error.message ||
        "Ocurrió un error al registrar el pedido."
      );

      if (formulario && pasoActual === 2) {
        formulario.reportValidity();
      }

    } finally {
      enviando = false;

      if (botonFinalizar && pasoActual !== 3) {
        botonFinalizar.disabled = false;
        botonFinalizar.textContent = "Registrar pedido";
      }
    }
  }

  // =========================================================
  // EXPORTACIÓN E IMPRESIÓN DEL COMPROBANTE
  // =========================================================

  botonGuardarBoleta?.addEventListener("click", () => {
    if (pasoActual === 3 && confirmacion && !confirmacion.hidden) {
      guardarBoletaPedido(
        botonGuardarBoleta,
        confirmacion.querySelector(".boleta-papel"),
        botonGuardarBoleta.dataset.codigoPedido,
        mostrarAviso
      );
    }
  });

  botonImprimir?.addEventListener("click", () => {
    if (
      pasoActual !== 3 ||
      !confirmacion ||
      confirmacion.hidden
    ) {
      return;
    }

    window.print();
  });

  // =========================================================
  // EVENTOS
  // =========================================================

  document.querySelectorAll("[data-agregar-carrito]").forEach(boton => {
    boton.addEventListener("click", () => {
      const tarjeta = boton.closest(".tarjeta-catalogo");

      if (tarjeta) {
        agregarAlCarrito(tarjeta);
      }
    });
  });

  botonAbrir?.addEventListener("click", evento => {
    evento.preventDefault();

    mostrarPaso(1);
    actualizarCotizacionCarrito();

    if (dialogo && !dialogo.open) {
      dialogo.showModal();
    }
  });

  botonesCerrar.forEach(boton => {
    boton.addEventListener("click", () => {
      if (dialogo?.open) {
        dialogo.close();
      }
    });
  });

  botonContinuar?.addEventListener("click", async () => {
    if (carrito.size === 0) {
      mostrarAviso(
        "Agrega al menos un artículo al carrito."
      );

      return;
    }

    mostrarPaso(2);
  });

  botonVolver?.addEventListener("click", () => {
    mostrarPaso(1);
  });

  formulario?.addEventListener("submit", finalizarCompra);

  montoPago?.addEventListener("input", () => {
    montoPago.setCustomValidity("");
  });

  dialogo?.addEventListener("click", evento => {
    if (evento.target === dialogo) {
      dialogo.close();
    }
  });

  dialogo?.addEventListener("close", () => {
    if (pasoActual !== 3) {
      mostrarPaso(1);
    }
  });

  // =========================================================
  // INICIALIZACIÓN
  // =========================================================

  actualizarCarrito();
  mostrarPaso(1);

  cargarTiposDocumento().catch(error => {
    console.error(
      "Error al cargar tipos de documento:",
      error
    );

    if (camposComprador.tipoDocumento) {
      camposComprador.tipoDocumento.disabled = true;
    }

    mostrarError(
      "No fue posible cargar los tipos de documento. Recarga la página."
    );
  });

});
