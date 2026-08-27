/**
 * Parla — helpers y "store" de tutores compartidos por las 3 pantallas
 * (listado, detalle de tutor, publicar perfil).
 *
 * Nada de esto pega al servidor: los tutores del seed llegan en
 * <script id="tutors-seed"> y los perfiles publicados en esta sesión viven
 * en sessionStorage. Es la maqueta del MVP — al cerrar el browser se pierde
 * (ver AGENTS.md: el cableado real a TutorService/persistencia es de otra
 * iteración).
 */
window.Parla = (function () {
  "use strict";

  var DAYS = ["Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"];
  var DAYS_FULL = ["lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"];
  var MONTHS = ["ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"];
  var FLAG_CODES = { "Inglés": "gb", "Portugués": "br", "Italiano": "it", "Francés": "fr", "Alemán": "de" };
  var LEVEL_ORDER = ["A1", "A2", "B1", "B2", "C1", "C2"];
  var SESSION_KEY = "parla:newTutors";

  function timeOf(slot) {
    return String(Math.floor(slot / 2)).padStart(2, "0") + ":" + (slot % 2 ? "30" : "00");
  }
  function hourLabel(h) { return String(h).padStart(2, "0") + ":00"; }
  function slotKey(day, slot) { return day + "-" + slot; }
  function money(n) { return "$ " + Number(n || 0).toLocaleString("es-AR"); }
  function validMail(e) { return /^[^@\s]+@[^@\s]+\.[a-z]{2,}$/i.test(e || ""); }
  function range(a, b) { var r = [], lo = Math.min(a, b), hi = Math.max(a, b); for (var i = lo; i <= hi; i++) r.push(i); return r; }
  function flagUrl(langName) { return "https://flagcdn.com/w40/" + (FLAG_CODES[langName] || "un") + ".png"; }

  /** Próxima fecha (hoy o después) cuyo día de semana coincide; weekday 0=lunes..6=domingo. */
  function nextDateForWeekday(weekday) {
    var d = new Date();
    var jsTarget = (weekday + 1) % 7; // JS: 0=domingo..6=sábado
    while (d.getDay() !== jsTarget) d.setDate(d.getDate() + 1);
    return d;
  }
  function formatSlotDate(date, slot) {
    var weekday = DAYS[(date.getDay() + 6) % 7];
    return weekday + " " + String(date.getDate()).padStart(2, "0") + " " + MONTHS[date.getMonth()] + " · " + timeOf(slot);
  }

  /** Primer bloque libre (disponible y no ocupado) desde HOY hacia adelante. */
  function firstFreeSlot(tutor) {
    var todayWeekday = (new Date().getDay() + 6) % 7;
    for (var offset = 0; offset < 7; offset++) {
      var day = (todayWeekday + offset) % 7;
      for (var slot = 0; slot < 48; slot++) {
        var k = slotKey(day, slot);
        if (tutor.availability.indexOf(k) !== -1 && tutor.booked.indexOf(k) === -1) return { day: day, slot: slot };
      }
    }
    return null;
  }

  // ---- store ----------------------------------------------------------
  function seedTutors() {
    var el = document.getElementById("tutors-seed");
    if (!el) return [];
    try { return JSON.parse(el.textContent) || []; } catch (e) { return []; }
  }
  function sessionTutors() {
    try { return JSON.parse(sessionStorage.getItem(SESSION_KEY)) || []; } catch (e) { return []; }
  }
  function addSessionTutor(tutor) {
    var list = sessionTutors();
    list.unshift(tutor);
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(list));
  }
  /** seed + sesión; si un id coincide, gana el de la sesión. */
  function allTutors() {
    var byId = {};
    seedTutors().forEach(function (t) { byId[t.id] = t; });
    sessionTutors().forEach(function (t) { byId[t.id] = t; });
    return Object.keys(byId).map(function (k) { return byId[k]; });
  }
  function tutorById(id) {
    id = Number(id);
    var all = allTutors();
    for (var i = 0; i < all.length; i++) if (Number(all[i].id) === id) return all[i];
    return null;
  }
  function isSessionTutor(id) {
    return sessionTutors().some(function (t) { return Number(t.id) === Number(id); });
  }

  return {
    DAYS: DAYS, DAYS_FULL: DAYS_FULL, FLAG_CODES: FLAG_CODES, LEVEL_ORDER: LEVEL_ORDER,
    timeOf: timeOf, hourLabel: hourLabel, slotKey: slotKey, money: money, validMail: validMail,
    range: range, flagUrl: flagUrl,
    nextDateForWeekday: nextDateForWeekday, formatSlotDate: formatSlotDate, firstFreeSlot: firstFreeSlot,
    seedTutors: seedTutors, sessionTutors: sessionTutors, addSessionTutor: addSessionTutor,
    allTutors: allTutors, tutorById: tutorById, isSessionTutor: isSessionTutor
  };
})();








































































































































