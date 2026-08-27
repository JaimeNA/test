/**
 * Pantalla de un tutor (/{id}): arma el perfil desde el Parla store (seed o
 * perfil publicado en la sesión), pinta el calendario semanal y maneja la
 * reserva (drag-select + modal de inscripción + simulación de los 2 mails).
 * Portado del viejo reserva.js, acotado a un solo tutor.
 */
(function () {
  "use strict";

  var P = window.Parla;
  var tutorId = Number(document.body.dataset.tutorId);
  var tutor = P.tutorById(tutorId);

  var $view = document.getElementById("detail-view");
  var $notfound = document.getElementById("detail-notfound");

  if (!tutor) {
    $notfound.hidden = false;
    return;
  }

  // ---- armar el perfil ----------------------------------------------
  document.title = tutor.name + " · Parla";
  $view.querySelector(".paw-heading").textContent = tutor.name;

  var photo = $view.querySelector("[data-detail-photo]");
  photo.src = tutor.photo || "";
  photo.alt = "Foto de " + tutor.name;

  var langsBox = $view.querySelector("[data-detail-langs]");
  tutor.languages.forEach(function (l) {
    var chip = document.createElement("span");
    chip.className = "paw-lang-chip";
    chip.innerHTML = '<span class="paw-lang-flag" style="background-image:url(\'' + P.flagUrl(l.name) + '\')"></span>' +
      '<span class="paw-lang-name">' + l.name + '</span>' +
      '<span class="paw-lang-levels">' + l.levels.join(" · ") + '</span>';
    langsBox.appendChild(chip);
  });

  var metaBox = $view.querySelector("[data-detail-meta]");
  function metaRow(k, v) {
    var row = document.createElement("div");
    row.className = "paw-detail-meta-row";
    row.innerHTML = '<span class="paw-detail-meta-k">' + k + '</span><span></span>';
    row.lastChild.textContent = v;
    metaBox.appendChild(row);
  }
  metaRow("Modalidad", tutor.modality);
  if (tutor.modality === "Presencial" && tutor.address) metaRow("Lugar", tutor.address);
  metaRow("Agenda", P.hourLabel(tutor.startH) + "–" + P.hourLabel(tutor.endH));
  var next = P.firstFreeSlot(tutor);
  if (next) metaRow("Próxima libre", P.formatSlotDate(P.nextDateForWeekday(next.day), next.slot));

  $view.querySelector("[data-detail-price]").innerHTML = "$&nbsp;" +
    Number(tutor.price).toLocaleString("es-AR") + '&nbsp;<span class="paw-price-suffix">/ hora</span>';
  $view.querySelector("[data-detail-description]").textContent = tutor.description || "Perfil recién publicado.";

  // ---- calendario --------------------------------------------------
  var panel = $view.querySelector(".paw-tutor-panel");
  panel.dataset.tutorPanel = tutorId;
  var tpl = document.getElementById("calendar-grid-template");
  var grid = tpl.content.firstElementChild.cloneNode(true);
  grid.dataset.gridId = "detail-grid-" + tutorId;
  grid.dataset.startHour = tutor.startH;
  grid.dataset.endHour = tutor.endH;
  $view.querySelector("[data-detail-grid-slot]").appendChild(grid);

  function cellsInGrid(g) { return g.querySelectorAll(".paw-slotgrid-cell"); }

  // grilla clonada 0-24: oculto las filas fuera de la agenda del tutor
  function hideRowsOutsideRange(g, startH, endH) {
    var labels = g.querySelectorAll(".paw-slotgrid-label");
    if (labels.length !== 48) return;
    for (var hour = 0; hour < 24; hour++) {
      var visible = hour >= startH && hour < endH;
      labels[hour * 2].classList.toggle("paw-slotgrid-row-hidden", !visible);
      labels[hour * 2 + 1].classList.toggle("paw-slotgrid-row-hidden", !visible);
      [hour * 2, hour * 2 + 1].forEach(function (s) {
        g.querySelectorAll('.paw-slotgrid-cell[data-slot="' + s + '"]').forEach(function (c) {
          c.classList.toggle("paw-slotgrid-row-hidden", !visible);
        });
      });
    }
  }

  var sel = null; // { day, slots: Set<number> }
  var dragState = null; // { day, from, to, adding }

  function selSlotsSorted(s) { return Array.from(s.slots).sort(function (a, b) { return a - b; }); }

  function paintGrid() {
    cellsInGrid(grid).forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = P.slotKey(day, slot);
      var inDrag = dragState && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      var busy = tutor.booked.indexOf(key) !== -1;
      var free = tutor.availability.indexOf(key) !== -1;
      var inSel = sel && sel.day === day && sel.slots.has(slot);
      var state = busy ? "busy" : inDrag ? (dragState.adding ? "drag" : "free") : inSel ? "sel" : free ? "free" : "off";
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });
    hideRowsOutsideRange(grid, Number(grid.dataset.startHour), Number(grid.dataset.endHour));

    var label = panel.querySelector("[data-selection-label]");
    var btn = panel.querySelector(".paw-tutor-selection-bar .paw-btn");
    if (sel) {
      var slots = selSlotsSorted(sel);
      label.textContent = P.DAYS_FULL[sel.day] + " de " + P.timeOf(slots[0]) + " a " +
        P.timeOf(slots[slots.length - 1] + 1) + " · " + (slots.length * 30) + " min";
      btn.disabled = false;
    } else {
      label.textContent = "Todavía no elegiste un horario";
      btn.disabled = true;
    }
  }

  grid.addEventListener("mousedown", function (e) {
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell) return;
    e.preventDefault();
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), k = P.slotKey(day, slot);
    var alreadySelected = !!(sel && sel.day === day && sel.slots.has(slot));
    if (!alreadySelected && (tutor.availability.indexOf(k) === -1 || tutor.booked.indexOf(k) !== -1)) return;
    dragState = { day: day, from: slot, to: slot, adding: !alreadySelected };
    paintGrid();
  });

  document.addEventListener("mouseover", function (e) {
    if (!dragState) return;
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell || !grid.contains(cell)) return;
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    if (day !== dragState.day) return;
    if (dragState.adding) {
      var spanOk = P.range(dragState.from, slot).every(function (s) {
        var key = P.slotKey(dragState.day, s);
        return tutor.availability.indexOf(key) !== -1 && tutor.booked.indexOf(key) === -1;
      });
      if (!spanOk) return;
    }
    dragState.to = slot;
    paintGrid();
  });

  document.addEventListener("mouseup", function () {
    if (!dragState) return;
    if (dragState.adding) {
      var ok = P.range(dragState.from, dragState.to).every(function (slot) {
        var k = P.slotKey(dragState.day, slot);
        return tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1;
      });
      if (ok) {
        if (!sel || sel.day !== dragState.day) sel = { day: dragState.day, slots: new Set() };
        P.range(dragState.from, dragState.to).forEach(function (slot) { sel.slots.add(slot); });
      }
    } else if (sel && sel.day === dragState.day) {
      P.range(dragState.from, dragState.to).forEach(function (slot) { sel.slots.delete(slot); });
      if (sel.slots.size === 0) sel = null;
    }
    dragState = null;
    paintGrid();
  });

  // ---- modal de inscripción + mails --------------------------------
  var enrollModal = new bootstrap.Modal(document.getElementById("modal-enroll"));
  var sentModal = new bootstrap.Modal(document.getElementById("modal-sent"));
  var $summary = document.getElementById("enroll-summary");
  var $language = document.getElementById("enroll-language");
  var $email = document.getElementById("enroll-email");
  var $emailHint = document.getElementById("enroll-email-hint");
  var $name = document.getElementById("enroll-name");
  var $confirm = document.getElementById("enroll-confirm");

  function updateEmailState() {
    var ok = P.validMail($email.value);
    var empty = !$email.value;
    $email.classList.toggle("paw-input-error", !empty && !ok);
    $emailHint.textContent = empty || ok ? "Te mandamos la confirmación acá" : "Ingresá un email válido";
    $confirm.disabled = !ok;
  }
  $email.addEventListener("input", updateEmailState);

  panel.querySelector(".paw-tutor-selection-bar .paw-btn").addEventListener("click", function () {
    if (!sel) return;
    var slots = selSlotsSorted(sel);
    var total = Math.round(tutor.price * slots.length / 2);
    $summary.textContent = "Clase con " + tutor.name + ", el " + P.DAYS_FULL[sel.day] + " de " +
      P.timeOf(slots[0]) + " a " + P.timeOf(slots[slots.length - 1] + 1) + ". Total: " + P.money(total) + ".";
    $language.innerHTML = "";
    tutor.languages.forEach(function (l) {
      var opt = document.createElement("option");
      opt.value = l.name;
      opt.textContent = l.name + " — niveles " + l.levels.join(", ");
      $language.appendChild(opt);
    });
    $email.value = ""; $name.value = "";
    updateEmailState();
    enrollModal.show();
  });

  $confirm.addEventListener("click", function () {
    if (!P.validMail($email.value) || !sel) return;
    var slots = selSlotsSorted(sel);
    var lang = $language.value || tutor.languages[0].name;
    var when = P.DAYS_FULL[sel.day] + " de " + P.timeOf(slots[0]) + " a " + P.timeOf(slots[slots.length - 1] + 1);
    var who = $name.value.trim() || "Un alumno";
    slots.forEach(function (slot) { tutor.booked.push(P.slotKey(sel.day, slot)); });
    var place = tutor.modality === "Presencial"
      ? "Presencial en " + tutor.address
      : "Virtual, te llega el link antes de la clase";

    var mails = [
      {
        to: $email.value, subject: "Te inscribiste a una clase de " + lang + " con " + tutor.name,
        body: "Hola " + who + ",\nTu clase de " + lang + " quedó registrada para el " + when + ".\n" + place +
          ".\nPrecio: " + P.money(tutor.price) + " por hora.\nAnte cualquier cambio escribile a " + tutor.email + "."
      },
      {
        to: tutor.email, subject: "Nueva inscripción a tu clase — " + P.DAYS_FULL[sel.day],
        body: "Hola " + tutor.name + ",\n" + who + " (" + $email.value + ") se inscribió a tu clase de " + lang +
          " del " + when + ".\nEse bloque quedó marcado como ocupado en tu calendario."
      }
    ];

    sel = null;
    paintGrid();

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

  paintGrid();
  $view.hidden = false;
})();
