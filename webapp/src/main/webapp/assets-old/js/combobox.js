/**
 * Shared typeable dropdown.
 *
 * The markup comes from the comboBoxField tag: a native <select> that stays the
 * source of truth for the value, a text input, and a panel this script fills
 * in. Typing filters the option list; the value that ends up on the <select>
 * (and therefore gets submitted) is always one of its <option>s or empty --
 * free text that matches nothing is never submitted. Without this script the
 * native <select> is shown and works on its own.
 */
(function () {
  "use strict";

  // "Villa Ortuzar" (folded) matches "Villa Ortúzar": accent- and case-insensitive.
  function fold(text) {
    return text.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase().trim();
  }

  function enhance(container) {
    var native = container.querySelector("select");
    var input = container.querySelector(".paw-combo-input");
    var panel = container.querySelector(".paw-combo-panel");
    var comboId = container.dataset.combo;

    // One row per option that has something to show (the empty-text/empty-value
    // "blank" option of a form is skipped; a labelled "Todos" is kept).
    var rows = Array.prototype.slice.call(native.options)
      .filter(function (opt) { return opt.value !== "" || opt.text.trim() !== ""; })
      .map(function (opt, i) {
        var row = document.createElement("div");
        row.className = "paw-select-option";
        row.setAttribute("role", "option");
        row.id = comboId + "-opt-" + i;
        row.dataset.value = opt.value;
        row.textContent = opt.text;
        row.addEventListener("mousedown", function (e) {
          e.preventDefault(); // keep focus on the input
          choose(row);
        });
        panel.appendChild(row);
        return row;
      });

    var activeRow = null;

    // Shown when what was typed matches nothing (if the caller gave a message).
    var emptyRow = null;
    if (container.dataset.noResults) {
      emptyRow = document.createElement("div");
      emptyRow.className = "paw-combo-empty";
      emptyRow.textContent = container.dataset.noResults;
      emptyRow.hidden = true;
      panel.appendChild(emptyRow);
    }

    function labelForValue(value) {
      for (var i = 0; i < rows.length; i++) {
        if (rows[i].dataset.value === value) return rows[i].textContent;
      }
      return "";
    }

    function open() {
      if (panel.hidden === false) return;
      container.dataset.open = "true";
      panel.hidden = false;
      input.setAttribute("aria-expanded", "true");
    }
    function close() {
      delete container.dataset.open;
      panel.hidden = true;
      input.setAttribute("aria-expanded", "false");
      setActive(null);
    }

    function setActive(row) {
      if (activeRow) activeRow.removeAttribute("data-active");
      activeRow = row && row.hidden ? null : row;
      if (activeRow) {
        activeRow.setAttribute("data-active", "true");
        input.setAttribute("aria-activedescendant", activeRow.id);
        activeRow.scrollIntoView({ block: "nearest" });
      } else {
        input.removeAttribute("aria-activedescendant");
      }
    }

    function filter(term) {
      var folded = fold(term);
      var anyVisible = false;
      rows.forEach(function (row) {
        row.hidden = folded !== "" && fold(row.textContent).indexOf(folded) === -1;
        row.setAttribute("aria-selected", String(row.dataset.value === native.value));
        anyVisible = anyVisible || !row.hidden;
      });
      if (emptyRow) emptyRow.hidden = anyVisible;
    }

    function visibleRows() {
      return rows.filter(function (row) { return !row.hidden; });
    }

    function choose(row) {
      native.value = row.dataset.value;
      input.value = row.textContent;
      native.dispatchEvent(new Event("change", { bubbles: true }));
      close();
    }

    // Whatever is in the box on the way out has to resolve to the selected
    // option (or empty): a typed string that was never picked does not stick.
    function reconcile() {
      var typed = fold(input.value);
      if (typed === "") {
        if (native.value !== "") {
          native.value = "";
          native.dispatchEvent(new Event("change", { bubbles: true }));
        }
        input.value = "";
        return;
      }
      var exact = rows.filter(function (row) { return fold(row.textContent) === typed; })[0];
      if (exact) {
        if (native.value !== exact.dataset.value) {
          native.value = exact.dataset.value;
          native.dispatchEvent(new Event("change", { bubbles: true }));
        }
        input.value = exact.textContent;
      } else {
        input.value = labelForValue(native.value);
      }
    }

    input.addEventListener("input", function () {
      filter(input.value);
      open();
      setActive(visibleRows()[0] || null);
    });
    input.addEventListener("focus", function () {
      filter("");
      open();
      setActive(rows.filter(function (r) { return r.dataset.value === native.value; })[0] || null);
    });
    input.addEventListener("blur", function () {
      // let a row's mousedown run first
      window.setTimeout(function () {
        if (!container.contains(document.activeElement)) { reconcile(); close(); }
      }, 0);
    });
    input.addEventListener("keydown", function (e) {
      var vis = visibleRows();
      if (e.key === "ArrowDown") {
        e.preventDefault();
        open();
        setActive(vis[Math.min(vis.indexOf(activeRow) + 1, vis.length - 1)] || vis[0] || null);
      } else if (e.key === "ArrowUp") {
        e.preventDefault();
        var idx = vis.indexOf(activeRow);
        setActive(vis[idx <= 0 ? 0 : idx - 1] || null);
      } else if (e.key === "Enter") {
        if (!panel.hidden) {
          e.preventDefault();
          if (activeRow) choose(activeRow);
        }
      } else if (e.key === "Escape") {
        if (!panel.hidden) { e.stopPropagation(); reconcile(); close(); }
      }
    });

    container.querySelector(".paw-combo-caret").addEventListener("mousedown", function (e) {
      e.preventDefault();
      if (panel.hidden) { input.focus(); } else { close(); }
    });

    document.addEventListener("click", function (e) {
      if (!container.contains(e.target) && !panel.hidden) { reconcile(); close(); }
    });

    // Reveal our widget, hide the native control it mirrors.
    native.hidden = true;
    input.hidden = false;
    input.value = labelForValue(native.value);
    filter("");
  }

  document.querySelectorAll(".paw-combo").forEach(enhance);
})();
