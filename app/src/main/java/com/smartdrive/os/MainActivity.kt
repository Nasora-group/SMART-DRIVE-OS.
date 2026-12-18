package com.smartdrive.os

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(6, 10, 17)
    private val panel = Color.rgb(14, 21, 32)
    private val blue = Color.rgb(0, 190, 255)
    private val muted = Color.rgb(135, 154, 174)
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        renderDashboard()
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.FRANCE)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                statusSafe("Voix française indisponible")
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int, stroke: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
            includeFontPadding = false
        }
    }

    private fun renderDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(14))
            setBackgroundColor(bg)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(12))
        }

        val mark = TextView(this).apply {
            text = "S"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            background = rounded(blue, 12)
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(42))
        }
        header.addView(mark)

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brand.addView(label("SMART DRIVE", 19f, Color.WHITE, true))
        brand.addView(label("OS  /  ELANTRA EDITION", 9f, muted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))

        val live = TextView(this).apply {
            text = "●  SYSTÈME ACTIF"
            textSize = 10f
            setTextColor(Color.rgb(78, 220, 165))
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(13, 37, 35), 18, Color.rgb(25, 86, 72))
            setPadding(dp(12), dp(9), dp(12), dp(9))
        }
        header.addView(live)
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "hh:mm"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(18), 0, 0, 0)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        header.addView(clock)
        root.addView(header)

        val divider = View(this).apply { setBackgroundColor(Color.rgb(31, 45, 61)) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))

        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(14), 0, 0)
        }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(22), dp(20), dp(22), dp(18))
            background = rounded(Color.rgb(12, 23, 36), 22, Color.rgb(22, 67, 93))
        }
        hero.addView(label("VOTRE COCKPIT", 10f, blue, true))
        val title = label("BON\nVOYAGE.", 34f, Color.WHITE, true).apply {
            setPadding(0, dp(12), 0, dp(8))
        }
        hero.addView(title)
        hero.addView(label("Tout votre univers\nautomobile, au même endroit.", 13f, muted))
        val line = View(this).apply { setBackgroundColor(Color.rgb(0, 113, 164)) }
        hero.addView(line, LinearLayout.LayoutParams(dp(54), dp(3)).apply { topMargin = dp(18); bottomMargin = dp(16) })

        val nav = actionButton("LANCER LA NAVIGATION", blue) {
            openApp("com.google.android.apps.maps")
        }
        hero.addView(nav, LinearLayout.LayoutParams(-1, dp(48)))
        val voice = actionButton("✦   ASSISTANT VOCAL", Color.rgb(34, 52, 72)) { listen() }
        hero.addView(voice, LinearLayout.LayoutParams(-1, dp(44)).apply { topMargin = dp(9) })

        status = label("PRÊT À PRENDRE LA ROUTE", 9f, muted, true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(14), 0, 0)
        }
        hero.addView(status)

        body.addView(hero, LinearLayout.LayoutParams(0, -1, 0.92f).apply { rightMargin = dp(14) })

        val apps = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(appTile("01", "MAPS", "Navigation GPS", blue) {
            openApp("com.google.android.apps.maps")
        }, tileParams())
        row1.addView(appTile("02", "WAZE", "Trafic en direct", Color.rgb(65, 202, 190)) {
            openApp("com.waze")
        }, tileParams().apply { leftMargin = dp(10) })
        row1.addView(appTile("03", "MUSIC", "Spotify & audio", Color.rgb(80, 210, 135)) {
            openApp("com.spotify.music")
        }, tileParams().apply { leftMargin = dp(10) })
        apps.addView(row1, LinearLayout.LayoutParams(-1, 0, 1f))

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(10), 0, 0)
        }
        row2.addView(appTile("04", "TÉLÉPHONE", "Appels mains libres", Color.rgb(60, 205, 130)) {
            openSettings(Intent(Intent.ACTION_DIAL))
        }, tileParams())
        row2.addView(appTile("05", "BLUETOOTH", "Connexion audio", Color.rgb(90, 150, 255)) {
            openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }, tileParams().apply { leftMargin = dp(10) })
        row2.addView(appTile("06", "CAMÉRA", "Système d'origine", Color.rgb(190, 145, 255)) {
            info("La caméra de recul reste pilotée par le système d'origine de l'autoradio.")
        }, tileParams().apply { leftMargin = dp(10) })
        apps.addView(row2, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(apps, LinearLayout.LayoutParams(0, -1, 1.72f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(10), dp(4), 0)
        }
        footer.addView(label("SMART DRIVE OS", 9f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(label("HYUNDAI  •  CONNECTED EXPERIENCE", 9f, Color.rgb(74, 94, 116), true))
        val settings = TextView(this).apply {
            text = "  ⚙  RÉGLAGES"
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), 0, dp(8))
            setOnClickListener { openSettings(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }
        footer.addView(settings)
        root.addView(footer)

        setContentView(root)
    }

    private fun tileParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(0, -1, 1f)

    private fun appTile(number: String, name: String, detail: String, accent: Int, action: () -> Unit): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(12), dp(12))
            background = rounded(panel, 18, Color.rgb(34, 48, 65))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dot = View(this).apply {
            background = rounded(accent, 5)
        }
        top.addView(dot, LinearLayout.LayoutParams(dp(7), dp(7)))
        top.addView(label("  $number", 9f, muted, true))
        tile.addView(top)
        tile.addView(label(name, 17f, Color.WHITE, true).apply {
            setPadding(0, dp(13), 0, dp(5))
        })
        tile.addView(label(detail, 10f, muted))
        tile.addView(View(this).apply { setBackgroundColor(accent) },
            LinearLayout.LayoutParams(dp(30), dp(2)).apply { topMargin = dp(13) })
        return tile
    }

    private fun actionButton(text: String, color: Int, action: () -> Unit): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 11f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = rounded(color, 12)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
    }

    private fun openApp(packageName: String) {
        try {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch == null) {
                Toast.makeText(this, "Cette application n'est pas installée.", Toast.LENGTH_SHORT).show()
                return
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } catch (_: Exception) {
            Toast.makeText(this, "Impossible d'ouvrir cette application.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { Toast.makeText(this, "Réglage indisponible.", Toast.LENGTH_SHORT).show() }
    }

    private fun info(message: String) {
        statusSafe(message)
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun statusSafe(message: String) {
        if (::status.isInitialized) status.text = message
    }

    private fun listen() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dites : ouvre Maps, Waze, musique ou téléphone")
            }
            startActivityForResult(intent, 42)
        } catch (_: Exception) {
            info("Reconnaissance vocale indisponible sur cet autoradio.")
        }
    }

    @Deprecated("API compatible Android 8")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.lowercase(Locale.FRENCH) ?: return
        when {
            "waze" in phrase -> openApp("com.waze")
            "spotify" in phrase || "musique" in phrase -> openApp("com.spotify.music")
            "téléphone" in phrase || "appel" in phrase -> openSettings(Intent(Intent.ACTION_DIAL))
            "maps" in phrase || "navigation" in phrase || "itinéraire" in phrase -> openApp("com.google.android.apps.maps")
            "bluetooth" in phrase -> openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
            else -> {
                statusSafe("Commande non reconnue : $phrase")
                tts?.speak("Je n'ai pas reconnu cette commande.", TextToSpeech.QUEUE_FLUSH, null, "drive-command")
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
