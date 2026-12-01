
document.addEventListener("DOMContentLoaded", () => {
    "use strict";

    // =====================================================
    // CONFIGURACIÓN
    // =====================================================

    const pagina = document.querySelector(".ventas-page");

    if (!pagina) return;

    const navegacionTabla = document.getElementById("paginacionTabla");
    const paginarTabla = crearPaginacionTabla(navegacionTabla, renderizarVentas);

    const API_VENTAS = pagina.dataset.apiVentas;
    const API_VENTA_BASE = pagina.dataset.apiVentaBase;
    const ADMIN_PAGOS_URL = pagina.dataset.adminPagosUrl;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    )?.content;

    // =====================================================
    // ELEMENTOS DEL DOM
    // =====================================================

    const inputBuscar = document.getElementById("inputBuscarVenta");
    const selectEstado = document.getElementById("selectEstadoVenta");
    const selectOrigen = document.getElementById("selectOrigenVenta");
    const inputFechaDesde = document.getElementById("inputFechaDesde");
    const inputFechaHasta = document.getElementById("inputFechaHasta");

    const btnActualizar = document.getElementById("btnActualizarVentas");
    const btnLimpiarFiltros = document.getElementById(
        "btnLimpiarFiltrosVentas"
    );

    const tablaBody = document.getElementById("tablaVentasBody");
    const contadorVentas = document.getElementById("contadorVentas");

    const resumenTotal = document.getElementById("resumenTotalVentas");
    const resumenPendientes = document.getElementById(
        "resumenVentasPendientes"
    );
    const resumenCompletadas = document.getElementById(
        "resumenVentasCompletadas"
    );
    const resumenMonto = document.getElementById("resumenMontoVentas");

    const modal = document.getElementById("modalDetalleVenta");

    const btnCerrarModal = document.getElementById(
        "btnCerrarDetalleVenta"
    );
    const btnCerrarModalFooter = document.getElementById(
        "btnCerrarDetalleVentaFooter"
    );
    const btnAnularVenta = document.getElementById("btnAnularVenta");
    const btnVerPagos = document.getElementById("btnVerPagosVenta");

    const mensaje = document.getElementById("mensajeVentas");

    const detalleVentaId = document.getElementById("detalleVentaId");
    const detalleVentaFecha = document.getElementById("detalleVentaFecha");
    const detalleVentaOrigen = document.getElementById("detalleVentaOrigen");
    const detalleVentaEstado = document.getElementById("detalleVentaEstado");
    const detalleVentaLimite = document.getElementById("detalleVentaLimite");

    const detalleCompradorNombre = document.getElementById(
        "detalleCompradorNombre"
    );
    const detalleCompradorDocumento = document.getElementById(
        "detalleCompradorDocumento"
    );
    const detalleCompradorTelefono = document.getElementById(
        "detalleCompradorTelefono"
    );
    const detalleCompradorCorreo = document.getElementById(
        "detalleCompradorCorreo"
    );

    const tablaDetalleBody = document.getElementById(
        "tablaDetalleVentaBody"
    );

    const detalleSubtotal = document.getElementById(
        "detalleVentaSubtotal"
    );
    const detalleDescuento = document.getElementById(
        "detalleVentaDescuento"
    );
    const detalleTotal = document.getElementById("detalleVentaTotal");

    // =====================================================
    // ESTADO
    // =====================================================

    let ventas = [];
    let ventaSeleccionada = null;
    let cargando = false;
    let mensajeTimeout = null;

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

        const fechaNormalizada = valor.includes("T")
            ? valor
            : valor.replace(" ", "T");

        const date = new Date(fechaNormalizada);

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

    function obtenerFechaComparacion(fecha) {
        if (!fecha) return "";

        return String(fecha).substring(0, 10);
    }

    function obtenerEstadoTexto(estado) {
        const estados = {
            PENDIENTE: "Pendiente",
            COMPLETADA: "Completada",
            ANULADA: "Anulada"
        };

        return estados[String(estado ?? "").toUpperCase()] ?? estado ?? "—";
    }

    function obtenerOrigenTexto(origen) {
        const origenes = {
            WEB: "Catálogo web",
            ADMIN: "Administración"
        };

        return origenes[String(origen ?? "").toUpperCase()] ?? origen ?? "—";
    }

    function obtenerClaseEstado(estado) {
        switch (String(estado ?? "").toUpperCase()) {
            case "PENDIENTE":
                return "ventas-status ventas-status--pending";

            case "COMPLETADA":
                return "ventas-status ventas-status--completed";

            case "ANULADA":
                return "ventas-status ventas-status--cancelled";

            default:
                return "ventas-status";
        }
    }

    function crearElemento(tag, className, texto) {
        const elemento = document.createElement(tag);

        if (className) elemento.className = className;
        if (texto !== undefined) elemento.textContent = texto;

        return elemento;
    }

    function mostrarMensaje(texto, tipo = "info") {
        if (!mensaje) return;

        clearTimeout(mensajeTimeout);

        mensaje.textContent = texto;
        mensaje.className = `ventas-message ventas-message--${tipo}`;
        mensaje.hidden = false;

        mensajeTimeout = setTimeout(() => {
            mensaje.hidden = true;
        }, 5000);
    }

    function ocultarMensaje() {
        if (!mensaje) return;

        clearTimeout(mensajeTimeout);
        mensaje.hidden = true;
    }

    async function obtenerMensajeError(response) {
        try {
            const data = await response.json();

            if (data.detalles && typeof data.detalles === "object") {
                const errores = Object.values(data.detalles);

                if (errores.length > 0) {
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

        if (configuracion.method &&
            configuracion.method.toUpperCase() !== "GET") {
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
    // CARGA DE VENTAS
    // =====================================================

    async function cargarVentas() {
        if (cargando) return;

        cargando = true;
        btnActualizar.disabled = true;

        navegacionTabla.hidden = true;
        tablaBody.replaceChildren();

        const filaCarga = crearElemento(
            "tr",
            "",
            ""
        );

        const celdaCarga = crearElemento(
            "td",
            "ventas-table-message",
            "Cargando ventas..."
        );

        celdaCarga.colSpan = 8;
        filaCarga.appendChild(celdaCarga);
        tablaBody.appendChild(filaCarga);

        contadorVentas.textContent = "Consultando registros...";

        try {
            const respuesta = await solicitar(API_VENTAS);

            if (!Array.isArray(respuesta)) {
                throw new Error("El servidor devolvió un formato de ventas inválido.");
            }

            ventas = respuesta;

            actualizarResumen();
            aplicarFiltros();

        } catch (error) {
            console.error("Error al cargar ventas:", error);

            ventas = [];

            actualizarResumen();

            tablaBody.replaceChildren();

            const fila = crearElemento("tr");
            const celda = crearElemento(
                "td",
                "ventas-table-message",
                error.message || "No fue posible cargar las ventas."
            );

            celda.colSpan = 8;
            fila.appendChild(celda);
            tablaBody.appendChild(fila);

            contadorVentas.textContent = "Error al cargar ventas.";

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
        const total = ventas.length;

        const pendientes = ventas.filter(
            venta => String(venta.estado).toUpperCase() === "PENDIENTE"
        ).length;

        const completadas = ventas.filter(
            venta => String(venta.estado).toUpperCase() === "COMPLETADA"
        ).length;

        const montoCompletado = ventas
            .filter(
                venta => String(venta.estado).toUpperCase() === "COMPLETADA"
            )
            .reduce(
                (acumulado, venta) => acumulado + Number(venta.total ?? 0),
                0
            );

        resumenTotal.textContent = total;
        resumenPendientes.textContent = pendientes;
        resumenCompletadas.textContent = completadas;
        resumenMonto.textContent = formatearMoneda(montoCompletado);
    }

    // =====================================================
    // FILTROS
    // =====================================================

    function obtenerVentasFiltradas() {
        const busqueda = escaparBusqueda(inputBuscar.value);
        const estado = selectEstado.value.toUpperCase();
        const origen = selectOrigen.value.toUpperCase();

        const desde = inputFechaDesde.value;
        const hasta = inputFechaHasta.value;

        return ventas.filter(venta => {
            const comprador = venta.comprador || {};

            const textoBusqueda = escaparBusqueda([
                formatearCodigoVenta(venta.id),
                venta.id,
                comprador.nombreCompleto,
                comprador.tipoDocumento,
                comprador.numeroDocumento
            ].join(" "));

            const coincideBusqueda =
                !busqueda || textoBusqueda.includes(busqueda);

            const coincideEstado =
                !estado || String(venta.estado ?? "").toUpperCase() === estado;

            const coincideOrigen =
                !origen || String(venta.origen ?? "").toUpperCase() === origen;

            const fechaVenta = obtenerFechaComparacion(venta.fechaVenta);

            const coincideDesde =
                !desde || (fechaVenta && fechaVenta >= desde);

            const coincideHasta =
                !hasta || (fechaVenta && fechaVenta <= hasta);

            return (
                coincideBusqueda &&
                coincideEstado &&
                coincideOrigen &&
                coincideDesde &&
                coincideHasta
            );
        });
    }

    function aplicarFiltros() {
        const resultado = obtenerVentasFiltradas().sort((a, b) => a.id - b.id);

        paginarTabla(resultado);

        contadorVentas.textContent =
            resultado.length === 1
                ? "Se encontró 1 venta."
                : `Se encontraron ${resultado.length} ventas.`;
    }

    function limpiarFiltros() {
        inputBuscar.value = "";
        selectEstado.value = "";
        selectOrigen.value = "";
        inputFechaDesde.value = "";
        inputFechaHasta.value = "";

        aplicarFiltros();
    }

    // =====================================================
    // TABLA DE VENTAS
    // =====================================================

    function renderizarVentas(lista) {
        tablaBody.replaceChildren();

        if (!lista.length) {
            const fila = crearElemento("tr");

            const celda = crearElemento(
                "td",
                "ventas-table-message",
                "No se encontraron ventas con los filtros seleccionados."
            );

            celda.colSpan = 8;
            fila.appendChild(celda);
            tablaBody.appendChild(fila);

            return;
        }

        lista.forEach(venta => {
            tablaBody.appendChild(crearFilaVenta(venta));
        });
    }

    function crearFilaVenta(venta) {
        const fila = crearElemento("tr");

        const comprador = venta.comprador || {};

        const nombreComprador =
            comprador.nombreCompleto || "Comprador no disponible";

        // Número
        const celdaId = crearElemento(
            "td",
            "ventas-table__id",
            formatearCodigoVenta(venta.id)
        );

        // Fecha
        const celdaFecha = crearElemento(
            "td",
            "",
            formatearFecha(venta.fechaVenta)
        );

        // Comprador
        const celdaComprador = crearElemento("td");

        const nombre = crearElemento(
            "strong",
            "ventas-table__buyer",
            nombreComprador
        );

        const documento = crearElemento(
            "span",
            "ventas-table__document",
            comprador.numeroDocumento
                ? `${comprador.tipoDocumento || "Documento"}: ${comprador.numeroDocumento}`
                : "Sin documento"
        );

        celdaComprador.append(nombre, documento);

        // Origen
        const celdaOrigen = crearElemento(
            "td",
            "",
            obtenerOrigenTexto(venta.origen)
        );

        // Total
        const celdaTotal = crearElemento(
            "td",
            "ventas-table__amount",
            formatearMoneda(venta.total)
        );

        // Estado
        const celdaEstado = crearElemento("td");

        const estado = crearElemento(
            "span",
            obtenerClaseEstado(venta.estado),
            obtenerEstadoTexto(venta.estado)
        );

        celdaEstado.appendChild(estado);

        // Fecha límite
        const celdaLimite = crearElemento(
            "td",
            "",
            venta.fechaLimitePago
                ? formatearFecha(venta.fechaLimitePago)
                : "No aplica"
        );

        // Acciones
        const celdaAcciones = crearElemento(
            "td",
            "ventas-table__actions"
        );

        const btnDetalle = crearElemento(
            "button",
            "ventas-action-button",
            "Ver detalle"
        );

        btnDetalle.type = "button";
        btnDetalle.dataset.ventaId = venta.id;
        btnDetalle.setAttribute(
            "aria-label",
            `Ver detalle de la venta ${formatearCodigoVenta(venta.id)}`
        );

        btnDetalle.addEventListener("click", () => {
            abrirDetalleVenta(venta.id);
        });

        celdaAcciones.appendChild(btnDetalle);

        fila.append(
            celdaId,
            celdaFecha,
            celdaComprador,
            celdaOrigen,
            celdaTotal,
            celdaEstado,
            celdaLimite,
            celdaAcciones
        );

        return fila;
    }

    // =====================================================
    // MODAL DE DETALLE
    // =====================================================

    async function abrirDetalleVenta(id) {
        try {
            ocultarMensaje();

            tablaDetalleBody.replaceChildren();

            const fila = crearElemento("tr");
            const celda = crearElemento(
                "td",
                "",
                "Cargando detalles..."
            );

            celda.colSpan = 6;
            fila.appendChild(celda);
            tablaDetalleBody.appendChild(fila);

            modal.hidden = false;

            const venta = await solicitar(`${API_VENTA_BASE}${id}`);

            if (!venta || !venta.id) {
                throw new Error("No se encontró la información de la venta.");
            }

            ventaSeleccionada = venta;

            renderizarDetalleVenta(venta);

        } catch (error) {
            console.error("Error al consultar venta:", error);

            cerrarModal();

            mostrarMensaje(
                error.message || "No fue posible consultar el detalle.",
                "error"
            );
        }
    }

    function renderizarDetalleVenta(venta) {
        const comprador = venta.comprador || {};

        document.getElementById("modalDetalleVentaSubtitulo").textContent =
            `Información de la venta ${formatearCodigoVenta(venta.id)}`;

        detalleVentaId.textContent = formatearCodigoVenta(venta.id);
        detalleVentaFecha.textContent = formatearFecha(venta.fechaVenta);
        detalleVentaOrigen.textContent = obtenerOrigenTexto(venta.origen);
        detalleVentaEstado.textContent = obtenerEstadoTexto(venta.estado);

        detalleVentaLimite.textContent = venta.fechaLimitePago
            ? formatearFecha(venta.fechaLimitePago)
            : "No aplica";

        detalleCompradorNombre.textContent =
            comprador.nombreCompleto || "No disponible";

        detalleCompradorDocumento.textContent =
            comprador.numeroDocumento
                ? `${comprador.tipoDocumento || "Documento"}: ${comprador.numeroDocumento}`
                : "No disponible";

        detalleCompradorTelefono.textContent =
            comprador.telefono || "No registrado";

        detalleCompradorCorreo.textContent =
            comprador.correo || "No registrado";

        renderizarDetalles(venta.detalles || []);

        detalleSubtotal.textContent = formatearMoneda(venta.subtotal);
        detalleDescuento.textContent = formatearMoneda(venta.descuento);
        detalleTotal.textContent = formatearMoneda(venta.total);

        btnVerPagos.href = `${ADMIN_PAGOS_URL}?ventaId=${encodeURIComponent(venta.id)}`;

        const pendiente =
            String(venta.estado ?? "").toUpperCase() === "PENDIENTE";

        btnAnularVenta.hidden = !pendiente;
    }

    // =====================================================
    // DETALLES DE PRODUCTOS Y SERVICIOS
    // =====================================================

    function renderizarDetalles(detalles) {
        tablaDetalleBody.replaceChildren();

        if (!detalles.length) {
            const fila = crearElemento("tr");
            const celda = crearElemento(
                "td",
                "",
                "Esta venta no tiene detalles registrados."
            );

            celda.colSpan = 6;
            fila.appendChild(celda);
            tablaDetalleBody.appendChild(fila);

            return;
        }

        detalles.forEach(detalle => {
            const fila = crearElemento("tr");

            const tipo = String(detalle.tipo ?? "").toUpperCase();

            const celdaTipo = crearElemento(
                "td",
                "",
                tipo === "PRODUCTO"
                    ? "Producto"
                    : tipo === "SERVICIO"
                        ? "Servicio"
                        : tipo || "—"
            );

            const celdaNombre = crearElemento(
                "td",
                "",
                detalle.nombre || "Artículo no disponible"
            );

            const celdaCantidad = crearElemento(
                "td",
                "",
                detalle.cantidad ?? 0
            );

            const celdaPrecio = crearElemento(
                "td",
                "",
                formatearMoneda(detalle.precioUnitario)
            );

            const celdaDescuento = crearElemento(
                "td",
                "",
                formatearMoneda(detalle.descuento)
            );

            const celdaSubtotal = crearElemento(
                "td",
                "",
                formatearMoneda(detalle.subtotal)
            );

            fila.append(
                celdaTipo,
                celdaNombre,
                celdaCantidad,
                celdaPrecio,
                celdaDescuento,
                celdaSubtotal
            );

            tablaDetalleBody.appendChild(fila);
        });
    }

    // =====================================================
    // CERRAR MODAL
    // =====================================================

    function cerrarModal() {
        modal.hidden = true;
        ventaSeleccionada = null;
    }

    btnCerrarModal.addEventListener("click", cerrarModal);

    btnCerrarModalFooter.addEventListener("click", cerrarModal);

    modal.addEventListener("click", event => {
        if (
            event.target.classList.contains("ventas-modal__backdrop")
        ) {
            cerrarModal();
        }
    });

    document.addEventListener("keydown", event => {
        if (event.key === "Escape" && !modal.hidden) {
            cerrarModal();
        }
    });

    // =====================================================
    // ANULAR VENTA
    // =====================================================

    async function anularVenta() {
        if (!ventaSeleccionada) return;

        const estado = String(
            ventaSeleccionada.estado ?? ""
        ).toUpperCase();

        if (estado !== "PENDIENTE") {
            mostrarMensaje(
                "Solo se pueden anular ventas pendientes.",
                "warning"
            );

            return;
        }

        const confirmar = window.confirm(
            `¿Estás seguro de anular la venta #${ventaSeleccionada.id}?\n\n` +
            "Esta operación no podrá deshacerse desde esta pantalla."
        );

        if (!confirmar) return;

        const id = ventaSeleccionada.id;

        btnAnularVenta.disabled = true;
        btnAnularVenta.textContent = "Anulando...";

        try {
            await solicitar(`${API_VENTA_BASE}${id}/anular`, {
                method: "PATCH"
            });

            cerrarModal();

            mostrarMensaje(
                `La venta #${id} fue anulada correctamente.`,
                "success"
            );

            await cargarVentas();

        } catch (error) {
            console.error("Error al anular venta:", error);

            mostrarMensaje(
                error.message || "No fue posible anular la venta.",
                "error"
            );

        } finally {
            btnAnularVenta.disabled = false;
            btnAnularVenta.textContent = "Anular venta";
        }
    }

    btnAnularVenta.addEventListener("click", anularVenta);

    // =====================================================
    // EVENTOS DE FILTROS
    // =====================================================

    inputBuscar.addEventListener("input", aplicarFiltros);
    selectEstado.addEventListener("change", aplicarFiltros);
    selectOrigen.addEventListener("change", aplicarFiltros);
    inputFechaDesde.addEventListener("change", aplicarFiltros);
    inputFechaHasta.addEventListener("change", aplicarFiltros);

    btnLimpiarFiltros.addEventListener("click", limpiarFiltros);

    btnActualizar.addEventListener("click", cargarVentas);

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    cargarVentas();
});
