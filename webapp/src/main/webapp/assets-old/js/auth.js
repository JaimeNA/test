(function () {
    'use strict';
 
    function toggleVisibility(button) {
        var targetId = button.getAttribute('data-toggle-target');
        var input = document.getElementById(targetId);
        if (!input) {
            return;
        }
 
        var icon = button.querySelector('.paw-icon');
        var isHidden = input.type === 'password';
 
        input.type = isHidden ? 'text' : 'password';
 
        if (icon) {
            icon.classList.toggle('paw-icon-eye', !isHidden);
            icon.classList.toggle('paw-icon-eye-off', isHidden);
        }
 
        var label = isHidden ? button.getAttribute('data-hide-label') : button.getAttribute('data-show-label');
        if (label) {
            button.setAttribute('aria-label', label);
        }
    }
 
    document.addEventListener('DOMContentLoaded', function () {
        var toggles = document.querySelectorAll('.paw-password-toggle[data-toggle-target]');
        toggles.forEach(function (button) {
            button.addEventListener('click', function () {
                toggleVisibility(button);
            });
        });
    });
})();
 
