/**
 * Category picker of the tutor profile form (/new-tutor and /tutor/profile/edit).
 *
 * The buttons are not inputs: every change rewrites the hidden inputs of
 * #nt-categories-fields, which is what the form posts. On load the picked
 * state is read back from those same inputs, which the server paints from the
 * form (the profile being edited, or the submission that came back invalid).
 *
 * At the limit the remaining buttons are disabled. That is only a courtesy:
 * the form and the service enforce the cap, this script is not trusted.
 */
(function () {
  "use strict";

  var $group = document.getElementById("nt-categories");
  if (!$group) return;

  var $fields = document.getElementById("nt-categories-fields");
  var $count = document.getElementById("nt-categories-count");
  var max = Number($group.dataset.max);
  var buttons = Array.from($group.querySelectorAll("[data-category]"));
  var selected = new Set();

  function paint() {
    var full = selected.size >= max;
    buttons.forEach(function (button) {
      var on = selected.has(button.dataset.category);
      button.classList.toggle("paw-mode-toggle-active", on);
      button.setAttribute("aria-pressed", String(on));
      button.disabled = full && !on;
    });
    $count.textContent = selected.size + "/" + max;

    $fields.innerHTML = "";
    selected.forEach(function (category) {
      var input = document.createElement("input");
      input.type = "hidden";
      input.name = "categories";
      input.value = category;
      $fields.appendChild(input);
    });
  }

  buttons.forEach(function (button) {
    button.addEventListener("click", function () {
      var category = button.dataset.category;
      if (selected.has(category)) selected.delete(category);
      else if (selected.size < max) selected.add(category);
      paint();
    });
  });

  $fields.querySelectorAll('input[name="categories"]').forEach(function (input) {
    if (input.value) selected.add(input.value);
  });
  paint();
})();
