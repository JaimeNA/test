/**
 * Asistente de búsqueda de tutores (Wizard frontend).
 * Gestiona la navegación paso a paso, selección visual de opciones,
 * cálculo de progreso y presentación de la pantalla de resultados mockup.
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

  // Escucha cambios en los radios de selección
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

      if ($btnNext) {
        if (step === TOTAL_QUESTION_STEPS) {
          $btnNext.querySelector("span:first-child").textContent = "Ver tutores recomendados";
        } else {
          $btnNext.querySelector("span:first-child").textContent = "Continuar";
        }
      }
    } else {
      // Pantalla final de resultados (Paso 5)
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
        // Selecciona la primera opción por defecto si no seleccionó ninguna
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
        if (currentStep < 5) {
          currentStep++;
          renderStep(currentStep);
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
      currentStep = 1;
      renderStep(currentStep);
    });
  }

  // Inicialización
  updateCardsSelection();
  renderStep(currentStep);

})();
