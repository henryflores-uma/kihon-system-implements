document.addEventListener("DOMContentLoaded", () => {
    "use strict";

    // =====================================================
    // CONFIGURACIÓN
    // =====================================================

    const pagina = document.querySelector(".descuentos-page");

    if (!pagina) return;

    const API_PROMOCIONES = pagina.dataset.apiPromociones;
    const API_OPCIONES = pagina.dataset.apiOpciones;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    const elementos = {
        tabla: document.getElementById("tablaPromocionesBody"),
        buscar: document.getElementById("inputBuscarPromocion"),
        filtroAlcance: document.getElementById("selectFiltroAlcance"),
        filtroEstado: document.getElementById("selectFiltroEstado"),
        contador: document.getElementById("contadorPromociones"),

        total: document.getElementById("resumenTotalPromociones"),
        activas: document.getElementById("resumenPromocionesActivas"),
        inactivas: document.getElementById("resumenPromocionesInactivas"),
        vigentes: document.getElementById("resumenPromocionesVigentes"),

        modal: document.getElementById("modalPromocion"),
        formulario: document.getElementById("formPromocion"),
        modalTitulo: document.getElementById("modalPromocionTitulo"),

        inputNombre: document.getElementById("inputNombrePromocion"),
        inputDescripcion: document.getElementById("inputDescripcionPromocion"),
        selectAlcance: document.getElementById("selectAlcancePromocion"),
        selectTipo: document.getElementById("selectTipoDescuento"),
        inputValor: document.getElementById("inputValorDescuento"),
        ayudaValor: document.getElementById("ayudaValorDescuento"),
        selectEstado: document.getElementById("selectEstadoPromocion"),
        fechaInicio: document.getElementById("inputFechaInicio"),
        fechaFin: document.getElementById("inputFechaFin"),

        seccionAsociaciones: document.getElementById("seccionAsociacionesPromocion"),
        grupoProductos: document.getElementById("grupoProductosPromocion"),
        selectProductos: document.getElementById("selectProductosPromocion"),
        errorProductos: document.getElementById("errorProductosPromocion"),

        grupoServicios: document.getElementById("grupoServiciosPromocion"),
        selectServicios: document.getElementById("selectServiciosPromocion"),
        errorServicios: document.getElementById("errorServiciosPromocion"),

        grupoCategorias: document.getElementById("grupoCategoriasPromocion"),
        selectCategorias: document.getElementById("selectCategoriasPromocion"),
        errorCategorias: document.getElementById("errorCategoriasPromocion"),

        errorNombre: document.getElementById("errorNombrePromocion"),
        errorDescripcion: document.getElementById("errorDescripcionPromocion"),
        errorAlcance: document.getElementById("errorAlcancePromocion"),
        errorTipo: document.getElementById("errorTipoDescuento"),
        errorValor: document.getElementById("errorValorDescuento"),
        errorEstado: document.getElementById("errorEstadoPromocion"),
        errorFechaInicio: document.getElementById("errorFechaInicio"),
        errorFechaFin: document.getElementById("errorFechaFin"),

        btnNueva: document.getElementById("btnNuevaPromocion"),
        btnCerrar: document.getElementById("btnCerrarModalPromocion"),
        btnCancelar: document.getElementById("btnCancelarPromocion"),
        btnGuardar: document.getElementById("btnGuardarPromocion"),

        modalDetalle: document.getElementById("modalDetallePromocion"),
        detalleSubtitulo: document.getElementById("detallePromocionSubtitulo"),
        detalleNombre: document.getElementById("detallePromocionNombre"),
        detalleEstado: document.getElementById("detallePromocionEstado"),
        detalleAlcance: document.getElementById("detallePromocionAlcance"),
        detalleTipo: document.getElementById("detallePromocionTipo"),
        detalleValor: document.getElementById("detallePromocionValor"),
        detalleInicio: document.getElementById("detallePromocionInicio"),
        detalleFin: document.getElementById("detallePromocionFin"),
        detalleUsuario: document.getElementById("detallePromocionUsuario"),
        detalleDescripcion: document.getElementById("detallePromocionDescripcion"),

        detalleAsociaciones: document.getElementById("detalleAsociacionesPromocion"),
        detalleProductos: document.getElementById("detalleProductosPromocion"),
        listaDetalleProductos: document.getElementById("listaDetalleProductos"),
        detalleServicios: document.getElementById("detalleServiciosPromocion"),
        listaDetalleServicios: document.getElementById("listaDetalleServicios"),
        detalleCategorias: document.getElementById("detalleCategoriasPromocion"),
        listaDetalleCategorias: document.getElementById("listaDetalleCategorias"),

        btnCerrarDetalle: document.getElementById("btnCerrarDetallePromocion"),
        btnCerrarDetalleFooter: document.getElementById("btnCerrarDetallePromocionFooter"),
        btnEditarDesdeDetalle: document.getElementById("btnEditarDesdeDetalle"),

        mensaje: document.getElementById("mensajeDescuentos"),
        btnLimpiar: document.getElementById("btnLimpiarFiltrosPromociones"),
        btnActualizar: document.getElementById("btnActualizarPromociones")
    };

    // =====================================================
    // ESTADO
    // =====================================================

    let promociones = [];
    let opciones = {
        productos: [],
        servicios: [],
        categorias: []
    };

    let promocionActual = null;
    let mensajeTimeout = null;

    // =====================================================
    // UTILIDADES
    // =====================================================

    const obtenerFechaActual = () => {
        const ahora = new Date();
        const year = ahora.getFullYear();
        const month = String(ahora.getMonth() + 1).padStart(2, "0");
        const day = String(ahora.getDate()).padStart(2, "0");

        return `${year}-${month}-${day}`;
    };

    const escaparTexto = (valor) => {
        if (valor === null || valor === undefined) return "";
        return String(valor);
    };

    const mostrarMensaje = (mensaje, tipo = "success") => {
        if (!elementos.mensaje) return;

        clearTimeout(mensajeTimeout);

        elementos.mensaje.textContent = mensaje;
        elementos.mensaje.className = `descuentos-message descuentos-message--${tipo}`;
        elementos.mensaje.hidden = false;

        mensajeTimeout = setTimeout(() => {
            elementos.mensaje.hidden = true;
        }, 4500);
    };

    const obtenerMensajeError = async (respuesta) => {
        try {
            const datos = await respuesta.json();

            return datos.mensaje
                || datos.message
                || datos.error
                || "No se pudo completar la operación.";
        } catch {
            return "No se pudo completar la operación.";
        }
    };

    const realizarPeticion = async (url, configuracion = {}) => {
        const headers = new Headers(configuracion.headers || {});

        headers.set("Accept", "application/json");

        if (configuracion.body && !headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }

        if (
            csrfToken &&
            csrfHeader &&
            ["POST", "PUT", "PATCH", "DELETE"].includes(
                (configuracion.method || "GET").toUpperCase()
            )
        ) {
            headers.set(csrfHeader, csrfToken);
        }

        const respuesta = await fetch(url, {
            ...configuracion,
            headers,
            credentials: "same-origin"
        });

        if (!respuesta.ok) {
            const mensaje = await obtenerMensajeError(respuesta);
            throw new Error(mensaje);
        }

        if (respuesta.status === 204) return null;

        const contenido = respuesta.headers.get("content-type") || "";

        if (contenido.includes("application/json")) {
            return respuesta.json();
        }

        return null;
    };

    const formatearFecha = (fecha) => {
        if (!fecha) return "—";

        const coincidencia = String(fecha).match(
            /^(\d{4})-(\d{2})-(\d{2})/
        );

        if (!coincidencia) return String(fecha);

        return `${coincidencia[3]}/${coincidencia[2]}/${coincidencia[1]}`;
    };

    const obtenerFechaComparable = (fecha) => {
        if (!fecha) return null;

        const valor = String(fecha).replace(" ", "T");
        const resultado = new Date(valor);

        return Number.isNaN(resultado.getTime()) ? null : resultado;
    };

    const estaVigente = (promocion) => {
        if (promocion.estado !== "ACTIVO") return false;

        const ahora = new Date();
        const inicio = obtenerFechaComparable(promocion.fechaInicio);
        const fin = obtenerFechaComparable(promocion.fechaFin);

        if (!inicio || !fin) return false;

        return ahora >= inicio && ahora <= fin;
    };

    const formatearValor = (promocion) => {
        const valor = Number(promocion.valorDescuento);

        if (!Number.isFinite(valor)) return "—";

        if (promocion.tipoDescuento === "PORCENTAJE") {
            return `${valor.toLocaleString("es-PE", {
                maximumFractionDigits: 2
            })}%`;
        }

        return `S/ ${valor.toLocaleString("es-PE", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        })}`;
    };

    const obtenerTextoAlcance = (alcance) => {
        const nombres = {
            GENERAL: "General",
            PRODUCTO: "Producto",
            SERVICIO: "Servicio",
            CATEGORIA: "Categoría"
        };

        return nombres[alcance] || alcance || "—";
    };

    const obtenerTextoTipo = (tipo) => {
        const nombres = {
            PORCENTAJE: "Porcentaje",
            MONTO_FIJO: "Monto fijo"
        };

        return nombres[tipo] || tipo || "—";
    };

    const crearElemento = (etiqueta, clase, texto) => {
        const elemento = document.createElement(etiqueta);

        if (clase) elemento.className = clase;

        elemento.textContent = escaparTexto(texto);

        return elemento;
    };

    const obtenerSeleccionados = (select) => {
        if (!select) return [];

        return Array.from(select.selectedOptions)
            .map((opcion) => Number(opcion.value))
            .filter((id) => Number.isInteger(id) && id > 0);
    };

    const seleccionarOpciones = (select, ids = []) => {
        if (!select) return;

        const valores = new Set(ids.map((id) => String(id)));

        Array.from(select.options).forEach((opcion) => {
            opcion.selected = valores.has(opcion.value);
        });
    };

    // =====================================================
    // MODALES
    // =====================================================

    const abrirModal = (modal) => {
        if (!modal) return;

        modal.hidden = false;
        modal.setAttribute("aria-hidden", "false");
        modal.classList.add("is-visible", "active", "show");

        document.body.classList.add("modal-open");
    };

    const cerrarModal = (modal) => {
        if (!modal) return;

        modal.hidden = true;
        modal.setAttribute("aria-hidden", "true");
        modal.classList.remove("is-visible", "active", "show");

        if (
            (!elementos.modal || elementos.modal.hidden) &&
            (!elementos.modalDetalle || elementos.modalDetalle.hidden)
        ) {
            document.body.classList.remove("modal-open");
        }
    };

    // =====================================================
    // CARGA DE OPCIONES
    // =====================================================

    const cargarOpcionesSelect = (select, lista, textoInicial) => {
        if (!select) return;

        select.replaceChildren();

        if (!select.multiple) {
            const opcionInicial = document.createElement("option");
            opcionInicial.value = "";
            opcionInicial.textContent = textoInicial;
            select.appendChild(opcionInicial);
        }

        lista.forEach((item) => {
            const opcion = document.createElement("option");

            opcion.value = item.id;
            opcion.textContent = item.nombre;

            select.appendChild(opcion);
        });
    };

    const cargarOpciones = async () => {
        const datos = await realizarPeticion(API_OPCIONES);

        opciones = {
            productos: Array.isArray(datos?.productos) ? datos.productos : [],
            servicios: Array.isArray(datos?.servicios) ? datos.servicios : [],
            categorias: Array.isArray(datos?.categorias) ? datos.categorias : []
        };

        cargarOpcionesSelect(
            elementos.selectProductos,
            opciones.productos,
            "Selecciona productos"
        );

        cargarOpcionesSelect(
            elementos.selectServicios,
            opciones.servicios,
            "Selecciona servicios"
        );

        cargarOpcionesSelect(
            elementos.selectCategorias,
            opciones.categorias,
            "Selecciona categorías"
        );
    };

    // =====================================================
    // CARGA DE PROMOCIONES
    // =====================================================

    const cargarPromociones = async () => {
        try {
            const datos = await realizarPeticion(API_PROMOCIONES);

            promociones = Array.isArray(datos) ? datos : [];

            actualizarResumen();
            aplicarFiltros();

        } catch (error) {
            console.error("Error al cargar promociones:", error);
            mostrarMensaje(error.message, "error");

            promociones = [];
            actualizarResumen();
            renderizarTabla([]);
        }
    };

    // =====================================================
    // RESUMEN
    // =====================================================

    const actualizarResumen = () => {
        const total = promociones.length;

        const activas = promociones.filter(
            (promocion) => promocion.estado === "ACTIVO"
        ).length;

        const inactivas = promociones.filter(
            (promocion) => promocion.estado === "INACTIVO"
        ).length;

        const vigentes = promociones.filter(estaVigente).length;

        if (elementos.total) elementos.total.textContent = total;
        if (elementos.activas) elementos.activas.textContent = activas;
        if (elementos.inactivas) elementos.inactivas.textContent = inactivas;
        if (elementos.vigentes) elementos.vigentes.textContent = vigentes;
    };

    // =====================================================
    // TABLA
    // =====================================================

    const crearBotonAccion = (texto, accion, id, clase, titulo) => {
        const boton = document.createElement("button");

        boton.type = "button";
        boton.className = clase;
        boton.dataset.action = accion;
        boton.dataset.id = id;
        boton.textContent = texto;
        boton.title = titulo;
        boton.setAttribute("aria-label", titulo);

        return boton;
    };

    const renderizarTabla = (lista) => {
        if (!elementos.tabla) return;

        elementos.tabla.replaceChildren();

        if (lista.length === 0) {
            const fila = document.createElement("tr");
            const celda = document.createElement("td");

            celda.colSpan = 8;
            celda.className = "descuentos-empty";
            celda.textContent = "No se encontraron promociones.";

            fila.appendChild(celda);
            elementos.tabla.appendChild(fila);

            return;
        }

        lista.forEach((promocion) => {
            const fila = document.createElement("tr");

            const celdaId = crearElemento(
                "td",
                "descuentos-table__id",
                `#${promocion.id}`
            );

            const celdaNombre = document.createElement("td");
            const nombre = crearElemento(
                "span",
                "descuentos-table__name",
                promocion.nombre
            );

            celdaNombre.appendChild(nombre);

            if (promocion.descripcion) {
                const descripcion = crearElemento(
                    "small",
                    "descuentos-table__description",
                    promocion.descripcion
                );

                celdaNombre.appendChild(descripcion);
            }

            const celdaAlcance = crearElemento(
                "td",
                "",
                obtenerTextoAlcance(promocion.alcance)
            );

            const celdaTipo = crearElemento(
                "td",
                "",
                obtenerTextoTipo(promocion.tipoDescuento)
            );

            const celdaValor = crearElemento(
                "td",
                "descuentos-table__value",
                formatearValor(promocion)
            );

            const celdaVigencia = crearElemento(
                "td",
                "",
                `${formatearFecha(promocion.fechaInicio)} - ${formatearFecha(promocion.fechaFin)}`
            );

            const celdaEstado = document.createElement("td");
            const estado = crearElemento(
                "span",
                `descuentos-status descuentos-status--${String(promocion.estado).toLowerCase()}`,
                promocion.estado === "ACTIVO" ? "Activo" : "Inactivo"
            );

            celdaEstado.appendChild(estado);

            const celdaAcciones = document.createElement("td");
            celdaAcciones.className = "descuentos-table__actions";

            celdaAcciones.appendChild(
                crearBotonAccion(
                    "Ver",
                    "view",
                    promocion.id,
                    "descuentos-action",
                    "Ver detalles"
                )
            );

            celdaAcciones.appendChild(
                crearBotonAccion(
                    "Editar",
                    "edit",
                    promocion.id,
                    "descuentos-action",
                    "Editar promoción"
                )
            );

            if (promocion.estado === "ACTIVO") {
                celdaAcciones.appendChild(
                    crearBotonAccion(
                        "Desactivar",
                        "deactivate",
                        promocion.id,
                        "descuentos-action descuentos-action--danger",
                        "Desactivar promoción"
                    )
                );
            } else {
                celdaAcciones.appendChild(
                    crearBotonAccion(
                        "Activar",
                        "activate",
                        promocion.id,
                        "descuentos-action descuentos-action--success",
                        "Activar promoción"
                    )
                );
            }

            fila.append(
                celdaId,
                celdaNombre,
                celdaAlcance,
                celdaTipo,
                celdaValor,
                celdaVigencia,
                celdaEstado,
                celdaAcciones
            );

            elementos.tabla.appendChild(fila);
        });
    };

    // =====================================================
    // FILTROS
    // =====================================================

    const aplicarFiltros = () => {
        const busqueda = elementos.buscar?.value.trim().toLowerCase() || "";
        const alcance = elementos.filtroAlcance?.value || "";
        const estado = elementos.filtroEstado?.value || "";

        const filtradas = promociones.filter((promocion) => {
            const coincideTexto =
                !busqueda ||
                String(promocion.nombre || "").toLowerCase().includes(busqueda) ||
                String(promocion.descripcion || "").toLowerCase().includes(busqueda);

            const coincideAlcance =
                !alcance || promocion.alcance === alcance;

            const coincideEstado =
                !estado || promocion.estado === estado;

            return coincideTexto && coincideAlcance && coincideEstado;
        });

        renderizarTabla(filtradas);

        if (elementos.contador) {
            elementos.contador.textContent =
                `${filtradas.length} promoción${filtradas.length !== 1 ? "es" : ""}`;
        }
    };

    // =====================================================
    // FORMULARIO Y VALIDACIONES
    // =====================================================

    const limpiarErrores = () => {
        const errores = [
            elementos.errorNombre,
            elementos.errorDescripcion,
            elementos.errorAlcance,
            elementos.errorTipo,
            elementos.errorValor,
            elementos.errorEstado,
            elementos.errorFechaInicio,
            elementos.errorFechaFin,
            elementos.errorProductos,
            elementos.errorServicios,
            elementos.errorCategorias
        ];

        errores.forEach((elemento) => {
            if (elemento) elemento.textContent = "";
        });

        elementos.formulario
            ?.querySelectorAll(".is-invalid")
            .forEach((elemento) => elemento.classList.remove("is-invalid"));
    };

    const mostrarErrorCampo = (campo, elementoError, mensaje) => {
        if (elementoError) elementoError.textContent = mensaje;

        if (campo) campo.classList.add("is-invalid");
    };

    const mostrarAsociaciones = () => {
        const alcance = elementos.selectAlcance?.value;

        const mostrarProductos = alcance === "PRODUCTO";
        const mostrarServicios = alcance === "SERVICIO";
        const mostrarCategorias = alcance === "CATEGORIA";

        const requiereAsociaciones =
            mostrarProductos || mostrarServicios || mostrarCategorias;

        if (elementos.seccionAsociaciones) {
            elementos.seccionAsociaciones.hidden = !requiereAsociaciones;
        }

        if (elementos.grupoProductos) {
            elementos.grupoProductos.hidden = !mostrarProductos;
        }

        if (elementos.grupoServicios) {
            elementos.grupoServicios.hidden = !mostrarServicios;
        }

        if (elementos.grupoCategorias) {
            elementos.grupoCategorias.hidden = !mostrarCategorias;
        }

        if (!mostrarProductos) seleccionarOpciones(elementos.selectProductos);
        if (!mostrarServicios) seleccionarOpciones(elementos.selectServicios);
        if (!mostrarCategorias) seleccionarOpciones(elementos.selectCategorias);

        limpiarErrores();
    };

    const actualizarAyudaValor = () => {
        const porcentaje = elementos.selectTipo?.value === "PORCENTAJE";

        if (elementos.ayudaValor) {
            elementos.ayudaValor.textContent = porcentaje
                ? "Ingresa un porcentaje entre 0 y 100."
                : "Ingresa el monto fijo que se descontará en soles.";
        }

        if (elementos.inputValor) {
            elementos.inputValor.max = porcentaje ? "100" : "";
        }
    };

    const validarFormulario = () => {
        limpiarErrores();

        let valido = true;

        const nombre = elementos.inputNombre?.value.trim() || "";
        const descripcion = elementos.inputDescripcion?.value.trim() || "";
        const alcance = elementos.selectAlcance?.value || "";
        const tipo = elementos.selectTipo?.value || "";
        const valor = Number(elementos.inputValor?.value);
        const estado = elementos.selectEstado?.value || "";
        const fechaInicio = elementos.fechaInicio?.value || "";
        const fechaFin = elementos.fechaFin?.value || "";

        if (!nombre) {
            mostrarErrorCampo(
                elementos.inputNombre,
                elementos.errorNombre,
                "El nombre de la promoción es obligatorio."
            );
            valido = false;
        }

        if (nombre.length > 120) {
            mostrarErrorCampo(
                elementos.inputNombre,
                elementos.errorNombre,
                "El nombre no debe superar los 120 caracteres."
            );
            valido = false;
        }

        if (descripcion.length > 500) {
            mostrarErrorCampo(
                elementos.inputDescripcion,
                elementos.errorDescripcion,
                "La descripción no debe superar los 500 caracteres."
            );
            valido = false;
        }

        if (!alcance) {
            mostrarErrorCampo(
                elementos.selectAlcance,
                elementos.errorAlcance,
                "Selecciona el alcance de la promoción."
            );
            valido = false;
        }

        if (!tipo) {
            mostrarErrorCampo(
                elementos.selectTipo,
                elementos.errorTipo,
                "Selecciona el tipo de descuento."
            );
            valido = false;
        }

        if (
            !Number.isFinite(valor) ||
            valor <= 0
        ) {
            mostrarErrorCampo(
                elementos.inputValor,
                elementos.errorValor,
                "El valor del descuento debe ser mayor que cero."
            );
            valido = false;
        }

        if (tipo === "PORCENTAJE" && valor > 100) {
            mostrarErrorCampo(
                elementos.inputValor,
                elementos.errorValor,
                "El porcentaje no puede superar el 100%."
            );
            valido = false;
        }

        if (!estado) {
            mostrarErrorCampo(
                elementos.selectEstado,
                elementos.errorEstado,
                "Selecciona el estado de la promoción."
            );
            valido = false;
        }

        if (!fechaInicio) {
            mostrarErrorCampo(
                elementos.fechaInicio,
                elementos.errorFechaInicio,
                "La fecha de inicio es obligatoria."
            );
            valido = false;
        }

        if (!fechaFin) {
            mostrarErrorCampo(
                elementos.fechaFin,
                elementos.errorFechaFin,
                "La fecha de fin es obligatoria."
            );
            valido = false;
        }

        if (fechaInicio && fechaFin && fechaFin <= fechaInicio) {
            mostrarErrorCampo(
                elementos.fechaFin,
                elementos.errorFechaFin,
                "La fecha de fin debe ser posterior a la fecha de inicio."
            );
            valido = false;
        }

        if (alcance === "PRODUCTO" && obtenerSeleccionados(elementos.selectProductos).length === 0) {
            if (elementos.errorProductos) {
                elementos.errorProductos.textContent =
                    "Selecciona al menos un producto.";
            }

            valido = false;
        }

        if (alcance === "SERVICIO" && obtenerSeleccionados(elementos.selectServicios).length === 0) {
            if (elementos.errorServicios) {
                elementos.errorServicios.textContent =
                    "Selecciona al menos un servicio.";
            }

            valido = false;
        }

        if (alcance === "CATEGORIA" && obtenerSeleccionados(elementos.selectCategorias).length === 0) {
            if (elementos.errorCategorias) {
                elementos.errorCategorias.textContent =
                    "Selecciona al menos una categoría.";
            }

            valido = false;
        }

        return valido;
    };

    const construirSolicitud = () => {
        const alcance = elementos.selectAlcance.value;

        return {
            nombre: elementos.inputNombre.value.trim(),
            descripcion: elementos.inputDescripcion.value.trim() || null,
            alcance,
            tipoDescuento: elementos.selectTipo.value,
            valorDescuento: Number(elementos.inputValor.value),
            fechaInicio: `${elementos.fechaInicio.value}:00`,
            fechaFin: `${elementos.fechaFin.value}:00`,
            estado: elementos.selectEstado.value,

            productoIds: alcance === "PRODUCTO"
                ? obtenerSeleccionados(elementos.selectProductos)
                : [],

            servicioIds: alcance === "SERVICIO"
                ? obtenerSeleccionados(elementos.selectServicios)
                : [],

            categoriaIds: alcance === "CATEGORIA"
                ? obtenerSeleccionados(elementos.selectCategorias)
                : []
        };
    };

    const limpiarFormulario = () => {
        elementos.formulario?.reset();

        promocionActual = null;

        limpiarErrores();
        mostrarAsociaciones();
        actualizarAyudaValor();

        if (elementos.btnGuardar) {
            elementos.btnGuardar.disabled = false;
            elementos.btnGuardar.textContent = "Guardar promoción";
        }
    };

    const abrirFormularioNuevo = () => {
        limpiarFormulario();

        if (elementos.modalTitulo) {
            elementos.modalTitulo.textContent = "Nueva promoción";
        }

        if (elementos.btnGuardar) {
            elementos.btnGuardar.textContent = "Guardar promoción";
        }

        if (elementos.fechaInicio) {
            elementos.fechaInicio.min = obtenerFechaActual();
        }

        if (elementos.fechaFin) {
            elementos.fechaFin.min = obtenerFechaActual();
        }

        abrirModal(elementos.modal);
    };

    const abrirFormularioEdicion = (promocion) => {
        limpiarFormulario();

        promocionActual = promocion;

        if (elementos.modalTitulo) {
            elementos.modalTitulo.textContent = "Editar promoción";
        }

        if (elementos.btnGuardar) {
            elementos.btnGuardar.textContent = "Actualizar promoción";
        }

        elementos.inputNombre.value = promocion.nombre || "";
        elementos.inputDescripcion.value = promocion.descripcion || "";
        elementos.selectAlcance.value = promocion.alcance || "";
        elementos.selectTipo.value = promocion.tipoDescuento || "";
        elementos.inputValor.value = promocion.valorDescuento ?? "";
        elementos.selectEstado.value = promocion.estado || "ACTIVO";

        elementos.fechaInicio.value = String(promocion.fechaInicio || "").slice(0, 16);
        elementos.fechaFin.value = String(promocion.fechaFin || "").slice(0, 16);

        seleccionarOpciones(
            elementos.selectProductos,
            (promocion.productos || []).map((item) => item.id)
        );

        seleccionarOpciones(
            elementos.selectServicios,
            (promocion.servicios || []).map((item) => item.id)
        );

        seleccionarOpciones(
            elementos.selectCategorias,
            (promocion.categorias || []).map((item) => item.id)
        );

        mostrarAsociaciones();
        actualizarAyudaValor();

        abrirModal(elementos.modal);
    };

    // =====================================================
    // GUARDAR / ACTUALIZAR
    // =====================================================

    const guardarPromocion = async (evento) => {
        evento.preventDefault();

        if (!validarFormulario()) {
            mostrarMensaje(
                "Revisa los campos señalados antes de continuar.",
                "error"
            );
            return;
        }

        const esEdicion = Boolean(promocionActual);
        const url = esEdicion
            ? `${API_PROMOCIONES}/${promocionActual.id}`
            : API_PROMOCIONES;

        const metodo = esEdicion ? "PUT" : "POST";

        try {
            if (elementos.btnGuardar) {
                elementos.btnGuardar.disabled = true;
                elementos.btnGuardar.textContent = "Guardando...";
            }

            await realizarPeticion(url, {
                method: metodo,
                body: JSON.stringify(construirSolicitud())
            });

            cerrarModal(elementos.modal);

            mostrarMensaje(
                esEdicion
                    ? "La promoción se actualizó correctamente."
                    : "La promoción se registró correctamente."
            );

            await cargarPromociones();

        } catch (error) {
            console.error("Error al guardar promoción:", error);
            mostrarMensaje(error.message, "error");

        } finally {
            if (elementos.btnGuardar) {
                elementos.btnGuardar.disabled = false;
                elementos.btnGuardar.textContent = promocionActual
                    ? "Actualizar promoción"
                    : "Guardar promoción";
            }
        }
    };

    // =====================================================
    // DETALLE DE PROMOCIÓN
    // =====================================================

    const renderizarListaDetalle = (contenedor, lista) => {
        if (!contenedor) return;

        contenedor.replaceChildren();

        if (!Array.isArray(lista) || lista.length === 0) {
            contenedor.appendChild(
                crearElemento("li", "", "Sin asociaciones registradas.")
            );
            return;
        }

        lista.forEach((item) => {
            contenedor.appendChild(
                crearElemento("li", "", item.nombre)
            );
        });
    };

    const mostrarDetalle = (promocion) => {
        promocionActual = promocion;

        if (elementos.detalleSubtitulo) {
            elementos.detalleSubtitulo.textContent = `Promoción #${promocion.id}`;
        }

        if (elementos.detalleNombre) {
            elementos.detalleNombre.textContent = promocion.nombre || "—";
        }

        if (elementos.detalleEstado) {
            elementos.detalleEstado.textContent =
                promocion.estado === "ACTIVO" ? "Activo" : "Inactivo";

            elementos.detalleEstado.className =
                `descuentos-status descuentos-status--${String(promocion.estado).toLowerCase()}`;
        }

        if (elementos.detalleAlcance) {
            elementos.detalleAlcance.textContent =
                obtenerTextoAlcance(promocion.alcance);
        }

        if (elementos.detalleTipo) {
            elementos.detalleTipo.textContent =
                obtenerTextoTipo(promocion.tipoDescuento);
        }

        if (elementos.detalleValor) {
            elementos.detalleValor.textContent = formatearValor(promocion);
        }

        if (elementos.detalleInicio) {
            elementos.detalleInicio.textContent =
                formatearFecha(promocion.fechaInicio);
        }

        if (elementos.detalleFin) {
            elementos.detalleFin.textContent =
                formatearFecha(promocion.fechaFin);
        }

        if (elementos.detalleUsuario) {
            elementos.detalleUsuario.textContent =
                promocion.usuarioCreacion || "—";
        }

        if (elementos.detalleDescripcion) {
            elementos.detalleDescripcion.textContent =
                promocion.descripcion || "Sin descripción.";
        }

        const productos = promocion.productos || [];
        const servicios = promocion.servicios || [];
        const categorias = promocion.categorias || [];

        renderizarListaDetalle(elementos.listaDetalleProductos, productos);
        renderizarListaDetalle(elementos.listaDetalleServicios, servicios);
        renderizarListaDetalle(elementos.listaDetalleCategorias, categorias);

        if (elementos.detalleProductos) {
            elementos.detalleProductos.hidden = productos.length === 0;
        }

        if (elementos.detalleServicios) {
            elementos.detalleServicios.hidden = servicios.length === 0;
        }

        if (elementos.detalleCategorias) {
            elementos.detalleCategorias.hidden = categorias.length === 0;
        }

        const tieneAsociaciones =
            productos.length > 0 ||
            servicios.length > 0 ||
            categorias.length > 0;

        if (elementos.detalleAsociaciones) {
            elementos.detalleAsociaciones.hidden = !tieneAsociaciones;
        }

        abrirModal(elementos.modalDetalle);
    };

    // =====================================================
    // ACTIVAR / DESACTIVAR
    // =====================================================

    const cambiarEstadoPromocion = async (id, accion) => {
        const activar = accion === "activate";

        const confirmacion = window.confirm(
            activar
                ? "¿Deseas activar esta promoción?"
                : "¿Deseas desactivar esta promoción?"
        );

        if (!confirmacion) return;

        try {
            await realizarPeticion(
                `${API_PROMOCIONES}/${id}/${activar ? "activar" : "desactivar"}`,
                { method: "PATCH" }
            );

            mostrarMensaje(
                activar
                    ? "La promoción se activó correctamente."
                    : "La promoción se desactivó correctamente."
            );

            await cargarPromociones();

        } catch (error) {
            console.error("Error al cambiar estado:", error);
            mostrarMensaje(error.message, "error");
        }
    };

    // =====================================================
    // EVENTOS DE LA TABLA
    // =====================================================

    elementos.tabla?.addEventListener("click", (evento) => {
        const boton = evento.target.closest("[data-action][data-id]");

        if (!boton) return;

        const accion = boton.dataset.action;
        const id = Number(boton.dataset.id);

        const promocion = promociones.find(
            (item) => Number(item.id) === id
        );

        if (!promocion) {
            mostrarMensaje("No se encontró la promoción seleccionada.", "error");
            return;
        }

        switch (accion) {
            case "view":
                mostrarDetalle(promocion);
                break;

            case "edit":
                abrirFormularioEdicion(promocion);
                break;

            case "activate":
            case "deactivate":
                cambiarEstadoPromocion(id, accion);
                break;

            default:
                break;
        }
    });

    // =====================================================
    // EVENTOS DEL FORMULARIO
    // =====================================================

    elementos.btnNueva?.addEventListener("click", abrirFormularioNuevo);

    elementos.btnCerrar?.addEventListener("click", () => {
        cerrarModal(elementos.modal);
    });

    elementos.btnCancelar?.addEventListener("click", () => {
        cerrarModal(elementos.modal);
    });

    elementos.formulario?.addEventListener("submit", guardarPromocion);

    elementos.selectAlcance?.addEventListener("change", mostrarAsociaciones);

    elementos.selectTipo?.addEventListener("change", actualizarAyudaValor);

    elementos.fechaInicio?.addEventListener("change", () => {
        if (elementos.fechaFin) {
            elementos.fechaFin.min = elementos.fechaInicio.value || obtenerFechaActual();

            if (
                elementos.fechaFin.value &&
                elementos.fechaFin.value <= elementos.fechaInicio.value
            ) {
                elementos.fechaFin.value = "";
            }
        }
    });

    // =====================================================
    // EVENTOS DEL DETALLE
    // =====================================================

    elementos.btnCerrarDetalle?.addEventListener("click", () => {
        cerrarModal(elementos.modalDetalle);
    });

    elementos.btnCerrarDetalleFooter?.addEventListener("click", () => {
        cerrarModal(elementos.modalDetalle);
    });

    elementos.btnEditarDesdeDetalle?.addEventListener("click", () => {
        if (!promocionActual) return;

        const promocion = promociones.find(
            (item) => Number(item.id) === Number(promocionActual.id)
        ) || promocionActual;

        cerrarModal(elementos.modalDetalle);
        abrirFormularioEdicion(promocion);
    });

    // =====================================================
    // EVENTOS DE FILTROS
    // =====================================================

    elementos.buscar?.addEventListener("input", aplicarFiltros);
    elementos.filtroAlcance?.addEventListener("change", aplicarFiltros);
    elementos.filtroEstado?.addEventListener("change", aplicarFiltros);

    elementos.btnLimpiar?.addEventListener("click", () => {
        if (elementos.buscar) elementos.buscar.value = "";
        if (elementos.filtroAlcance) elementos.filtroAlcance.value = "";
        if (elementos.filtroEstado) elementos.filtroEstado.value = "";

        aplicarFiltros();
    });

    elementos.btnActualizar?.addEventListener("click", async () => {
        await cargarPromociones();
        mostrarMensaje("Listado de promociones actualizado.");
    });

    // =====================================================
    // CIERRE DE MODALES
    // =====================================================

    [elementos.modal, elementos.modalDetalle].forEach((modal) => {
        modal?.addEventListener("click", (evento) => {
            if (evento.target === modal) {
                cerrarModal(modal);
            }
        });
    });

    document.addEventListener("keydown", (evento) => {
        if (evento.key !== "Escape") return;

        if (elementos.modal && !elementos.modal.hidden) {
            cerrarModal(elementos.modal);
        }

        if (elementos.modalDetalle && !elementos.modalDetalle.hidden) {
            cerrarModal(elementos.modalDetalle);
        }
    });

    // =====================================================
    // INICIALIZACIÓN
    // =====================================================

    const inicializar = async () => {
        try {
            if (!API_PROMOCIONES || !API_OPCIONES) {
                throw new Error(
                    "No se encontraron las rutas API de promociones en el HTML."
                );
            }

            await cargarOpciones();
            await cargarPromociones();

            mostrarAsociaciones();
            actualizarAyudaValor();

        } catch (error) {
            console.error("Error al inicializar descuentos:", error);
            mostrarMensaje(error.message, "error");
        }
    };

    inicializar();
});