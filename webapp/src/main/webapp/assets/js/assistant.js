/**
 * Tutor search assistant: step-by-step navigation over its GET form. The
 * answers, the recommendations and the links around them are all rendered by
 * the server; this only shows one step at a time and submits on the last one.
 */
(function () {
  "use strict";

  var $wizard = document.getElementById("assistant-wizard");
  var $form = document.getElementById("wizard-form");
  var $steps = $form.querySelectorAll(".paw-wizard-step");
  var $stepNumber = document.getElementById("step-number");
  var $stepPercent = document.getElementById("step-percent");
  var $track = document.getElementById("wizard-track");
  var $fill = document.getElementById("wizard-fill");
  var $btnPrev = document.getElementById("btn-wizard-prev");
  var $btnNext = document.getElementById("btn-wizard-next");
  var $results = document.getElementById("assistant-results");
  var $btnEditAnswers = document.getElementById("btn-edit-answers");

  var currentStep = 0;

  function isLastStep() {
    return currentStep === $steps.length - 1;
  }

  // A step is answered when every radio group in it has a choice.
  function isAnswered($step) {
    var answered = {};
    $step.querySelectorAll("input[type='radio']").forEach(function ($radio) {
      answered[$radio.name] = answered[$radio.name] || $radio.checked;
    });
    return Object.keys(answered).every(function (name) { return answered[name]; });
  }

  function render() {
    $steps.forEach(function ($step, index) {
      $step.hidden = index !== currentStep;
    });

    var percent = Math.round(((currentStep + 1) / $steps.length) * 100);
    $fill.style.width = percent + "%";
    $track.setAttribute("aria-valuenow", percent);
    $stepPercent.textContent = percent + "%";
    $stepNumber.textContent = currentStep + 1;

    $btnPrev.disabled = currentStep === 0;
    $btnNext.disabled = !isAnswered($steps[currentStep]);
    // Both labels come from the bundles through the button's data attributes.
    $btnNext.querySelector("span").textContent = isLastStep()
      ? $btnNext.dataset.finishLabel
      : $btnNext.dataset.nextLabel;
  }

  function goTo(step) {
    currentStep = step;
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  // Category selection counter in step 2: all user-visible strings come from
  // data-* attributes populated by the i18n bundle in the JSP.
  function updateCategoryCounter() {
    var $counter = document.getElementById("categories-counter");
    var $clearBtn = document.getElementById("categories-clear-btn");
    if (!$counter) return;

    var count = $form.querySelectorAll("input[name='categories']:checked").length;
    var emptyText = $counter.dataset.empty || "";
    var singleText = $counter.dataset.single || "";
    var pluralText = ($counter.dataset.plural || "").replace("{n}", count);

    if (count === 0) {
      $counter.textContent = emptyText;
      $counter.classList.remove("paw-has-selection");
      if ($clearBtn) $clearBtn.style.display = "none";
    } else {
      $counter.textContent = count === 1 ? singleText : pluralText;
      $counter.classList.add("paw-has-selection");
      if ($clearBtn) $clearBtn.style.display = "inline-flex";
    }
  }

  var $clearBtn = document.getElementById("categories-clear-btn");
  if ($clearBtn) {
    $clearBtn.addEventListener("click", function () {
      $form.querySelectorAll("input[name='categories']").forEach(function ($cb) {
        $cb.checked = false;
      });
      updateCategoryCounter();
    });
  }

  $form.addEventListener("change", function () {
    $btnNext.disabled = !isAnswered($steps[currentStep]);
    updateCategoryCounter();
  });

  $btnNext.addEventListener("click", function () {
    if (isLastStep()) {
      $form.submit();
    } else {
      goTo(currentStep + 1);
    }
  });

  $btnPrev.addEventListener("click", function () {
    goTo(currentStep - 1);
  });

  if ($btnEditAnswers) {
    $btnEditAnswers.addEventListener("click", function () {
      $results.hidden = true;
      $wizard.hidden = false;
      goTo(0);
    });
  }

  document.getElementById("step-total").textContent = $steps.length;
  updateCategoryCounter();
  render();
})();
