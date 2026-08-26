/**
 * "Reserva de Clases" — interacción del lado del cliente sobre el HTML que
 * ya renderizó el JSP (paw:tutorCard, paw:calendarGrid, etc). Nada de esto
 * pega al servidor: filtros, drag-select del calendario, los 3 modales y el
 * alta de un tutor nuevo viven en memoria del browser y se pierden al
 * refrescar la página — es la maqueta del MVP, no la app final (ver
 * AGENTS.md: el cableado real a TutorService/persistencia es de otra
 * iteración).
 */
(function () {
  "use strict";

  var DAYS = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];
  var DAYS_FULL = ["lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"];

  function timeOf(slot) {
    return String(Math.floor(slot / 2)).padStart(2, "0") + ":" + (slot % 2 ? "30" : "00");
  }
  function hourLabel(h) { return String(h).padStart(2, "0") + ":00"; }
  function slotKey(day, slot) { return day + "-" + slot; }
  function money(n) { return "$ " + Number(n || 0).toLocaleString("es-AR"); }
  function validMail(e) { return /^[^@\s]+@[^@\s]+\.[a-z]{2,}$/i.test(e || ""); }
  function range(a, b) { var r = [], lo = Math.min(a, b), hi = Math.max(a, b); for (var i = lo; i <= hi; i++) r.push(i); return r; }
  /** sel = { day, slots: Set<number> } -> slots ordenados; puede tener huecos si se deseleccionó algo del medio. */
  function selSlotsSorted(sel) { return Array.from(sel.slots).sort(function (a, b) { return a - b; }); }
  var FLAG_CODES = { "Inglés": "gb", "Portugués": "br", "Italiano": "it", "Francés": "fr", "Alemán": "de" };

  /** Próxima fecha (hoy o después) cuyo día de semana coincide; weekday 0=lunes..6=domingo. */
  function nextDateForWeekday(weekday) {
    var d = new Date();
    var jsTarget = (weekday + 1) % 7; // JS: 0=domingo..6=sábado
    while (d.getDay() !== jsTarget) d.setDate(d.getDate() + 1);
    return d;
  }
  function formatCardDate(date, slot) {
    var months = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];
    var weekday = DAYS[(date.getDay() + 6) % 7];
    return weekday + " " + String(date.getDate()).padStart(2, "0") + " " + months[date.getMonth()] + " · " + timeOf(slot);
  }

  // ---------------------------------------------------------------------
  // Estado: arranca con el seed que mandó el controller (mismos datos que
  // ya pintaron las paw:tutorCard) y a partir de ahí vive solo en el JS.
  // ---------------------------------------------------------------------
  var tutors = JSON.parse(document.getElementById("tutors-seed").textContent);
  var bookSel = {}; // tutorId -> { day, slots: Set<number> } — set y no rango para poder deseleccionar solo parte
  var dragState = null; // { kind: 'book'|'edit', tutorId, day, from, to, adding }

  function tutorById(id) {
    for (var i = 0; i < tutors.length; i++) if (tutors[i].id === id) return tutors[i];
    return null;
  }

  // Recorre desde el día de HOY hacia adelante (no desde lunes fijo): un hueco hoy
  // gana a uno el lunes que viene aunque lunes sea el día 0.
  function firstFreeSlot(tutor) {
    var todayWeekday = (new Date().getDay() + 6) % 7; // JS domingo=0 -> nuestro lunes=0..domingo=6
    for (var offset = 0; offset < 7; offset++) {
      var day = (todayWeekday + offset) % 7;
      for (var slot = 0; slot < 48; slot++) {
        var k = slotKey(day, slot);
        if (tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1) return { day: day, slot: slot };
      }
    }
    return null;
  }

  // ---------------------------------------------------------------------
  // Filtros
  // ---------------------------------------------------------------------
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
          var k = slotKey(d, i);
          if (tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1) return true;
        }
        return false;
      });
      if (!hit) return false;
    }
    return true;
  }

  function applyFilters() {
    $priceLabel.textContent = "Hasta " + money($price.value);
    var visible = 0;
    document.querySelectorAll(".paw-tutor-wrap").forEach(function (wrap) {
      var id = Number(wrap.querySelector(".paw-tutor-card").dataset.tutorId);
      var tutor = tutorById(id);
      var show = !!tutor && matchesFilters(tutor);
      wrap.hidden = !show;
      if (show) visible++;
    });
    $resultsLabel.textContent = visible + (visible === 1 ? " tutor encontrado" : " tutores encontrados");
    $empty.hidden = visible !== 0;
  }

  [$q].forEach(function (el) { el.addEventListener("input", applyFilters); });
  [$lang, $level, $modality, $day, $band, $price].forEach(function (el) { el.addEventListener("change", applyFilters); });
  $price.addEventListener("input", function () { $priceLabel.textContent = "Hasta " + money($price.value); });

  function clearFilters() {
    $q.value = ""; $lang.value = ""; $level.value = ""; $modality.value = ""; $day.value = ""; $band.value = ""; $price.value = 16000;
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

  // ---------------------------------------------------------------------
  // Card: abrir/cerrar el panel de reserva
  // ---------------------------------------------------------------------
  function panelFor(tutorId) { return document.querySelector('[data-tutor-panel="' + tutorId + '"]'); }

  function toggleCard(card) {
    var id = Number(card.dataset.tutorId);
    var panel = panelFor(id);
    var open = card.getAttribute("aria-expanded") === "true";
    card.setAttribute("aria-expanded", String(!open));
    panel.hidden = open;
    card.querySelector("[data-toggle-label]").innerHTML = (open ? "Ver horarios" : "Cerrar horarios") +
      '<span class="paw-tutor-chevron">▼</span>';
  }

  $list.addEventListener("click", function (e) {
    var card = e.target.closest(".paw-tutor-card");
    if (card) toggleCard(card);
  });
  $list.addEventListener("keydown", function (e) {
    var card = e.target.closest(".paw-tutor-card");
    if (card && (e.key === "Enter" || e.key === " ")) { e.preventDefault(); toggleCard(card); }
  });

  // ---------------------------------------------------------------------
  // Grilla semanal: drag-select, tanto para reservar (mode=view) como
  // para marcar disponibilidad al publicar un perfil (mode=edit).
  // ---------------------------------------------------------------------
  function cellsInGrid(grid) { return grid.querySelectorAll(".paw-slotgrid-cell"); }

  function paintBookGrid(tutorId) {
    var tutor = tutorById(tutorId);
    var grid = panelFor(tutorId).querySelector(".paw-slotgrid");
    var sel = bookSel[tutorId];
    cellsInGrid(grid).forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = slotKey(day, slot);
      var inDrag = dragState && dragState.kind === "book" && dragState.tutorId === tutorId && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      var busy = tutor.booked.indexOf(key) !== -1;
      var free = tutor.availability.indexOf(key) !== -1;
      var inSel = sel && sel.day === day && sel.slots.has(slot);
      var state = busy ? "busy" : inDrag ? (dragState.adding ? "drag" : "free") : inSel ? "sel" : free ? "free" : "off";
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });
    // cell.className de arriba pisa cualquier paw-slotgrid-row-hidden que tuviera
    // (relevante en la card recién publicada, cuya grilla clonada viene 0-24 y se
    // acota al rango propio del tutor) — la reaplico.
    hideRowsOutsideRange(grid, Number(grid.dataset.startHour), Number(grid.dataset.endHour));
    var label = panelFor(tutorId).querySelector("[data-selection-label]");
    var enrollBtn = panelFor(tutorId).querySelector(".paw-tutor-selection-bar .paw-btn");
    if (sel) {
      var slots = selSlotsSorted(sel);
      label.textContent = DAYS_FULL[sel.day] + " de " + timeOf(slots[0]) + " a " + timeOf(slots[slots.length - 1] + 1) + " · " + (slots.length * 30) + " min";
      enrollBtn.disabled = false;
    } else {
      label.textContent = "Todavía no elegiste un horario";
      enrollBtn.disabled = true;
    }
  }

  function paintEditGrid() {
    var grid = document.querySelector('.paw-slotgrid[data-grid-id="edit-new"]');
    var count = 0;
    cellsInGrid(grid).forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = slotKey(day, slot);
      var inDrag = dragState && dragState.kind === "edit" && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      var on = editAvailability.has(key);
      if (on) count++;
      var state = inDrag ? (dragState.adding ? "drag" : "off") : (on ? "on" : "off");
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });
    // mismo motivo que en paintBookGrid: reaplicar el rango de horas visible,
    // que el className de arriba acaba de pisar.
    hideRowsOutsideRange(grid, Number($ntStartHour.value), Number($ntEndHour.value));
    document.getElementById("nt-avail-count").textContent = (count / 2) + " h marcadas";
  }

  document.addEventListener("mousedown", function (e) {
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell) return;
    e.preventDefault(); // evita que el browser arranque su drag-select nativo (cursor no-drop)
    var grid = cell.closest(".paw-slotgrid");
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    if (grid.dataset.mode === "edit") {
      var key = slotKey(day, slot);
      dragState = { kind: "edit", day: day, from: slot, to: slot, adding: !editAvailability.has(key) };
      paintEditGrid();
    } else {
      var panel = grid.closest(".paw-tutor-panel");
      var tutorId = Number(panel.dataset.tutorPanel);
      var tutor = tutorById(tutorId);
      var k = slotKey(day, slot);
      var sel = bookSel[tutorId];
      var alreadySelected = !!(sel && sel.day === day && sel.slots.has(slot));
      // igual que en modo edit: si arrancás el drag sobre lo ya elegido, borra;
      // si no, solo dejamos arrancar sobre horario libre y no ocupado.
      if (!alreadySelected && (tutor.availability.indexOf(k) === -1 || tutor.booked.indexOf(k) !== -1)) return;
      dragState = { kind: "book", tutorId: tutorId, day: day, from: slot, to: slot, adding: !alreadySelected };
      paintBookGrid(tutorId);
    }
  });

  document.addEventListener("mouseover", function (e) {
    if (!dragState) return;
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell) return;
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    if (day !== dragState.day) return;
    if (dragState.kind === "book") {
      var panel = cell.closest(".paw-tutor-panel");
      if (!panel || Number(panel.dataset.tutorPanel) !== dragState.tutorId) return;
      if (dragState.adding) {
        // no dejar que el naranja avance sobre horario no disponible u ocupado:
        // si el tramo hasta acá tiene algún bloque inválido, se frena donde estaba.
        var tutor = tutorById(dragState.tutorId);
        var spanOk = range(dragState.from, slot).every(function (s) {
          var k = slotKey(dragState.day, s);
          return tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1;
        });
        if (!spanOk) return;
      }
    }
    dragState.to = slot;
    if (dragState.kind === "edit") paintEditGrid(); else paintBookGrid(dragState.tutorId);
  });

  document.addEventListener("mouseup", function () {
    if (!dragState) return;
    if (dragState.kind === "edit") {
      range(dragState.from, dragState.to).forEach(function (slot) {
        var key = slotKey(dragState.day, slot);
        if (dragState.adding) editAvailability.add(key); else editAvailability.delete(key);
      });
      dragState = null;
      paintEditGrid();
    } else {
      var id = dragState.tutorId;
      var sel = bookSel[id];
      if (dragState.adding) {
        var tutor = tutorById(id);
        var ok = range(dragState.from, dragState.to).every(function (slot) {
          var k = slotKey(dragState.day, slot);
          return tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1;
        });
        if (ok) {
          // empezar de cero si la selección previa era de otro día
          if (!sel || sel.day !== dragState.day) { sel = { day: dragState.day, slots: new Set() }; bookSel[id] = sel; }
          range(dragState.from, dragState.to).forEach(function (slot) { sel.slots.add(slot); });
        }
      } else if (sel && sel.day === dragState.day) {
        // solo borra lo que efectivamente arrastraste, no toda la selección
        range(dragState.from, dragState.to).forEach(function (slot) { sel.slots.delete(slot); });
        if (sel.slots.size === 0) delete bookSel[id];
      }
      dragState = null;
      paintBookGrid(id);
    }
  });

  // ---------------------------------------------------------------------
  // Modal de inscripción + modal de "mails enviados"
  // ---------------------------------------------------------------------
  var enrollModalEl = document.getElementById("modal-enroll");
  var enrollModal = new bootstrap.Modal(enrollModalEl);
  var sentModal = new bootstrap.Modal(document.getElementById("modal-sent"));
  var currentEnrollTutorId = null;

  var $enrollSummary = document.getElementById("enroll-summary");
  var $enrollLanguage = document.getElementById("enroll-language");
  var $enrollEmail = document.getElementById("enroll-email");
  var $enrollEmailHint = document.getElementById("enroll-email-hint");
  var $enrollName = document.getElementById("enroll-name");
  var $enrollConfirm = document.getElementById("enroll-confirm");

  function openEnroll(tutorId) {
    var tutor = tutorById(tutorId);
    var sel = bookSel[tutorId];
    if (!tutor || !sel) return;
    currentEnrollTutorId = tutorId;
    var slots = selSlotsSorted(sel);
    var total = Math.round(tutor.price * slots.length / 2);
    $enrollSummary.textContent = "Clase con " + tutor.name + ", el " + DAYS_FULL[sel.day] + " de " + timeOf(slots[0]) +
      " a " + timeOf(slots[slots.length - 1] + 1) + ". Total: " + money(total) + ".";
    $enrollLanguage.innerHTML = "";
    tutor.languages.forEach(function (l) {
      var opt = document.createElement("option");
      opt.value = l.name;
      opt.textContent = l.name + " — niveles " + l.levels.join(", ");
      $enrollLanguage.appendChild(opt);
    });
    $enrollEmail.value = ""; $enrollName.value = "";
    updateEnrollEmailState();
    enrollModal.show();
  }

  function updateEnrollEmailState() {
    var ok = validMail($enrollEmail.value);
    var empty = !$enrollEmail.value;
    $enrollEmail.classList.toggle("paw-input-error", !empty && !ok);
    $enrollEmailHint.textContent = empty || ok ? "Te mandamos la confirmación acá" : "Ingresá un email válido";
    $enrollConfirm.disabled = !ok;
  }
  $enrollEmail.addEventListener("input", updateEnrollEmailState);

  $list.addEventListener("click", function (e) {
    var btn = e.target.closest(".paw-tutor-selection-bar .paw-btn");
    if (!btn || btn.disabled) return;
    var panel = btn.closest(".paw-tutor-panel");
    openEnroll(Number(panel.dataset.tutorPanel));
  });

  $enrollConfirm.addEventListener("click", function () {
    if (!validMail($enrollEmail.value)) return;
    var tutor = tutorById(currentEnrollTutorId);
    var sel = bookSel[currentEnrollTutorId];
    var slots = selSlotsSorted(sel);
    var lang = $enrollLanguage.value || tutor.languages[0].name;
    var when = DAYS_FULL[sel.day] + " de " + timeOf(slots[0]) + " a " + timeOf(slots[slots.length - 1] + 1);
    var who = $enrollName.value.trim() || "Un alumno";
    slots.forEach(function (slot) { tutor.booked.push(slotKey(sel.day, slot)); });
    var place = tutor.modality === "Presencial" ? "Presencial en " + tutor.address : "Virtual, te llega el link antes de la clase";

    var mails = [
      {
        to: $enrollEmail.value, subject: "Te inscribiste a una clase de " + lang + " con " + tutor.name,
        body: "Hola " + who + ",\nTu clase de " + lang + " quedó registrada para el " + when + ".\n" + place +
          ".\nPrecio: " + money(tutor.price) + " por hora.\nAnte cualquier cambio escribile a " + tutor.email + "."
      },
      {
        to: tutor.email, subject: "Nueva inscripción a tu clase — " + DAYS_FULL[sel.day],
        body: "Hola " + tutor.name + ",\n" + who + " (" + $enrollEmail.value + ") se inscribió a tu clase de " + lang +
          " del " + when + ".\nEse bloque quedó marcado como ocupado en tu calendario."
      }
    ];

    delete bookSel[currentEnrollTutorId];
    paintBookGrid(currentEnrollTutorId);

    var body = document.getElementById("sent-mails-body");
    body.innerHTML = "";
    mails.forEach(function (m) {
      var card = document.createElement("div");
      card.className = "paw-mail-card";
      card.innerHTML =
        '<div class="paw-mail-meta"><span>Para: <strong></strong></span><span>Asunto: <strong></strong></span></div>' +
        '<p class="paw-mail-body"></p>';
      card.querySelectorAll("strong")[0].textContent = m.to;
      card.querySelectorAll("strong")[1].textContent = m.subject;
      card.querySelector(".paw-mail-body").textContent = m.body;
      body.appendChild(card);
    });
    var note = document.createElement("span");
    note.className = "paw-mail-note";
    note.textContent = "Simulación: en el proyecto Java estos mails los manda el servicio de notificaciones.";
    body.appendChild(note);

    enrollModal.hide();
    sentModal.show();
  });

  document.getElementById("modal-sent").addEventListener("hidden.bs.modal", function () {
    $enrollEmail.value = ""; $enrollName.value = "";
  });

  // ---------------------------------------------------------------------
  // Modal de alta de tutor
  // ---------------------------------------------------------------------
  var editAvailability = new Set();
  var $ntStartHour = document.getElementById("nt-start-hour");
  var $ntEndHour = document.getElementById("nt-end-hour");

  // Foto de perfil: se guarda como data-URL en memoria (no hay upload real
  // todavía, ver AGENTS.md — manejo de imágenes es de otra iteración).
  var ntPhotoDataUrl = null;
  var $ntPhotoInput = document.getElementById("nt-photo-input");
  var $ntPhotoPreviewImg = document.getElementById("nt-photo-preview-img");
  var $ntPhotoPlaceholder = document.querySelector("#nt-photo-preview .paw-photo-placeholder");
  var MAX_PHOTO_BYTES = 5 * 1024 * 1024;
  document.querySelector(".paw-photo-upload-actions .paw-btn").addEventListener("click", function () {
    $ntPhotoInput.click();
  });
  $ntPhotoInput.addEventListener("change", function () {
    var file = $ntPhotoInput.files[0];
    if (!file) return;
    if (file.size > MAX_PHOTO_BYTES) {
      showFormError("La imagen pesa más de 5 MB, elegí una más liviana.");
      $ntPhotoInput.value = "";
      return;
    }
    var reader = new FileReader();
    reader.onload = function () {
      ntPhotoDataUrl = reader.result;
      $ntPhotoPreviewImg.src = ntPhotoDataUrl;
      $ntPhotoPreviewImg.hidden = false;
      $ntPhotoPlaceholder.hidden = true;
    };
    reader.readAsDataURL(file);
  });
  function resetPhotoUpload() {
    ntPhotoDataUrl = null;
    $ntPhotoInput.value = "";
    $ntPhotoPreviewImg.hidden = true;
    $ntPhotoPreviewImg.src = "";
    $ntPhotoPlaceholder.hidden = false;
  }

  function fillHourOptions(select, values, labelForValue) {
    select.innerHTML = "";
    values.forEach(function (v) {
      var opt = document.createElement("option");
      opt.value = v;
      opt.textContent = labelForValue(v);
      select.appendChild(opt);
    });
  }
  fillHourOptions($ntStartHour, range(0, 23), hourLabel);
  fillHourOptions($ntEndHour, range(1, 24), function (h) { return hourLabel(h === 24 ? 0 : h); });
  $ntStartHour.value = 8; $ntEndHour.value = 22;

  // Oculta filas (label + celda en cada día) fuera de [startH, endH) en una grilla
  // 0-24. La usan tanto la grilla editable del modal de alta como, al clonar el
  // <template> (siempre 0-24, ver DemoTutorData.blank), la de cada card nueva —
  // así queda igual de acotada que las que renderiza el server con su propio rango.
  function hideRowsOutsideRange(grid, startH, endH) {
    var labels = grid.querySelectorAll(".paw-slotgrid-label");
    // Las grillas que el server ya renderizó acotadas a la agenda real del tutor
    // (mode=view de un tutor del seed) no tienen 48 labels — no hay nada que
    // esconder ahí, y recorrerlas como si fueran 0-24 pisa índices de otro rango.
    if (labels.length !== 48) return;
    for (var hour = 0; hour < 24; hour++) {
      var visible = hour >= startH && hour < endH;
      labels[hour * 2].classList.toggle("paw-slotgrid-row-hidden", !visible);
      labels[hour * 2 + 1].classList.toggle("paw-slotgrid-row-hidden", !visible);
      var slotA = hour * 2, slotB = hour * 2 + 1;
      grid.querySelectorAll('.paw-slotgrid-cell[data-slot="' + slotA + '"]').forEach(function (c) { c.classList.toggle("paw-slotgrid-row-hidden", !visible); });
      grid.querySelectorAll('.paw-slotgrid-cell[data-slot="' + slotB + '"]').forEach(function (c) { c.classList.toggle("paw-slotgrid-row-hidden", !visible); });
    }
  }
  function applyHourRangeVisibility() {
    var startH = Number($ntStartHour.value), endH = Number($ntEndHour.value);
    hideRowsOutsideRange(document.querySelector('.paw-slotgrid[data-grid-id="edit-new"]'), startH, endH);
  }
  $ntStartHour.addEventListener("change", function () {
    if (Number($ntStartHour.value) >= Number($ntEndHour.value)) $ntEndHour.value = Number($ntStartHour.value) + 1;
    applyHourRangeVisibility();
  });
  $ntEndHour.addEventListener("change", function () {
    if (Number($ntEndHour.value) <= Number($ntStartHour.value)) $ntStartHour.value = Number($ntEndHour.value) - 1;
    applyHourRangeVisibility();
  });
  applyHourRangeVisibility();

  document.querySelectorAll(".paw-lang-toggle[data-flag]").forEach(function (btn) {
    btn.querySelector(".paw-lang-flag").style.backgroundImage = "url('https://flagcdn.com/w40/" + btn.dataset.flag + ".png')";
  });

  var selectedLangs = {}; // name -> Set<level>
  document.querySelectorAll(".paw-lang-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      var name = btn.dataset.lang;
      var row = document.querySelector('.paw-lang-row[data-lang-row="' + name + '"]');
      var active = btn.classList.toggle("paw-lang-toggle-active");
      btn.setAttribute("aria-pressed", String(active));
      row.hidden = !active;
      if (active) { selectedLangs[name] = selectedLangs[name] || new Set(); }
      else {
        delete selectedLangs[name];
        row.querySelectorAll(".paw-level-toggle-active").forEach(function (b) { b.classList.remove("paw-level-toggle-active"); b.setAttribute("aria-pressed", "false"); });
      }
    });
  });
  document.querySelectorAll(".paw-level-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      var name = btn.dataset.lang, level = btn.dataset.level;
      var active = btn.classList.toggle("paw-level-toggle-active");
      btn.setAttribute("aria-pressed", String(active));
      if (!selectedLangs[name]) selectedLangs[name] = new Set();
      if (active) selectedLangs[name].add(level); else selectedLangs[name].delete(level);
    });
  });

  var $ntModeVirtual = document.getElementById("nt-mode-virtual");
  var $ntModePresencial = document.getElementById("nt-mode-presencial");
  var $ntAddressField = document.getElementById("nt-address-field");
  function setModality(modality) {
    $ntModeVirtual.classList.toggle("paw-mode-toggle-active", modality === "Virtual");
    $ntModeVirtual.setAttribute("aria-pressed", String(modality === "Virtual"));
    $ntModePresencial.classList.toggle("paw-mode-toggle-active", modality === "Presencial");
    $ntModePresencial.setAttribute("aria-pressed", String(modality === "Presencial"));
    $ntAddressField.hidden = modality !== "Presencial";
  }
  $ntModeVirtual.addEventListener("click", function () { setModality("Virtual"); });
  $ntModePresencial.addEventListener("click", function () { setModality("Presencial"); });
  setModality("Virtual"); // estado inicial (coincide con la clase -active ya puesta en el HTML)

  var LEVEL_ORDER = ["A1", "A2", "B1", "B2", "C1", "C2"];
  function sortLevels(levels) { return LEVEL_ORDER.filter(function (l) { return levels.indexOf(l) !== -1; }); }

  function resetNewTutorForm() {
    document.getElementById("nt-name").value = "";
    document.getElementById("nt-email").value = "";
    document.getElementById("nt-price").value = 7000;
    document.getElementById("nt-address").value = "";
    document.getElementById("nt-description").value = "";
    document.getElementById("nt-error").hidden = true;
    document.querySelectorAll(".paw-lang-toggle-active").forEach(function (b) { b.classList.remove("paw-lang-toggle-active"); });
    document.querySelectorAll(".paw-level-toggle-active").forEach(function (b) { b.classList.remove("paw-level-toggle-active"); });
    document.querySelectorAll(".paw-lang-row").forEach(function (r) { r.hidden = true; });
    selectedLangs = {};
    editAvailability = new Set();
    $ntStartHour.value = 8; $ntEndHour.value = 22;
    applyHourRangeVisibility();
    paintEditGrid();
    setModality("Virtual");
    resetPhotoUpload();
  }

  function showFormError(msg) {
    var box = document.getElementById("nt-error");
    box.textContent = msg;
    box.hidden = false;
  }

  document.getElementById("nt-save").addEventListener("click", function () {
    var name = document.getElementById("nt-name").value.trim();
    var email = document.getElementById("nt-email").value.trim();
    var price = Number(document.getElementById("nt-price").value) || 0;
    var address = document.getElementById("nt-address").value.trim();
    var description = document.getElementById("nt-description").value.trim();
    var modality = $ntModePresencial.classList.contains("paw-mode-toggle-active") ? "Presencial" : "Virtual";
    var startH = Number($ntStartHour.value), endH = Number($ntEndHour.value);

    document.getElementById("nt-error").hidden = true;
    if (!name) return showFormError("Falta el nombre.");
    if (!validMail(email)) return showFormError("El email no es válido.");
    var langNames = Object.keys(selectedLangs);
    if (!langNames.length) return showFormError("Elegí al menos un idioma.");
    var languages = [];
    for (var i = 0; i < langNames.length; i++) {
      var levels = sortLevels(Array.from(selectedLangs[langNames[i]]));
      if (!levels.length) return showFormError("Elegí al menos un nivel para " + langNames[i] + ".");
      languages.push({ name: langNames[i], levels: levels });
    }
    if (modality === "Presencial" && !address) return showFormError("Indicá la dirección donde das clase.");
    if (!editAvailability.size) return showFormError("Marcá al menos un horario disponible en el calendario.");

    var newTutor = {
      id: Date.now(), name: name, email: email, languages: languages, modality: modality, address: address,
      price: price, startH: startH, endH: endH, description: description || "Perfil recién publicado.",
      availability: Array.from(editAvailability), booked: [], photo: ntPhotoDataUrl
    };
    tutors.unshift(newTutor);
    $list.prepend(buildTutorCard(newTutor));
    bootstrap.Modal.getOrCreateInstance(document.getElementById("modal-new-tutor")).hide();
    resetNewTutorForm();
    // Limpio filtros: si no, un filtro activo (precio, idioma, etc) puede
    // esconder de una el perfil que el usuario acaba de publicar.
    clearFilters();
  });

  document.getElementById("modal-new-tutor").addEventListener("hidden.bs.modal", resetNewTutorForm);
  // Ningún botón del form es type=submit, pero por las dudas: nunca recargar la página.
  document.getElementById("new-tutor-form").addEventListener("submit", function (e) { e.preventDefault(); });

  // ---------------------------------------------------------------------
  // Clona el <template> con una ui:tutorCard real (así la card nueva sale
  // con exactamente el mismo HTML/CSS que las que renderizó el servidor)
  // y la rellena con los datos que acaba de cargar el usuario.
  // ---------------------------------------------------------------------
  function buildTutorCard(tutor) {
    var tpl = document.getElementById("tutor-card-template");
    var wrap = tpl.content.firstElementChild.cloneNode(true);
    var card = wrap.querySelector(".paw-tutor-card");
    var panel = wrap.querySelector(".paw-tutor-panel");

    card.dataset.tutorId = tutor.id;
    card.setAttribute("aria-controls", "tutor-panel-" + tutor.id);
    panel.id = "tutor-panel-" + tutor.id;
    panel.dataset.tutorPanel = tutor.id;
    var grid = panel.querySelector(".paw-slotgrid");
    grid.dataset.gridId = "book-" + tutor.id;

    card.querySelector(".paw-heading").textContent = tutor.name;
    var photoImg = card.querySelector("img");
    photoImg.alt = "Foto de " + tutor.name;
    if (tutor.photo) photoImg.src = tutor.photo;
    card.querySelector(".paw-tutor-description").textContent = tutor.description;
    card.querySelector(".paw-tutor-modality").textContent = tutor.modality === "Presencial" ? "Presencial · " + tutor.address : "Virtual";
    card.querySelector(".paw-tutor-hours").textContent = "Agenda " + hourLabel(tutor.startH) + "–" + hourLabel(tutor.endH);
    card.querySelector(".paw-price").innerHTML = "$&nbsp;" + Number(tutor.price).toLocaleString("es-AR") +
      '&nbsp;<span class="paw-price-suffix">/ hora</span>';

    // La card en blanco del template no trae <span class="paw-tutor-next">
    // (paw:tutorCard la omite cuando no hay próximo turno libre): la creamos acá si corresponde.
    var next = firstFreeSlot(tutor);
    if (next) {
      var nextEl = document.createElement("span");
      nextEl.className = "paw-tutor-next";
      nextEl.textContent = "Próxima clase libre: " + formatCardDate(nextDateForWeekday(next.day), next.slot);
      card.querySelector(".paw-tutor-meta").appendChild(nextEl);
    }

    var langsBox = card.querySelector(".paw-tutor-langs");
    tutor.languages.forEach(function (l) {
      var chip = document.createElement("span");
      chip.className = "paw-lang-chip";
      chip.innerHTML = '<span class="paw-lang-flag"></span><span class="paw-lang-name"></span><span class="paw-lang-levels"></span>';
      chip.querySelector(".paw-lang-flag").style.backgroundImage = "url('https://flagcdn.com/w40/" + (FLAG_CODES[l.name] || "un") + ".png')";
      chip.querySelector(".paw-lang-name").textContent = l.name;
      chip.querySelector(".paw-lang-levels").textContent = l.levels.join(" · ");
      langsBox.appendChild(chip);
    });

    // La grilla del template viene 0-24 (ver DemoTutorData.blank): copiamos
    // celda a celda qué bloques quedaron marcados en el editor de alta, y
    // después la acotamos a la agenda propia del tutor (como hace ui:calendarGrid
    // server-side para las cards del seed).
    cellsInGrid(grid).forEach(function (cell) {
      var key = slotKey(Number(cell.dataset.day), Number(cell.dataset.slot));
      cell.className = "paw-slotgrid-cell " + (tutor.availability.indexOf(key) !== -1 ? "paw-slotgrid-cell-free" : "paw-slotgrid-cell-off");
    });
    grid.dataset.startHour = tutor.startH; grid.dataset.endHour = tutor.endH;
    hideRowsOutsideRange(grid, tutor.startH, tutor.endH);

    return wrap;
  }

  // ---------------------------------------------------------------------
  applyFilters();
  paintEditGrid();
})();
