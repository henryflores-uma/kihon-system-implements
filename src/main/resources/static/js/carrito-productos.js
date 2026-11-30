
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
  const totalCarrito = document.getElementById("totalCompraProductos");
  const resumenCarrito = document.querySelector(
    "#compraProductos .compra-resumen"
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

  const confirmacion = document.getElementById("boletaCompraProductos");
  const confirmacionReferencia = document.getElementById(
    "confirmacionReferenciaProductos"
  );
  const confirmacionEstado = document.getElementById(
    "confirmacionEstadoProductos"
  );
  const confirmacionFechaLimite = document.getElementById(
    "confirmacionFechaLimiteProductos"
  );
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

  const URL_CHECKOUT = "/api/checkout";

  const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
  const csrfHeader = document.querySelector(
    'meta[name="_csrf_header"]'
  )?.content;

  let enviando = false;
  let pasoActual = 1;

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
    return Number.isFinite(numero) && numero >= 0 ? numero : 0;
  }

  function dinero(valor) {
    return formatoMoneda.format(obtenerPrecio(valor));
  }

  function escaparHTML(valor) {
    return String(valor ?? "").replace(/[&<>"']/g, caracter => {
      const entidades = {
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
      };

      return entidades[caracter];
    });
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

  function mostrarPaso(numero) {
    pasoActual = numero;

    // Paso 1: carrito
    if (listaCarrito) {
      listaCarrito.hidden = numero !== 1;
    }

    // Paso 2: datos y pago
    if (formulario) {
      formulario.hidden = numero !== 2;
    }

    // Resumen: solamente visible en los pasos 1 y 2
    if (resumenCarrito) {
      resumenCarrito.hidden = numero === 3;
    }

    // Paso 3: comprobante
    if (confirmacion) {
      confirmacion.hidden = numero !== 3;
    }

    // Indicador de pasos
    if (paso) {
      paso.textContent = `Paso ${numero} de 3`;
    }

    // Título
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

  function obtenerTipoDocumento(id) {
    return Number(id);
  }

  // =========================================================
  // VALIDACIÓN DE DOCUMENTOS
  // =========================================================

  function validarDocumento(tipo, numero) {
    const documento = normalizarTexto(numero).toUpperCase();

    switch (obtenerTipoDocumento(tipo)) {
      case 1: // DNI
        return /^\d{8}$/.test(documento);

      case 2: // Carné de extranjería
        return /^\d{9,12}$/.test(documento);

      case 3: // Pasaporte
        return /^[A-Z0-9]{6,12}$/.test(documento);

      case 4: // RUC
        return /^\d{11}$/.test(documento);

      default:
        return false;
    }
  }

  function configurarDocumento(tipoSelect, numeroInput, permitirRuc = true) {
    if (!tipoSelect || !numeroInput) return;

    const actualizar = () => {
      const tipo = Number(tipoSelect.value);

      numeroInput.value = numeroInput.value.toUpperCase();

      if (tipo === 1) {
        numeroInput.maxLength = 8;
        numeroInput.inputMode = "numeric";
        numeroInput.placeholder = "8 dígitos";
      } else if (tipo === 2) {
        numeroInput.maxLength = 12;
        numeroInput.inputMode = "numeric";
        numeroInput.placeholder = "9 a 12 dígitos";
      } else if (tipo === 3) {
        numeroInput.maxLength = 12;
        numeroInput.inputMode = "text";
        numeroInput.placeholder = "6 a 12 caracteres";
      } else if (tipo === 4 && permitirRuc) {
        numeroInput.maxLength = 11;
        numeroInput.inputMode = "numeric";
        numeroInput.placeholder = "11 dígitos";
      }

      numeroInput.setCustomValidity("");
    };

    tipoSelect.addEventListener("change", actualizar);

    numeroInput.addEventListener("input", () => {
      const tipo = Number(tipoSelect.value);

      if (tipo === 3) {
        numeroInput.value = numeroInput.value
          .toUpperCase()
          .replace(/[^A-Z0-9]/g, "");
      } else {
        numeroInput.value = numeroInput.value.replace(/\D/g, "");
      }

      numeroInput.setCustomValidity("");
    });

    numeroInput.addEventListener("blur", () => {
      if (!numeroInput.value) return;

      if (!validarDocumento(tipoSelect.value, numeroInput.value)) {
        numeroInput.setCustomValidity(
          "El número de documento no corresponde al tipo seleccionado."
        );
      } else {
        numeroInput.setCustomValidity("");
      }
    });

    actualizar();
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
        input.setCustomValidity("Ingresa al menos 2 caracteres.");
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
      if (input.value && (input.value.length < 7 || input.value.length > 15)) {
        input.setCustomValidity(
          "El teléfono debe contener entre 7 y 15 dígitos."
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
      true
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

    if (tipo === "producto" && (!Number.isInteger(stock) || stock <= 0)) {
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
          mostrarAviso("Este servicio ya se encuentra en tu carrito.");
          return;
        }

        if (existente.cantidad >= existente.stock) {
          mostrarAviso("No puedes superar el stock disponible.");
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

  function mostrarAviso(mensaje) {
    window.alert(mensaje);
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
    const total = calcularTotalReferencial();

    if (carritoVacio) {
      carritoVacio.hidden = carrito.size > 0;
    }

    if (contadorCarrito) {
      contadorCarrito.textContent = unidades;
    }

    if (unidadesCarrito) {
      unidadesCarrito.textContent = unidades;
    }

    if (totalCarrito) {
      totalCarrito.textContent = dinero(total);
    }

    if (botonContinuar) {
      botonContinuar.disabled = carrito.size === 0;
    }

    if (montoPago) {
      montoPago.max = total.toFixed(2);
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

    labelMismo.append(radioMismo, document.createTextNode(" Yo recibiré el servicio"));

    const labelOtro = document.createElement("label");
    const radioOtro = document.createElement("input");

    radioOtro.type = "radio";
    radioOtro.name = `participante-${identificador}`;
    radioOtro.value = "otro";

    labelOtro.append(radioOtro, document.createTextNode(" Registrar a otra persona"));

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
    tipoDocumento.innerHTML = `
      <option value="">Selecciona un documento</option>
      <option value="1">DNI</option>
      <option value="2">Carné de extranjería</option>
      <option value="3">Pasaporte</option>
    `;

    const numeroDocumento = document.createElement("input");
    numeroDocumento.type = "text";
    numeroDocumento.required = true;
    numeroDocumento.maxLength = 12;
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

    configurarDocumento(tipoDocumento, numeroDocumento, false);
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

      [fechaNacimiento, telefono, correo].forEach(campo => {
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
          numeroDocumento: normalizarTexto(numeroDocumento.value).toUpperCase(),
          nombre: normalizarTexto(nombre.value),
          apellido: normalizarTexto(apellido.value),
          telefono: telefono.value || null,
          correo: normalizarTexto(correo.value) || null,
          fechaNacimiento: fechaNacimiento.value || null
        };
      }
    };
  }

  const controlesParticipantes = new Map();

  function actualizarParticipantes() {
    if (!contenedorParticipantes || !seccionParticipantes) return;

    // Evita borrar los datos ya escritos cuando se vuelve a este paso.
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

    seccionParticipantes.hidden = controlesParticipantes.size === 0;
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
    const numero = normalizarTexto(camposComprador.numeroDocumento.value);

    if (!tipo) {
      throw new Error("Selecciona el tipo de documento del comprador.");
    }

    if (!validarDocumento(tipo, numero)) {
      throw new Error("El documento del comprador no tiene un formato válido.");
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
      throw new Error("El teléfono debe tener entre 7 y 15 dígitos.");
    }

    const fecha = camposComprador.fechaNacimiento.value;

    if (fecha) {
      const hoy = new Date();
      const fechaLocal = new Date(
        hoy.getTime() - hoy.getTimezoneOffset() * 60000
      ).toISOString().slice(0, 10);

      if (fecha > fechaLocal) {
        throw new Error("La fecha de nacimiento no puede ser futura.");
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

      if (participante.nombre.length < 2 || participante.apellido.length < 2) {
        throw new Error(
          "Completa el nombre y apellido de cada participante."
        );
      }

      const clave = `${participante.tipoDocumentoId}-${participante.numeroDocumento}`;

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

    return seleccionado ? Number(seleccionado.value) : null;
  }

  function validarPago() {
    const formaPagoId = obtenerFormaPago();

    if (!formaPagoId || formaPagoId < 1 || formaPagoId > 5) {
      throw new Error("Selecciona una forma de pago.");
    }

    const monto = Number(montoPago.value);
    const total = calcularTotalReferencial();

    if (!Number.isFinite(monto) || monto <= 0) {
      throw new Error("El primer pago debe ser mayor que cero.");
    }

    if (monto > total) {
      throw new Error(
        "El primer pago no puede superar el total referencial del carrito."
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
      tipoDocumentoId: Number(camposComprador.tipoDocumento.value),
      numeroDocumento: normalizarTexto(
        camposComprador.numeroDocumento.value
      ).toUpperCase(),
      nombre: normalizarTexto(camposComprador.nombre.value),
      apellido: normalizarTexto(camposComprador.apellido.value),
      telefono: camposComprador.telefono.value || null,
      correo: normalizarTexto(camposComprador.correo.value) || null,
      fechaNacimiento: camposComprador.fechaNacimiento.value || null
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

  function obtenerValor(objeto, propiedades) {
    for (const propiedad of propiedades) {
      if (objeto?.[propiedad] !== undefined && objeto[propiedad] !== null) {
        return objeto[propiedad];
      }
    }

    return null;
  }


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
      throw new Error("La respuesta del servidor no contiene los datos del pedido.");
    }

    const total = Number(respuesta.total ?? 0);
    const abono = Number(respuesta.montoPago ?? 0);

    if (!Number.isFinite(total) || !Number.isFinite(abono)) {
      throw new Error("El servidor devolvió importes inválidos.");
    }

    const saldoNoRegistrado = Math.max(0, total - abono);

    // Referencia y estado
    confirmacionReferencia.textContent =
      `Pedido N.º ${respuesta.ventaId}`;

    confirmacionEstado.textContent =
      respuesta.estadoVenta ?? "PENDIENTE";

    confirmacionFechaLimite.textContent =
      formatearFecha(respuesta.fechaLimitePago);

    // Importes definitivos calculados por el backend
    confirmacionTotal.textContent = dinero(total);
    confirmacionAbono.textContent = dinero(abono);
    confirmacionSaldo.textContent = dinero(saldoNoRegistrado);

    // Detalles definitivos devueltos por el backend
    detalleConfirmacion.replaceChildren();

    if (!Array.isArray(respuesta.detalles) || respuesta.detalles.length === 0) {
      const fila = document.createElement("tr");
      const celda = document.createElement("td");

      celda.colSpan = 3;
      celda.textContent = "No se recibieron detalles del pedido.";

      fila.appendChild(celda);
      detalleConfirmacion.appendChild(fila);
    } else {
      respuesta.detalles.forEach(detalle => {
        const fila = document.createElement("tr");

        const concepto = document.createElement("td");
        const cantidad = document.createElement("td");
        const importe = document.createElement("td");

        concepto.textContent = detalle.nombre ?? "Artículo";
        cantidad.textContent = detalle.cantidad ?? 0;
        importe.textContent = dinero(detalle.subtotal ?? 0);

        fila.append(concepto, cantidad, importe);
        detalleConfirmacion.appendChild(fila);
      });
    }

    // El pago se registra, pero todavía no está confirmado.
    mensajeConfirmacion.textContent =
      `Tu pedido se registró correctamente. Estado del pago: ${respuesta.estadoPago ?? "PENDIENTE"}. La academia deberá verificarlo.`;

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
      "Accept": "application/json"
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

      validarFormularioCompleto();

      const solicitud = construirSolicitud();

      enviando = true;
      botonFinalizar.disabled = true;
      botonFinalizar.textContent = "Registrando pedido...";

      const respuesta = await registrarPedido(solicitud);

      mostrarConfirmacion(respuesta);

      carrito.clear();
      actualizarCarrito();

      formulario.reset();
      configurarValidacionesComprador();

    } catch (error) {
      mostrarError(error.message || "Ocurrió un error al registrar el pedido.");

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

  botonContinuar?.addEventListener("click", () => {
    if (carrito.size === 0) {
      mostrarAviso("Agrega al menos un artículo al carrito.");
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
});
