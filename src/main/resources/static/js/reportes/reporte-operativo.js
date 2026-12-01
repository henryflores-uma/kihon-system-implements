document.addEventListener("DOMContentLoaded", () => {
    const { reporte, series } = window.datosReporteOperativo;
    const paneles = [...document.querySelectorAll("[data-chart-panel]")];
    const botones = [...document.querySelectorAll("[data-chart-target]")];
    const exportar = document.getElementById("btnExportarReporte");
    const mensaje = document.getElementById("mensajeReporte");
    const colores = ["#d92d20", "#e6a700", "#222222", "#487871", "#718096"];
    const formatoMes = new Intl.DateTimeFormat("es-PE", { month: "short", year: "numeric", timeZone: "UTC" });

    function crearGrafico(canvas, clave, responsive) {
        const { filas, etiqueta, campos, series: nombres, tipo } = series[clave];
        return new Chart(canvas, {
            type: tipo,
            data: {
                labels: filas.map(fila => etiqueta === "periodo"
                    ? formatoMes.format(new Date(fila.periodo + "-01T00:00:00Z"))
                    : fila[etiqueta]),
                datasets: campos.map((campo, i) => ({
                    label: nombres[i],
                    data: filas.map(fila => fila[campo]),
                    backgroundColor: tipo === "doughnut"
                        ? filas.map((_, indice) => colores[indice % colores.length])
                        : colores[i],
                    borderWidth: 0
                }))
            },
            options: {
                responsive,
                maintainAspectRatio: false,
                animation: false,
                plugins: { legend: { display: tipo !== "bar" || campos.length > 1, position: "bottom" } },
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
            const disponible = Boolean(window.Chart) && tieneDatos(series[clave]);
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

    function tieneDatos(serie) {
        return serie.filas.some(fila => serie.campos.some(campo => Number(fila[campo]) !== 0));
    }

    function capturarGraficos() {
        const graficos = {};
        if (!window.Chart) return graficos;

        for (const [clave, serie] of Object.entries(series)) {
            if (!tieneDatos(serie)) continue;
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
            enlace.download = "reporte-" + reporte + "-" + fechaInicio + "-a-" + fechaFin + "." + extensiones[formato];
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
