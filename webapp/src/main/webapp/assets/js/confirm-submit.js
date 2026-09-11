(function () {
    'use strict';

    // Any <form data-confirm-message="..."> asks before it submits: used by
    // the destructive actions on the "my classes" tabs (cancel/decline a
    // class), per CLAUDE.md's "confirmación para acciones destructivas".
    // The message itself comes from the JSP (i18n), never a literal here.
    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement)) {
            return;
        }
        var message = form.getAttribute('data-confirm-message');
        if (message && !window.confirm(message)) {
            event.preventDefault();
        }
    });
})();
