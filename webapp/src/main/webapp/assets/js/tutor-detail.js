/**
 * Pantalla de un tutor (/{id}): reserva de un horario.
 *
 * El perfil y la agenda los renderiza el JSP desde la base; este script solo
 * maneja lo interactivo: el drag-select sobre los bloques libres, el modal de
 * inscripción y el submit del formulario real al backend.
 */
(function () {
  "use strict";

  var P = window.Parla;

  var panel = document.querySelector("[data-tutor-panel]");
  var grid = panel.querySelector(".paw-slotgrid");
  var tutor = {
    name: panel.dataset.tutorName,
    email: panel.dataset.tutorEmail,
    hourlyRate: Number(panel.dataset.hourlyRate),
    place: panel.dataset.place
  };

  function cellKey(cell) { return P.slotKey(Number(cell.dataset.day), Number(cell.dataset.slot)); }

  // Estado inicial del calendario: lo que pintó el server.
  var free = new Set();
  var booked = new Set();
  grid.querySelectorAll(".paw-slotgrid-cell-free").forEach(function (cell) { free.add(cellKey(cell)); });
  grid.querySelectorAll(".paw-slotgrid-cell-busy").forEach(function (cell) { booked.add(cellKey(cell)); });

  function isBookable(day, slot) {
    var key = P.slotKey(day, slot);
    return free.has(key) && !booked.has(key);
  }

  var sel = null;       // { day, slots: Set<number> }
  var dragState = null; // { day, from, to, adding }

  function selSlotsSorted(s) { return Array.from(s.slots).sort(function (a, b) { return a - b; }); }

  function paintGrid() {
    grid.querySelectorAll(".paw-slotgrid-cell").forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = P.slotKey(day, slot);
      var inDrag = dragState && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      var inSel = sel && sel.day === day && sel.slots.has(slot);
      var state = booked.has(key) ? "busy"
        : inDrag ? (dragState.adding ? "drag" : "free")
        : inSel ? "sel"
        : free.has(key) ? "free" : "off";
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });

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
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    var alreadySelected = !!(sel && sel.day === day && sel.slots.has(slot));
    if (!alreadySelected && !isBookable(day, slot)) return;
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
      var spanOk = P.range(dragState.from, slot).every(function (s) { return isBookable(dragState.day, s); });
      if (!spanOk) return;
    }
    dragState.to = slot;
    paintGrid();
  });

  document.addEventListener("mouseup", function () {
    if (!dragState) return;
    if (dragState.adding) {
      var ok = P.range(dragState.from, dragState.to).every(function (slot) { return isBookable(dragState.day, slot); });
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

  // ---- modal de inscripción ------------------------------------------------
  var enrollModal = new bootstrap.Modal(document.getElementById("modal-enroll"));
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

  /** Calcula la próxima fecha del calendario para un día de la semana (Mon=0..Sun=6). */
  function getNextDateForWeekday(weekday) {
    var today = new Date();
    var currentDay = (today.getDay() + 6) % 7; // Mon=0 .. Sun=6
    var diff = weekday - currentDay;
    if (diff <= 0) diff += 7;
    var target = new Date(today);
    target.setDate(today.getDate() + diff);
    return target;
  }

  /** Formatea un objeto Date + un índice de slot a un string ISO sin zona. */
  function toIsoDateTime(dateObj, slotIndex) {
    var y = dateObj.getFullYear();
    var m = String(dateObj.getMonth() + 1).padStart(2, "0");
    var d = String(dateObj.getDate()).padStart(2, "0");
    var hh = String(Math.floor(slotIndex / 2)).padStart(2, "0");
    var mm = slotIndex % 2 ? "30" : "00";
    return y + "-" + m + "-" + d + "T" + hh + ":" + mm + ":00";
  }

  panel.querySelector(".paw-tutor-selection-bar .paw-btn").addEventListener("click", function () {
    if (!sel) return;
    var slots = selSlotsSorted(sel);
    var total = Math.round(tutor.hourlyRate * slots.length / 2);
    $summary.textContent = "Clase con " + tutor.name + ", el " + P.DAYS_FULL[sel.day] + " de " +
      P.timeOf(slots[0]) + " a " + P.timeOf(slots[slots.length - 1] + 1) + ". Total: " + P.money(total) + ".";

    // Llenar los hidden inputs del formulario con las fechas reales.
    var targetDate = getNextDateForWeekday(sel.day);
    document.getElementById("enroll-start").value = toIsoDateTime(targetDate, slots[0]);
    document.getElementById("enroll-end").value = toIsoDateTime(targetDate, slots[slots.length - 1] + 1);

    $email.value = ""; $name.value = "";
    updateEmailState();
    enrollModal.show();
  });

  paintGrid();
})();
