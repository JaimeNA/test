/**
 * Tutor search assistant (Wizard frontend).
 * Drives the step by step navigation, the visual selection of options, the
 * progress indicator and — on the last step — submits the form to the server
 * which returns the page with the real recommendations in step 5.
 */
(function () {
  "use strict";

  var currentStep = 1;
  var TOTAL_QUESTION_STEPS = 4;

  var $progressBar = document.getElementById("wizard-fill");
  var $stepNumber = document.getElementById("step-number");
  var $stepPercent = document.getElementById("step-percent");
  var $progressTrack = document.getElementById("wizard-progress");
  var $wizardNav = document.getElementById("wizard-nav");
  var $btnPrev = document.getElementById("btn-wizard-prev");
  var $btnNext = document.getElementById("btn-wizard-next");
  var $btnRestart = document.getElementById("btn-restart-wizard");
  var $btnExploreMatches = document.getElementById("btn-explore-matches");
  var $wizardForm = document.getElementById("wizard-form");

  // If the server returned results (hasResults === true), jump to step 5.
  var hasResults = document.body.getAttribute("data-has-results") === "true";

  var state = {
    language: "",
    goal: "",
    level: "",
    modality: "VIRTUAL",
    price: "10000"
  };

  function updateCardsSelection() {
    var cards = document.querySelectorAll(".paw-selection-card");
    cards.forEach(function (card) {
      var input = card.querySelector("input[type='radio']");
      if (input) {
        if (input.checked) {
          card.classList.add("paw-card-selected");
        } else {
          card.classList.remove("paw-card-selected");
        }
      }
    });
  }

  // Tracks changes on the selection radios
  document.addEventListener("change", function (e) {
    if (e.target.matches("input[type='radio']")) {
      updateCardsSelection();
      if (e.target.name === "selectedLanguage") state.language = e.target.value;
      if (e.target.name === "selectedGoal") state.goal = e.target.value;
      if (e.target.name === "selectedLevel") state.level = e.target.value;
      if (e.target.name === "selectedModality") state.modality = e.target.value;
      if (e.target.name === "selectedPrice") state.price = e.target.value;
    }
  });

  function renderStep(step) {
    for (var i = 1; i <= 5; i++) {
      var $stepEl = document.getElementById("step-" + i);
      if ($stepEl) {
        if (i === step) {
          $stepEl.hidden = false;
          $stepEl.classList.add("paw-step-active");
        } else {
          $stepEl.hidden = true;
          $stepEl.classList.remove("paw-step-active");
        }
      }
    }

    if (step <= TOTAL_QUESTION_STEPS) {
      var percent = Math.round((step / TOTAL_QUESTION_STEPS) * 100);
      if ($progressBar) $progressBar.style.width = percent + "%";
      if ($stepNumber) $stepNumber.textContent = step;
      if ($stepPercent) $stepPercent.textContent = percent + "%";

      if ($progressTrack) $progressTrack.hidden = false;
      if ($wizardNav) $wizardNav.hidden = false;

      if ($btnPrev) {
        $btnPrev.disabled = (step === 1);
      }

      // Both labels come from the bundles through the button's data attributes.
      if ($btnNext) {
        $btnNext.querySelector("span:first-child").textContent = step === TOTAL_QUESTION_STEPS
          ? $btnNext.dataset.finishLabel
          : $btnNext.dataset.nextLabel;
      }
    } else {
      // Final results screen (step 5)
      if ($progressTrack) $progressTrack.hidden = true;
      if ($wizardNav) $wizardNav.hidden = true;
      buildExploreLink();
    }

    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function validateCurrentStep() {
    var activeStep = document.getElementById("step-" + currentStep);
    if (!activeStep) return true;

    var radios = activeStep.querySelectorAll("input[type='radio']");
    if (radios.length > 0) {
      var hasChecked = Array.from(radios).some(function (r) { return r.checked; });
      if (!hasChecked) {
        // Picks the first option by default when none was selected
        radios[0].checked = true;
        updateCardsSelection();
      }
    }
    return true;
  }

  function buildExploreLink() {
    if (!$btnExploreMatches) return;
    var params = [];
    if (state.language) params.push("language=" + encodeURIComponent(state.language));
    if (state.modality && state.modality !== "BOTH") {
      params.push("modalities=" + encodeURIComponent(state.modality));
    }
    if (state.price && state.price !== "any") {
      params.push("maxPrice=" + encodeURIComponent(state.price));
    }
    var baseUrl = $btnExploreMatches.getAttribute("href").split("?")[0];
    $btnExploreMatches.setAttribute("href", baseUrl + (params.length ? "?" + params.join("&") : ""));
  }

  if ($btnNext) {
    $btnNext.addEventListener("click", function () {
      if (validateCurrentStep()) {
        if (currentStep < TOTAL_QUESTION_STEPS) {
          currentStep++;
          renderStep(currentStep);
        } else if (currentStep === TOTAL_QUESTION_STEPS) {
          // Submit the form to the server on the last question step.
          if ($wizardForm) {
            $wizardForm.submit();
          }
        }
      }
    });
  }

  if ($btnPrev) {
    $btnPrev.addEventListener("click", function () {
      if (currentStep > 1) {
        currentStep--;
        renderStep(currentStep);
      }
    });
  }

  if ($btnRestart) {
    $btnRestart.addEventListener("click", function () {
      // Navigate back to the assistant without query params (clean slate).
      var base = window.location.pathname;
      window.location.href = base;
    });
  }

  // Initialization
  updateCardsSelection();
  if (hasResults) {
    if (window.location.search) {
      var searchParams = new URLSearchParams(window.location.search);
      if (searchParams.has("selectedLanguage")) state.language = searchParams.get("selectedLanguage");
      if (searchParams.has("selectedGoal")) state.goal = searchParams.get("selectedGoal");
      if (searchParams.has("selectedLevel")) state.level = searchParams.get("selectedLevel");
      if (searchParams.has("selectedModality")) state.modality = searchParams.get("selectedModality");
      if (searchParams.has("selectedPrice")) state.price = searchParams.get("selectedPrice");
    }
    currentStep = 5;
  }
  renderStep(currentStep);

})();
