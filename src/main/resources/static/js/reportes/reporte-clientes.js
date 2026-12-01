document.addEventListener("DOMContentLoaded", () => {
    const datos = window.datosReporteClientes;
    const paneles = [...document.querySelectorAll("[data-chart-panel]")];
    const botones = [...document.querySelectorAll("[data-chart-target]")];
    const exportar = document.getElementById("btnExportarReporte");
    const mensaje = document.getElementById("mensajeReporte");
    const colores = ["#d92d20", "#e6a700", "#222222", "#487871", "#718096"];
    const formatoMes = new Intl.DateTimeFormat("es-PE", { month: "short", year: "numeric", timeZone: "UTC" });

    const series = {
        mensual: { filas: datos.clientesPorMes, etiqueta: fila => formatoMes.format(new Date(fila.periodo + "-01T00:00:00Z")), tipo: "bar" },
        frecuencia: { filas: datos.clientesPorFrecuenciaCompra, etiqueta: fila => fila.frecuencia, tipo: "bar" },
        estado: { filas: datos.clientesPorEstado, etiqueta: fila => fila.estado, tipo: "doughnut" }
    };

    function crearGrafico(canvas, clave, responsive) {
        const { filas, etiqueta, tipo } = series[clave];
        return new Chart(canvas, {
            type: tipo,
            data: {
                labels: filas.map(fila => clave === "frecuencia" ? etiqueta(fila) + " (" + fila.cantidadClientes + ")" : etiqueta(fila)),
                datasets: [{
                    label: clave === "mensual" ? "Nuevos clientes" : "Clientes",
                    data: filas.map(fila => fila.cantidadClientes),
                    backgroundColor: filas.map((_, i) => colores[clave === "mensual" ? 0 : i % colores.length]),
                    borderWidth: 0
                }]
            },
            options: {
                responsive,
                maintainAspectRatio: false,
                animation: false,
                plugins: { legend: { display: tipo !== "bar", position: "bottom" } },
                scales: tipo === "bar" ? { y: { beginAtZero: true, ticks: { precision: 0 } } } : {}
            }
        });
    }

    function mostrarGrafico(clave) {
        for (const boton of botones) {
            const activo = boton.dataset.chartTarget === clave;
            boton.classList.toggle("is-active", activo);
            boton.setAttribute("aria-pressed", String(activo));
        }
        for (const panel of paneles) {
            panel.hidden = panel.dataset.chartPanel !== clave;
            if (panel.hidden) continue;

            const canvas = panel.querySelector("canvas");
            const disponible = Boolean(window.Chart) && (clave === "frecuencia" || series[clave].filas.some(fila => fila.cantidadClientes > 0));
            canvas.parentElement.hidden = !disponible;
            const aviso = panel.querySelector("[data-chart-empty]");
            aviso.hidden = disponible;
            if (!window.Chart) aviso.textContent = "No se pudo cargar el gráfico. Los datos se muestran en la tabla.";
            if (disponible && !Chart.getChart(canvas)) crearGrafico(canvas, clave, true);
        }
    }

    for (const boton of botones) {
        boton.addEventListener("click", () => mostrarGrafico(boton.dataset.chartTarget));
    }
    mostrarGrafico("mensual");

    function capturarGraficos() {
        const graficos = {};
        if (!window.Chart) return graficos;

        for (const [clave, serie] of Object.entries(series)) {
            if (clave !== "frecuencia" && !serie.filas.some(fila => fila.cantidadClientes > 0)) continue;
            const canvas = document.createElement("canvas");
            canvas.width = 960;
            canvas.height = 480;
            const grafico = crearGrafico(canvas, clave, false);
            try {
                graficos[clave] = grafico.toBase64Image();
            } finally {
                grafico.destroy();
            }
        }
        return graficos;
    }

    exportar.addEventListener("click", async () => {
        const formato = document.getElementById("formatoExportacion").value;
        const fechaInicio = document.getElementById("fechaInicio").defaultValue;
        const fechaFin = document.getElementById("fechaFin").defaultValue;
        const csrf = document.querySelector('meta[name="_csrf"]');
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]');
        const headers = { "Content-Type": "application/json" };
        if (csrf?.content && csrfHeader?.content) headers[csrfHeader.content] = csrf.content;

        exportar.disabled = true;
        mensaje.hidden = false;
        mensaje.textContent = "Generando el reporte…";

        try {
            const respuesta = await fetch(exportar.dataset.exportUrl + "/" + formato, {
                method: "POST",
                headers,
                body: JSON.stringify({ fechaInicio, fechaFin, graficos: formato === "excel" ? {} : capturarGraficos() })
            });
            const extensiones = { pdf: "pdf", word: "docx", excel: "xlsx" };
            if (!respuesta.ok || respuesta.headers.get("Content-Type")?.includes("text/html")) {
                throw new Error("No se pudo exportar el reporte.");
            }

            const url = URL.createObjectURL(await respuesta.blob());
            const enlace = document.createElement("a");
            enlace.href = url;
            enlace.download = "reporte-clientes-" + fechaInicio + "-a-" + fechaFin + "." + extensiones[formato];
            enlace.click();
            setTimeout(() => URL.revokeObjectURL(url), 1000);
            mensaje.textContent = "Reporte descargado.";
        } catch {
            mensaje.textContent = "No se pudo exportar el reporte. Inténtalo nuevamente.";
        } finally {
            exportar.disabled = false;
        }
    });
});
