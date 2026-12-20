/**
 * Tells the server which time zone the browser lives in.
 *
 * HTTP negotiates a language but says nothing about the clock, so the only
 * way the server can draw an agenda on a visitor's own time is to be told.
 * The zone goes in a cookie the locale resolver reads for anyone who is not
 * logged in (a profile, once there is one, wins over the cookie). It is
 * written only when missing or stale, and the page is reloaded that one time
 * so what is on screen is already on the right clock; a browser that refuses
 * the cookie simply keeps the default zone, with no reload loop.
 */
(function () {
  "use strict";

  var NAME = "parlaTimezone";
  var ONE_YEAR = 60 * 60 * 24 * 365;

  function current() {
    var match = document.cookie.split("; ").filter(function (c) { return c.indexOf(NAME + "=") === 0; })[0];
    return match ? match.substring(NAME.length + 1) : null;
  }

  var zone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  if (!zone || current() === zone) return;

  document.cookie = NAME + "=" + zone + "; path=/; max-age=" + ONE_YEAR + "; SameSite=Lax";
  if (current() === zone) window.location.reload();
})();
