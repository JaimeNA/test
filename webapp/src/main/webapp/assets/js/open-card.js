(function () {
    'use strict';

    // A link to /classes can carry the anchor of one class's contact card
    // (a confirmation notification does): that card is unfolded and brought
    // into view. The anchor is the card's DOM id, built by the list tags.
    // Bootstrap is loaded by the footer, after this script, hence the wait.
    document.addEventListener('DOMContentLoaded', function () {
        var card = document.getElementById(window.location.hash.slice(1));
        if (!card || !card.classList.contains('paw-myclasses-card')) {
            return;
        }
        bootstrap.Collapse.getOrCreateInstance(card, { toggle: false }).show();
        card.scrollIntoView({ block: 'center' });
    });
})();
