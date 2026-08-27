/**
 * Pantalla "Publicá tu perfil de tutor" (/nuevo-tutor). Portado del modal de
 * alta del viejo reserva.js, a pantalla completa. Al publicar guarda el perfil
 * en sessionStorage (Parla store) y redirige a /{id}.
 */
(function () {
  "use strict";

  var P = window.Parla;
  var CTX = document.body.dataset.ctx || "";

  var editAvailability = new Set();
  var $startHour = document.getElementById("nt-start-hour");
  var $endHour = document.getElementById("nt-end-hour");
  var grid = document.querySelector('.paw-slotgrid[data-grid-id="edit-new"]');

  // ---- foto (data-URL en memoria) ---------------------------------
  var photoDataUrl = null;
  var $photoInput = document.getElementById("nt-photo-input");
  var $photoImg = document.getElementById("nt-photo-preview-img");
  var $photoPlaceholder = document.querySelector("#nt-photo-preview .paw-photo-placeholder");
  var MAX_PHOTO_BYTES = 5 * 1024 * 1024;

  document.querySelector(".paw-photo-upload-actions .paw-btn").addEventListener("click", function () {
    $photoInput.click();
  });
  $photoInput.addEventListener("change", function () {
    var file = $photoInput.files[0];
    if (!file) return;
    if (file.size > MAX_PHOTO_BYTES) {
      showFormError("La imagen pesa más de 5 MB, elegí una más liviana.");
      $photoInput.value = "";
      return;
    }
    var reader = new FileReader();
    reader.onload = function () {
      photoDataUrl = reader.result;
      $photoImg.src = photoDataUrl;
      $photoImg.hidden = false;
      $photoPlaceholder.hidden = true;
    };
    reader.readAsDataURL(file);
  });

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
  $startHour.value = 8; $endHour.value = 22;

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

  var LEVELS = P.LEVEL_ORDER; // ["A1".."C2"], de menor a mayor

  // name -> { anchor: nivel|null, focus: nivel|null }. El rango que da el tutor
  // es contiguo entre anchor y focus (sin baches). Mas adelante la base guarda
  // minimo/maximo; el array `levels` que se persiste ya es ese rango ordenado.
  var selectedLangs = {};

  function levelsInRange(sel) {
    if (!sel || sel.anchor == null) return [];
    if (sel.focus == null) return [sel.anchor];
    var a = LEVELS.indexOf(sel.anchor), b = LEVELS.indexOf(sel.focus);
    return LEVELS.slice(Math.min(a, b), Math.max(a, b) + 1);
  }

  function paintLevelRow(name, hoverLevel) {
    var sel = selectedLangs[name] || { anchor: null, focus: null };
    var inRange = levelsInRange(sel);
    var preview = [];
    if (hoverLevel && sel.anchor != null && sel.focus == null && hoverLevel !== sel.anchor) {
      preview = levelsInRange({ anchor: sel.anchor, focus: hoverLevel });
    }
    document.querySelectorAll('.paw-level-toggle[data-lang="' + name + '"]').forEach(function (b) {
      var lvl = b.dataset.level;
      var isEnd = lvl === sel.anchor || lvl === sel.focus;
      var on = inRange.indexOf(lvl) !== -1;
      b.classList.toggle("paw-level-toggle-active", on && isEnd);
      b.classList.toggle("paw-level-toggle-mid", on && !isEnd);
      b.classList.toggle("paw-level-toggle-preview", !on && preview.indexOf(lvl) !== -1);
      b.setAttribute("aria-pressed", String(on));
    });
  }

  function clearLevelRow(name) {
    document.querySelectorAll('.paw-level-toggle[data-lang="' + name + '"]').forEach(function (b) {
      b.classList.remove("paw-level-toggle-active", "paw-level-toggle-mid", "paw-level-toggle-preview");
      b.setAttribute("aria-pressed", "false");
    });
  }

  document.querySelectorAll(".paw-lang-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      var name = btn.dataset.lang;
      var row = document.querySelector('.paw-lang-row[data-lang-row="' + name + '"]');
      var active = btn.classList.toggle("paw-lang-toggle-active");
      btn.setAttribute("aria-pressed", String(active));
      row.hidden = !active;
      if (active) {
        selectedLangs[name] = selectedLangs[name] || { anchor: null, focus: null };
        paintLevelRow(name);
      } else {
        delete selectedLangs[name];
        clearLevelRow(name);
      }
    });
  });

  // Rango por dos extremos: 1er click fija un extremo, 2do click el otro y se
  // rellena el medio (en cualquier orden). Con el rango ya armado, un click
  // vuelve a empezar. Click sobre el unico nivel elegido lo destilda.
  document.querySelectorAll(".paw-level-toggle").forEach(function (btn) {
    btn.setAttribute("aria-pressed", "false");
    btn.addEventListener("click", function () {
      var name = btn.dataset.lang, level = btn.dataset.level;
      var sel = selectedLangs[name] || (selectedLangs[name] = { anchor: null, focus: null });
      if (sel.anchor == null) {
        sel.anchor = level;
      } else if (sel.focus == null) {
        if (level === sel.anchor) sel.anchor = null;
        else sel.focus = level;
      } else {
        sel.anchor = level; sel.focus = null;
      }
      paintLevelRow(name, level);
    });
    btn.addEventListener("mouseenter", function () { paintLevelRow(btn.dataset.lang, btn.dataset.level); });
    btn.addEventListener("mouseleave", function () { paintLevelRow(btn.dataset.lang); });
  });

  // ---- modalidad ---------------------------------------------
  var $modeVirtual = document.getElementById("nt-mode-virtual");
  var $modePresencial = document.getElementById("nt-mode-presencial");
  var $addressField = document.getElementById("nt-address-field");
  function setModality(modality) {
    $modeVirtual.classList.toggle("paw-mode-toggle-active", modality === "Virtual");
    $modeVirtual.setAttribute("aria-pressed", String(modality === "Virtual"));
    $modePresencial.classList.toggle("paw-mode-toggle-active", modality === "Presencial");
    $modePresencial.setAttribute("aria-pressed", String(modality === "Presencial"));
    $addressField.hidden = modality !== "Presencial";
  }
  $modeVirtual.addEventListener("click", function () { setModality("Virtual"); });
  $modePresencial.addEventListener("click", function () { setModality("Presencial"); });
  setModality("Virtual");

  // ---- publicar --------------------------------------------
  function showFormError(msg) {
    var box = document.getElementById("nt-error");
    box.textContent = msg;
    box.hidden = false;
  }

  document.getElementById("new-tutor-form").addEventListener("submit", function (e) { e.preventDefault(); });

  document.getElementById("nt-save").addEventListener("click", function () {
    var name = document.getElementById("nt-name").value.trim();
    var email = document.getElementById("nt-email").value.trim();
    var price = Number(document.getElementById("nt-price").value) || 0;
    var address = document.getElementById("nt-address").value.trim();
    var description = document.getElementById("nt-description").value.trim();
    var modality = $modePresencial.classList.contains("paw-mode-toggle-active") ? "Presencial" : "Virtual";
    var startH = Number($startHour.value), endH = Number($endHour.value);

    document.getElementById("nt-error").hidden = true;
    if (!name) return showFormError("Falta el nombre.");
    if (!P.validMail(email)) return showFormError("El email no es válido.");
    var langNames = Object.keys(selectedLangs);
    if (!langNames.length) return showFormError("Elegí al menos un idioma.");
    var languages = [];
    for (var i = 0; i < langNames.length; i++) {
      var levels = levelsInRange(selectedLangs[langNames[i]]);
      if (!levels.length) return showFormError("Elegí el rango de niveles para " + langNames[i] + ".");
      languages.push({ name: langNames[i], levels: levels });
    }
    if (modality === "Presencial" && !address) return showFormError("Indicá la dirección donde das clase.");
    if (!editAvailability.size) return showFormError("Marcá al menos un horario disponible en el calendario.");

    var id = Date.now();
    P.addSessionTutor({
      id: id, name: name, email: email, languages: languages, modality: modality, address: address,
      price: price, startH: startH, endH: endH,
      description: description || "Perfil recién publicado.",
      availability: Array.from(editAvailability), booked: [],
      photo: photoDataUrl || ""
    });
    window.location.href = CTX + "/" + id;
  });

  paintEditGrid();
})();
