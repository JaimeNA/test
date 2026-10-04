(function () {
    'use strict';

    // Any <form data-confirm-message="..."> asks before it submits: used by
    // the destructive actions on the "my classes" tabs (cancel/decline a
    // class), per AGENTS.md's "destructive actions ask for confirmation".
    // The question is asked in the page's own modal (the ui:alert with
    // id "confirm-dialog"), not the browser's confirm(): the message itself
    // comes from the JSP (i18n), never a literal here.
    var dialogElement = document.getElementById('confirm-dialog');
    if (!dialogElement) {
        return;
    }
    var messageElement = dialogElement.querySelector('.modal-body');
    var confirmButton = dialogElement.querySelector('.paw-alert-confirm');
    var pendingForm = null;

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement)) {
            return;
        }
        var message = form.getAttribute('data-confirm-message');
        if (!message) {
            return;
        }
        event.preventDefault();
        pendingForm = form;
        messageElement.textContent = message;
        bootstrap.Modal.getOrCreateInstance(dialogElement).show();
    });

    // form.submit() does not fire the submit event, so confirming does not
    // ask again. Closing the modal any other way (cancel, X, Escape,
    // backdrop) just forgets the form.
    confirmButton.addEventListener('click', function () {
        var form = pendingForm;
        pendingForm = null;
        if (form) {
            form.submit();
        }
    });
    dialogElement.addEventListener('hidden.bs.modal', function () {
        pendingForm = null;
    });
})();
