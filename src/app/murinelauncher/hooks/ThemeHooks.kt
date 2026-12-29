package app.murinelauncher.hooks

import android.content.Context
import app.murinelauncher.theme.ThemeOverride

/**
 * Light or dark for the launcher, when the host has one choice for all its screens (droidtop: Settings > Appearance).
 * Murine's default follows the system.
 */
interface ThemeHooks {
    /** [ThemeOverride.THEME_SYSTEM], [ThemeOverride.THEME_LIGHT] or [ThemeOverride.THEME_DARK]. */
    fun choice(context: Context): Int

    /** Calls [onChange] whenever the choice changes, for as long as the process lives. */
    fun watch(context: Context, onChange: Runnable)

    /**
     * The host's colours for the home search bar (ARGB ints, opaque roles; the bar keeps its own alpha and shapes).
     * [outer] is the container behind the bar, [inner] the plate and circle on it, [text] the hint, [icon] the tint of
     * the controls the bar already tints.
     */
    data class SearchBarColors(val outer: Int, val inner: Int, val text: Int, val icon: Int)

    /**
     * Calls [onColors] with the colours now and whenever they change, on the main thread, until the returned
     * subscription is closed (the search bar closes it on detach). Null (the default) when the host has none: the bar
     * keeps its XML colours.
     */
    fun observeSearchBarColors(context: Context, onColors: (SearchBarColors) -> Unit): AutoCloseable? = null

    companion object {
        /** Murine on its own: the system's light or dark. */
        @JvmField
        val DEFAULT: ThemeHooks = object : ThemeHooks {
            override fun choice(context: Context) = ThemeOverride.THEME_SYSTEM
            override fun watch(context: Context, onChange: Runnable) = Unit
        }
    }
}
