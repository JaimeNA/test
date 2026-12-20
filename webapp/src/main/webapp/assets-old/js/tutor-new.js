/**
 * "Publish your tutor profile" screen (/new-tutor).
 *
 * A regular MVC form: the POST to /new-tutor does the creation and the
 * validation is the server's. All this script does is drive the controls that
 * are not inputs (language/level/modality toggles and the availability grid)
 * and dump them into hidden inputs right before submitting. If the submission
 * fails, the server repaints those hidden inputs and the state is rehydrated here.
 */
(function () {
  "use strict";

  var P = window.Parla;

  var $form = document.getElementById("new-tutor-form");
  var $dynamic = document.getElementById("nt-dynamic-fields");
  var $startHour = document.getElementById("nt-start-hour");
  var $endHour = document.getElementById("nt-end-hour");
  var $minAdvance = document.getElementById("nt-min-advance");
  var $maxAdvance = document.getElementById("nt-max-advance");
  var $minAdvanceError = document.getElementById("nt-min-advance-error");
  var $maxAdvanceError = document.getElementById("nt-max-advance-error");
  var grid = document.querySelector('.paw-slotgrid[data-grid-id="edit-new"]');

  var LEVELS = P.LEVEL_ORDER; // ["A1".."C2"], lowest to highest
  var DEFAULT_START_HOUR = 8;
  var DEFAULT_END_HOUR = 22;

  var editAvailability = new Set();

  // language code -> { anchor: level|null, focus: level|null }. The range the
  // tutor offers is contiguous between anchor and focus; only its two ends
  // (minLevel/maxLevel) are sent.
  var selectedLangs = {};

  // Checked modalities (VIRTUAL, PRESENCIAL or both).
  var selectedModalities = new Set();

  // Languages whose saved certificate the tutor marked with the X. Nothing is
  // deleted until the form is sent, same as deselecting a language.
  var removedCertificates = new Set();

  // ---- hour range -----------------------------------------------
  function fillHourOptions(select, values, labelFor) {
    select.innerHTML = "";
    values.forEach(function (v) {
      var opt = document.createElement("option");
      opt.value = v;
      opt.textContent = labelFor(v);
      select.appendChild(opt);
    });
  }
  fillHourOptions($startHour, P.range(0, 23), P.hourLabel);
  fillHourOptions($endHour, P.range(1, 24), function (h) { return P.hourLabel(h === 24 ? 0 : h); });
  $startHour.value = DEFAULT_START_HOUR;
  $endHour.value = DEFAULT_END_HOUR;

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
  function applyHourRangeVisibility() {
    hideRowsOutsideRange(grid, Number($startHour.value), Number($endHour.value));
  }
  function pruneAvailabilityOutsideRange(startH, endH) {
    Array.from(editAvailability).forEach(function (key) {
      var slot = Number(key.split("-")[1]);
      var hour = Math.floor(slot / 2);
      if (hour < startH || hour >= endH) editAvailability.delete(key);
    });
  }
  $startHour.addEventListener("change", function () {
    if (Number($startHour.value) >= Number($endHour.value)) $endHour.value = Number($startHour.value) + 1;
    pruneAvailabilityOutsideRange(Number($startHour.value), Number($endHour.value));
    paintEditGrid();
  });
  $endHour.addEventListener("change", function () {
    if (Number($endHour.value) <= Number($startHour.value)) $startHour.value = Number($endHour.value) - 1;
    pruneAvailabilityOutsideRange(Number($startHour.value), Number($endHour.value));
    paintEditGrid();
  });

  // ---- editable grid (drag-select) ------------------------------
  var dragState = null; // { day, from, to, adding }

  function paintEditGrid() {
    var count = 0;
    grid.querySelectorAll(".paw-slotgrid-cell").forEach(function (cell) {
      var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot), key = P.slotKey(day, slot);
      var inDrag = dragState && dragState.day === day &&
        slot >= Math.min(dragState.from, dragState.to) && slot <= Math.max(dragState.from, dragState.to);
      var on = editAvailability.has(key);
      if (on) count++;
      var state = inDrag ? (dragState.adding ? "drag" : "off") : (on ? "on" : "off");
      cell.className = "paw-slotgrid-cell paw-slotgrid-cell-" + state;
    });
    applyHourRangeVisibility();
    var $availCount = document.getElementById("nt-avail-count");
    $availCount.textContent = P.format($availCount.dataset.template, [count / 2]);
  }

  grid.addEventListener("mousedown", function (e) {
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell) return;
    e.preventDefault();
    var day = Number(cell.dataset.day), slot = Number(cell.dataset.slot);
    dragState = { day: day, from: slot, to: slot, adding: !editAvailability.has(P.slotKey(day, slot)) };
    paintEditGrid();
  });
  document.addEventListener("mouseover", function (e) {
    if (!dragState) return;
    var cell = e.target.closest(".paw-slotgrid-cell");
    if (!cell || !grid.contains(cell)) return;
    var day = Number(cell.dataset.day);
    if (day !== dragState.day) return;
    dragState.to = Number(cell.dataset.slot);
    paintEditGrid();
  });
  document.addEventListener("mouseup", function () {
    if (!dragState) return;
    P.range(dragState.from, dragState.to).forEach(function (slot) {
      var key = P.slotKey(dragState.day, slot);
      if (dragState.adding) editAvailability.add(key); else editAvailability.delete(key);
    });
    dragState = null;
    paintEditGrid();
  });

  // ---- languages and levels -------------------------------------
  document.querySelectorAll(".paw-lang-toggle[data-flag]").forEach(function (btn) {
    btn.querySelector(".paw-lang-flag").style.backgroundImage = "url('https://flagcdn.com/w40/" + btn.dataset.flag + ".png')";
  });

  function levelsInRange(sel) {
    if (!sel || sel.anchor == null) return [];
    if (sel.focus == null) return [sel.anchor];
    var a = LEVELS.indexOf(sel.anchor), b = LEVELS.indexOf(sel.focus);
    return LEVELS.slice(Math.min(a, b), Math.max(a, b) + 1);
  }

  function paintLevelRow(code, hoverLevel) {
    var sel = selectedLangs[code] || { anchor: null, focus: null };
    var inRange = levelsInRange(sel);
    var preview = [];
    if (hoverLevel && sel.anchor != null && sel.focus == null && hoverLevel !== sel.anchor) {
      preview = levelsInRange({ anchor: sel.anchor, focus: hoverLevel });
    }
    document.querySelectorAll('.paw-level-toggle[data-lang="' + code + '"]').forEach(function (b) {
      var lvl = b.dataset.level;
      var isEnd = lvl === sel.anchor || lvl === sel.focus;
      var on = inRange.indexOf(lvl) !== -1;
      b.classList.toggle("paw-level-toggle-active", on && isEnd);
      b.classList.toggle("paw-level-toggle-mid", on && !isEnd);
      b.classList.toggle("paw-level-toggle-preview", !on && preview.indexOf(lvl) !== -1);
      b.setAttribute("aria-pressed", String(on));
    });
  }

  function clearLevelRow(code) {
    document.querySelectorAll('.paw-level-toggle[data-lang="' + code + '"]').forEach(function (b) {
      b.classList.remove("paw-level-toggle-active", "paw-level-toggle-mid", "paw-level-toggle-preview");
      b.setAttribute("aria-pressed", "false");
    });
  }

  function setLanguageActive(code, active) {
    var btn = document.querySelector('.paw-lang-toggle[data-lang="' + code + '"]');
    var row = document.querySelector('.paw-lang-row[data-lang-row="' + code + '"]');
    if (!btn || !row) return;
    btn.classList.toggle("paw-lang-toggle-active", active);
    btn.setAttribute("aria-pressed", String(active));
    row.hidden = !active;
    if (active) {
      selectedLangs[code] = selectedLangs[code] || { anchor: null, focus: null };
      paintLevelRow(code);
    } else {
      delete selectedLangs[code];
      clearLevelRow(code);
    }
  }

  document.querySelectorAll(".paw-lang-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      setLanguageActive(btn.dataset.lang, !btn.classList.contains("paw-lang-toggle-active"));
    });
  });

  // Range by two ends: the 1st click sets one end, the 2nd the other and the
  // middle fills in (in either order). With a range already built, a click
  // starts over. Clicking the only chosen level unchecks it.
  document.querySelectorAll(".paw-level-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      var code = btn.dataset.lang, level = btn.dataset.level;
      var sel = selectedLangs[code] || (selectedLangs[code] = { anchor: null, focus: null });
      if (sel.anchor == null) {
        sel.anchor = level;
      } else if (sel.focus == null) {
        if (level === sel.anchor) sel.anchor = null;
        else sel.focus = level;
      } else {
        sel.anchor = level; sel.focus = null;
      }
      paintLevelRow(code, level);
    });
    btn.addEventListener("mouseenter", function () { paintLevelRow(btn.dataset.lang, btn.dataset.level); });
    btn.addEventListener("mouseleave", function () { paintLevelRow(btn.dataset.lang); });
  });

  // ---- certificates: the X marks a saved one for removal ---------
  function paintCertificate(code) {
    var box = document.querySelector('.paw-cert[data-cert-lang="' + code + '"]');
    if (!box) return;
    var current = box.querySelector("[data-cert-current]");
    var pending = box.querySelector("[data-cert-pending]");
    if (!current || !pending) return;
    var removed = removedCertificates.has(code);
    current.hidden = removed;
    pending.hidden = !removed;
  }
  document.querySelectorAll("[data-cert-remove]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      removedCertificates.add(btn.dataset.certRemove);
      paintCertificate(btn.dataset.certRemove);
    });
  });
  document.querySelectorAll("[data-cert-undo]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      removedCertificates.delete(btn.dataset.certUndo);
      paintCertificate(btn.dataset.certUndo);
    });
  });

  // ---- modality: non-exclusive toggle, one or both can be checked --------
  var $modeVirtual = document.getElementById("nt-mode-virtual");
  var $modePresencial = document.getElementById("nt-mode-presencial");
  var $neighborhoodField = document.getElementById("nt-neighborhood-field");
  var modeButtons = { VIRTUAL: $modeVirtual, PRESENCIAL: $modePresencial };

  function paintModalities() {
    Object.keys(modeButtons).forEach(function (modality) {
      var on = selectedModalities.has(modality);
      modeButtons[modality].classList.toggle("paw-mode-toggle-active", on);
      modeButtons[modality].setAttribute("aria-pressed", String(on));
    });
    if ($neighborhoodField) $neighborhoodField.hidden = !selectedModalities.has("PRESENCIAL");
  }
  function toggleModality(modality) {
    if (selectedModalities.has(modality)) selectedModalities.delete(modality);
    else selectedModalities.add(modality);
    paintModalities();
  }
  $modeVirtual.addEventListener("click", function () { toggleModality("VIRTUAL"); });
  $modePresencial.addEventListener("click", function () { toggleModality("PRESENCIAL"); });

  // ---- state <-> hidden inputs ---------------------------------
  function hiddenInput(name, value) {
    var input = document.createElement("input");
    input.type = "hidden";
    input.name = name;
    input.value = value;
    return input;
  }

  /** Rebuilds the state from what the server repainted after an error. */
  function rehydrate() {
    $dynamic.querySelectorAll('input[name="modalities"]').forEach(function (input) {
      if (input.value) selectedModalities.add(input.value);
    });

    $dynamic.querySelectorAll('input[name="removedCertificates"]').forEach(function (input) {
      if (!input.value) return;
      removedCertificates.add(input.value);
      paintCertificate(input.value);
    });

    $dynamic.querySelectorAll('input[name^="availability["]').forEach(function (input) {
      var parts = input.name.match(/^availability\[(\d+)\]\[(\d+)\]$/);
      if (parts) editAvailability.add(parts[1] + "-" + parts[2]);
  });

    var byIndex = {};
    $dynamic.querySelectorAll('input[name^="languages["]').forEach(function (input) {
      var parts = input.name.match(/^languages\[(\d+)\]\.(\w+)$/);
      if (!parts) return;
      byIndex[parts[1]] = byIndex[parts[1]] || {};
      byIndex[parts[1]][parts[2]] = input.value;
    });
    Object.keys(byIndex).forEach(function (index) {
      var entry = byIndex[index];
      if (!entry.language) return;
      setLanguageActive(entry.language, true);
      var sel = selectedLangs[entry.language];
      sel.anchor = entry.minLevel || null;
      sel.focus = entry.maxLevel && entry.maxLevel !== entry.minLevel ? entry.maxLevel : null;
      paintLevelRow(entry.language);
    });

    if (editAvailability.size) {
      var slots = Array.from(editAvailability).map(function (key) { return Number(key.split("-")[1]); });
      $startHour.value = Math.floor(Math.min.apply(null, slots) / 2);
      $endHour.value = Math.min(24, Math.floor(Math.max.apply(null, slots) / 2) + 1);
    }

    paintModalities();
  }

  function setFieldError(input, errorSpan, message) {
    if (!input) return;
    if (message) {
      input.classList.add("paw-input-error");
      if (errorSpan) {
        errorSpan.textContent = message;
        errorSpan.style.display = "block";
      }
    } else {
      input.classList.remove("paw-input-error");
      if (errorSpan) {
        errorSpan.textContent = "";
        errorSpan.style.display = "none";
      }
      var parent = input.closest(".paw-field");
      if (parent) {
        parent.querySelectorAll(".paw-field-error").forEach(function (span) {
          if (span !== errorSpan) {
            span.style.display = "none";
          }
        });
      }
    }
  }

  function validateAdvanceDays(isSubmitOrBlur) {
    if (!$minAdvance || !$maxAdvance) return true;

    var minValStr = $minAdvance.value.trim();
    var maxValStr = $maxAdvance.value.trim();
    var hasError = false;

    var orderMsg = ($minAdvance && $minAdvance.dataset.errOrder)
        || ($maxAdvance && $maxAdvance.dataset.errOrder)
        || "La anticipación mínima no puede ser mayor a la anticipación máxima.";

    setFieldError($minAdvance, $minAdvanceError, null);
    setFieldError($maxAdvance, $maxAdvanceError, null);

    var minVal = Number(minValStr);
    var maxVal = Number(maxValStr);
    var minHasFormatError = false;
    var maxHasFormatError = false;

    if (!minValStr) {
      if (isSubmitOrBlur || ($minAdvance && $minAdvance.classList.contains("paw-input-error"))) {
        setFieldError($minAdvance, $minAdvanceError, $minAdvance.dataset.errRequired);
        hasError = true;
      }
      minHasFormatError = true;
    } else if (isNaN(minVal) || minVal < 1 || minVal > 30 || !Number.isInteger(minVal)) {
      setFieldError($minAdvance, $minAdvanceError, $minAdvance.dataset.errRange);
      hasError = true;
      minHasFormatError = true;
    }

    if (!maxValStr) {
      if (isSubmitOrBlur || ($maxAdvance && $maxAdvance.classList.contains("paw-input-error"))) {
        setFieldError($maxAdvance, $maxAdvanceError, $maxAdvance.dataset.errRequired);
        hasError = true;
      }
      maxHasFormatError = true;
    } else if (isNaN(maxVal) || maxVal < 1 || maxVal > 365 || !Number.isInteger(maxVal)) {
      setFieldError($maxAdvance, $maxAdvanceError, $maxAdvance.dataset.errRange);
      hasError = true;
      maxHasFormatError = true;
    }

    if (!minHasFormatError && !maxHasFormatError) {
      if (minVal > maxVal) {
        setFieldError($minAdvance, $minAdvanceError, orderMsg);
        setFieldError($maxAdvance, $maxAdvanceError, orderMsg);
        hasError = true;
      }
    }

    return !hasError;
  }

  if ($minAdvance) {
    $minAdvance.addEventListener("input", function () { validateAdvanceDays(false); });
    $minAdvance.addEventListener("change", function () { validateAdvanceDays(true); });
    $minAdvance.addEventListener("blur", function () { validateAdvanceDays(true); });
  }
  if ($maxAdvance) {
    $maxAdvance.addEventListener("input", function () { validateAdvanceDays(false); });
    $maxAdvance.addEventListener("change", function () { validateAdvanceDays(true); });
    $maxAdvance.addEventListener("blur", function () { validateAdvanceDays(true); });
  }

  if ($form) {
    $form.addEventListener("submit", function (e) {
      if (!validateAdvanceDays(true)) {
        e.preventDefault();
        return;
      }

      $dynamic.innerHTML = "";

      Array.from(selectedModalities).forEach(function (modality) {
        $dynamic.appendChild(hiddenInput("modalities", modality));
      });

      Array.from(removedCertificates).forEach(function (code) {
        $dynamic.appendChild(hiddenInput("removedCertificates", code));
      });

      Array.from(editAvailability).forEach(function (key) {
        var parts = key.split("-");
        $dynamic.appendChild(hiddenInput("availability[" + parts[0] + "][" + parts[1] + "]", "true"));
      });

      // A checked language with no levels is sent anyway, empty: that way the
      // server answers "pick the range" instead of silently dropping it.
      var index = 0;
      Object.keys(selectedLangs).forEach(function (code) {
        var levels = levelsInRange(selectedLangs[code]);
        $dynamic.appendChild(hiddenInput("languages[" + index + "].language", code));
        $dynamic.appendChild(hiddenInput("languages[" + index + "].minLevel", levels[0] || ""));
        $dynamic.appendChild(hiddenInput("languages[" + index + "].maxLevel", levels[levels.length - 1] || ""));
        index++;
      });
    });
  }

  rehydrate();
  paintEditGrid();
})();
