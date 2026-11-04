/**
 * Tutor listing screen (/): presentation tweaks on top of the filter form.
 *
 * The search itself is resolved by the server (GET form -> SQL); this script
 * handles slider formatting, ceiling edits and collapsing the panel. The
 * form is submitted when the user presses the search button.
 */
(function () {
  "use strict";

  var $form = document.getElementById("filters-panel");

  // -------------------------------------------------------------------
  // Filters: price slider presentation and ceiling editing.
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
  // can be searched. It travels in the URL as priceCeiling, which the server
  // rejects unless it is above the floor and within the input's max, so the
  // typed value is kept inside those bounds.
  var editingPrice = false;
  function openPriceEdit() {
    editingPrice = false;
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
    if (!isFinite(typed) || typed <= floor) typed = floor + Number($price.step);
    typed = Math.min(typed, Number($priceInput.max));

    $price.max = typed;
    $price.value = typed;
    $priceCeiling.value = typed;
    $priceCeiling.disabled = false;
    $priceValue.textContent = priceLabel(typed);
    paintPriceFill();

    $priceLabel.hidden = false;
    $priceInput.hidden = true;
  }
  $priceLabel.addEventListener("click", openPriceEdit);
  $priceInput.addEventListener("blur", commitPriceEdit);
  $priceInput.addEventListener("keydown", function (e) {
    if (e.key === "Enter") { e.preventDefault(); commitPriceEdit(); }
    if (e.key === "Escape") {
      editingPrice = false;
      $priceInput.hidden = true;
      $priceLabel.hidden = false;
    }
  });

  // -------------------------------------------------------------------
  // Collapsing the filter panel. Both labels come from the bundles through
  // the button's data attributes.
  // -------------------------------------------------------------------
  var $toggleFilters = document.getElementById("toggle-filters");
  var $toggleFiltersLabel = document.getElementById("toggle-filters-label");
  var $filtersBody = document.getElementById("filters-body");
  if ($toggleFilters && $toggleFiltersLabel && $filtersBody) {
    $toggleFilters.addEventListener("click", function () {
      var open = $toggleFilters.getAttribute("aria-expanded") === "true";
      $toggleFilters.setAttribute("aria-expanded", String(!open));
      $filtersBody.setAttribute("data-collapsed", String(open));
      $toggleFiltersLabel.textContent = open ? $toggleFilters.dataset.showLabel : $toggleFilters.dataset.hideLabel;
    });
  }

  // -------------------------------------------------------------------
  // Following the scroll. A panel that fits in the viewport stays pinned
  // whole at the stylesheet's offset. A taller one scrolls with the page
  // until its bottom edge shows and sticks there; scrolling back up, it
  // scrolls until its top edge shows and sticks there. Sticky positioning
  // only clamps the top edge, so the script moves that offset by however
  // much the page scrolled, within [viewport - panel - gap, gap].
  // -------------------------------------------------------------------
  var $filters = document.querySelector(".paw-filters");
  if ($filters) {
    var stickyGap = parseFloat(getComputedStyle($filters).top) || 0;
    var stickyTop = stickyGap;
    var lastScrollY = window.scrollY;
    var placeFilters = function () {
      var lowest = Math.min(stickyGap, window.innerHeight - $filters.offsetHeight - stickyGap);
      stickyTop = Math.max(lowest, Math.min(stickyGap, stickyTop - (window.scrollY - lastScrollY)));
      lastScrollY = window.scrollY;
      $filters.style.top = stickyTop + "px";
    };
    window.addEventListener("scroll", placeFilters, { passive: true });
    window.addEventListener("resize", placeFilters);
    // Collapsing the panel or opening the price input changes its height.
    if (window.ResizeObserver) new ResizeObserver(placeFilters).observe($filters);
  }

  // -------------------------------------------------------------------
  // Categories popover: the count of checked boxes shows on the closed
  // button, and it closes on an outside click or Escape like the selects.
  // -------------------------------------------------------------------
  var $categories = document.getElementById("filter-categories");
  var $categoriesCount = document.getElementById("filter-categories-count");
  if ($categories && $categoriesCount) {
    $categories.addEventListener("change", function () {
      var checked = $categories.querySelectorAll("input:checked").length;
      $categoriesCount.textContent = checked;
      $categoriesCount.hidden = checked === 0;
    });
    document.addEventListener("click", function (e) {
      if (!$categories.contains(e.target)) $categories.open = false;
    });
    $categories.addEventListener("keydown", function (e) {
      if (e.key === "Escape") {
        $categories.open = false;
        $categories.querySelector("summary").focus();
      }
    });
  }

  // -------------------------------------------------------------------
  // Tutor quiz / assistant banner dismiss & restore
  // -------------------------------------------------------------------
  var $quizBanner = document.getElementById("quiz-banner");
  var $quizDismiss = document.getElementById("quiz-dismiss");
  var $quizPill = document.getElementById("quiz-pill");
  var QUIZ_STORAGE_KEY = "paw-quiz-banner-dismissed";

  function isQuizDismissed() {
    try {
      return window.localStorage && window.localStorage.getItem(QUIZ_STORAGE_KEY) === "true";
    } catch (e) {
      return false;
    }
  }

  function setQuizDismissed(dismissed) {
    try {
      if (!window.localStorage) return;
      if (dismissed) {
        window.localStorage.setItem(QUIZ_STORAGE_KEY, "true");
      } else {
        window.localStorage.removeItem(QUIZ_STORAGE_KEY);
      }
    } catch (e) {}
  }

  if ($quizBanner && $quizDismiss && $quizPill) {
    if (isQuizDismissed()) {
      $quizBanner.hidden = true;
      $quizPill.hidden = false;
    }

    $quizDismiss.addEventListener("click", function () {
      $quizBanner.hidden = true;
      $quizPill.hidden = false;
      setQuizDismissed(true);
    });

    $quizPill.addEventListener("click", function () {
      $quizBanner.hidden = false;
      $quizPill.hidden = true;
      setQuizDismissed(false);
    });
  }
})();
