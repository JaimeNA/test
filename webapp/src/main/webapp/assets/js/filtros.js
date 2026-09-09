/**
 * Tutor listing screen (/): presentation tweaks on top of the filter form.
 *
 * The search itself is resolved by the server (GET form -> SQL); this script
 * only resubmits the form when a filter changes and collapses the panel. The
 * dropdowns are enhanced by select.js. Without JS the screen still works
 * through the "Buscar" button.
 */
(function () {
  "use strict";

  var $form = document.getElementById("filters-panel");

  // -------------------------------------------------------------------
  // Filters: changing one resubmits the form, so the URL always reflects
  // what is on screen.
  // -------------------------------------------------------------------
  var $price = document.getElementById("filter-price");
  var $priceLabel = document.getElementById("filter-price-label");
  var $priceValue = document.getElementById("filter-price-label-value");
  var $priceInput = document.getElementById("filter-price-input");
  var $priceCeiling = document.getElementById("filter-price-ceiling");

  // The wording comes from the bundles through the label itself, and the amount
  // through the shared formatter, which reads the locale off the page: a fixed
  // one here would print the ceiling in a different format from the very prices
  // it filters. At the slider ceiling the search does not cap the price (see
  // TutorSearchForm#isPriceCapped), so the label gets a "+" to say so.
  function priceLabel(value) {
    var text = $priceLabel.dataset.upTo + " " + window.Parla.money(value);
    return Number(value) >= Number($price.max) ? text + "+" : text;
  }
  function paintPriceFill() {
    var min = Number($price.min), max = Number($price.max);
    $price.style.setProperty("--paw-range-fill", ((Number($price.value) - min) / (max - min)) * 100 + "%");
  }

  $price.addEventListener("input", function () {
    $priceValue.textContent = priceLabel($price.value);
    paintPriceFill();
  });
  paintPriceFill();

  // Clicking the number turns it into an input: what is typed becomes the new
  // slider ceiling (not just its position), so prices above the default ceiling
  // can be searched. It travels in the URL as priceCeiling.
  var editingPrice = false;
  function openPriceEdit() {
    $priceInput.value = $price.value;
    $priceLabel.hidden = true;
    $priceInput.hidden = false;
    $priceInput.focus();
    $priceInput.select();
  }
  function commitPriceEdit() {
    if (editingPrice) return; // avoids a double commit (blur after Enter)
    editingPrice = true;

    var floor = Number($price.min);
    var typed = Number($priceInput.value);
    if (!isFinite(typed) || typed < floor) typed = floor;

    $price.max = typed;
    $price.value = typed;
    $priceCeiling.value = typed;
    $priceValue.textContent = priceLabel(typed);
    paintPriceFill();

    $priceLabel.hidden = false;
    $priceInput.hidden = true;
    $form.submit();
  }
  $priceLabel.addEventListener("click", openPriceEdit);
  $priceInput.addEventListener("blur", commitPriceEdit);
  $priceInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); commitPriceEdit(); }
    if (e.key === "Escape") { $priceInput.hidden = true; $priceLabel.hidden = false; }
  });

  $form.querySelectorAll("select, input[type=range], input[type=checkbox]").forEach(function (el) {
    el.addEventListener("change", function () { $form.submit(); });
  });

  // -------------------------------------------------------------------
  // Collapsing the filter panel
  // -------------------------------------------------------------------
  var $toggleFilters = document.getElementById("toggle-filters");
  var $toggleFiltersLabel = document.getElementById("toggle-filters-label");
  var $filtersBody = document.getElementById("filters-body");
  $toggleFilters.addEventListener("click", function () {
    var open = $toggleFilters.getAttribute("aria-expanded") === "true";
    $toggleFilters.setAttribute("aria-expanded", String(!open));
    $filtersBody.setAttribute("data-collapsed", String(open));
    $toggleFiltersLabel.textContent = open ? "Mostrar filtros" : "Ocultar filtros";
  });
})();
