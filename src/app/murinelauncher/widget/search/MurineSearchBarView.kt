package app.murinelauncher.widget.search

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.speech.RecognizerIntent
import android.util.AttributeSet
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import app.murinelauncher.hooks.MurineHooks
import app.murinelauncher.hooks.ThemeHooks
import com.android.app.animation.Interpolators
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherConstants
import com.android.launcher3.LauncherPrefChangeListener
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.R
import com.android.launcher3.views.ActivityContext

/**
 * Material You QPR3-style search bar for the Murine launcher.
 */
class MurineSearchBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val searchLogo: ImageView
    private val searchHint: TextView
    private val micButton: ImageButton
    private val lensButton: ImageButton
    private val assistantSearchButton: ImageButton
    private val searchPlate: View
    private val searchPrompt: String

    private val containerBg: View
    private val barBg: View
    private val circleBg: View

    // Retain the XML tint state, not a second palette. Standalone Murine keeps this even
    // if a previously attached embedding changes or supplies no palette.
    private val nativeBackgroundTints: List<ColorStateList?>
    private val nativeIconTints: List<ColorStateList?>
    private val nativeHintColors: ColorStateList

    init {
        SearchProvider.load(context)
        clipChildren = false
        clipToPadding = false
        LayoutInflater.from(context).inflate(R.layout.murine_search_bar, this, true)
        searchPrompt = context.resources.getString(R.string.murine_voice_search_prompt)

        containerBg = findViewById<View>(R.id.murine_search_container_bg)
        barBg = findViewById<View>(R.id.murine_search_bar_bg)
        circleBg = findViewById<View>(R.id.murine_search_circle_bg)

        searchLogo = findViewById(R.id.murine_search_logo)
        searchHint = findViewById(R.id.murine_search_hint)
        micButton = findViewById(R.id.murine_search_mic_btn)
        lensButton = findViewById(R.id.murine_search_lens_btn)
        assistantSearchButton = findViewById(R.id.murine_assistant_search_btn)
        searchPlate = findViewById(R.id.murine_search_plate)
        nativeBackgroundTints = listOf(containerBg, barBg, circleBg).map { it.backgroundTintList }
        nativeIconTints = listOf(searchLogo, micButton, lensButton, assistantSearchButton).map { it.imageTintList }
        nativeHintColors = searchHint.textColors

        refreshProvider()
        setupClickListeners()
    }

    private fun updateHint() {
        searchHint.text = if (SearchProvider.current == SearchProvider.CUSTOM)
            context.getString(R.string.murine_search_hint_generic)
        else context.getString(
            R.string.murine_search_hint_provider,
            SearchProvider.current.displayName
        )
    }

    private fun setupClickListeners() {
        // Tapping the search plate or the circle search button opens search
        val searchClickListener = OnClickListener { openSearch() }
        searchPlate.setOnClickListener(searchClickListener)
        assistantSearchButton.setOnClickListener { openAssistant() }
        searchLogo.setOnClickListener(searchClickListener)
        searchHint.setOnClickListener(searchClickListener)
        micButton.setOnClickListener { openVoiceSearch() }
        lensButton.setOnClickListener { openLensOrVisualSearch() }
    }

    /** The bar opens the launcher's one search (MurineHooks.search; droidtop's, where the web is one row, [WebSearch]). */
    private fun openSearch() {
        MurineHooks.search.open(ActivityContext.lookupContext<Launcher>(context), null)
    }

    private fun openVoiceSearch() {
        if (SearchBarConfig.SEARCH_MICBUTTON_TTS) {
            val launcher = ActivityContext.lookupContext<Launcher>(context)
            // Use system voice recognizer (TTS default) instead of Google Assistant
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, searchPrompt);
                    //addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                launcher.startActivityForResult(intent, LauncherConstants.ActivityCodes.REQUEST_TTS_WEB_SEARCH)
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "No speech recognizer found", e)
            }
        } else {
            openAssistant()
        }
    }

    private fun openAssistant() {
        try {
            val intent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No voice command activity found", e)
            try {
                val intent = Intent(Intent.ACTION_ASSIST).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e2: ActivityNotFoundException) {
                try {
                    val intent = Intent(RecognizerIntent.ACTION_WEB_SEARCH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (e3: ActivityNotFoundException) {
                    Log.w(TAG, "No assistant found", e2)
                }
            }
        }
    }

    private fun openLensOrVisualSearch() {
        try {
            val intent = Intent("com.google.vr.apps.ornament.app.lens.LensLauncherActivity").apply {
                setPackage("com.google.ar.lens")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            try {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("google://lens")
                    component = ComponentName(
                        "com.google.android.googlequicksearchbox",
                        "com.google.android.apps.search.lens.LensExportedActivity"
                    )
                    putExtra("LensHomescreenShortcut", true)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (e2: ActivityNotFoundException) {
                try {
                    // Fallback: try the camera
                    val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (e3: ActivityNotFoundException) {
                    Log.w(TAG, "No visual search or camera found", e2)
                }
            }
        }
    }

    /**
     * Call this when the search provider or QSB config changes to refresh the UI.
     */
    fun refreshProvider() {
        SearchProvider.load(context)
        searchLogo.setImageResource(SearchProvider.current.iconRes)
        lensButton.visibility = if (LauncherPrefs.QSB_SHOW_LENS.get(context)) View.VISIBLE else View.GONE
        updateHint()
        var alpha = LauncherPrefs.QSB_ALPHA.get(context) / 100f
        val alphaLayer1 = DECELERATE_OUTER.getInterpolation(alpha)
        val innerAlpha = alpha * DECELERATE_INNER.getInterpolation(alpha)

        this.alpha = 1f * Interpolators.DECELERATE.getInterpolation(alpha)
        containerBg.alpha = alphaLayer1
        barBg.alpha = innerAlpha
        circleBg.alpha = innerAlpha
    }

    private val prefListener = LauncherPrefChangeListener { key ->
        when (key) {
            LauncherPrefs.QSB_SEARCH_PROVIDER.sharedPrefKey,
            LauncherPrefs.QSB_SHOW_LENS.sharedPrefKey,
            LauncherPrefs.QSB_ALPHA.sharedPrefKey -> {
                post { refreshProvider() }
            }
        }
    }

    private val colorBinding = SearchBarColorBinding<ThemeHooks.SearchBarColors>(
        onColor = { colors -> if (isAttachedToWindow) applyHostColors(colors) },
        onFallback = { restoreNativeColors() },
    )

    private fun applyHostColors(colors: ThemeHooks.SearchBarColors) {
        // Backgrounds are the XML shapes (corners kept); tint only recolours them. Alpha stays the bar's own.
        for (bg in arrayOf(containerBg to colors.outer, barBg to colors.inner, circleBg to colors.inner)) {
            val (view, color) = bg
            if (view.background == null) continue
            view.backgroundTintList = ColorStateList.valueOf(color)
        }
        searchHint.setTextColor(ColorStateList.valueOf(colors.text))
        listOf(searchLogo, micButton, lensButton, assistantSearchButton).forEachIndexed { index, icon ->
            // Only controls that are tinted by the layout; the provider icon selection stays untouched.
            if (nativeIconTints[index] != null) icon.imageTintList = ColorStateList.valueOf(colors.icon)
        }
    }

    private fun restoreNativeColors() {
        listOf(containerBg, barBg, circleBg).forEachIndexed { index, view ->
            view.backgroundTintList = nativeBackgroundTints[index]
        }
        searchHint.setTextColor(nativeHintColors)
        listOf(searchLogo, micButton, lensButton, assistantSearchButton).forEachIndexed { index, icon ->
            icon.imageTintList = nativeIconTints[index]
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        colorBinding.attach { observer -> MurineHooks.theme.observeSearchBarColors(context, observer) }
        LauncherPrefs.get(context).addListener(
            prefListener,
            LauncherPrefs.QSB_SEARCH_PROVIDER,
            LauncherPrefs.QSB_SHOW_LENS
        )
    }

    override fun onDetachedFromWindow() {
        colorBinding.detach()
        super.onDetachedFromWindow()
        LauncherPrefs.get(context).removeListener(
            prefListener,
            LauncherPrefs.QSB_SEARCH_PROVIDER,
            LauncherPrefs.QSB_SHOW_LENS
        )
    }

    companion object {
        val DECELERATE_OUTER: Interpolator = DecelerateInterpolator(0.8f)
        val DECELERATE_INNER: Interpolator = DecelerateInterpolator(0.9f)
        const val TAG = "MurineSearchBar"
    }
}
