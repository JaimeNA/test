/**
 * Pantalla de listado (/): búsqueda + filtros + dropdowns propios.
 * Todo del lado del cliente sobre las cards que ya renderizó el JSP y las
 * que se agregan por perfiles publicados en esta sesión (Parla store).
 */
(function () {
  "use strict";

  var P = window.Parla;

  // -------------------------------------------------------------------
  // Dropdown propio: envuelve un <select> nativo oculto (fuente de verdad
  // del valor) en un menú redondeado con acento verde y banderas.
  // -------------------------------------------------------------------
  function optionInner(value, text, flag) {
    if (flag) {
      return '<span class="paw-lang-flag" style="background-image:url(\'' + P.flagUrl(text) + '\')"></span>' +
             '<span class="paw-lang-name">' + text + '</span>';
    }
    return '<span>' + text + '</span>';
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
      row.innerHTML = optionInner(opt.value, opt.text, opt.dataset.flag);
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
      valueEl.innerHTML = optionInner(current.value, current.text, current.dataset.flag);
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
    // el <select> puede cambiar por otra vía (limpiar filtros)
    native.addEventListener("change", sync);
    sync();
  }

  document.querySelectorAll(".paw-select").forEach(enhanceSelect);

  // -------------------------------------------------------------------
  // Filtros
  // -------------------------------------------------------------------
  var $q = document.getElementById("filter-query");
  var $lang = document.getElementById("filter-language");
  var $level = document.getElementById("filter-level");
  var $modality = document.getElementById("filter-modality");
  var $day = document.getElementById("filter-day");
  var $band = document.getElementById("filter-band");
  var $price = document.getElementById("filter-price");
  var $priceLabel = document.getElementById("filter-price-label");
  var $resultsLabel = document.getElementById("filters-results-label");
  var $list = document.getElementById("tutor-list");
  var $empty = document.getElementById("tutor-list-empty");

  var BANDS = { am: [12, 23], pm: [24, 35], nt: [36, 47] };

  function matchesFilters(tutor) {
    var q = $q.value.trim().toLowerCase();
    var langNames = tutor.languages.map(function (l) { return l.name; });
    if (q) {
      var haystack = (tutor.name + " " + tutor.description + " " + langNames.join(" ")).toLowerCase();
      if (haystack.indexOf(q) === -1) return false;
    }
    if ($lang.value && langNames.indexOf($lang.value) === -1) return false;
    if ($level.value) {
      var hasLevel = tutor.languages.some(function (l) {
        return (!$lang.value || l.name === $lang.value) && l.levels.indexOf($level.value) !== -1;
      });
      if (!hasLevel) return false;
    }
    if ($modality.value && tutor.modality !== $modality.value) return false;
    if (tutor.price > Number($price.value)) return false;
    if ($day.value !== "" || $band.value) {
      var b = $band.value ? BANDS[$band.value] : [0, 47];
      var days = $day.value !== "" ? [Number($day.value)] : [0, 1, 2, 3, 4, 5, 6];
      var hit = days.some(function (d) {
        for (var i = b[0]; i <= b[1]; i++) {
          var k = P.slotKey(d, i);
          if (tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1) return true;
        }
        return false;
      });
      if (!hit) return false;
    }
    return true;
  }

  function paintPriceFill() {
    var min = Number($price.min), max = Number($price.max);
    var pct = ((Number($price.value) - min) / (max - min)) * 100;
    $price.style.setProperty("--paw-range-fill", pct + "%");
  }

  function applyFilters() {
    $priceLabel.textContent = "Hasta " + P.money($price.value);
    paintPriceFill();
    var visible = 0;
    document.querySelectorAll(".paw-tutor-wrap").forEach(function (wrap) {
      var id = Number(wrap.querySelector(".paw-tutor-card").dataset.tutorId);
      var tutor = P.tutorById(id);
      var show = !!tutor && matchesFilters(tutor);
      wrap.hidden = !show;
      if (show) visible++;
    });
    $resultsLabel.textContent = visible + (visible === 1 ? " tutor encontrado" : " tutores encontrados");
    $empty.hidden = visible !== 0;
  }

  $q.addEventListener("input", applyFilters);
  [$lang, $level, $modality, $day, $band, $price].forEach(function (el) { el.addEventListener("change", applyFilters); });
  $price.addEventListener("input", function () { $priceLabel.textContent = "Hasta " + P.money($price.value); paintPriceFill(); });
  paintPriceFill();

  function clearFilters() {
    $q.value = ""; $lang.value = ""; $level.value = ""; $modality.value = ""; $day.value = ""; $band.value = ""; $price.value = 16000;
    [$lang, $level, $modality, $day, $band].forEach(function (el) { el.dispatchEvent(new Event("change", { bubbles: true })); });
    applyFilters();
  }
  document.getElementById("clear-filters").addEventListener("click", clearFilters);

  var $toggleFilters = document.getElementById("toggle-filters");
  var $filtersPanel = document.getElementById("filters-panel");
  var $toggleFiltersLabel = document.getElementById("toggle-filters-label");
  $toggleFilters.addEventListener("click", function () {
    var open = $toggleFilters.getAttribute("aria-expanded") === "true";
    $toggleFilters.setAttribute("aria-expanded", String(!open));
    $filtersPanel.setAttribute("data-collapsed", String(open));
    $toggleFiltersLabel.textContent = open ? "Mostrar filtros" : "Ocultar filtros";
  });

  // -------------------------------------------------------------------
  // Cards de perfiles publicados en esta sesión (sessionStorage)
  // -------------------------------------------------------------------
  function buildCard(tutor) {
    var tpl = document.getElementById("tutor-card-template");
    var wrap = tpl.content.firstElementChild.cloneNode(true);
    var card = wrap.querySelector(".paw-tutor-card");
    card.dataset.tutorId = tutor.id;
    card.setAttribute("href", (document.body.dataset.ctx || "") + "/" + tutor.id);

    card.querySelector(".paw-heading").textContent = tutor.name;
    var img = card.querySelector("img");
    img.alt = "Foto de " + tutor.name;
    if (tutor.photo) img.src = tutor.photo;
    card.querySelector(".paw-tutor-modality").textContent = tutor.modality;
    card.querySelector(".paw-price").innerHTML = "$&nbsp;" + Number(tutor.price).toLocaleString("es-AR") +
      '&nbsp;<span class="paw-price-suffix">/ hora</span>';

    var langsBox = card.querySelector(".paw-tutor-langs-compact");
    langsBox.innerHTML = "";
    tutor.languages.forEach(function (l) {
      var chip = document.createElement("span");
      chip.className = "paw-lang-chip";
      chip.innerHTML = '<span class="paw-lang-flag" style="background-image:url(\'' + P.flagUrl(l.name) + '\')"></span>' +
        '<span class="paw-lang-name">' + l.name + '</span>' +
        '<span class="paw-lang-levels">' + l.levels.join(" · ") + '</span>';
      langsBox.appendChild(chip);
    });
    return wrap;
  }

  var seededIds = {};
  document.querySelectorAll(".paw-tutor-card").forEach(function (c) { seededIds[c.dataset.tutorId] = true; });
  P.sessionTutors().forEach(function (t) {
    if (!seededIds[t.id]) $list.prepend(buildCard(t));
  });

  applyFilters();
})();
