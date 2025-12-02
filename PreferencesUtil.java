package com.adaptivetutor.util;

import java.util.prefs.Preferences;

/**
 * Wrapper over Java Preferences API for small settings.
 */
public final class PreferencesUtil {

    private static final String NODE = "adaptive_tutor";
    private static final String KEY_LAST_USERNAME = "last_username";

    private PreferencesUtil() {
    }

    public static void rememberUsername(String username) {
        Preferences.userRoot().node(NODE).put(KEY_LAST_USERNAME, username == null ? "" : username);
    }

    public static String getLastUsername() {
        return Preferences.userRoot().node(NODE).get(KEY_LAST_USERNAME, "");
    }
}

