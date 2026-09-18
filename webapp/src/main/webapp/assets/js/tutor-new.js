/**
 * Pantalla "Publicá tu perfil de tutor" (/nuevo-tutor).
 *
 * Es un form MVC normal: el alta la resuelve el POST a /nuevo-tutor y la
 * validación es la del server. Lo único que hace este script es manejar los
 * controles que no son inputs (toggles de idioma/nivel/modalidad y la grilla
 * de horarios) y volcarlos a inputs hidden justo antes de enviar. Si el alta
 * falla, el server vuelve a pintar esos hidden y acá se rehidrata el estado.
 */
(function () {
  "use strict";

  var P = window.Parla;

  var $form = document.getElementById("new-tutor-form");
  var $dynamic = document.getElementById("nt-dynamic-fields");
  var $startHour = document.getElementById("nt-start-hour");
  var $endHour = document.getElementById("nt-end-hour");
  var grid = document.querySelector('.paw-slotgrid[data-grid-id="edit-new"]');

  var LEVELS = P.LEVEL_ORDER; // ["A1".."C2"], de menor a mayor
  var DEFAULT_START_HOUR = 8;
  var DEFAULT_END_HOUR = 22;

  var editAvailability = new Set();

  // codigo de idioma -> { anchor: nivel|null, focus: nivel|null }. El rango que
  // da el tutor es contiguo entre anchor y focus; lo que se envia son sus dos
  // extremos (minLevel/maxLevel).
  var selectedLangs = {};

  // Modalidades tildadas (VIRTUAL, PRESENCIAL o las dos).
  var selectedModalities = new Set();

  // ---- foto (preview en memoria) ----------------------------------
  // $photoInput only exists on tutor-edit.jsp (photo upload was removed from
  // tutor-new.jsp: the photo is set during registration instead).
  var $photoInput = document.getElementById("nt-photo-input");
  if ($photoInput) {
    var $photoImg = document.getElementById("nt-photo-preview-img");
    var $photoPlaceholder = document.querySelector("#nt-photo-preview .paw-photo-placeholder");
    var maxPhotoBytes = Number($photoInput.dataset.maxBytes) || 0;

    document.querySelector(".paw-photo-upload-actions .paw-btn").addEventListener("click", function () {
      $photoInput.click();
    });
    $photoInput.addEventListener("change", function () {
      var file = $photoInput.files[0];
      if (!file) return;
      // Aviso temprano; el tamaño y el formato los valida igual el server.
      if (maxPhotoBytes && file.size > maxPhotoBytes) {
        window.alert($photoInput.dataset.oversizeMessage);
        $photoInput.value = "";
        return;
      }
      var reader = new FileReader();
      reader.onload = function () {
        $photoImg.src = reader.result;
        $photoImg.hidden = false;
        if ($photoPlaceholder) { $photoPlaceholder.hidden = true; }
      };
      reader.readAsDataURL(file);
    });
  }


  // ---- rango horario ---------------------------------------------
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
  $startHour.addEventListener("change", function () {
    if (Number($startHour.value) >= Number($endHour.value)) $endHour.value = Number($startHour.value) + 1;
    applyHourRangeVisibility();
  });
  $endHour.addEventListener("change", function () {
    if (Number($endHour.value) <= Number($startHour.value)) $startHour.value = Number($endHour.value) - 1;
    applyHourRangeVisibility();
  });

  // ---- grilla editable (drag-select) ----------------------------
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
    document.getElementById("nt-avail-count").textContent = (count / 2) + " h marcadas";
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

  // ---- idiomas y niveles ---------------------------------------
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

  // Rango por dos extremos: 1er click fija un extremo, 2do click el otro y se
  // rellena el medio (en cualquier orden). Con el rango ya armado, un click
  // vuelve a empezar. Click sobre el unico nivel elegido lo destilda.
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

  // ---- modalidad: toggle no exclusivo, se puede tildar una o las dos -----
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

  // ---- estado <-> inputs hidden -------------------------------
  function hiddenInput(name, value) {
    var input = document.createElement("input");
    input.type = "hidden";
    input.name = name;
    input.value = value;
    return input;
  }

  /** Vuelve a armar el estado desde lo que el server repintó tras un error. */
  function rehydrate() {
    $dynamic.querySelectorAll('input[name="modalities"]').forEach(function (input) {
      if (input.value) selectedModalities.add(input.value);
    });

    $dynamic.querySelectorAll('input[name="availability"]').forEach(function (input) {
      if (input.value) editAvailability.add(input.value);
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

  $form.addEventListener("submit", function () {
    $dynamic.innerHTML = "";

    Array.from(selectedModalities).forEach(function (modality) {
      $dynamic.appendChild(hiddenInput("modalities", modality));
    });

    Array.from(editAvailability).forEach(function (key) {
      $dynamic.appendChild(hiddenInput("availability", key));
    });

    // Un idioma tildado sin niveles se manda igual, vacío: así el server
    // responde "elegí el rango" en vez de descartarlo en silencio.
    var index = 0;
    Object.keys(selectedLangs).forEach(function (code) {
      var levels = levelsInRange(selectedLangs[code]);
      $dynamic.appendChild(hiddenInput("languages[" + index + "].language", code));
      $dynamic.appendChild(hiddenInput("languages[" + index + "].minLevel", levels[0] || ""));
      $dynamic.appendChild(hiddenInput("languages[" + index + "].maxLevel", levels[levels.length - 1] || ""));
      index++;
    });
  });

  rehydrate();
  paintEditGrid();
})();
