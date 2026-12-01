
document.addEventListener("DOMContentLoaded", () => {
    "use strict";

    // =====================================================
    // CONFIGURACIÓN
    // =====================================================

    const pagina = document.querySelector(".pagos-page");

    if (!pagina) return;

    const navegacionTabla = document.getElementById("paginacionTabla");
    const paginarTabla = crearPaginacionTabla(navegacionTabla, renderizarPagos);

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
    const modalNuevo = document.getElementById("modalNuevoPago");
    const formulario = document.getElementById("formNuevoPago");

    const selectVentaPago = document.getElementById("selectVentaPago");
    const selectFormaNueva = document.getElementById(
        "selectFormaPagoNueva"
    );

    const inputMonto = document.getElementById("inputMontoPago");
    const inputReferencia = document.getElementById(
        "inputReferenciaPago"
    );

    const btnGuardarPago = document.getElementById("btnGuardarPago");

    const btnCerrarNuevo = document.getElementById("btnCerrarNuevoPago");
    const btnCancelarNuevo = document.getElementById(
        "btnCancelarNuevoPago"
    );

    const resumenVenta = document.getElementById("resumenVentaPago");

    const ventaComprador = document.getElementById("ventaPagoComprador");
    const ventaEstado = document.getElementById("ventaPagoEstado");
    const ventaTotal = document.getElementById("ventaPagoTotal");
    const ventaConfirmado = document.getElementById(
        "ventaPagoConfirmado"
    );
    const ventaSaldo = document.getElementById("ventaPagoSaldo");

    // Errores del formulario
    const errorVenta = document.getElementById("errorVentaPago");
    const errorForma = document.getElementById("errorFormaPago");
    const errorMonto = document.getElementById("errorMontoPago");
    const errorReferencia = document.getElementById(
        "errorReferenciaPago"
    );

    // Modal de detalle
    const modalDetalle = document.getElementById("modalDetallePago");

    const btnCerrarDetalle = document.getElementById(
        "btnCerrarDetallePago"
    );
    const btnCerrarDetalleFooter = document.getElementById(
        "btnCerrarDetallePagoFooter"
    );

    const btnConfirmar = document.getElementById("btnConfirmarPago");
    const btnAnular = document.getElementById("btnAnularPago");

    const mensaje = document.getElementById("mensajePagos");

    // =====================================================
    // ESTADO
    // =====================================================

    let pagos = [];
    let ventas = [];
    let formasPago = [];

    let pagoSeleccionado = null;
    let ventaSeleccionada = null;

    let totalConfirmadoActual = 0;
    let saldoDisponibleActual = 0;

    let cargando = false;
    let guardando = false;
    let procesandoAccion = false;

    let mensajeTimeout = null;

    const formasPagoMap = new Map();

    // =====================================================
    // UTILIDADES
    // =====================================================

    function normalizar(valor) {
        return String(valor ?? "")
            .trim()
            .toLocaleLowerCase("es-PE")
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

        return estados[String(estado ?? "").toUpperCase()] ??
            estado ??
            "—";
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

    function obtenerNombreComprador(venta) {
        return venta?.comprador?.nombreCompleto ||
            "Comprador no disponible";
    }

    function crearElemento(tag, clase, texto) {
        const elemento = document.createElement(tag);

        if (clase) elemento.className = clase;
        if (texto !== undefined) elemento.textContent = texto;

        return elemento;
    }

    function mostrarMensaje(texto, tipo = "info") {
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

    function establecerError(elemento, texto) {
        elemento.textContent = texto || "";
    }

    function limpiarErrores() {
        establecerError(errorVenta, "");
        establecerError(errorForma, "");
        establecerError(errorMonto, "");
        establecerError(errorReferencia, "");
    }

    function limpiarResumenVenta() {
        ventaSeleccionada = null;
        totalConfirmadoActual = 0;
        saldoDisponibleActual = 0;

        resumenVenta.hidden = true;

        inputMonto.removeAttribute("max");
        inputMonto.value = "";
    }

    // =====================================================
    // PETICIONES HTTP
    // =====================================================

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

        const texto = await response.text();

        if (!texto.trim()) return null;

        try {
            return JSON.parse(texto);
        } catch {
            return texto;
        }
    }

    // =====================================================
    // CARGA DE INFORMACIÓN
    // =====================================================

    async function cargarDatosIniciales() {
        try {
            navegacionTabla.hidden = true;
            contadorPagos.textContent = "Cargando información...";

            const [respuestaPagos, respuestaVentas, respuestaFormas] =
                await Promise.all([
                    solicitar(API_PAGOS),
                    solicitar(API_VENTAS),
                    solicitar(API_FORMAS_PAGO)
                ]);

            if (!Array.isArray(respuestaPagos)) {
                throw new Error("La respuesta de pagos no es válida.");
            }

            if (!Array.isArray(respuestaVentas)) {
                throw new Error("La respuesta de ventas no es válida.");
            }

            if (!Array.isArray(respuestaFormas)) {
                throw new Error("La respuesta de formas de pago no es válida.");
            }

            pagos = respuestaPagos;
            ventas = respuestaVentas;
            formasPago = respuestaFormas;

            formasPagoMap.clear();

            formasPago.forEach(forma => {
                formasPagoMap.set(Number(forma.id), forma.nombre);
            });

            cargarSelectFormasPago();
            cargarSelectVentas();

            actualizarResumen();
            aplicarFiltros();

            aplicarVentaDesdeURL();

        } catch (error) {
            console.error("Error al cargar pagos:", error);

            pagos = [];
            actualizarResumen();

            tablaBody.replaceChildren();

            const fila = crearElemento("tr");
            const celda = crearElemento(
                "td",
                "pagos-table-message",
                error.message || "No fue posible cargar los pagos."
            );

            celda.colSpan = 9;
            fila.appendChild(celda);
            tablaBody.appendChild(fila);

            contadorPagos.textContent = "Error al cargar los pagos.";

            mostrarMensaje(error.message, "error");
        }
    }

    async function cargarPagos() {
        if (cargando) return;

        cargando = true;
        btnActualizar.disabled = true;

        try {
            const respuesta = await solicitar(API_PAGOS);

            if (!Array.isArray(respuesta)) {
                throw new Error("La respuesta de pagos no es válida.");
            }

            pagos = respuesta;

            actualizarResumen();
            aplicarFiltros();

        } catch (error) {
            console.error("Error al actualizar pagos:", error);
            mostrarMensaje(error.message, "error");

        } finally {
            cargando = false;
            btnActualizar.disabled = false;
        }
    }

    // =====================================================
    // SELECTORES
    // =====================================================

    function cargarSelectFormasPago() {
        selectFormaFiltro.replaceChildren();
        selectFormaNueva.replaceChildren();

        selectFormaFiltro.appendChild(
            new Option("Todas las formas", "")
        );

        selectFormaNueva.appendChild(
            new Option("Selecciona una forma de pago", "")
        );

        formasPago.forEach(forma => {
            selectFormaFiltro.appendChild(
                new Option(forma.nombre, forma.id)
            );

            selectFormaNueva.appendChild(
                new Option(forma.nombre, forma.id)
            );
        });
    }

    function cargarSelectVentas() {
        selectVentaFiltro.replaceChildren();
        selectVentaPago.replaceChildren();

        selectVentaFiltro.appendChild(
            new Option("Todas las ventas", "")
        );

        selectVentaPago.appendChild(
            new Option("Selecciona una venta", "")
        );

        const ventasPendientes = ventas.filter(venta =>
            String(venta.estado ?? "").toUpperCase() === "PENDIENTE"
        );

        ventasPendientes.forEach(venta => {
            const etiqueta =
                `Venta ${formatearCodigoVenta(venta.id)} - ${obtenerNombreComprador(venta)} - ${formatearMoneda(venta.total)}`;

            selectVentaPago.appendChild(
                new Option(etiqueta, venta.id)
            );
        });

        ventas.forEach(venta => {
            const etiqueta =
                `Venta ${formatearCodigoVenta(venta.id)} - ${obtenerNombreComprador(venta)}`;

            selectVentaFiltro.appendChild(
                new Option(etiqueta, venta.id)
            );
        });
    }

    // =====================================================
    // RESUMEN
    // =====================================================

    function actualizarResumen() {
        const pendientes = pagos.filter(
            pago => String(pago.estado).toUpperCase() === "PENDIENTE"
        );

        const confirmados = pagos.filter(
            pago => String(pago.estado).toUpperCase() === "CONFIRMADO"
        );

        const montoConfirmado = confirmados.reduce(
            (total, pago) => total + Number(pago.monto ?? 0),
            0
        );

        resumenTotal.textContent = pagos.length;
        resumenPendientes.textContent = pendientes.length;
        resumenConfirmados.textContent = confirmados.length;

        resumenMontoConfirmado.textContent =
            formatearMoneda(montoConfirmado);
    }

    // =====================================================
    // FILTROS
    // =====================================================

    function formatearCodigoPago(id) {
        return "SKP-" + String(id).padStart(3, "0");
    }

    function obtenerPagosFiltrados() {
        const busqueda = normalizar(inputBuscar.value);
        const estado = selectEstado.value.toUpperCase();
        const formaId = selectFormaFiltro.value;
        const ventaId = selectVentaFiltro.value;

        return pagos.filter(pago => {
            const texto = normalizar([
                formatearCodigoPago(pago.id),
                pago.id,
                formatearCodigoVenta(pago.ventaId),
                pago.ventaId,
                pago.referencia,
                obtenerNombreFormaPago(pago.formaPagoId)
            ].join(" "));

            const coincideBusqueda =
                !busqueda || texto.includes(busqueda);

            const coincideEstado =
                !estado ||
                String(pago.estado ?? "").toUpperCase() === estado;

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

        paginarTabla(resultado);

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
    }

    // =====================================================
    // TABLA
    // =====================================================

    function renderizarPagos(lista) {
        tablaBody.replaceChildren();

        if (!lista.length) {
            const fila = crearElemento("tr");

            const celda = crearElemento(
                "td",
                "pagos-table-message",
                "No se encontraron pagos."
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
            formatearCodigoPago(pago.id)
        );

        const celdaVenta = crearElemento(
            "td",
            "",
            formatearCodigoVenta(pago.ventaId)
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
            pago.fechaPago
                ? formatearFecha(pago.fechaPago)
                : "Pendiente"
        );

        const celdaEstado = crearElemento("td");

        celdaEstado.appendChild(
            crearElemento(
                "span",
                obtenerClaseEstado(pago.estado),
                obtenerEstadoTexto(pago.estado)
            )
        );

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
    // FORMULARIO: CONSULTAR VENTA Y SALDO
    // =====================================================

    async function seleccionarVenta(id) {
        limpiarErrores();

        if (!id) {
            limpiarResumenVenta();
            return;
        }

        try {
            const venta = await solicitar(`${API_VENTAS}/${id}`);

            if (!venta || !venta.id) {
                throw new Error("No se encontró la venta seleccionada.");
            }

            if (String(venta.estado).toUpperCase() !== "PENDIENTE") {
                throw new Error("La venta seleccionada no está pendiente.");
            }

            const [totalPagadoRespuesta, saldoRespuesta] =
                await Promise.all([
                    solicitar(`${API_PAGOS}/venta/${id}/total-pagado`),
                    solicitar(`${API_PAGOS}/venta/${id}/saldo`)
                ]);

            const totalPagado = Number(totalPagadoRespuesta);
            const saldoConfirmado = Number(saldoRespuesta);

            if (
                !Number.isFinite(totalPagado) ||
                !Number.isFinite(saldoConfirmado)
            ) {
                throw new Error("No se pudo calcular el saldo de la venta.");
            }

            // Los pagos pendientes también comprometen parte del total.
            const pagosPendientes = pagos
                .filter(pago =>
                    Number(pago.ventaId) === Number(id) &&
                    String(pago.estado).toUpperCase() === "PENDIENTE"
                )
                .reduce(
                    (total, pago) => total + Number(pago.monto ?? 0),
                    0
                );

            const saldoParaNuevosAbonos = Math.max(
                0,
                saldoConfirmado - pagosPendientes
            );

            ventaSeleccionada = venta;
            totalConfirmadoActual = totalPagado;
            saldoDisponibleActual = saldoParaNuevosAbonos;

            resumenVenta.hidden = false;

            ventaComprador.textContent = obtenerNombreComprador(venta);
            ventaEstado.textContent = obtenerEstadoTexto(venta.estado);

            ventaTotal.textContent = formatearMoneda(venta.total);
            ventaConfirmado.textContent = formatearMoneda(totalPagado);
            ventaSaldo.textContent = formatearMoneda(
                saldoParaNuevosAbonos
            );

            inputMonto.max = saldoParaNuevosAbonos.toFixed(2);

            if (saldoParaNuevosAbonos <= 0) {
                establecerError(
                    errorMonto,
                    "La venta no tiene saldo disponible para registrar nuevos abonos."
                );
            } else {
                establecerError(errorMonto, "");
            }

        } catch (error) {
            console.error("Error al consultar venta:", error);

            limpiarResumenVenta();

            establecerError(errorVenta, error.message);
        }
    }

    // =====================================================
    // VALIDACIÓN DEL FORMULARIO
    // =====================================================

    function validarFormulario() {
        limpiarErrores();

        let valido = true;

        const ventaId = selectVentaPago.value;
        const formaPagoId = selectFormaNueva.value;

        const montoTexto = inputMonto.value.trim();
        const referencia = inputReferencia.value.trim();

        const monto = Number(montoTexto);

        if (!ventaId) {
            establecerError(errorVenta, "Selecciona una venta.");
            valido = false;
        } else if (!ventaSeleccionada) {
            establecerError(
                errorVenta,
                "Espera a que se consulte la información de la venta."
            );
            valido = false;
        }

        if (!formaPagoId) {
            establecerError(errorForma, "Selecciona una forma de pago.");
            valido = false;
        }

        if (!montoTexto) {
            establecerError(errorMonto, "Ingresa el monto del abono.");
            valido = false;
        } else if (!Number.isFinite(monto) || monto <= 0) {
            establecerError(
                errorMonto,
                "El monto debe ser mayor que cero."
            );
            valido = false;
        } else if (!/^\d{1,12}(\.\d{1,2})?$/.test(montoTexto)) {
            establecerError(
                errorMonto,
                "Ingresa un monto válido con máximo dos decimales."
            );
            valido = false;
        } else if (monto > saldoDisponibleActual + 0.000001) {
            establecerError(
                errorMonto,
                `El monto supera el saldo disponible (${formatearMoneda(saldoDisponibleActual)}).`
            );
            valido = false;
        }

        if (referencia.length > 150) {
            establecerError(
                errorReferencia,
                "La referencia no puede superar 150 caracteres."
            );
            valido = false;
        }

        return valido;
    }

    // =====================================================
    // MODAL: REGISTRAR PAGO
    // =====================================================

    function abrirModalNuevoPago() {
        limpiarErrores();
        formulario.reset();

        limpiarResumenVenta();

        modalNuevo.hidden = false;

        const ventaIdURL = new URLSearchParams(
            window.location.search
        ).get("ventaId");

        if (ventaIdURL) {
            const existe = [...selectVentaPago.options].some(
                option => option.value === ventaIdURL
            );

            if (existe) {
                selectVentaPago.value = ventaIdURL;
                seleccionarVenta(ventaIdURL);
            }
        }
    }

    function cerrarModalNuevoPago() {
        if (guardando) return;

        modalNuevo.hidden = true;
        formulario.reset();

        limpiarErrores();
        limpiarResumenVenta();
    }

    // =====================================================
    // REGISTRAR PAGO
    // =====================================================

    async function registrarPago(event) {
        event.preventDefault();

        if (guardando) return;

        if (!validarFormulario()) return;

        const payload = {
            ventaId: Number(selectVentaPago.value),
            formaPagoId: Number(selectFormaNueva.value),
            monto: Number(inputMonto.value),
            referencia: inputReferencia.value.trim() || null
        };

        guardando = true;
        btnGuardarPago.disabled = true;
        btnGuardarPago.textContent = "Registrando...";

        try {
            await solicitar(API_PAGOS, {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(payload)
            });

            cerrarModalNuevoPago();

            mostrarMensaje(
                "El pago fue registrado correctamente y quedó pendiente de confirmación.",
                "success"
            );

            await cargarPagos();

            // Actualizar el selector y la información de ventas.
            await actualizarVentas();

        } catch (error) {
            console.error("Error al registrar pago:", error);

            mostrarMensaje(
                error.message || "No fue posible registrar el pago.",
                "error"
            );

        } finally {
            guardando = false;
            btnGuardarPago.disabled = false;
            btnGuardarPago.textContent = "Registrar pago";
        }
    }

    // =====================================================
    // ACTUALIZAR VENTAS
    // =====================================================

    async function actualizarVentas() {
        try {
            const respuesta = await solicitar(API_VENTAS);

            if (!Array.isArray(respuesta)) {
                throw new Error("La respuesta de ventas no es válida.");
            }

            ventas = respuesta;

            cargarSelectVentas();

        } catch (error) {
            console.error("Error al actualizar ventas:", error);
        }
    }

    // =====================================================
    // MODAL: DETALLE DE PAGO
    // =====================================================

    async function abrirDetallePago(id) {
        try {
            ocultarMensaje();

            const pago = await solicitar(`${API_PAGOS}/${id}`);

            if (!pago || !pago.id) {
                throw new Error("No se encontró el pago.");
            }

            pagoSeleccionado = pago;

            renderizarDetallePago(pago);

            modalDetalle.hidden = false;

        } catch (error) {
            console.error("Error al consultar pago:", error);

            mostrarMensaje(
                error.message || "No fue posible consultar el pago.",
                "error"
            );
        }
    }

    function renderizarDetallePago(pago) {
        document.getElementById("detallePagoSubtitulo").textContent =
            `Información del pago ${formatearCodigoPago(pago.id)}`;

        document.getElementById("detallePagoId").textContent =
            formatearCodigoPago(pago.id);

        document.getElementById("detallePagoVenta").textContent =
            formatearCodigoVenta(pago.ventaId);

        document.getElementById("detallePagoForma").textContent =
            obtenerNombreFormaPago(pago.formaPagoId);

        document.getElementById("detallePagoMonto").textContent =
            formatearMoneda(pago.monto);

        document.getElementById("detallePagoReferencia").textContent =
            pago.referencia || "Sin referencia";

        document.getElementById("detallePagoEstado").textContent =
            obtenerEstadoTexto(pago.estado);

        document.getElementById("detallePagoFecha").textContent =
            pago.fechaPago
                ? formatearFecha(pago.fechaPago)
                : "Pendiente de confirmación";

        document.getElementById(
            "detallePagoFechaConfirmacion"
        ).textContent = pago.fechaConfirmacion
                ? formatearFecha(pago.fechaConfirmacion)
                : "Sin confirmar";

        const pendiente =
            String(pago.estado).toUpperCase() === "PENDIENTE";

        btnConfirmar.hidden = !pendiente;
        btnAnular.hidden = !pendiente;
    }

    function cerrarModalDetalle() {
        if (procesandoAccion) return;

        modalDetalle.hidden = true;
        pagoSeleccionado = null;
    }

    // =====================================================
    // CONFIRMAR PAGO
    // =====================================================

    async function confirmarPago() {
        if (!pagoSeleccionado || procesandoAccion) return;

        if (
            String(pagoSeleccionado.estado).toUpperCase() !== "PENDIENTE"
        ) {
            mostrarMensaje(
                "Solo se pueden confirmar pagos pendientes.",
                "warning"
            );
            return;
        }

        const confirmar = window.confirm(
            `¿Confirmas el pago #${pagoSeleccionado.id} por ${formatearMoneda(pagoSeleccionado.monto)}?\n\n` +
            "Verifica que el dinero haya sido recibido antes de confirmar."
        );

        if (!confirmar) return;

        const id = pagoSeleccionado.id;

        procesandoAccion = true;
        btnConfirmar.disabled = true;
        btnAnular.disabled = true;
        btnConfirmar.textContent = "Confirmando...";

        try {
            await solicitar(`${API_PAGOS}/${id}/confirmar`, {
                method: "PATCH"
            });

            modalDetalle.hidden = true;
            pagoSeleccionado = null;

            mostrarMensaje(
                `El pago #${id} fue confirmado correctamente.`,
                "success"
            );

            await cargarPagos();
            await actualizarVentas();

        } catch (error) {
            console.error("Error al confirmar pago:", error);

            mostrarMensaje(
                error.message || "No fue posible confirmar el pago.",
                "error"
            );

        } finally {
            procesandoAccion = false;
            btnConfirmar.disabled = false;
            btnAnular.disabled = false;
            btnConfirmar.textContent = "Confirmar pago";
        }
    }

    // =====================================================
    // ANULAR PAGO
    // =====================================================

    async function anularPago() {
        if (!pagoSeleccionado || procesandoAccion) return;

        if (
            String(pagoSeleccionado.estado).toUpperCase() !== "PENDIENTE"
        ) {
            mostrarMensaje(
                "Solo se pueden anular pagos pendientes.",
                "warning"
            );
            return;
        }

        const confirmar = window.confirm(
            `¿Estás seguro de anular el pago #${pagoSeleccionado.id}?\n\n` +
            "Esta acción no se puede deshacer desde esta pantalla."
        );

        if (!confirmar) return;

        const id = pagoSeleccionado.id;

        procesandoAccion = true;
        btnAnular.disabled = true;
        btnConfirmar.disabled = true;
        btnAnular.textContent = "Anulando...";

        try {
            await solicitar(`${API_PAGOS}/${id}/anular`, {
                method: "PATCH"
            });

            modalDetalle.hidden = true;
            pagoSeleccionado = null;

            mostrarMensaje(
                `El pago #${id} fue anulado correctamente.`,
                "success"
            );

            await cargarPagos();
            await actualizarVentas();

        } catch (error) {
            console.error("Error al anular pago:", error);

            mostrarMensaje(
                error.message || "No fue posible anular el pago.",
                "error"
            );

        } finally {
            procesandoAccion = false;
            btnAnular.disabled = false;
            btnConfirmar.disabled = false;
            btnAnular.textContent = "Anular pago";
        }
    }

    // =====================================================
    // FILTRO DESDE URL
    // =====================================================

    function aplicarVentaDesdeURL() {
        const params = new URLSearchParams(window.location.search);
        const ventaId = params.get("ventaId");

        if (!ventaId) return;

        const existe = [...selectVentaFiltro.options].some(
            option => option.value === ventaId
        );

        if (existe) {
            selectVentaFiltro.value = ventaId;
            aplicarFiltros();
        }
    }

    // =====================================================
    // EVENTOS
    // =====================================================

    inputBuscar.addEventListener("input", aplicarFiltros);

    selectEstado.addEventListener("change", aplicarFiltros);

    selectFormaFiltro.addEventListener("change", aplicarFiltros);

    selectVentaFiltro.addEventListener("change", aplicarFiltros);

    btnLimpiarFiltros.addEventListener("click", limpiarFiltros);

    btnActualizar.addEventListener("click", async () => {
        await cargarPagos();
        await actualizarVentas();
    });

    btnNuevoPago.addEventListener("click", abrirModalNuevoPago);

    btnCerrarNuevo.addEventListener(
        "click",
        cerrarModalNuevoPago
    );

    btnCancelarNuevo.addEventListener(
        "click",
        cerrarModalNuevoPago
    );

    selectVentaPago.addEventListener("change", () => {
        seleccionarVenta(selectVentaPago.value);
    });

    formulario.addEventListener("submit", registrarPago);

    btnCerrarDetalle.addEventListener(
        "click",
        cerrarModalDetalle
    );

    btnCerrarDetalleFooter.addEventListener(
        "click",
        cerrarModalDetalle
    );

    btnConfirmar.addEventListener("click", confirmarPago);

    btnAnular.addEventListener("click", anularPago);

    modalNuevo.addEventListener("click", event => {
        if (
            event.target.classList.contains("pagos-modal__backdrop")
        ) {
            cerrarModalNuevoPago();
        }
    });

    modalDetalle.addEventListener("click", event => {
        if (
            event.target.classList.contains("pagos-modal__backdrop")
        ) {
            cerrarModalDetalle();
        }
    });

    document.addEventListener("keydown", event => {
        if (event.key !== "Escape") return;

        if (!modalNuevo.hidden) {
            cerrarModalNuevoPago();
        }

        if (!modalDetalle.hidden) {
            cerrarModalDetalle();
        }
    });

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    cargarDatosIniciales();
});
