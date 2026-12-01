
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

            if (fechaInicio.value && fechaFin.value &&
                fechaInicio.value > fechaFin.value) {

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
        mostrarMensaje("No se pudo cargar la biblioteca de gráficos.", "error");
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
    // 1. EVOLUCIÓN MENSUAL DE VENTAS
    // =========================================================

    if (graficoMensual) {

        const ventasMensuales = datosReporte.ventasPorMes ?? [];

        new Chart(graficoMensual, {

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

        new Chart(graficoProductos, {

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

        new Chart(graficoServicios, {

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
    // EXPORTACIÓN
    // Se conectará al implementar el backend de exportación.
    // =========================================================

    if (botonExportar) {

        botonExportar.addEventListener("click", () => {

            const formato = selectorFormato?.value;

            if (!formato) {
                mostrarMensaje("Selecciona un formato de exportación.", "error");
                return;
            }

            mostrarMensaje(
                "La exportación estará disponible cuando conectemos el servicio de generación de documentos.",
                "info"
            );
        });
    }

});
