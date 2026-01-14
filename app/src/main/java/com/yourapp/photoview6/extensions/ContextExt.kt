package com.yourapp.photoview6.extensions
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
fun Context.getStringSafe(@StringRes resId: Int): String {
    return try {
        getString(resId)
    } catch (e: Resources.NotFoundException) {
        "String not found"
    }
}
fun Context.getStringSafe(@StringRes resId: Int, vararg formatArgs: Any): String {
    return try {
        getString(resId, *formatArgs)
    } catch (e: Resources.NotFoundException) {
        "String not found"
    }
}
fun Context.isDarkTheme(): Boolean {
    return resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
}
fun Context.getThemeColor(colorResId: Int): Int {
    return resources.getColor(colorResId, theme)
}