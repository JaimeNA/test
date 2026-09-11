(function () {
    'use strict';

    // Which tab starts open is decided server-side (profile.jsp reads
    // activeTab into aria-selected/hidden before this script ever runs, so a
    // failed submit or the wrong-password redirect never flashes the wrong
    // tab). This script only wires the click-to-switch behaviour afterwards.
    function activateTab(tabs, panels, name) {
        tabs.forEach(function (tab) {
            tab.setAttribute('aria-selected', String(tab.getAttribute('data-tab') === name));
        });
        panels.forEach(function (panel) {
            panel.hidden = panel.getAttribute('data-tab-panel') !== name;
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        var container = document.querySelector('[data-tabs]');
        if (!container) {
            return;
        }

        var tabs = Array.prototype.slice.call(container.querySelectorAll('.paw-tab'));
        var panels = Array.prototype.slice.call(document.querySelectorAll('.paw-tab-panel'));

        tabs.forEach(function (tab) {
            tab.addEventListener('click', function () {
                activateTab(tabs, panels, tab.getAttribute('data-tab'));
            });
        });
    });
})();
