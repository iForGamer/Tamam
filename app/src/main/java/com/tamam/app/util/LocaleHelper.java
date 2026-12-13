package com.tamam.app.util;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

public final class LocaleHelper {

    private LocaleHelper() {
    }

    public static Locale locale(Context context) {
        return Locale.forLanguageTag(new Prefs(context).getLanguage());
    }

    public static Context localized(Context context) {
        Configuration configuration =
                new Configuration(context.getResources().getConfiguration());
        configuration.setLocale(locale(context));
        return context.createConfigurationContext(configuration);
    }
}
