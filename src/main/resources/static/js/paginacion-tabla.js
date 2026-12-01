function crearPaginacionTabla(navegacion, renderizarFilas) {
  const filasPorPagina = 8;

  return function actualizarPaginacion(filas) {
    const totalPaginas = Math.ceil(filas.length / filasPorPagina);
    navegacion.hidden = totalPaginas <= 1;
    navegacion.replaceChildren();

    function mostrarPagina(pagina) {
      const inicio = (pagina - 1) * filasPorPagina;
      const fin = Math.min(inicio + filasPorPagina, filas.length);
      renderizarFilas(filas.slice(inicio, fin));

      if (navegacion.hidden) return;

      rango.textContent = `${inicio + 1}–${fin} de ${filas.length}`;
      for (const boton of botones.children) {
        if (Number(boton.textContent) === pagina) {
          boton.setAttribute("aria-current", "page");
        } else {
          boton.removeAttribute("aria-current");
        }
      }
    }

    const rango = document.createElement("span");
    rango.setAttribute("role", "status");

    const botones = document.createElement("div");
    botones.className = "paginacion-tabla-botones";

    for (let pagina = 1; totalPaginas > 1 && pagina <= totalPaginas; pagina++) {
      const boton = document.createElement("button");
      boton.type = "button";
      boton.textContent = pagina;
      boton.setAttribute("aria-label", "Página " + pagina);
      boton.addEventListener("click", () => mostrarPagina(pagina));
      botones.appendChild(boton);
    }

    if (!navegacion.hidden) navegacion.append(rango, botones);
    mostrarPagina(1);
  };
}
