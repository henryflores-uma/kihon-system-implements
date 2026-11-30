
document.addEventListener("DOMContentLoaded", () => {
    "use strict";

    // =====================================================
    // CONFIGURACIÓN
    // =====================================================

    const pagina = document.querySelector(".pagos-page");

    if (!pagina) return;

    const API_PAGOS = pagina.dataset.apiPagos;
    const API_VENTAS = pagina.dataset.apiVentas;
    const API_FORMAS_PAGO = pagina.dataset.apiFormasPago;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    )?.content;

    // =====================================================
    // ELEMENTOS DEL DOM
    // =====================================================

    const tablaBody = document.getElementById("tablaPagosBody");
    const contadorPagos = document.getElementById("contadorPagos");

    const inputBuscar = document.getElementById("inputBuscarPago");
    const selectEstado = document.getElementById("selectEstadoPago");
    const selectFormaFiltro = document.getElementById("selectFormaPago");
    const selectVentaFiltro = document.getElementById("selectFiltroVenta");

    const btnActualizar = document.getElementById("btnActualizarPagos");
    const btnLimpiarFiltros = document.getElementById(
        "btnLimpiarFiltrosPagos"
    );

    const btnNuevoPago = document.getElementById("btnNuevoPago");

    const resumenTotal = document.getElementById("resumenTotalPagos");
    const resumenPendientes = document.getElementById(
        "resumenPagosPendientes"
    );
    const resumenConfirmados = document.getElementById(
        "resumenPagosConfirmados"
    );
    const resumenMontoConfirmado = document.getElementById(
        "resumenMontoConfirmado"
    );

    // Modal de registro
    const modalNuevoPago = document.getElementById("modalNuevoPago");
    const formNuevoPago = document.getElementById("formNuevoPago");

    const btnCerrarNuevoPago = document.getElementById(
        "btnCerrarNuevoPago"
    );
    const btnCancelarNuevoPago = document.getElementById(
        "btnCancelarNuevoPago"
    );
    const btnGuardarPago = document.getElementById("btnGuardarPago");

    const selectVentaPago = document.getElementById("selectVentaPago");
    const selectFormaPagoNueva = document.getElementById(
        "selectFormaPagoNueva"
    );

    const inputMontoPago = document.getElementById("inputMontoPago");
    const inputReferenciaPago = document.getElementById(
        "inputReferenciaPago"
    );

    const resumenVentaPago = document.getElementById("resumenVentaPago");

    const ventaPagoComprador = document.getElementById(
        "ventaPagoComprador"
    );
    const ventaPagoEstado = document.getElementById("ventaPagoEstado");
    const ventaPagoTotal = document.getElementById("ventaPagoTotal");
    const ventaPagoConfirmado = document.getElementById(
        "ventaPagoConfirmado"
    );
    const ventaPagoSaldo = document.getElementById("ventaPagoSaldo");

    // Errores del formulario
    const errorVentaPago = document.getElementById("errorVentaPago");
    const errorFormaPago = document.getElementById("errorFormaPago");
    const errorMontoPago = document.getElementById("errorMontoPago");
    const errorReferenciaPago = document.getElementById(
        "errorReferenciaPago"
    );

    // Modal de detalle
    const modalDetallePago = document.getElementById("modalDetallePago");

    const btnCerrarDetallePago = document.getElementById(
        "btnCerrarDetallePago"
    );
    const btnCerrarDetallePagoFooter = document.getElementById(
        "btnCerrarDetallePagoFooter"
    );

    const btnConfirmarPago = document.getElementById("btnConfirmarPago");
    const btnAnularPago = document.getElementById("btnAnularPago");

    const detallePagoId = document.getElementById("detallePagoId");
    const detallePagoVenta = document.getElementById("detallePagoVenta");
    const detallePagoForma = document.getElementById("detallePagoForma");
    const detallePagoMonto = document.getElementById("detallePagoMonto");
    const detallePagoReferencia = document.getElementById(
        "detallePagoReferencia"
    );
    const detallePagoEstado = document.getElementById("detallePagoEstado");
    const detallePagoFecha = document.getElementById("detallePagoFecha");
    const detallePagoFechaConfirmacion = document.getElementById(
        "detallePagoFechaConfirmacion"
    );

    const mensaje = document.getElementById("mensajePagos");

    // =====================================================
    // ESTADO DE LA APLICACIÓN
    // =====================================================

    let pagos = [];
    let ventas = [];
    let formasPago = [];

    let pagoSeleccionado = null;
    let ventaSeleccionada = null;

    let cargando = false;
    let mensajeTimeout = null;

    let totalConfirmadoActual = 0;
    let saldoPendienteActual = 0;

    const formasPagoMap = new Map();

    // =====================================================
    // UTILIDADES
    // =====================================================

    function normalizar(valor) {
        return String(valor ?? "")
            .trim()
            .toLocaleLowerCase("es-PE");
    }

    function escaparBusqueda(valor) {
        return normalizar(valor)
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "");
    }

    function formatearMoneda(valor) {
        const numero = Number(valor ?? 0);

        return new Intl.NumberFormat("es-PE", {
            style: "currency",
            currency: "PEN",
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        }).format(Number.isFinite(numero) ? numero : 0);
    }

    function formatearFecha(fecha) {
        if (!fecha) return "—";

        const valor = String(fecha);

        const normalizada = valor.includes("T")
            ? valor
            : valor.replace(" ", "T");

        const date = new Date(normalizada);

        if (Number.isNaN(date.getTime())) return "—";

        return new Intl.DateTimeFormat("es-PE", {
            day: "2-digit",
            month: "2-digit",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit",
            hour12: true
        }).format(date);
    }

    function obtenerEstadoTexto(estado) {
        const estados = {
            PENDIENTE: "Pendiente",
            CONFIRMADO: "Confirmado",
            ANULADO: "Anulado"
        };

        return estados[String(estado ?? "").toUpperCase()] ?? estado ?? "—";
    }

    function obtenerClaseEstado(estado) {
        switch (String(estado ?? "").toUpperCase()) {
            case "PENDIENTE":
                return "pagos-status pagos-status--pending";

            case "CONFIRMADO":
                return "pagos-status pagos-status--confirmed";

            case "ANULADO":
                return "pagos-status pagos-status--cancelled";

            default:
                return "pagos-status";
        }
    }

    function obtenerNombreFormaPago(id) {
        return formasPagoMap.get(Number(id)) || `Forma de pago #${id ?? "—"}`;
    }

    function crearElemento(tag, className, texto) {
        const elemento = document.createElement(tag);

        if (className) elemento.className = className;

        if (texto !== undefined) {
            elemento.textContent = texto;
        }

        return elemento;
    }

    function mostrarMensaje(texto, tipo = "info") {
        if (!mensaje) return;

        clearTimeout(mensajeTimeout);

        mensaje.textContent = texto;
        mensaje.className = `pagos-message pagos-message--${tipo}`;
        mensaje.hidden = false;

        mensajeTimeout = setTimeout(() => {
            mensaje.hidden = true;
        }, 5000);
    }

    function ocultarMensaje() {
        clearTimeout(mensajeTimeout);
        mensaje.hidden = true;
    }

    async function obtenerMensajeError(response) {
        try {
            const data = await response.json();

            if (data.detalles && typeof data.detalles === "object") {
                const errores = Object.values(data.detalles);

                if (errores.length) {
                    return errores.join(" ");
                }
            }

            return (
                data.mensaje ||
                data.message ||
                data.error ||
                `Error HTTP ${response.status}`
            );
        } catch {
            return `No fue posible completar la solicitud. Código: ${response.status}`;
        }
    }

    async function solicitar(url, opciones = {}) {
        const configuracion = {
            credentials: "same-origin",
            ...opciones,
            headers: {
                Accept: "application/json",
                ...(opciones.headers || {})
            }
        };

        const metodo = (configuracion.method || "GET").toUpperCase();

        if (metodo !== "GET") {
            if (csrfToken && csrfHeader) {
                configuracion.headers[csrfHeader] = csrfToken;
            }
        }

        const response = await fetch(url, configuracion);

        if (!response.ok) {
            throw new Error(await obtenerMensajeError(response));
        }

        if (response.status === 204) {
            return null;
        }

        const contentType = response.headers.get("content-type") || "";

        if (contentType.includes("application/json")) {
            return response.json();
        }

        return null;
    }

    // =====================================================
    // CARGA INICIAL
    // =====================================================

    async function inicializar() {
        btnActualizar.disabled = true;

        try {
            await Promise.all([
                cargarFormasPago(),
                cargarVentas(),
                cargarPagos()
            ]);

            actualizarFiltrosDesdeURL();

        } catch (error) {
            console.error("Error al inicializar pagos:", error);
            mostrarMensaje(error.message, "error");

        } finally {
            btnActualizar.disabled = false;
        }
    }

    // =====================================================
    // CARGAR FORMAS DE PAGO
    // =====================================================

    async function cargarFormasPago() {
        const respuesta = await solicitar(API_FORMAS_PAGO);

        if (!Array.isArray(respuesta)) {
            throw new Error("No se pudieron obtener las formas de pago.");
        }

        formasPago = respuesta;
        formasPagoMap.clear();

        selectFormaFiltro.replaceChildren();
        selectFormaPagoNueva.replaceChildren();

        const opcionFiltro = crearElemento(
            "option",
            "",
            "Todas las formas"
        );

        opcionFiltro.value = "";

        const opcionFormulario = crearElemento(
            "option",
            "",
            "Selecciona una forma de pago"
        );

        opcionFormulario.value = "";

        selectFormaFiltro.appendChild(opcionFiltro);
        selectFormaPagoNueva.appendChild(opcionFormulario);

        formasPago.forEach(forma => {
            formasPagoMap.set(Number(forma.id), forma.nombre);

            const opcionFiltroForma = crearElemento(
                "option",
                "",
                forma.nombre
            );

            opcionFiltroForma.value = forma.id;

            const opcionNueva = crearElemento(
                "option",
                "",
                forma.nombre
            );

            opcionNueva.value = forma.id;

            selectFormaFiltro.appendChild(opcionFiltroForma);
            selectFormaPagoNueva.appendChild(opcionNueva);
        });
    }

    // =====================================================
    // CARGAR VENTAS
    // =====================================================

    async function cargarVentas() {
        const respuesta = await solicitar(API_VENTAS);

        if (!Array.isArray(respuesta)) {
            throw new Error("No se pudieron obtener las ventas.");
        }

        ventas = respuesta;

        cargarSelectVentas();
        cargarSelectVentasFiltro();
    }

    function cargarSelectVentas() {
        const valorActual = selectVentaPago.value;

        selectVentaPago.replaceChildren();

        const opcionInicial = crearElemento(
            "option",
            "",
            "Selecciona una venta"
        );

        opcionInicial.value = "";
        selectVentaPago.appendChild(opcionInicial);

        const ventasPendientes = ventas.filter(venta => {
            return String(venta.estado ?? "").toUpperCase() === "PENDIENTE";
        });

        ventasPendientes.forEach(venta => {
            const comprador = venta.comprador?.nombreCompleto || "Sin comprador";

            const texto =
                `Venta #${venta.id} - ${comprador} - ${formatearMoneda(venta.total)}`;

            const opcion = crearElemento("option", "", texto);

            opcion.value = venta.id;

            selectVentaPago.appendChild(opcion);
        });

        if (
            valorActual &&
            ventasPendientes.some(venta => String(venta.id) === valorActual)
        ) {
            selectVentaPago.value = valorActual;
        }
    }

    function cargarSelectVentasFiltro() {
        const valorActual = selectVentaFiltro.value;

        selectVentaFiltro.replaceChildren();

        const opcionInicial = crearElemento(
            "option",
            "",
            "Todas las ventas"
        );

        opcionInicial.value = "";
        selectVentaFiltro.appendChild(opcionInicial);

        ventas.forEach(venta => {
            const opcion = crearElemento(
                "option",
                "",
                `Venta #${venta.id}`
            );

            opcion.value = venta.id;

            selectVentaFiltro.appendChild(opcion);
        });

        if (
            valorActual &&
            ventas.some(venta => String(venta.id) === valorActual)
        ) {
            selectVentaFiltro.value = valorActual;
        }
    }

    // =====================================================
    // CARGAR PAGOS
    // =====================================================

    async function cargarPagos() {
        if (cargando) return;

        cargando = true;
        btnActualizar.disabled = true;

        tablaBody.replaceChildren();

        const fila = crearElemento("tr");
        const celda = crearElemento(
            "td",
            "pagos-table-message",
            "Cargando pagos..."
        );

        celda.colSpan = 9;
        fila.appendChild(celda);
        tablaBody.appendChild(fila);

        contadorPagos.textContent = "Consultando registros...";

        try {
            const respuesta = await solicitar(API_PAGOS);

            if (!Array.isArray(respuesta)) {
                throw new Error("El servidor devolvió un formato de pagos inválido.");
            }

            pagos = respuesta;

            actualizarResumen();
            aplicarFiltros();

        } catch (error) {
            console.error("Error al cargar pagos:", error);

            pagos = [];

            actualizarResumen();

            tablaBody.replaceChildren();

            const filaError = crearElemento("tr");
            const celdaError = crearElemento(
                "td",
                "pagos-table-message",
                error.message || "No fue posible cargar los pagos."
            );

            celdaError.colSpan = 9;

            filaError.appendChild(celdaError);
            tablaBody.appendChild(filaError);

            contadorPagos.textContent = "Error al cargar pagos.";

            mostrarMensaje(error.message, "error");

        } finally {
            cargando = false;
            btnActualizar.disabled = false;
        }
    }

    // =====================================================
    // RESUMEN
    // =====================================================

    function actualizarResumen() {
        const total = pagos.length;

        const pendientes = pagos.filter(
            pago => String(pago.estado).toUpperCase() === "PENDIENTE"
        ).length;

        const confirmados = pagos.filter(
            pago => String(pago.estado).toUpperCase() === "CONFIRMADO"
        );

        const montoConfirmado = confirmados.reduce(
            (acumulado, pago) => acumulado + Number(pago.monto ?? 0),
            0
        );

        resumenTotal.textContent = total;
        resumenPendientes.textContent = pendientes;
        resumenConfirmados.textContent = confirmados.length;
        resumenMontoConfirmado.textContent = formatearMoneda(montoConfirmado);
    }

    // =====================================================
    // FILTROS
    // =====================================================

    function obtenerPagosFiltrados() {
        const busqueda = escaparBusqueda(inputBuscar.value);
        const estado = selectEstado.value.toUpperCase();
        const formaId = selectFormaFiltro.value;
        const ventaId = selectVentaFiltro.value;

        return pagos.filter(pago => {
            const texto = escaparBusqueda([
                pago.id,
                pago.ventaId,
                pago.referencia
            ].join(" "));

            const coincideBusqueda =
                !busqueda || texto.includes(busqueda);

            const coincideEstado =
                !estado || String(pago.estado ?? "").toUpperCase() === estado;

            const coincideForma =
                !formaId || String(pago.formaPagoId) === formaId;

            const coincideVenta =
                !ventaId || String(pago.ventaId) === ventaId;

            return (
                coincideBusqueda &&
                coincideEstado &&
                coincideForma &&
                coincideVenta
            );
        });
    }

    function aplicarFiltros() {
        const resultado = obtenerPagosFiltrados();

        renderizarPagos(resultado);

        contadorPagos.textContent =
            resultado.length === 1
                ? "Se encontró 1 pago."
                : `Se encontraron ${resultado.length} pagos.`;
    }

    function limpiarFiltros() {
        inputBuscar.value = "";
        selectEstado.value = "";
        selectFormaFiltro.value = "";
        selectVentaFiltro.value = "";

        aplicarFiltros();

        const url = new URL(window.location.href);
        url.searchParams.delete("ventaId");

        window.history.replaceState({}, "", url);
    }

    function actualizarFiltrosDesdeURL() {
        const parametros = new URLSearchParams(window.location.search);
        const ventaId = parametros.get("ventaId");

        if (
            ventaId &&
            ventas.some(venta => String(venta.id) === ventaId)
        ) {
            selectVentaFiltro.value = ventaId;
            aplicarFiltros();
        }
    }

    // =====================================================
    // TABLA DE PAGOS
    // =====================================================

    function renderizarPagos(lista) {
        tablaBody.replaceChildren();

        if (!lista.length) {
            const fila = crearElemento("tr");

            const celda = crearElemento(
                "td",
                "pagos-table-message",
                "No se encontraron pagos con los filtros seleccionados."
            );

            celda.colSpan = 9;

            fila.appendChild(celda);
            tablaBody.appendChild(fila);

            return;
        }

        lista.forEach(pago => {
            tablaBody.appendChild(crearFilaPago(pago));
        });
    }

    function crearFilaPago(pago) {
        const fila = crearElemento("tr");

        const celdaId = crearElemento(
            "td",
            "pagos-table__id",
            `#${pago.id}`
        );

        const celdaVenta = crearElemento(
            "td",
            "",
            `#${pago.ventaId}`
        );

        const celdaForma = crearElemento(
            "td",
            "",
            obtenerNombreFormaPago(pago.formaPagoId)
        );

        const celdaMonto = crearElemento(
            "td",
            "pagos-table__amount",
            formatearMoneda(pago.monto)
        );

        const celdaReferencia = crearElemento(
            "td",
            "",
            pago.referencia || "Sin referencia"
        );

        const celdaFecha = crearElemento(
            "td",
            "",
            pago.fechaPago ? formatearFecha(pago.fechaPago) : "Pendiente"
        );

        const celdaEstado = crearElemento("td");

        const estado = crearElemento(
            "span",
            obtenerClaseEstado(pago.estado),
            obtenerEstadoTexto(pago.estado)
        );

        celdaEstado.appendChild(estado);

        const celdaConfirmacion = crearElemento(
            "td",
            "",
            pago.fechaConfirmacion
                ? formatearFecha(pago.fechaConfirmacion)
                : "—"
        );

        const celdaAcciones = crearElemento(
            "td",
            "pagos-table__actions"
        );

        const btnDetalle = crearElemento(
            "button",
            "pagos-action-button",
            "Ver detalle"
        );

        btnDetalle.type = "button";
        btnDetalle.setAttribute(
            "aria-label",
            `Ver detalle del pago ${pago.id}`
        );

        btnDetalle.addEventListener("click", () => {
            abrirDetallePago(pago.id);
        });

        celdaAcciones.appendChild(btnDetalle);

        fila.append(
            celdaId,
            celdaVenta,
            celdaForma,
            celdaMonto,
            celdaReferencia,
            celdaFecha,
            celdaEstado,
            celdaConfirmacion,
            celdaAcciones
        );

        return fila;
    }

    // =====================================================
    // RESUMEN DE VENTA PARA REGISTRAR ABONO
    // =====================================================

    async function consultarDatosVenta(ventaId) {
        const venta = ventas.find(
            item => String(item.id) === String(ventaId)
        );

        if (!venta) {
            throw new Error("No se encontró la venta seleccionada.");
        }

        if (String(venta.estado).toUpperCase() !== "PENDIENTE") {
            throw new Error("Solo se pueden registrar pagos para ventas pendientes.");
        }

        if (venta.fechaLimitePago) {
            const fechaLimite = new Date(
                String(venta.fechaLimitePago).replace(" ", "T")
            );

            if (
                !Number.isNaN(fechaLimite.getTime()) &&
                fechaLimite.getTime() <= Date.now()
            ) {
                throw new Error("El plazo de pago de esta venta ha vencido.");
            }
        }

        const [totalPagado, saldo] = await Promise.all([
            solicitar(
                `${API_PAGOS}/venta/${ventaId}/total-pagado`
            ),
            solicitar(
                `${API_PAGOS}/venta/${ventaId}/saldo`
            )
        ]);

        // El controlador devuelve BigDecimal como número JSON.
        // También se admite una respuesta con una propiedad numérica.
        const totalConfirmado = obtenerNumeroRespuesta(totalPagado);
        const saldoPendiente = obtenerNumeroRespuesta(saldo);

        ventaSeleccionada = venta;

        totalConfirmadoActual = totalConfirmado;
        saldoPendienteActual = saldoPendiente;

        ventaPagoComprador.textContent =
            venta.comprador?.nombreCompleto || "Sin comprador";

        ventaPagoEstado.textContent = obtenerEstadoTexto(venta.estado);

        ventaPagoTotal.textContent = formatearMoneda(venta.total);

        ventaPagoConfirmado.textContent =
            formatearMoneda(totalConfirmado);

        ventaPagoSaldo.textContent =
            formatearMoneda(saldoPendiente);

        resumenVentaPago.hidden = false;

        inputMontoPago.max = saldoPendiente.toFixed(2);

        if (saldoPendiente <= 0) {
            inputMontoPago.value = "";
            inputMontoPago.disabled = true;

            mostrarError(
                errorMontoPago,
                "Esta venta no tiene saldo pendiente."
            );
        } else {
            inputMontoPago.disabled = false;
            limpiarError(errorMontoPago);
        }

        return venta;
    }

    function obtenerNumeroRespuesta(respuesta) {
        if (typeof respuesta === "number" || typeof respuesta === "string") {
            const numero = Number(respuesta);

            return Number.isFinite(numero) ? numero : 0;
        }

        if (respuesta && typeof respuesta === "object") {
            const posibleNumero =
                respuesta.totalPagado ??
                respuesta.saldo ??
                respuesta.monto ??
                respuesta.valor;

            const numero = Number(posibleNumero);

            return Number.isFinite(numero) ? numero : 0;
        }

        return 0;
    }

    // =====================================================
    // FORMULARIO: REGISTRAR PAGO
    // =====================================================

    function abrirModalNuevoPago() {
        limpiarFormulario();

        modalNuevoPago.hidden = false;

        selectVentaPago.focus();
    }

    function cerrarModalNuevoPago() {
        modalNuevoPago.hidden = true;
        limpiarFormulario();
    }

    function limpiarFormulario() {
        formNuevoPago.reset();

        resumenVentaPago.hidden = true;

        ventaSeleccionada = null;
        totalConfirmadoActual = 0;
        saldoPendienteActual = 0;

        inputMontoPago.disabled = false;
        inputMontoPago.removeAttribute("max");

        limpiarTodosLosErrores();
    }

    function mostrarError(elemento, texto) {
        elemento.textContent = texto;
    }

    function limpiarError(elemento) {
        elemento.textContent = "";
    }

    function limpiarTodosLosErrores() {
        limpiarError(errorVentaPago);
        limpiarError(errorFormaPago);
        limpiarError(errorMontoPago);
        limpiarError(errorReferenciaPago);
    }

    async function manejarSeleccionVenta() {
        limpiarError(errorVentaPago);
        limpiarError(errorMontoPago);

        resumenVentaPago.hidden = true;
        ventaSeleccionada = null;

        const ventaId = selectVentaPago.value;

        if (!ventaId) return;

        try {
            await consultarDatosVenta(ventaId);

        } catch (error) {
            resumenVentaPago.hidden = true;

            mostrarError(errorVentaPago, error.message);
        }
    }

    function validarFormulario() {
        limpiarTodosLosErrores();

        let valido = true;

        const ventaId = selectVentaPago.value;
        const formaPagoId = selectFormaPagoNueva.value;

        const monto = inputMontoPago.value.trim();
        const referencia = inputReferenciaPago.value.trim();

        if (!ventaId || !ventaSeleccionada) {
            mostrarError(
                errorVentaPago,
                "Selecciona una venta válida."
            );

            valido = false;
        }

        if (!formaPagoId) {
            mostrarError(
                errorFormaPago,
                "Selecciona una forma de pago."
            );

            valido = false;
        }

        const montoNumero = Number(monto);

        if (!monto || !Number.isFinite(montoNumero) || montoNumero <= 0) {
            mostrarError(
                errorMontoPago,
                "Ingresa un monto mayor que cero."
            );

            valido = false;

        } else if (!/^\d+(\.\d{1,2})?$/.test(monto)) {
            mostrarError(
                errorMontoPago,
                "El monto debe tener como máximo dos decimales."
            );

            valido = false;

        } else if (montoNumero > saldoPendienteActual + 0.000001) {
            mostrarError(
                errorMontoPago,
                `El abono no puede superar el saldo de ${formatearMoneda(saldoPendienteActual)}.`
            );

            valido = false;
        }

        if (referencia.length > 150) {
            mostrarError(
                errorReferenciaPago,
                "La referencia no puede superar los 150 caracteres."
            );

            valido = false;
        }

        return valido;
    }

    async function guardarPago(event) {
        event.preventDefault();

        if (!validarFormulario()) return;

        const datos = {
            ventaId: Number(selectVentaPago.value),
            formaPagoId: Number(selectFormaPagoNueva.value),
            monto: Number(inputMontoPago.value),
            referencia: inputReferenciaPago.value.trim() || null
        };

        btnGuardarPago.disabled = true;
        btnGuardarPago.textContent = "Registrando...";

        try {
            await solicitar(API_PAGOS, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(datos)
            });

            cerrarModalNuevoPago();

            mostrarMensaje(
                "El pago se registró correctamente y quedó pendiente de confirmación.",
                "success"
            );

            await Promise.all([
                cargarPagos(),
                cargarVentas()
            ]);

        } catch (error) {
            console.error("Error al registrar pago:", error);

            mostrarMensaje(
                error.message || "No fue posible registrar el pago.",
                "error"
            );

        } finally {
            btnGuardarPago.disabled = false;
            btnGuardarPago.textContent = "Registrar pago";
        }
    }

    // =====================================================
    // DETALLE DE PAGO
    // =====================================================

    function abrirDetallePago(id) {
        const pago = pagos.find(
            item => String(item.id) === String(id)
        );

        if (!pago) {
            mostrarMensaje("No se encontró el pago seleccionado.", "error");
            return;
        }

        pagoSeleccionado = pago;

        detallePagoId.textContent = `#${pago.id}`;
        detallePagoVenta.textContent = `#${pago.ventaId}`;

        detallePagoForma.textContent =
            obtenerNombreFormaPago(pago.formaPagoId);

        detallePagoMonto.textContent = formatearMoneda(pago.monto);

        detallePagoReferencia.textContent =
            pago.referencia || "Sin referencia";

        detallePagoEstado.textContent =
            obtenerEstadoTexto(pago.estado);

        detallePagoFecha.textContent =
            pago.fechaPago ? formatearFecha(pago.fechaPago) : "Pendiente";

        detallePagoFechaConfirmacion.textContent =
            pago.fechaConfirmacion
                ? formatearFecha(pago.fechaConfirmacion)
                : "Sin confirmar";

        const pendiente =
            String(pago.estado).toUpperCase() === "PENDIENTE";

        btnConfirmarPago.hidden = !pendiente;
        btnAnularPago.hidden = !pendiente;

        modalDetallePago.hidden = false;
    }

    function cerrarModalDetallePago() {
        modalDetallePago.hidden = true;
        pagoSeleccionado = null;
    }

    // =====================================================
    // CONFIRMAR PAGO
    // =====================================================

    async function confirmarPago() {
        if (!pagoSeleccionado) return;

        const pago = pagoSeleccionado;

        if (String(pago.estado).toUpperCase() !== "PENDIENTE") {
            mostrarMensaje(
                "Solo se pueden confirmar pagos pendientes.",
                "warning"
            );

            return;
        }

        const confirmar = window.confirm(
            `¿Confirmar el pago #${pago.id} por ${formatearMoneda(pago.monto)}?\n\n` +
            "Si este pago completa el importe de la venta, el sistema completará la venta y procesará el inventario y las inscripciones."
        );

        if (!confirmar) return;

        btnConfirmarPago.disabled = true;
        btnConfirmarPago.textContent = "Confirmando...";

        try {
            await solicitar(`${API_PAGOS}/${pago.id}/confirmar`, {
                method: "PATCH"
            });

            cerrarModalDetallePago();

            mostrarMensaje(
                `El pago #${pago.id} fue confirmado correctamente.`,
                "success"
            );

            await Promise.all([
                cargarPagos(),
                cargarVentas()
            ]);

        } catch (error) {
            console.error("Error al confirmar pago:", error);

            mostrarMensaje(
                error.message || "No fue posible confirmar el pago.",
                "error"
            );

        } finally {
            btnConfirmarPago.disabled = false;
            btnConfirmarPago.textContent = "Confirmar pago";
        }
    }

    // =====================================================
    // ANULAR PAGO
    // =====================================================

    async function anularPago() {
        if (!pagoSeleccionado) return;

        const pago = pagoSeleccionado;

        if (String(pago.estado).toUpperCase() !== "PENDIENTE") {
            mostrarMensaje(
                "Solo se pueden anular pagos pendientes.",
                "warning"
            );

            return;
        }

        const confirmar = window.confirm(
            `¿Estás seguro de anular el pago #${pago.id}?\n\n` +
            "Esta operación no podrá deshacerse desde esta pantalla."
        );

        if (!confirmar) return;

        btnAnularPago.disabled = true;
        btnAnularPago.textContent = "Anulando...";

        try {
            await solicitar(`${API_PAGOS}/${pago.id}/anular`, {
                method: "PATCH"
            });

            cerrarModalDetallePago();

            mostrarMensaje(
                `El pago #${pago.id} fue anulado correctamente.`,
                "success"
            );

            await Promise.all([
                cargarPagos(),
                cargarVentas()
            ]);

        } catch (error) {
            console.error("Error al anular pago:", error);

            mostrarMensaje(
                error.message || "No fue posible anular el pago.",
                "error"
            );

        } finally {
            btnAnularPago.disabled = false;
            btnAnularPago.textContent = "Anular pago";
        }
    }

    // =====================================================
    // EVENTOS
    // =====================================================

    btnNuevoPago.addEventListener("click", abrirModalNuevoPago);

    btnCerrarNuevoPago.addEventListener(
        "click",
        cerrarModalNuevoPago
    );

    btnCancelarNuevoPago.addEventListener(
        "click",
        cerrarModalNuevoPago
    );

    selectVentaPago.addEventListener(
        "change",
        manejarSeleccionVenta
    );

    formNuevoPago.addEventListener("submit", guardarPago);

    btnCerrarDetallePago.addEventListener(
        "click",
        cerrarModalDetallePago
    );

    btnCerrarDetallePagoFooter.addEventListener(
        "click",
        cerrarModalDetallePago
    );

    btnConfirmarPago.addEventListener(
        "click",
        confirmarPago
    );

    btnAnularPago.addEventListener(
        "click",
        anularPago
    );

    btnActualizar.addEventListener("click", async () => {
        try {
            await Promise.all([
                cargarVentas(),
                cargarPagos()
            ]);

            actualizarFiltrosDesdeURL();

            mostrarMensaje(
                "La información de pagos fue actualizada.",
                "success"
            );

        } catch (error) {
            mostrarMensaje(error.message, "error");
        }
    });

    btnLimpiarFiltros.addEventListener(
        "click",
        limpiarFiltros
    );

    inputBuscar.addEventListener("input", aplicarFiltros);
    selectEstado.addEventListener("change", aplicarFiltros);
    selectFormaFiltro.addEventListener("change", aplicarFiltros);
    selectVentaFiltro.addEventListener("change", aplicarFiltros);

    // Cerrar modales al pulsar fuera del contenido.
    modalNuevoPago.addEventListener("click", event => {
        if (
            event.target.classList.contains("pagos-modal__backdrop")
        ) {
            cerrarModalNuevoPago();
        }
    });

    modalDetallePago.addEventListener("click", event => {
        if (
            event.target.classList.contains("pagos-modal__backdrop")
        ) {
            cerrarModalDetallePago();
        }
    });

    document.addEventListener("keydown", event => {
        if (event.key !== "Escape") return;

        if (!modalNuevoPago.hidden) {
            cerrarModalNuevoPago();
        }

        if (!modalDetallePago.hidden) {
            cerrarModalDetallePago();
        }
    });

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    inicializar();
});
