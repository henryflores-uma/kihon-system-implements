
document.addEventListener("DOMContentLoaded", () => {
    "use strict";

    // =========================================================
    // ELEMENTOS DEL DOM
    // =========================================================

    const graficoMensual = document.getElementById("graficoVentasMensuales");
    const graficoProductos = document.getElementById("graficoProductosVendidos");
    const graficoServicios = document.getElementById("graficoServiciosVendidos");

    const formularioFiltros = document.querySelector(".reportes-filters__grid");
    const fechaInicio = document.getElementById("fechaInicio");
    const fechaFin = document.getElementById("fechaFin");

    const selectorFormato = document.getElementById("formatoExportacion");
    const botonExportar = document.getElementById("btnExportarReporte");
    const mensajeReporte = document.getElementById("mensajeReporte");

    const botonesGraficos = document.querySelectorAll("[data-chart-target]");
    const panelesGraficos = document.querySelectorAll("[data-chart-panel]");

    const tablaProductosBody = document.getElementById("tablaProductosBody");
    const tablaServiciosBody = document.getElementById("tablaServiciosBody");

    // =========================================================
    // DATOS DEL SERVIDOR
    // =========================================================

    const datosReporte = window.datosReporteVentas;

    if (!datosReporte) {
        console.error("No se recibieron los datos del reporte de ventas.");
        return;
    }

    // =========================================================
    // CONFIGURACIÓN CSRF
    // =========================================================

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.content;

    // =========================================================
    // FORMATOS
    // =========================================================

    const formatoMoneda = new Intl.NumberFormat("es-PE", {
        style: "currency",
        currency: "PEN",
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });

    const formatoNumero = new Intl.NumberFormat("es-PE");

    const obtenerValor = (valor) => {
        const numero = Number(valor);
        return Number.isFinite(numero) ? numero : 0;
    };

    // =========================================================
    // PALETA DE COLORES
    // =========================================================

    const coloresGraficos = [
        "#3B82F6",
        "#8B5CF6",
        "#06B6D4",
        "#10B981",
        "#F59E0B",
        "#EF4444",
        "#EC4899",
        "#6366F1",
        "#14B8A6",
        "#F97316",
        "#A855F7",
        "#84CC16"
    ];

    const obtenerColor = (indice) => {
        return coloresGraficos[indice % coloresGraficos.length];
    };

    // =========================================================
    // MENSAJES
    // =========================================================

    const mostrarMensaje = (mensaje, tipo = "info") => {

        if (!mensajeReporte) return;

        mensajeReporte.textContent = mensaje;
        mensajeReporte.hidden = false;

        mensajeReporte.classList.remove(
            "reportes-message--success",
            "reportes-message--error",
            "reportes-message--info"
        );

        mensajeReporte.classList.add(`reportes-message--${tipo}`);
    };

    // =========================================================
    // VALIDACIÓN DE FECHAS
    // =========================================================

    if (formularioFiltros && fechaInicio && fechaFin) {

        formularioFiltros.addEventListener("submit", (event) => {

            if (
                fechaInicio.value &&
                fechaFin.value &&
                fechaInicio.value > fechaFin.value
            ) {
                event.preventDefault();

                mostrarMensaje(
                    "La fecha inicial no puede ser posterior a la fecha final.",
                    "error"
                );

                return;
            }

            mostrarMensaje("Actualizando reporte...", "info");
        });

        fechaInicio.addEventListener("change", () => {
            fechaFin.min = fechaInicio.value;
        });

        fechaFin.addEventListener("change", () => {
            fechaInicio.max = fechaFin.value;
        });
    }

    // =========================================================
    // VERIFICAR CHART.JS
    // =========================================================

    if (typeof Chart === "undefined") {

        console.error("Chart.js no se encuentra disponible.");

        mostrarMensaje(
            "No se pudo cargar la biblioteca de gráficos.",
            "error"
        );

        return;
    }

    Chart.defaults.font.family = "'Segoe UI', Arial, sans-serif";
    Chart.defaults.color = "#B8B8B8";

    // =========================================================
    // OPCIONES GENERALES
    // =========================================================

    const opcionesBase = {
        responsive: true,
        maintainAspectRatio: false,

        // Evita capturar gráficos durante una animación incompleta.
        animation: false,

        plugins: {
            legend: {
                position: "bottom",
                labels: {
                    usePointStyle: true,
                    padding: 20
                }
            }
        }
    };

    // =========================================================
    // INSTANCIAS DE GRÁFICOS
    // =========================================================

    let instanciaGraficoMensual = null;
    let instanciaGraficoProductos = null;
    let instanciaGraficoServicios = null;

    // =========================================================
    // DATOS DE LOS RANKINGS
    // =========================================================

    const ordenarRanking = (lista, propiedad) => {

        return [...(lista ?? [])].sort((a, b) => {

            const diferencia =
                obtenerValor(b[propiedad]) - obtenerValor(a[propiedad]);

            return diferencia !== 0
                ? diferencia
                : String(a.nombre).localeCompare(String(b.nombre), "es");
        });
    };

    const productos = ordenarRanking(
        datosReporte.productosMasVendidos,
        "cantidadVendida"
    );

    const servicios = ordenarRanking(
        datosReporte.serviciosMasVendidos,
        "cantidadVendida"
    );

    // =========================================================
    // 1. CREAR GRÁFICO DE EVOLUCIÓN MENSUAL
    // =========================================================

    const crearGraficoMensual = () => {

        if (!graficoMensual || instanciaGraficoMensual) return;

        const ventasMensuales = datosReporte.ventasPorMes ?? [];

        instanciaGraficoMensual = new Chart(graficoMensual, {

            type: "bar",

            data: {
                labels: ventasMensuales.map(item => item.periodo),

                datasets: [
                    {
                        type: "bar",
                        label: "Cantidad de ventas",

                        data: ventasMensuales.map(
                            item => obtenerValor(item.cantidadVentas)
                        ),

                        backgroundColor: "rgba(59, 130, 246, 0.75)",
                        borderColor: "#3B82F6",
                        borderWidth: 1,
                        borderRadius: 6,

                        yAxisID: "y"
                    },
                    {
                        type: "line",
                        label: "Importe vendido",

                        data: ventasMensuales.map(
                            item => obtenerValor(item.importeTotal)
                        ),

                        borderColor: "#F59E0B",
                        backgroundColor: "rgba(245, 158, 11, 0.15)",

                        pointBackgroundColor: "#F59E0B",
                        pointBorderColor: "#FFFFFF",
                        pointBorderWidth: 2,
                        pointRadius: 5,
                        pointHoverRadius: 7,

                        tension: 0.35,
                        borderWidth: 3,
                        fill: false,

                        yAxisID: "y1"
                    }
                ]
            },

            options: {
                ...opcionesBase,

                interaction: {
                    mode: "index",
                    intersect: false
                },

                scales: {
                    y: {
                        beginAtZero: true,

                        title: {
                            display: true,
                            text: "Cantidad de ventas"
                        }
                    },

                    y1: {
                        beginAtZero: true,
                        position: "right",

                        grid: {
                            drawOnChartArea: false
                        },

                        title: {
                            display: true,
                            text: "Importe (S/)"
                        },

                        ticks: {
                            callback(value) {
                                return formatoMoneda.format(value);
                            }
                        }
                    }
                },

                plugins: {
                    ...opcionesBase.plugins,

                    tooltip: {
                        callbacks: {
                            label(context) {

                                const valor = context.parsed.y;

                                if (context.dataset.yAxisID === "y1") {
                                    return `Importe: ${formatoMoneda.format(valor)}`;
                                }

                                return `Ventas: ${formatoNumero.format(valor)}`;
                            }
                        }
                    }
                }
            }
        });
    };

    // =========================================================
    // 2. CREAR GRÁFICO DE PRODUCTOS
    // =========================================================

    const crearGraficoProductos = () => {

        if (!graficoProductos || instanciaGraficoProductos) return;

        instanciaGraficoProductos = new Chart(graficoProductos, {

            type: "bar",

            data: {
                labels: productos.map(item => item.nombre),

                datasets: [{
                    label: "Unidades vendidas",

                    data: productos.map(
                        item => obtenerValor(item.cantidadVendida)
                    ),

                    backgroundColor: productos.map(
                        (_, indice) => obtenerColor(indice)
                    ),

                    borderColor: productos.map(
                        (_, indice) => obtenerColor(indice)
                    ),

                    borderWidth: 1,
                    borderRadius: 6,
                    borderSkipped: false
                }]
            },

            options: {
                ...opcionesBase,

                indexAxis: "y",

                plugins: {
                    ...opcionesBase.plugins,

                    legend: {
                        display: false
                    },

                    tooltip: {
                        callbacks: {
                            label(context) {
                                return `Unidades vendidas: ${formatoNumero.format(context.parsed.x)}`;
                            }
                        }
                    }
                },

                scales: {
                    x: {
                        beginAtZero: true,

                        title: {
                            display: true,
                            text: "Unidades vendidas"
                        }
                    }
                }
            }
        });
    };

    // =========================================================
    // 3. CREAR GRÁFICO DE SERVICIOS
    // =========================================================

    const crearGraficoServicios = () => {

        if (!graficoServicios || instanciaGraficoServicios) return;

        instanciaGraficoServicios = new Chart(graficoServicios, {

            type: "bar",

            data: {
                labels: servicios.map(item => item.nombre),

                datasets: [{
                    label: "Servicios vendidos",

                    data: servicios.map(
                        item => obtenerValor(item.cantidadVendida)
                    ),

                    backgroundColor: servicios.map(
                        (_, indice) => obtenerColor(indice + 3)
                    ),

                    borderColor: servicios.map(
                        (_, indice) => obtenerColor(indice + 3)
                    ),

                    borderWidth: 1,
                    borderRadius: 6,
                    borderSkipped: false
                }]
            },

            options: {
                ...opcionesBase,

                indexAxis: "y",

                plugins: {
                    ...opcionesBase.plugins,

                    legend: {
                        display: false
                    },

                    tooltip: {
                        callbacks: {
                            label(context) {
                                return `Servicios vendidos: ${formatoNumero.format(context.parsed.x)}`;
                            }
                        }
                    }
                },

                scales: {
                    x: {
                        beginAtZero: true,

                        title: {
                            display: true,
                            text: "Unidades vendidas"
                        }
                    }
                }
            }
        });
    };

    // =========================================================
    // NAVEGACIÓN ENTRE GRÁFICOS
    // =========================================================

    let graficoActivo = "mensual";

    const esperarRenderizado = () => {

        return new Promise(resolve => {

            requestAnimationFrame(() => {
                requestAnimationFrame(resolve);
            });

        });
    };

    const crearGraficoPorTipo = (tipo) => {

        switch (tipo) {

            case "mensual":
                crearGraficoMensual();
                break;

            case "productos":
                crearGraficoProductos();
                break;

            case "servicios":
                crearGraficoServicios();
                break;

            default:
                break;
        }
    };

    const obtenerInstanciaGrafico = (tipo) => {

        const instancias = {
            mensual: instanciaGraficoMensual,
            productos: instanciaGraficoProductos,
            servicios: instanciaGraficoServicios
        };

        return instancias[tipo] ?? null;
    };

    const obtenerCanvasGrafico = (tipo) => {

        const canvases = {
            mensual: graficoMensual,
            productos: graficoProductos,
            servicios: graficoServicios
        };

        return canvases[tipo] ?? null;
    };

    const redimensionarGrafico = (tipo) => {

        const instancia = obtenerInstanciaGrafico(tipo);

        if (!instancia) return;

        instancia.resize();
        instancia.update("none");
    };

    const mostrarGrafico = async (tipo) => {

        const panelSeleccionado = document.querySelector(
            `[data-chart-panel="${tipo}"]`
        );

        if (!panelSeleccionado) return;

        graficoActivo = tipo;

        panelesGraficos.forEach(panel => {
            panel.hidden = panel.dataset.chartPanel !== tipo;
        });

        botonesGraficos.forEach(boton => {

            const seleccionado = boton.dataset.chartTarget === tipo;

            boton.classList.toggle("is-active", seleccionado);
            boton.setAttribute("aria-pressed", String(seleccionado));
        });

        crearGraficoPorTipo(tipo);

        await esperarRenderizado();

        redimensionarGrafico(tipo);

        await esperarRenderizado();
    };

    botonesGraficos.forEach(boton => {

        boton.addEventListener("click", () => {

            const tipo = boton.dataset.chartTarget;

            mostrarGrafico(tipo);
        });
    });

    // =========================================================
    // INICIALIZAR GRÁFICO PREDETERMINADO
    // =========================================================

    const panelMensual = document.querySelector(
        '[data-chart-panel="mensual"]'
    );

    if (panelMensual) {

        panelesGraficos.forEach(panel => {
            panel.hidden = panel.dataset.chartPanel !== "mensual";
        });

        botonesGraficos.forEach(boton => {

            const seleccionado = boton.dataset.chartTarget === "mensual";

            boton.classList.toggle("is-active", seleccionado);
            boton.setAttribute("aria-pressed", String(seleccionado));
        });

        crearGraficoMensual();
    }

    // =========================================================
    // PAGINACIÓN DE TABLAS
    // =========================================================

    const inicializarPaginacion = (tbody) => {

        if (!tbody) return;

        const contenedorTabla = tbody.closest(".reportes-table-container");

        if (!contenedorTabla) return;

        const filas = Array.from(tbody.querySelectorAll("tr")).filter(
            fila => !fila.querySelector(".reportes-table__empty")
        );

        const filaVacia = tbody.querySelector(".reportes-table__empty");

        if (filas.length === 0) {

            if (filaVacia) {
                filaVacia.hidden = false;
            }

            return;
        }

        let paginaActual = 1;
        let registrosPorPagina = 10;

        const contenedorPaginacion = document.createElement("div");

        contenedorPaginacion.className = "reportes-pagination";

        contenedorPaginacion.setAttribute(
            "aria-label",
            "Paginación de resultados"
        );

        const informacion = document.createElement("span");

        informacion.className = "reportes-pagination__info";

        const controles = document.createElement("div");

        controles.className = "reportes-pagination__controls";

        const selector = document.createElement("select");

        selector.className = "reportes-pagination__size";
        selector.setAttribute("aria-label", "Registros por página");

        [5, 10, 20, 50].forEach(cantidad => {

            const opcion = document.createElement("option");

            opcion.value = String(cantidad);
            opcion.textContent = `${cantidad} por página`;

            if (cantidad === registrosPorPagina) {
                opcion.selected = true;
            }

            selector.appendChild(opcion);
        });

        const botonAnterior = document.createElement("button");

        botonAnterior.type = "button";
        botonAnterior.className = "reportes-pagination__button";
        botonAnterior.textContent = "Anterior";
        botonAnterior.setAttribute("aria-label", "Página anterior");

        const botonesNumericos = document.createElement("div");

        botonesNumericos.className = "reportes-pagination__numbers";

        const botonSiguiente = document.createElement("button");

        botonSiguiente.type = "button";
        botonSiguiente.className = "reportes-pagination__button";
        botonSiguiente.textContent = "Siguiente";
        botonSiguiente.setAttribute("aria-label", "Página siguiente");

        controles.append(
            botonAnterior,
            botonesNumericos,
            botonSiguiente
        );

        contenedorPaginacion.append(
            informacion,
            selector,
            controles
        );

        contenedorTabla.insertAdjacentElement(
            "afterend",
            contenedorPaginacion
        );

        const obtenerTotalPaginas = () => {
            return Math.max(1, Math.ceil(filas.length / registrosPorPagina));
        };

        const crearBotonPagina = (numero) => {

            const boton = document.createElement("button");

            boton.type = "button";
            boton.className = "reportes-pagination__button";
            boton.textContent = String(numero);

            const activo = numero === paginaActual;

            if (activo) {
                boton.classList.add("is-active");
            }

            boton.setAttribute("aria-label", `Página ${numero}`);
            boton.setAttribute("aria-current", activo ? "page" : "false");

            boton.addEventListener("click", () => {

                paginaActual = numero;

                actualizarPaginacion();
            });

            return boton;
        };

        const actualizarPaginacion = () => {

            const totalPaginas = obtenerTotalPaginas();

            paginaActual = Math.min(
                Math.max(1, paginaActual),
                totalPaginas
            );

            const inicio = (paginaActual - 1) * registrosPorPagina;
            const fin = inicio + registrosPorPagina;

            filas.forEach((fila, indice) => {
                fila.hidden = indice < inicio || indice >= fin;
            });

            if (filaVacia) {
                filaVacia.hidden = true;
            }

            const primerRegistro = inicio + 1;
            const ultimoRegistro = Math.min(fin, filas.length);

            informacion.textContent =
                `Mostrando ${primerRegistro}-${ultimoRegistro} de ${filas.length} registros`;

            botonAnterior.disabled = paginaActual === 1;
            botonSiguiente.disabled = paginaActual === totalPaginas;

            botonesNumericos.replaceChildren();

            const maximoBotones = 5;

            let paginaInicial = Math.max(
                1,
                paginaActual - Math.floor(maximoBotones / 2)
            );

            let paginaFinal = Math.min(
                totalPaginas,
                paginaInicial + maximoBotones - 1
            );

            if (paginaFinal - paginaInicial + 1 < maximoBotones) {

                paginaInicial = Math.max(
                    1,
                    paginaFinal - maximoBotones + 1
                );
            }

            for (
                let numero = paginaInicial;
                numero <= paginaFinal;
                numero++
            ) {
                botonesNumericos.appendChild(
                    crearBotonPagina(numero)
                );
            }
        };

        selector.addEventListener("change", () => {

            registrosPorPagina = Number(selector.value);

            paginaActual = 1;

            actualizarPaginacion();
        });

        botonAnterior.addEventListener("click", () => {

            if (paginaActual > 1) {

                paginaActual--;

                actualizarPaginacion();
            }
        });

        botonSiguiente.addEventListener("click", () => {

            if (paginaActual < obtenerTotalPaginas()) {

                paginaActual++;

                actualizarPaginacion();
            }
        });

        actualizarPaginacion();
    };

    inicializarPaginacion(tablaProductosBody);
    inicializarPaginacion(tablaServiciosBody);

    // =========================================================
    // PREPARAR DIMENSIONES DEL CANVAS
    // =========================================================

    const esperarDimensiones = async (canvas) => {

        for (let intento = 0; intento < 30; intento++) {

            await esperarRenderizado();

            const rectangulo = canvas.getBoundingClientRect();

            if (
                rectangulo.width > 0 &&
                rectangulo.height > 0 &&
                canvas.width > 0 &&
                canvas.height > 0
            ) {
                return true;
            }
        }

        throw new Error(
            `El gráfico ${canvas.id} no consiguió dimensiones válidas.`
        );
    };

    // =========================================================
    // OBTENER IMAGEN PNG DE UN GRÁFICO
    // =========================================================

    const obtenerImagenGrafico = (instancia, nombre) => {

        if (!instancia) {
            throw new Error(
                `No existe la instancia del gráfico: ${nombre}.`
            );
        }

        const canvas = instancia.canvas;

        if (
            !canvas ||
            canvas.width <= 0 ||
            canvas.height <= 0
        ) {
            throw new Error(
                `El canvas del gráfico ${nombre} no tiene dimensiones válidas.`
            );
        }

        // Detener cualquier animación pendiente.
        instancia.stop();

        // Actualizar y dibujar el gráfico sin animaciones.
        instancia.options.animation = false;

        instancia.update("none");

        const imagenDataUrl = canvas.toDataURL("image/png");

        if (
            !imagenDataUrl ||
            !imagenDataUrl.startsWith("data:image/png;base64,")
        ) {
            throw new Error(
                `No se pudo generar la imagen PNG del gráfico: ${nombre}.`
            );
        }

        const contenidoBase64 = imagenDataUrl.split(",")[1];

        if (!contenidoBase64) {
            throw new Error(
                `La imagen del gráfico ${nombre} está vacía.`
            );
        }

        console.info(
            `Gráfico ${nombre} capturado correctamente:`,
            `${canvas.width} × ${canvas.height}`,
            `| Base64: ${contenidoBase64.length} caracteres`
        );

        return contenidoBase64;
    };

    // =========================================================
    // PREPARAR TODOS LOS GRÁFICOS PARA EXPORTACIÓN
    // =========================================================

    const prepararGraficosParaExportar = async () => {

        const tipos = [
            "mensual",
            "productos",
            "servicios"
        ];

        const nombres = {
            mensual: "ventasMensuales",
            productos: "productosVendidos",
            servicios: "serviciosVendidos"
        };

        const tipoOriginal = graficoActivo;

        const imagenes = {};

        try {

            for (const tipo of tipos) {

                const panel = document.querySelector(
                    `[data-chart-panel="${tipo}"]`
                );

                if (!panel) {
                    throw new Error(
                        `No se encontró el panel del gráfico: ${tipo}.`
                    );
                }

                // Mostrar el panel que se va a capturar.
                panelesGraficos.forEach(elemento => {
                    elemento.hidden = elemento.dataset.chartPanel !== tipo;
                });

                // Esperar a que el navegador actualice el diseño.
                await esperarRenderizado();

                // Crear el gráfico cuando su panel ya es visible.
                crearGraficoPorTipo(tipo);

                const instancia = obtenerInstanciaGrafico(tipo);
                const canvas = obtenerCanvasGrafico(tipo);

                if (!instancia || !canvas) {
                    throw new Error(
                        `No se pudo inicializar el gráfico: ${tipo}.`
                    );
                }

                // Confirmar que el canvas tenga dimensiones reales.
                await esperarDimensiones(canvas);

                // Desactivar animaciones antes de actualizar.
                instancia.stop();
                instancia.options.animation = false;

                // Recalcular el tamaño del gráfico.
                instancia.resize();

                // Dibujar todos los elementos sin animación.
                instancia.update("none");

                // Esperar a que el navegador complete el dibujo.
                await esperarRenderizado();

                // Verificar las dimensiones finales.
                if (
                    canvas.width <= 0 ||
                    canvas.height <= 0
                ) {
                    throw new Error(
                        `El gráfico ${tipo} tiene dimensiones incorrectas.`
                    );
                }

                // Capturar inmediatamente, mientras sigue visible.
                imagenes[nombres[tipo]] = obtenerImagenGrafico(
                    instancia,
                    nombres[tipo]
                );
            }

            // Comprobar que se hayan capturado los tres gráficos.
            for (const tipo of Object.values(nombres)) {

                if (!imagenes[tipo]) {
                    throw new Error(
                        `No se pudo obtener la imagen: ${tipo}.`
                    );
                }
            }

            return imagenes;

        } finally {

            // Restaurar la pestaña que estaba seleccionada.
            await mostrarGrafico(tipoOriginal);

            // Redimensionar el gráfico que queda visible.
            const instanciaOriginal = obtenerInstanciaGrafico(tipoOriginal);

            if (instanciaOriginal) {
                instanciaOriginal.resize();
                instanciaOriginal.update("none");
            }
        }
    };

    // =========================================================
    // OBTENER NOMBRE DEL ARCHIVO
    // =========================================================

    const obtenerNombreArchivo = (respuesta, formato) => {

        const disposition = respuesta.headers.get("Content-Disposition");

        if (disposition) {

            const nombreUTF8 = disposition.match(
                /filename\*=UTF-8''([^;]+)/i
            );

            if (nombreUTF8?.[1]) {
                try {
                    return decodeURIComponent(nombreUTF8[1]);
                } catch {
                    // Se utiliza el nombre predeterminado.
                }
            }

            const nombreNormal = disposition.match(
                /filename="?([^";]+)"?/i
            );

            if (nombreNormal?.[1]) {
                return nombreNormal[1];
            }
        }

        const extensiones = {
            pdf: "pdf",
            word: "docx",
            excel: "xlsx"
        };

        return `reporte-ventas.${extensiones[formato]}`;
    };

    // =========================================================
    // DESCARGAR ARCHIVO
    // =========================================================

    const descargarArchivo = (blob, nombreArchivo) => {

        const url = URL.createObjectURL(blob);

        const enlace = document.createElement("a");

        enlace.href = url;
        enlace.download = nombreArchivo;
        enlace.style.display = "none";

        document.body.appendChild(enlace);

        enlace.click();

        enlace.remove();

        window.setTimeout(() => {
            URL.revokeObjectURL(url);
        }, 1000);
    };

    // =========================================================
    // LEER MENSAJE DE ERROR DEL SERVIDOR
    // =========================================================

    const obtenerMensajeError = async (respuesta) => {

        const contenido = await respuesta.text();

        if (!contenido) {
            return "No fue posible generar el archivo.";
        }

        try {

            const datos = JSON.parse(contenido);

            return datos.detail
                || datos.message
                || datos.mensaje
                || datos.title
                || "No fue posible generar el archivo.";

        } catch {
            return "Ocurrió un error al generar el documento. Revisa los registros del servidor.";
        }
    };

    // =========================================================
    // EXPORTAR REPORTE
    // =========================================================

    const exportarReporte = async () => {

        const formato = selectorFormato?.value?.toLowerCase();

        if (!["pdf", "word", "excel"].includes(formato)) {

            mostrarMensaje(
                "Selecciona un formato de exportación válido.",
                "error"
            );

            return;
        }

        const inicio = fechaInicio?.value;
        const fin = fechaFin?.value;

        if (!inicio || !fin) {

            mostrarMensaje(
                "Debes seleccionar las fechas del reporte.",
                "error"
            );

            return;
        }

        if (inicio > fin) {

            mostrarMensaje(
                "La fecha inicial no puede ser posterior a la fecha final.",
                "error"
            );

            return;
        }

        if (!csrfToken || !csrfHeader) {

            mostrarMensaje(
                "No se encontró el token de seguridad CSRF. Recarga la página e inténtalo nuevamente.",
                "error"
            );

            console.error("No se encontraron los metadatos CSRF.");

            return;
        }

        if (!botonExportar) {
            console.error("No se encontró el botón de exportación.");
            return;
        }

        const textoOriginal = botonExportar.textContent;

        botonExportar.disabled = true;
        botonExportar.textContent = "Generando archivo...";

        if (selectorFormato) {
            selectorFormato.disabled = true;
        }

        mostrarMensaje(
            `Generando el reporte de ventas en ${formato.toUpperCase()}...`,
            "info"
        );

        try {

            // Excel genera sus gráficos nativos en el servidor.
            // PDF y Word reciben imágenes PNG de Chart.js.

            let graficos = {};

            if (formato === "pdf" || formato === "word") {
                graficos = await prepararGraficosParaExportar();
            }

            const solicitud = {
                fechaInicio: inicio,
                fechaFin: fin,
                graficos: graficos
            };

            const respuesta = await fetch(
                `/admin/reportes/ventas/exportar/${formato}`,
                {
                    method: "POST",

                    headers: {
                        "Content-Type": "application/json",

                        "Accept": formato === "pdf"
                            ? "application/pdf"
                            : formato === "word"
                                ? "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                : "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",

                        [csrfHeader]: csrfToken
                    },

                    credentials: "same-origin",

                    body: JSON.stringify(solicitud)
                }
            );

            if (!respuesta.ok) {

                const mensajeError = await obtenerMensajeError(respuesta);

                throw new Error(mensajeError);
            }

            const archivo = await respuesta.blob();

            if (!archivo || archivo.size === 0) {
                throw new Error("El servidor generó un archivo vacío.");
            }

            const nombreArchivo = obtenerNombreArchivo(
                respuesta,
                formato
            );

            descargarArchivo(
                archivo,
                nombreArchivo
            );

            mostrarMensaje(
                `El reporte de ventas se ha generado correctamente: ${nombreArchivo}`,
                "success"
            );

        } catch (error) {

            console.error("Error al exportar el reporte de ventas:", error);

            mostrarMensaje(
                error.message || "No fue posible exportar el reporte.",
                "error"
            );

        } finally {

            botonExportar.disabled = false;
            botonExportar.textContent = textoOriginal;

            if (selectorFormato) {
                selectorFormato.disabled = false;
            }
        }
    };

    // =========================================================
    // EVENTO DEL BOTÓN EXPORTAR
    // =========================================================

    if (botonExportar) {
        botonExportar.addEventListener("click", exportarReporte);
    }

});
