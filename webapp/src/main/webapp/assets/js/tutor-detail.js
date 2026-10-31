/**
 * Tutor page (/{id}): booking a time slot.
 *
 * The profile and the schedule are rendered by the JSP from the database; this
 * script only handles the interactive part: drag-select over the free blocks,
 * the enrollment modal and the submit of the real form to the backend.
 *
 * The selection is always ONE continuous run of blocks. A booking travels as a
 * single from/to pair on one date, so a selection with holes would silently
 * book everything in between; keeping the run continuous is what makes that
 * pair an honest description of what the student picked. Clicking a block
 * somewhere else starts a new selection instead of stretching the current one.
 * The server checks the same span against the tutor's agenda, so a hand-made
 * POST does not get around it either.
 *
 * The grid is drawn on the viewer's own clock (the server says which zone that
 * is, next to the title) and every column carries its date, so this script
 * never touches Date or time zones: what it submits is the column and the
 * blocks, and the server turns them into an instant.
 */
(function () {
  "use strict";

  var P = window.Parla;

  var panel = document.querySelector("[data-tutor-panel]");
  // Absent for a tutor viewing their own profile: the JSP draws the agenda
  // but without this hook, the selection bar or the enrollment modal, so
  // nothing here applies (a tutor cannot book a class with themselves,
  // enforced server-side too).
  if (!panel) return;

  var grid = panel.querySelector(".paw-slotgrid");
  var selectionLabel = panel.querySelector("[data-selection-label]");
  var enrollBtn = panel.querySelector(".paw-tutor-selection-bar .paw-btn");
  var tutor = {
    name: panel.dataset.tutorName,
    hourlyRate: Number(panel.dataset.hourlyRate),
    place: panel.dataset.place,
    minAdvanceDays: Number(panel.dataset.minAdvanceDays || 1)
  };
  // Visible text lives in the message bundles: the JSP hands it over already
  // translated and this script only fills in the placeholders.
  var text = {
    noSelection: panel.dataset.textNoSelection,
    selection: panel.dataset.textSelection,
    summary: panel.dataset.textSummary,
    selectionRecurring: panel.dataset.textSelectionRecurring,
    summaryRecurring: panel.dataset.textSummaryRecurring,
    firstClass: panel.dataset.textFirstClass,
    pricePerClass: panel.dataset.textPricePerClass,
    enrollBtn: panel.dataset.textEnrollBtn,
    enrollBtnRecurring: panel.dataset.textEnrollBtnRecurring
  };

  function cellKey(cell) { return P.slotKey(Number(cell.dataset.day), Number(cell.dataset.slot)); }

  var cellsByKey = {};
  function reindexCells() {
    cellsByKey = {};
    grid.querySelectorAll(".paw-slotgrid-cell").forEach(function (cell) {
      cellsByKey[cellKey(cell)] = cell;
    });
  }
  reindexCells();

  function getCell(day, slot) {
    return cellsByKey[P.slotKey(day, slot)];
  }

  function isAvailable(day, slot) {
    var cell = getCell(day, slot);
    return cell ? cell.dataset.available === "true" : false;
  }

  function isRecurringBusy(day, slot) {
    var cell = getCell(day, slot);
    return cell ? cell.dataset.recurringBusy === "true" : false;
  }

  function isSingleBusy(day, slot) {
    var cell = getCell(day, slot);
    return cell ? cell.dataset.singleBusy === "true" : false;
  }

  function isRecurringStarted(day, slot) {
    var cell = getCell(day, slot);
    return cell ? cell.dataset.recurringStarted === "true" : false;
  }

  function isBusy(day, slot) {
    if (currentMode === "recurring") {
      return isRecurringBusy(day, slot);
    } else {
      return isSingleBusy(day, slot) || isRecurringStarted(day, slot);
    }
  }

  function isBookable(day, slot) {
    return isAvailable(day, slot) && !isBusy(day, slot);
  }

  /** True when every block between the two ends can be booked, ends included. */
  function spanBookable(day, from, to) {
    return P.range(from, to).every(function (slot) { return isBookable(day, slot); });
  }

  function column(day) {
    return grid.querySelector(".paw-slotgrid-day[data-day='" + day + "']");
  }

  function dayName(day) { return column(day).dataset.dayName; }
  function dayEvery(day) {
    var c = column(day);
    return c ? (c.dataset.dayEvery || c.dataset.dayName) : "";
  }

  var currentMode = "single";
  var modeBtns = panel.querySelectorAll("[data-booking-mode]");
  var $recurring = document.getElementById("enroll-recurring");
  var $firstClass = document.getElementById("enroll-first-class");
  var $price = document.getElementById("enroll-price");
  var $recurringDetails = document.getElementById("enroll-recurring-details");
  var $recurringNotice = document.getElementById("enroll-recurring-notice");

  function setBookingMode(mode) {
    currentMode = mode;
    if ($recurring) $recurring.value = (mode === "recurring");
    modeBtns.forEach(function (btn) {
      var active = btn.dataset.bookingMode === mode;
      btn.classList.toggle("is-active", active);
      btn.setAttribute("aria-checked", active ? "true" : "false");
    });
    if (mode === "recurring") {
      grid.classList.add("paw-slotgrid-recurring");
      panel.classList.add("paw-mode-recurring");
    } else {
      grid.classList.remove("paw-slotgrid-recurring");
      panel.classList.remove("paw-mode-recurring");
    }
    sel = null;
    dragState = null;
    paintGrid();
  }

  modeBtns.forEach(function (btn) {
    btn.addEventListener("click", function () {
      if (btn.dataset.bookingMode === currentMode) return;
      setBookingMode(btn.dataset.bookingMode);
    });
  });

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
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
      var inDrag = dragState && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      // While a drag is on, its run is the whole preview: the selection it is
      // about to replace stops being painted, so what you see is what you get.
      var busy = isBusy(day, slot);
      var avail = isAvailable(day, slot);
      var state = busy ? "busy"
        : inDrag ? "drag"
        : (!dragState && inSelection(day, slot)) ? "sel"
        : avail ? "free" : "off";
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });

    // The button answers one question - whether there is a committed run to
    // book - so it is written before the label: nothing that happens while
    // describing the selection can leave the student unable to book it.
    enrollBtn.disabled = !sel;
    enrollBtn.textContent = (currentMode === "recurring" && text.enrollBtnRecurring)
      ? text.enrollBtnRecurring
      : (text.enrollBtn || enrollBtn.textContent);

    var run = currentRun();
    if (run) {
      selectionLabel.textContent = currentMode === "recurring"
        ? P.format(text.selectionRecurring, [dayEvery(run.day), P.timeOf(run.from), P.timeOf(run.to + 1), minutesOf(run)])
        : P.format(text.selection, [dayName(run.day), P.timeOf(run.from), P.timeOf(run.to + 1), minutesOf(run)]);
    } else {
      selectionLabel.textContent = text.noSelection;
    }
  }

  panel.addEventListener("mousedown", function (e) {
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
  var $confirm = document.getElementById("enroll-confirm");
  var $date = document.getElementById("enroll-date");
  var $from = document.getElementById("enroll-from");
  var $to = document.getElementById("enroll-to");

  function parseIsoDate(isoStr) {
    if (!isoStr) return null;
    var parts = String(isoStr).split("-");
    if (parts.length !== 3) return null;
    return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]), 12, 0, 0);
  }

  function formatIsoDate(d) {
    var y = d.getFullYear();
    var m = String(d.getMonth() + 1).padStart(2, "0");
    var day = String(d.getDate()).padStart(2, "0");
    return y + "-" + m + "-" + day;
  }

  function getMinBookingDate() {
    if (panel.dataset.minBookingDate) {
      return parseIsoDate(panel.dataset.minBookingDate);
    }
    var advance = tutor.minAdvanceDays || 1;
    var baseDate = panel.dataset.today ? parseIsoDate(panel.dataset.today) : new Date();
    baseDate.setHours(12, 0, 0, 0);
    baseDate.setDate(baseDate.getDate() + advance);
    return baseDate;
  }

  function getRecurringFirstClassDate(day) {
    var candidate = getMinBookingDate();
    while ((candidate.getDay() + 6) % 7 !== day) {
      candidate.setDate(candidate.getDate() + 1);
    }
    return formatIsoDate(candidate);
  }

  /**
   * The run the submitted fields describe, or null when they describe none.
   * The date names the column it was drawn on: every column carries the date
   * the server gave it, so no calendar arithmetic happens here.
   */
  function selectionFrom(dateValue, fromValue, toValue) {
    var from = Number(fromValue), to = Number(toValue);
    if (!Number.isInteger(from) || !Number.isInteger(to)) return null;
    if (from < 0 || to <= from || to > P.SLOTS_PER_DAY) return null;

    var col = grid.querySelector(".paw-slotgrid-day[data-date='" + dateValue + "']");
    var day;
    if (col) {
      day = Number(col.dataset.day);
    } else {
      var d = parseIsoDate(dateValue);
      if (!d) return null;
      day = (d.getDay() + 6) % 7;
    }
    return { day: day, from: from, to: to - 1 };
  }

  function showEnrollModal() {
    var total = Math.round(tutor.hourlyRate * minutesOf(sel) / 60);

    if (currentMode === "recurring") {
      var firstDate = getRecurringFirstClassDate(sel.day);
      var formattedDate = P.formatDate(firstDate);

      $summary.textContent = P.format(text.summaryRecurring, [
        tutor.name, dayEvery(sel.day), P.timeOf(sel.from), P.timeOf(sel.to + 1)
      ]);

      if ($firstClass) {
        $firstClass.textContent = P.format(text.firstClass, [
          formattedDate, P.timeOf(sel.from), P.timeOf(sel.to + 1)
        ]);
      }
      if ($price) {
        $price.textContent = P.format(text.pricePerClass, [P.money(total)]);
      }
      if ($recurringDetails) $recurringDetails.style.display = "flex";
      if ($recurringNotice) $recurringNotice.style.display = "flex";
    } else {
      var col = column(sel.day);
      var colDate = col ? col.dataset.date : "";
      var formattedDate = P.formatDate(colDate);

      $summary.textContent = P.format(text.summary, [
        tutor.name, dayName(sel.day), formattedDate, P.timeOf(sel.from), P.timeOf(sel.to + 1), P.money(total)
      ]);
      if ($recurringDetails) $recurringDetails.style.display = "none";
      if ($recurringNotice) $recurringNotice.style.display = "none";
    }
    $confirm.disabled = false;
    enrollModal.show();
  }

  enrollBtn.addEventListener("click", function () {
    if (!sel) return;

    // The run as drawn: the column's date and the block boundaries it spans.
    if (currentMode === "recurring") {
      $date.value = getRecurringFirstClassDate(sel.day);
    } else {
      $date.value = column(sel.day).dataset.date;
    }
    $from.value = sel.from;
    $to.value = sel.to + 1;
    if ($recurring) $recurring.value = (currentMode === "recurring");

    showEnrollModal();
  });

  // Back from a booking the server turned down: it drew the form again with the
  // values the student had sent, so the run they had picked is read off those
  // same fields and the modal reopens on top of the field errors.
  if ($recurring && ($recurring.value === "true" || $recurring.value === true)) {
    setBookingMode("recurring");
  }
  sel = selectionFrom($date.value, $from.value, $to.value);
  paintGrid();
  if (sel) showEnrollModal();

  panel.addEventListener("click", function (e) {
    var navBtn = e.target.closest("[data-week-nav]");
    if (!navBtn || !navBtn.href) return;
    e.preventDefault();
    var href = navBtn.href;
    fetch(href, { headers: { "X-Requested-With": "XMLHttpRequest" } })
      .then(function (res) {
        if (!res.ok) throw new Error("HTTP " + res.status);
        return res.text();
      })
      .then(function (html) {
        var parser = new DOMParser();
        var doc = parser.parseFromString(html, "text/html");
        var newPanel = doc.querySelector("[data-tutor-panel]");
        if (!newPanel) {
          window.location.href = href;
          return;
        }
        var newGrid = newPanel.querySelector(".paw-slotgrid");
        var newNav = newPanel.querySelector(".paw-calendar-week-nav");
        var oldNav = panel.querySelector(".paw-calendar-week-nav");
        if (oldNav && newNav) {
          oldNav.replaceWith(newNav);
        }
        if (newGrid && grid) {
          grid.replaceWith(newGrid);
          grid = newGrid;
          reindexCells();
          sel = null;
          dragState = null;
          paintGrid();
        }
        window.history.pushState({}, "", href);
      })
      .catch(function () {
        window.location.href = href;
      });
  });

  window.addEventListener("popstate", function () {
    window.location.reload();
  });

  // For the review modal
  document.addEventListener("DOMContentLoaded", function () {
      var modal = document.getElementById("modal-delete-review");
      if (!modal) { return; }
      modal.addEventListener("show.bs.modal", function (event) {
          var form = document.getElementById("delete-review-form");
          form.action = form.dataset.actionBase + event.relatedTarget.dataset.reviewId + "/delete";
      });
  });
})();