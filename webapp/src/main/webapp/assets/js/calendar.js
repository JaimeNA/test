(function () {
    'use strict';

    // Client behaviour of the calendar page, no domain logic: the information
    // window of a class and the switch of the whole month by scrolling past its
    // edge. Everything is delegated on document because the month section
    // (#paw-calendar-month) is replaced wholesale when the month changes.
    // Without this script the prev/next links and the filter's Apply button
    // keep working as plain links and a plain GET form.

    // Filters apply as soon as one is picked.
    document.addEventListener('change', function (event) {
        var form = event.target.closest && event.target.closest('.paw-cal-filters');
        if (form) {
            form.requestSubmit();
        }
    });

    var MONTH_ID = 'paw-calendar-month';
    var COOLDOWN_MS = 600;
    var WHEEL_THRESHOLD = 120;
    var WHEEL_IDLE_MS = 250;
    var SWIPE_THRESHOLD = 80;
    var GAP = 14;
    var MARGIN = 8;

    var openFace = null;
    var busy = false;
    var lastSwitch = 0;
    var wheelSum = 0;
    var wheelTimer = null;
    var wheelBurst = false;
    var burstAtEdge = false;
    var touchY = null;
    var touchAtBottom = false;
    var touchAtTop = false;

    function popOf(face) {
        return document.getElementById(face.getAttribute('aria-controls'));
    }

    // Fixed position from the card's rect: the grid scrolls sideways on narrow
    // screens and would clip an absolutely positioned window.
    function place() {
        if (!openFace) {
            return;
        }
        var pop = popOf(openFace);
        var rect = openFace.getBoundingClientRect();
        var width = pop.offsetWidth;
        var height = pop.offsetHeight;
        var left = rect.right + GAP;
        var toLeft = left + width > window.innerWidth - MARGIN;
        if (toLeft) {
            left = rect.left - GAP - width;
        }
        left = Math.max(MARGIN, Math.min(left, window.innerWidth - width - MARGIN));
        var top = Math.max(MARGIN, Math.min(rect.top - 6, window.innerHeight - height - MARGIN));
        pop.classList.toggle('paw-cal-pop-left', toLeft);
        pop.style.position = 'fixed';
        pop.style.right = 'auto';
        pop.style.left = left + 'px';
        pop.style.top = top + 'px';
    }

    function closePop(restoreFocus) {
        if (!openFace) {
            return;
        }
        var face = openFace;
        openFace = null;
        popOf(face).hidden = true;
        face.setAttribute('aria-expanded', 'false');
        if (restoreFocus && document.body.contains(face)) {
            face.focus();
        }
    }

    function openPop(face) {
        closePop(false);
        var pop = popOf(face);
        openFace = face;
        pop.hidden = false;
        face.setAttribute('aria-expanded', 'true');
        place();
        pop.setAttribute('tabindex', '-1');
        pop.focus({ preventScroll: true });
    }

    document.addEventListener('click', function (event) {
        var face = event.target.closest('.paw-cal-entry-face');
        if (face) {
            if (face === openFace) {
                closePop(false);
            } else {
                openPop(face);
            }
            return;
        }
        if (openFace && !event.target.closest('.paw-cal-pop')) {
            closePop(false);
        }
    });

    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape' && openFace) {
            closePop(true);
        }
    });

    window.addEventListener('scroll', place, true);
    window.addEventListener('resize', place);

    function atBottom() {
        return window.innerHeight + window.pageYOffset >= document.documentElement.scrollHeight - 2;
    }

    function atTop() {
        return window.pageYOffset <= 0;
    }

    // A burst ends after WHEEL_IDLE_MS without wheel events.
    function armWheelIdle() {
        clearTimeout(wheelTimer);
        wheelTimer = setTimeout(function () {
            wheelBurst = false;
            burstAtEdge = false;
            wheelSum = 0;
        }, WHEEL_IDLE_MS);
    }

    function blocked() {
        return busy || Date.now() - lastSwitch < COOLDOWN_MS || document.querySelector('.modal.show');
    }

    function switchMonth(direction) {
        var section = document.getElementById(MONTH_ID);
        var url = section && section.getAttribute(direction > 0 ? 'data-next-url' : 'data-prev-url');
        if (!url || blocked()) {
            return;
        }
        busy = true;
        fetch(url, { credentials: 'same-origin', headers: { 'X-Requested-With': 'fetch' } })
            .then(function (response) {
                if (!response.ok || response.redirected) {
                    throw new Error('month not available');
                }
                return response.text();
            })
            .then(function (html) {
                var template = document.createElement('template');
                template.innerHTML = html;
                var fresh = template.content.getElementById(MONTH_ID);
                if (!fresh) {
                    throw new Error('not a month fragment');
                }
                closePop(false);
                document.getElementById(MONTH_ID).replaceWith(fresh);
                history.replaceState(null, '', fresh.getAttribute('data-page-url'));
                window.scrollTo(0, direction > 0 ? 0 : document.documentElement.scrollHeight);
            })
            .catch(function () {
                // the view stays as it was
            })
            .then(function () {
                busy = false;
                lastSwitch = Date.now();
                wheelSum = 0;
                // The rest of the gesture that caused the switch (momentum)
                // is ignored until the wheel goes idle.
                wheelBurst = true;
                burstAtEdge = false;
                armWheelIdle();
            });
    }

    // The month is shown whole; only a deliberate push past its edge moves on.
    // The wheel is summed so the momentum that merely reaches the edge does not
    // trigger the switch by itself.
    document.addEventListener('wheel', function (event) {
        if (event.ctrlKey || Math.abs(event.deltaX) > Math.abs(event.deltaY) || !event.deltaY) {
            return;
        }
        // Inertia keeps the wheel events coming after the page reached its
        // edge: only a burst that began at the edge counts.
        if (!wheelBurst) {
            wheelBurst = true;
            burstAtEdge = event.deltaY > 0 ? atBottom() : atTop();
        }
        armWheelIdle();
        if (!burstAtEdge) {
            return;
        }
        wheelSum += event.deltaY;
        if (Math.abs(wheelSum) >= WHEEL_THRESHOLD) {
            var direction = wheelSum > 0 ? 1 : -1;
            wheelSum = 0;
            // A reversed swipe must not switch the other way unless the page
            // is really at that edge.
            if (direction > 0 ? atBottom() : atTop()) {
                switchMonth(direction);
            }
        }
    }, { passive: true });

    document.addEventListener('touchstart', function (event) {
        touchY = event.touches.length === 1 ? event.touches[0].clientY : null;
        touchAtBottom = atBottom();
        touchAtTop = atTop();
    }, { passive: true });

    document.addEventListener('touchend', function (event) {
        if (touchY === null) {
            return;
        }
        var moved = touchY - event.changedTouches[0].clientY;
        touchY = null;
        if (moved >= SWIPE_THRESHOLD && touchAtBottom && atBottom()) {
            switchMonth(1);
        } else if (moved <= -SWIPE_THRESHOLD && touchAtTop && atTop()) {
            switchMonth(-1);
        }
    }, { passive: true });
})();
