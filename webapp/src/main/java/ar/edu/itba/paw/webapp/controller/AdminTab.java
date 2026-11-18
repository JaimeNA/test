package ar.edu.itba.paw.webapp.controller;

import java.util.Locale;

/** The tabs of the admin panel; the {@code tab} request parameter is the lower-case name. */
public enum AdminTab {
    REPORTS, CERTIFICATES, ADMINS;

    public String getParam() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** An unknown value throws, which Spring turns into a 400. */
    public static AdminTab fromParam(final String param) {
        for (final AdminTab tab : values()) {
            if (tab.getParam().equals(param)) {
                return tab;
            }
        }
        throw new IllegalArgumentException("Unknown admin tab: " + param);
    }
}
