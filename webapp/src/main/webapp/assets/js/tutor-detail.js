/**
 * Tutor page (/{id}): booking a time slot.
 *
 * The profile and the schedule are rendered by the JSP from the database; this
 * script only handles the interactive part: drag-select over the free blocks,
 * the enrollment modal and the submit of the real form to the backend.
 *
 * The selection is always ONE continuous run of blocks. A booking travels as a
 * single start/end pair, so a selection with holes would silently book
 * everything in between; keeping the run continuous is what makes that pair an
 * honest description of what the student picked. Clicking a block somewhere
 * else starts a new selection instead of stretching the current one. The server
 * checks the same span against the tutor's agenda, so a hand-made POST does not
 * get around it either.
 */
(function () {
  "use strict";

  var P = window.Parla;

  var panel = document.querySelector("[data-tutor-panel]");
  var grid = panel.querySelector(".paw-slotgrid");
  var selectionLabel = panel.querySelector("[data-selection-label]");
  var enrollBtn = panel.querySelector(".paw-tutor-selection-bar .paw-btn");
  var tutor = {
    name: panel.dataset.tutorName,
    email: panel.dataset.tutorEmail,
    hourlyRate: Number(panel.dataset.hourlyRate),
    place: panel.dataset.place
  };
  // The grid is wall clock in the tutor's agenda; the server tells the page
  // which offset that is, so the instant submitted is the block that was picked
  // no matter which zone the browser sits in.
  var zoneOffset = panel.dataset.zoneOffset;
  // Visible text lives in the message bundles: the JSP hands it over already
  // translated and this script only fills in the placeholders.
  var text = {
    noSelection: panel.dataset.textNoSelection,
    selection: panel.dataset.textSelection,
    summary: panel.dataset.textSummary,
    emailHint: panel.dataset.textEmailHint,
    emailHintInvalid: panel.dataset.textEmailHintInvalid
  };

  function cellKey(cell) { return P.slotKey(Number(cell.dataset.day), Number(cell.dataset.slot)); }

  // Initial calendar state: whatever the server painted.
  var free = new Set();
  var booked = new Set();
  grid.querySelectorAll(".paw-slotgrid-cell-free").forEach(function (cell) { free.add(cellKey(cell)); });
  grid.querySelectorAll(".paw-slotgrid-cell-busy").forEach(function (cell) { booked.add(cellKey(cell)); });

  function isBookable(day, slot) {
    var key = P.slotKey(day, slot);
    return free.has(key) && !booked.has(key);
  }

  /** True when every block between the two ends can be booked, ends included. */
  function spanBookable(day, from, to) {
    return P.range(from, to).every(function (slot) { return isBookable(day, slot); });
  }

  function dayName(day) {
    return grid.querySelector(".paw-slotgrid-day[data-day='" + day + "']").dataset.dayName;
  }

  var sel = null;       // { day, from, to } - one continuous run, ends included
  var dragState = null; // { day, from, to, onSelection } - the run being drawn

  function inSelection(day, slot) {
    return !!sel && sel.day === day && slot >= sel.from && slot <= sel.to;
  }

  function minutesOf(run) { return (run.to - run.from + 1) * P.SLOT_MINUTES; }

  /** What the bar describes: the run being dragged, or the committed selection. */
  function currentRun() {
    if (!dragState) return sel;
    return {
      day: dragState.day,
      from: Math.min(dragState.from, dragState.to),
      to: Math.max(dragState.from, dragState.to)
    };
  }

  function paintGrid() {
    grid.querySelectorAll(".paw-slotgrid-cell").forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = P.slotKey(day, slot);
      var inDrag = dragState && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      // While a drag is on, its run is the whole preview: the selection it is
      // about to replace stops being painted, so what you see is what you get.
      var state = booked.has(key) ? "busy"
        : inDrag ? "drag"
        : (!dragState && inSelection(day, slot)) ? "sel"
        : free.has(key) ? "free" : "off";
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });

    // The button answers one question - whether there is a committed run to
    // book - so it is written before the label: nothing that happens while
    // describing the selection can leave the student unable to book it.
    enrollBtn.disabled = !sel;

    var run = currentRun();
    selectionLabel.textContent = run
      ? P.format(text.selection, [dayName(run.day), P.timeOf(run.from), P.timeOf(run.to + 1), minutesOf(run)])
      : text.noSelection;
  }

  grid.addEventListener("mousedown", function (e) {
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell) return;
    e.preventDefault();
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    var onSelection = inSelection(day, slot);
    if (!onSelection && !isBookable(day, slot)) return;
    dragState = { day: day, from: slot, to: slot, onSelection: onSelection };
    paintGrid();
  });

  document.addEventListener("mouseover", function (e) {
    if (!dragState) return;
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell || !grid.contains(cell)) return;
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    if (day !== dragState.day) return;
    // The drag grows only while every block it covers is free: it never jumps
    // over a busy or unavailable one to reach the block under the cursor.
    if (!spanBookable(dragState.day, dragState.from, slot)) return;
    dragState.to = slot;
    paintGrid();
  });

  document.addEventListener("mouseup", function () {
    if (!dragState) return;
    var run = currentRun();
    // A plain click on the current selection clears it; anything else replaces
    // it with the run just drawn. There is no "drop the middle out": that is
    // the very move that would leave a hole in the span sent to the server.
    sel = dragState.onSelection && run.from === run.to ? null : run;
    dragState = null;
    paintGrid();
  });

  // ---- enrollment modal ----------------------------------------------------
  var enrollModal = new bootstrap.Modal(document.getElementById("modal-enroll"));
  var $summary = document.getElementById("enroll-summary");
  var $email = document.getElementById("enroll-email");
  var $emailHint = document.getElementById("enroll-email-hint");
  var $name = document.getElementById("enroll-name");
  var $confirm = document.getElementById("enroll-confirm");
  var $start = document.getElementById("enroll-start");
  var $end = document.getElementById("enroll-end");

  function updateEmailState() {
    var ok = P.validMail($email.value);
    var empty = !$email.value;
    $email.classList.toggle("paw-input-error", !empty && !ok);
    $emailHint.textContent = empty || ok ? text.emailHint : text.emailHintInvalid;
    $confirm.disabled = !ok;
  }
  $email.addEventListener("input", updateEmailState);

  /** Computes the next calendar date for a weekday (Mon=0..Sun=6). */
  function getNextDateForWeekday(weekday) {
    var today = new Date();
    var currentDay = (today.getDay() + 6) % 7; // Mon=0 .. Sun=6
    var diff = weekday - currentDay;
    if (diff <= 0) diff += 7;
    var target = new Date(today);
    target.setDate(today.getDate() + diff);
    return target;
  }

  /**
   * Formats a slot boundary into an ISO instant in the agenda's zone. The end
   * of the last block of the day is boundary 48, which is midnight of the day
   * after.
   */
  function toIsoDateTime(dateObj, boundary) {
    var target = new Date(dateObj);
    target.setDate(target.getDate() + Math.floor(boundary / P.SLOTS_PER_DAY));
    var slot = boundary % P.SLOTS_PER_DAY;
    var y = target.getFullYear();
    var m = String(target.getMonth() + 1).padStart(2, "0");
    var d = String(target.getDate()).padStart(2, "0");
    var hh = String(Math.floor(slot / 2)).padStart(2, "0");
    var mm = slot % 2 ? "30" : "00";
    return y + "-" + m + "-" + d + "T" + hh + ":" + mm + ":00" + zoneOffset;
  }

  /** Reads back a boundary pair written by toIsoDateTime, or null if it is not one. */
  function parseIsoDateTime(value) {
    var parts = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(value || "");
    return parts && new Date(Number(parts[1]), Number(parts[2]) - 1, Number(parts[3]),
      Number(parts[4]), Number(parts[5]));
  }

  /** The run a submitted start/end pair describes, or null when it describes none. */
  function selectionFrom(startValue, endValue) {
    var start = parseIsoDateTime(startValue), end = parseIsoDateTime(endValue);
    if (!start || !end) return null;
    var from = start.getHours() * 2 + (start.getMinutes() >= 30 ? 1 : 0);
    var slots = Math.round((end - start) / (P.SLOT_MINUTES * 60000));
    if (slots < 1 || from + slots > P.SLOTS_PER_DAY) return null;
    return { day: (start.getDay() + 6) % 7, from: from, to: from + slots - 1 };
  }

  function showEnrollModal() {
    var total = Math.round(tutor.hourlyRate * minutesOf(sel) / 60);
    $summary.textContent = P.format(text.summary, [
      tutor.name, dayName(sel.day), P.timeOf(sel.from), P.timeOf(sel.to + 1), P.money(total)
    ]);
    updateEmailState();
    enrollModal.show();
  }

  enrollBtn.addEventListener("click", function () {
    if (!sel) return;

    // Fill the form hidden inputs with the actual dates.
    var targetDate = getNextDateForWeekday(sel.day);
    $start.value = toIsoDateTime(targetDate, sel.from);
    $end.value = toIsoDateTime(targetDate, sel.to + 1);

    $email.value = ""; $name.value = "";
    showEnrollModal();
  });

  // Back from a booking the server turned down: it drew the form again with the
  // values the student had sent, so the run they had picked is read off that
  // same pair and the modal reopens on top of the field errors.
  sel = selectionFrom($start.value, $end.value);
  paintGrid();
  if (sel) showEnrollModal();
})();
