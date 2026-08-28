/**
 * Pantalla de listado (/): mejoras de presentación sobre el form de filtros.
 *
 * La búsqueda la resuelve el server (form GET -> SQL): acá solo se envuelve
 * cada <select> nativo en un dropdown propio, se reenvía el form al cambiar un
 * filtro y se colapsa el panel. Sin JS la pantalla sigue funcionando con el
 * botón "Buscar".
 */
(function () {
  "use strict";

  var $form = document.getElementById("filters-panel");

  // -------------------------------------------------------------------
  // Dropdown propio: envuelve un <select> nativo oculto (fuente de verdad
  // del valor) en un menú redondeado con acento verde y banderas.
  // -------------------------------------------------------------------
  function optionInner(text, flag) {
    var label = document.createElement("span");
    label.className = flag ? "paw-lang-name" : "";
    label.textContent = text;
    if (!flag) return label.outerHTML;

    return '<span class="paw-lang-flag" style="background-image:url(\'https://flagcdn.com/w40/' +
      encodeURIComponent(flag) + '.png\')"></span>' + label.outerHTML;
  }

  function enhanceSelect(container) {
    var native = container.querySelector("select");
    var btn = container.querySelector(".paw-select-btn");
    var valueEl = container.querySelector(".paw-select-value");
    var panel = container.querySelector(".paw-select-panel");
    var opts = Array.prototype.slice.call(native.options);

    opts.forEach(function (opt) {
      var row = document.createElement("div");
      row.className = "paw-select-option";
      row.setAttribute("role", "option");
      row.dataset.value = opt.value;
      row.innerHTML = optionInner(opt.text, opt.dataset.flag);
      row.addEventListener("click", function () {
        native.value = opt.value;
        native.dispatchEvent(new Event("change", { bubbles: true }));
        sync();
        close();
      });
      panel.appendChild(row);
    });

    function sync() {
      var current = native.options[native.selectedIndex];
      valueEl.innerHTML = optionInner(current.text, current.dataset.flag);
      panel.querySelectorAll(".paw-select-option").forEach(function (row) {
        row.setAttribute("aria-selected", String(row.dataset.value === native.value));
      });
    }
    function open() {
      container.dataset.open = "true";
      btn.setAttribute("aria-expanded", "true");
      panel.hidden = false;
    }
    function close() {
      delete container.dataset.open;
      btn.setAttribute("aria-expanded", "false");
      panel.hidden = true;
    }
    btn.addEventListener("click", function () {
      if (container.dataset.open) { close(); return; }
      document.querySelectorAll('.paw-select[data-open="true"]').forEach(function (c) {
        c.querySelector(".paw-select-btn").click();
      });
      open();
    });
    document.addEventListener("click", function (e) {
      if (!container.contains(e.target)) close();
    });
    document.addEventListener("keydown", function (e) {
      if (e.key === "Escape") close();
    });
    native.addEventListener("change", sync);
    sync();
  }

  document.querySelectorAll(".paw-select").forEach(enhanceSelect);

  // -------------------------------------------------------------------
  // Filtros: cambiar uno reenvía el form, así la URL siempre refleja lo
  // que se está viendo.
  // -------------------------------------------------------------------
  var $price = document.getElementById("filter-price");
  var $priceLabel = document.getElementById("filter-price-label");

  function priceLabel(value) {
    return "Hasta $ " + Number(value || 0).toLocaleString("es-AR");
  }
  function paintPriceFill() {
    var min = Number($price.min), max = Number($price.max);
    $price.style.setProperty("--paw-range-fill", ((Number($price.value) - min) / (max - min)) * 100 + "%");
  }

  $price.addEventListener("input", function () {
    $priceLabel.textContent = priceLabel($price.value);
    paintPriceFill();
  });
  paintPriceFill();

  $form.querySelectorAll("select, input[type=range]").forEach(function (el) {
    el.addEventListener("change", function () { $form.submit(); });
  });

  // -------------------------------------------------------------------
  // Colapsar el panel de filtros
  // -------------------------------------------------------------------
  var $toggleFilters = document.getElementById("toggle-filters");
  var $toggleFiltersLabel = document.getElementById("toggle-filters-label");
  $toggleFilters.addEventListener("click", function () {
    var open = $toggleFilters.getAttribute("aria-expanded") === "true";
    $toggleFilters.setAttribute("aria-expanded", String(!open));
    $form.setAttribute("data-collapsed", String(open));
    $toggleFiltersLabel.textContent = open ? "Mostrar filtros" : "Ocultar filtros";
  });
})();
