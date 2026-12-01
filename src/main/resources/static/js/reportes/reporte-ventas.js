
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
    // Se conservan para exportar sus imágenes.
    // =========================================================

    let instanciaGraficoMensual = null;
    let instanciaGraficoProductos = null;
    let instanciaGraficoServicios = null;

    // =========================================================
    // 1. EVOLUCIÓN MENSUAL DE VENTAS
    // =========================================================

    if (graficoMensual) {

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

                        yAxisID: "y",
                        borderRadius: 5
                    },
                    {
                        type: "line",
                        label: "Importe vendido",

                        data: ventasMensuales.map(
                            item => obtenerValor(item.importeTotal)
                        ),

                        yAxisID: "y1",
                        tension: 0.3,
                        borderWidth: 2,
                        pointRadius: 4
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
    }

    // =========================================================
    // ORDENAR RANKINGS DE MAYOR A MENOR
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

    // =========================================================
    // 2. PRODUCTOS MÁS VENDIDOS
    // =========================================================

    if (graficoProductos) {

        const productos = ordenarRanking(
            datosReporte.productosMasVendidos,
            "cantidadVendida"
        );

        instanciaGraficoProductos = new Chart(graficoProductos, {

            type: "bar",

            data: {
                labels: productos.map(item => item.nombre),

                datasets: [{
                    label: "Unidades vendidas",

                    data: productos.map(
                        item => obtenerValor(item.cantidadVendida)
                    ),

                    borderRadius: 5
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
    }

    // =========================================================
    // 3. SERVICIOS MÁS VENDIDOS
    // =========================================================

    if (graficoServicios) {

        const servicios = ordenarRanking(
            datosReporte.serviciosMasVendidos,
            "cantidadVendida"
        );

        instanciaGraficoServicios = new Chart(graficoServicios, {

            type: "bar",

            data: {
                labels: servicios.map(item => item.nombre),

                datasets: [{
                    label: "Servicios vendidos",

                    data: servicios.map(
                        item => obtenerValor(item.cantidadVendida)
                    ),

                    borderRadius: 5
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
    }

    // =========================================================
    // OBTENER IMÁGENES DE LOS GRÁFICOS
    // =========================================================

    const obtenerImagenGrafico = (instancia) => {

        if (!instancia) {
            return null;
        }

        return instancia.toBase64Image("image/png", 1);
    };

    const obtenerImagenesGraficos = () => {

        return {
            ventasMensuales: obtenerImagenGrafico(
                instanciaGraficoMensual
            ),

            productosVendidos: obtenerImagenGrafico(
                instanciaGraficoProductos
            ),

            serviciosVendidos: obtenerImagenGrafico(
                instanciaGraficoServicios
            )
        };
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
            // PDF y Word reciben imágenes de los gráficos Chart.js.

            const graficos = formato === "excel"
                ? {}
                : obtenerImagenesGraficos();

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
