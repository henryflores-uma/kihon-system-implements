
document.addEventListener("DOMContentLoaded", function () {
  /*
   * =========================================================
   * ELEMENTOS PRINCIPALES
   * =========================================================
   */

  const sidebar = document.querySelector(".sidebar");
  const menuButton = document.getElementById("mobileMenuButton");
  const menuIcon = document.getElementById("mobileMenuIcon");
  const overlay = document.getElementById("mobileMenuOverlay");
  const mobileNav = document.querySelector(".mobile-nav");

  const accordionButtons = document.querySelectorAll(
    ".sidebar__accordion-button",
  );

  const sidebarLinks = document.querySelectorAll(".sidebar__link");

  /*
   * =========================================================
   * VALIDACIÓN
   * =========================================================
   */

  if (!sidebar) {
    return;
  }

  /*
   * =========================================================
   * FUNCIONES DEL ACORDEÓN
   * =========================================================
   */

  function cerrarSubmenu(button, submenu) {
    if (!button || !submenu) {
      return;
    }

    submenu.classList.remove("sidebar__submenu--open");
    submenu.setAttribute("hidden", "");

    button.classList.remove("sidebar__accordion-button--open");
    button.classList.remove("sidebar__accordion-button--active");
    button.setAttribute("aria-expanded", "false");

    const arrow = button.querySelector(".sidebar__accordion-arrow");

    if (arrow) {
      arrow.textContent = "▶";
    }
  }

  function abrirSubmenu(button, submenu) {
    if (!button || !submenu) {
      return;
    }

    submenu.classList.add("sidebar__submenu--open");
    submenu.removeAttribute("hidden");

    button.classList.add("sidebar__accordion-button--open");
    button.setAttribute("aria-expanded", "true");

    const arrow = button.querySelector(".sidebar__accordion-arrow");

    if (arrow) {
      arrow.textContent = "▼";
    }
  }

  function cerrarTodosLosSubmenus(excepto = null) {
    accordionButtons.forEach(function (button) {
      const targetId = button.getAttribute("data-target");
      const submenu = document.getElementById(targetId);

      if (!submenu || submenu === excepto) {
        return;
      }

      cerrarSubmenu(button, submenu);
    });
  }

  /*
   * =========================================================
   * EVENTOS DE LOS ACORDEONES
   * =========================================================
   */

  accordionButtons.forEach(function (button) {
    button.addEventListener("click", function () {
      const targetId = button.getAttribute("data-target");
      const submenu = document.getElementById(targetId);

      if (!submenu) {
        return;
      }

      const isOpen = submenu.classList.contains(
        "sidebar__submenu--open",
      );

      cerrarTodosLosSubmenus(submenu);

      if (isOpen) {
        cerrarSubmenu(button, submenu);
      } else {
        abrirSubmenu(button, submenu);
      }
    });
  });

  /*
   * =========================================================
   * PÁGINA ACTIVA
   * =========================================================
   */

  function obtenerRuta(link) {
    const href = link.getAttribute("href");

    if (!href) {
      return null;
    }

    try {
      return new URL(href, window.location.origin).pathname;
    } catch (error) {
      return null;
    }
  }

  function marcarPaginaActiva() {
    const currentPath = window.location.pathname;

    let activeLink = null;

    /*
     * ---------------------------------------------
     * LIMPIAR ESTADOS ANTERIORES
     * ---------------------------------------------
     */

    sidebarLinks.forEach(function (link) {
      link.classList.remove("sidebar__link--active");
    });

    accordionButtons.forEach(function (button) {
      button.classList.remove("sidebar__accordion-button--active");
    });

    /*
     * ---------------------------------------------
     * BUSCAR COINCIDENCIA EXACTA
     * ---------------------------------------------
     */

    sidebarLinks.forEach(function (link) {
      const linkPath = obtenerRuta(link);

      if (linkPath === currentPath) {
        activeLink = link;
      }
    });

    /*
     * ---------------------------------------------
     * BUSCAR COINCIDENCIA POR RUTA MÁS ESPECÍFICA
     * ---------------------------------------------
     */

    if (!activeLink) {
      const coincidencias = [];

      sidebarLinks.forEach(function (link) {
        const linkPath = obtenerRuta(link);

        if (!linkPath || linkPath === "/admin/admin") {
          return;
        }

        const coincide =
          currentPath.startsWith(linkPath + "/") ||
          currentPath === linkPath;

        if (coincide) {
          coincidencias.push({
            link: link,
            longitud: linkPath.length,
          });
        }
      });

      if (coincidencias.length > 0) {
        coincidencias.sort(function (a, b) {
          return b.longitud - a.longitud;
        });

        activeLink = coincidencias[0].link;
      }
    }

    /*
     * ---------------------------------------------
     * CERRAR TODOS LOS SUBMENÚS
     * ---------------------------------------------
     */

    cerrarTodosLosSubmenus();

    /*
     * ---------------------------------------------
     * MARCAR ENLACE ACTIVO
     * ---------------------------------------------
     */

    if (!activeLink) {
      return;
    }

    activeLink.classList.add("sidebar__link--active");

    /*
     * ---------------------------------------------
     * ABRIR ACORDEÓN PADRE
     * ---------------------------------------------
     */

    const parentSubmenu = activeLink.closest(".sidebar__submenu");

    if (!parentSubmenu) {
      return;
    }

    const parentButton = Array.from(accordionButtons).find(
      function (button) {
        return button.getAttribute("data-target") === parentSubmenu.id;
      },
    );

    if (!parentButton) {
      return;
    }

    abrirSubmenu(parentButton, parentSubmenu);

    parentButton.classList.add("sidebar__accordion-button--active");
  }

  marcarPaginaActiva();

  /*
   * =========================================================
   * MENÚ MÓVIL
   * =========================================================
   */

  function abrirMenuMovil() {
    sidebar.classList.add("sidebar--open");

    /*
     * BOTÓN
     */

    if (menuButton) {
      menuButton.setAttribute("aria-expanded", "true");
      menuButton.setAttribute("aria-label", "Cerrar menú");
    }

    /*
     * ICONO
     */

    if (menuIcon) {
      menuIcon.textContent = "✕";
    }

    /*
     * OCULTAR NAVEGACIÓN SUPERIOR
     */

    if (mobileNav) {
      mobileNav.classList.add("mobile-nav--hidden");
    }

    /*
     * OVERLAY
     */

    if (overlay) {
      overlay.hidden = false;

      requestAnimationFrame(function () {
        overlay.classList.add("mobile-menu-overlay--visible");
      });
    }

    /*
     * BLOQUEAR SCROLL
     */

    document.body.classList.add("mobile-menu-open");
  }

  function cerrarMenuMovil() {
    sidebar.classList.remove("sidebar--open");

    /*
     * BOTÓN
     */

    if (menuButton) {
      menuButton.setAttribute("aria-expanded", "false");
      menuButton.setAttribute("aria-label", "Abrir menú");
    }

    /*
     * ICONO
     */

    if (menuIcon) {
      menuIcon.textContent = "☰";
    }

    /*
     * MOSTRAR NAVEGACIÓN SUPERIOR
     */

    if (mobileNav) {
      mobileNav.classList.remove("mobile-nav--hidden");
    }

    /*
     * OVERLAY
     */

    if (overlay) {
      overlay.classList.remove("mobile-menu-overlay--visible");
      overlay.hidden = true;
    }

    /*
     * DESBLOQUEAR SCROLL
     */

    document.body.classList.remove("mobile-menu-open");
  }

  /*
   * =========================================================
   * BOTÓN HAMBURGUESA
   * =========================================================
   */

  if (menuButton) {
    menuButton.addEventListener("click", function () {
      const menuAbierto = sidebar.classList.contains("sidebar--open");

      if (menuAbierto) {
        cerrarMenuMovil();
      } else {
        abrirMenuMovil();
      }
    });
  }

  /*
   * =========================================================
   * OVERLAY
   * =========================================================
   */

  if (overlay) {
    overlay.addEventListener("click", cerrarMenuMovil);
  }

  /*
   * =========================================================
   * CERRAR AL SELECCIONAR UNA PÁGINA
   * =========================================================
   */

  sidebarLinks.forEach(function (link) {
    link.addEventListener("click", cerrarMenuMovil);
  });

  /*
   * =========================================================
   * CERRAR CON ESCAPE
   * =========================================================
   */

  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape") {
      cerrarMenuMovil();
    }
  });

  /*
   * =========================================================
   * CAMBIO DE TAMAÑO
   * =========================================================
   */

  window.addEventListener("resize", function () {
    if (window.innerWidth > 700) {
      cerrarMenuMovil();
    }
  });
});
