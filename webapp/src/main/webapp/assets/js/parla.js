/**
 * Parla - helpers shared by the screens with a calendar (tutor profile and
 * tutor sign-up). Time, money and mail formatting: no state of its own.
 *
 * Tutor data is rendered by the server from the database; there is no copy of
 * it on the client. Visible text comes from the JSP through data attributes,
 * never from a literal in here.
 */
window.Parla = (function () {
  "use strict";

  var LEVEL_ORDER = ["A1", "A2", "B1", "B2", "C1", "C2"];

  // The weekly grid is drawn in 30' blocks, same unit the server stores.
  var SLOT_MINUTES = 30;
  var SLOTS_PER_DAY = (24 * 60) / SLOT_MINUTES;

  function timeOf(slot) {
    return String(Math.floor(slot / 2)).padStart(2, "0") + ":" + (slot % 2 ? "30" : "00");
  }
  function hourLabel(h) { return String(h).padStart(2, "0") + ":00"; }
  function slotKey(day, slot) { return day + "-" + slot; }
  function money(n) { return "$ " + Number(n || 0).toLocaleString(locale()); }
  function validMail(e) { return /^[^@\s]+@[^@\s]+\.[a-z]{2,}$/i.test(e || ""); }
  function range(a, b) { var r = [], lo = Math.min(a, b), hi = Math.max(a, b); for (var i = lo; i <= hi; i++) r.push(i); return r; }

  /** The locale the server resolved for the page, so numbers match the rest of it. */
  function locale() { return document.documentElement.lang || undefined; }

  /** Fills the {0}, {1}... placeholders of a message coming from the bundles. */
  function format(template, values) {
    return String(template).replace(/\{(\d+)\}/g, function (match, index) {
      var value = values[Number(index)];
      return value === undefined ? match : value;
    });
  }

  /** Formats an ISO-8601 date string (YYYY-MM-DD) into a localized full date. */
  function formatDate(isoDate) {
    if (!isoDate) return "";
    var parts = String(isoDate).split("-");
    if (parts.length !== 3) return isoDate;
    var d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    return d.toLocaleDateString(locale(), { weekday: "long", day: "numeric", month: "long" });
  }

  return {
    LEVEL_ORDER: LEVEL_ORDER,
    SLOT_MINUTES: SLOT_MINUTES, SLOTS_PER_DAY: SLOTS_PER_DAY,
    timeOf: timeOf, hourLabel: hourLabel, slotKey: slotKey,
    money: money, validMail: validMail, range: range,
    locale: locale, format: format, formatDate: formatDate
  };
})();
