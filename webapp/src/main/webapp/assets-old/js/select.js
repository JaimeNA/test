/**
 * Shared custom dropdown.
 *
 * The markup comes from the selectField tag: a hidden native <select> that
 * stays the source of truth for the value, plus a button and a panel that this
 * script fills in. Every screen uses it so the option list is always the
 * project's own menu (rounded, green accent, flags) and never the system
 * widget, which looks nothing like the rest of the form.
 */
(function () {
  "use strict";

  function optionInner(text, flag) {
    var label = document.createElement("span");
    label.className = flag ? "paw-lang-name" : "";
    label.textContent = text;
    if (!flag) return label.outerHTML;

    return '<span class="paw-lang-flag" style="background-image:url(\'https://flagcdn.com/w40/' +
      encodeURIComponent(flag) + '.png\')"></span>' + label.outerHTML;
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
      row.innerHTML = optionInner(opt.text, opt.dataset.flag);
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
      valueEl.innerHTML = optionInner(current.text, current.dataset.flag);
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
    native.addEventListener("change", sync);
    sync();
  }

  document.querySelectorAll(".paw-select").forEach(enhanceSelect);
})();
