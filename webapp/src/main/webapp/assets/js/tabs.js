(function () {
    'use strict';

    // Generic tab switcher, shared by every page with a [data-tabs] block
    // (profile.jsp, tutor-edit.jsp): which tab starts open is decided
    // server-side (the JSP reads activeTab into aria-selected/hidden before
    // this script ever runs, so a failed submit or a redirect back never
    // flashes the wrong tab). This script only wires click-to-switch.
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
