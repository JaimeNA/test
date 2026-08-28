/**
 * Parla — helpers compartidos por las pantallas con calendario (perfil de
 * tutor y alta de tutor). Formato de horas, plata y mails: nada de estado.
 *
 * Los datos de los tutores los renderiza el server desde la base; acá no hay
 * copia en el cliente.
 */
window.Parla = (function () {
  "use strict";

  var DAYS_FULL = ["lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"];
  var LEVEL_ORDER = ["A1", "A2", "B1", "B2", "C1", "C2"];

  function timeOf(slot) {
    return String(Math.floor(slot / 2)).padStart(2, "0") + ":" + (slot % 2 ? "30" : "00");
  }
  function hourLabel(h) { return String(h).padStart(2, "0") + ":00"; }
  function slotKey(day, slot) { return day + "-" + slot; }
  function money(n) { return "$ " + Number(n || 0).toLocaleString("es-AR"); }
  function validMail(e) { return /^[^@\s]+@[^@\s]+\.[a-z]{2,}$/i.test(e || ""); }
  function range(a, b) { var r = [], lo = Math.min(a, b), hi = Math.max(a, b); for (var i = lo; i <= hi; i++) r.push(i); return r; }

  return {
    DAYS_FULL: DAYS_FULL, LEVEL_ORDER: LEVEL_ORDER,
    timeOf: timeOf, hourLabel: hourLabel, slotKey: slotKey,
    money: money, validMail: validMail, range: range
  };
})();
