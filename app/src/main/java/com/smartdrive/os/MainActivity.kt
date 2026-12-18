package com.smartdrive.os

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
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
    private val bg = Color.rgb(5, 9, 16)
    private val white = Color.rgb(242, 248, 255)
    private val muted = Color.rgb(130, 150, 173)
    private val cyan = Color.rgb(0, 205, 255)
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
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

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun gradient(a: Int, b: Int, radius: Int, stroke: Int = 0): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply {
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            includeFontPadding = false
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun renderDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(13), dp(22), dp(10))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 15, 26), bg, Color.rgb(3, 7, 13)))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "S"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            background = gradient(cyan, Color.rgb(0, 112, 190), 13)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(46), dp(42)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brand.addView(text("SMART DRIVE", 18f, white, true))
        brand.addView(text("ELANTRA  •  CONNECTED COCKPIT", 9f, muted, true).apply {
            setPadding(0, dp(3), 0, 0)
        })
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val live = TextView(this).apply {
            text = "●  EN LIGNE"
            textSize = 9f
            setTextColor(Color.rgb(92, 232, 177))
            gravity = Gravity.CENTER
            background = gradient(Color.rgb(12, 45, 41), Color.rgb(8, 28, 30), 20, Color.rgb(24, 91, 78))
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        header.addView(live)
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "hh:mm"
            textSize = 25f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(dp(18), 0, dp(3), 0)
        }
        header.addView(clock)
        root.addView(header, LinearLayout.LayoutParams(-1, dp(48)))

        val rule = View(this).apply { setBackgroundColor(Color.rgb(28, 48, 69)) }
        root.addView(rule, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(9); bottomMargin = dp(12)
        })

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(19), dp(17), dp(19), dp(14))
            background = gradient(Color.rgb(14, 34, 54), Color.rgb(7, 15, 27), 22, Color.rgb(20, 83, 119))
        }
        hero.addView(text("HYUNDAI  /  ELANTRA 2013", 9f, cyan, true))
        hero.addView(text("PRENEZ LA\nROUTE.", 30f, white, true).apply {
            setPadding(0, dp(8), 0, 0)
            letterSpacing = 0.04f
        })
        hero.addView(text("Votre conduite. Votre univers.\nTout commence ici.", 11f, muted).apply {
            setPadding(0, dp(5), 0, 0)
        })
        hero.addView(CarArt(), LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = actionButton("⌖   DÉMARRER LA NAVIGATION", cyan, Color.BLACK) {
            openApp("com.google.android.apps.maps")
        }
        hero.addView(nav, LinearLayout.LayoutParams(-1, dp(43)))
        val voice = actionButton("✦   PARLER À L’ASSISTANT", Color.rgb(24, 42, 62), white) { listen() }
        hero.addView(voice, LinearLayout.LayoutParams(-1, dp(38)).apply { topMargin = dp(7) })
        status = text("SYSTÈME PRÊT", 8f, Color.rgb(104, 211, 190), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        hero.addView(status)
        body.addView(hero, LinearLayout.LayoutParams(0, -1, 0.88f).apply { rightMargin = dp(13) })

        val apps = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val first = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        first.addView(appTile("G", "GOOGLE MAPS", "Navigation GPS", cyan) {
            openApp("com.google.android.apps.maps")
        }, tileParams())
        first.addView(appTile("W", "WAZE", "Trafic en direct", Color.rgb(75, 210, 198)) {
            openApp("com.waze")
        }, tileParams().apply { leftMargin = dp(9) })
        first.addView(appTile("♫", "MUSIQUE", "Spotify & audio", Color.rgb(90, 220, 145)) {
            openApp("com.spotify.music")
        }, tileParams().apply { leftMargin = dp(9) })
        apps.addView(first, LinearLayout.LayoutParams(-1, 0, 1f))

        val second = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(9), 0, 0)
        }
        second.addView(appTile("☎", "TÉLÉPHONE", "Appels mains libres", Color.rgb(83, 213, 145)) {
            openSettings(Intent(Intent.ACTION_DIAL))
        }, tileParams())
        second.addView(appTile("ᛒ", "BLUETOOTH", "Audio & appareils", Color.rgb(105, 160, 255)) {
            openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }, tileParams().apply { leftMargin = dp(9) })
        second.addView(appTile("◉", "CAMÉRA", "Système d’origine", Color.rgb(183, 145, 255)) {
            info("La caméra de recul reste pilotée par le système d'origine de l'autoradio.")
        }, tileParams().apply { leftMargin = dp(9) })
        apps.addView(second, LinearLayout.LayoutParams(-1, 0, 1f))
        body.addView(apps, LinearLayout.LayoutParams(0, -1, 1.62f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3), dp(8), dp(3), 0)
        }
        footer.addView(text("SMART DRIVE OS  •  DRIVE SMARTER", 8f, muted, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        val settings = TextView(this).apply {
            text = "⚙  PARAMÈTRES"
            textSize = 9f
            setTextColor(Color.rgb(160, 183, 207))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(5), dp(7))
            setOnClickListener { openSettings(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }
        footer.addView(settings)
        root.addView(footer)
        setContentView(root)
    }

    private fun tileParams() = LinearLayout.LayoutParams(0, -1, 1f)

    private fun appTile(symbol: String, title: String, detail: String, accent: Int,
                        action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(11), dp(8), dp(10))
            background = gradient(Color.rgb(20, 31, 46), Color.rgb(10, 17, 28), 18,
                Color.rgb(35, 54, 76))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val icon = TextView(this).apply {
            text = symbol
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(accent)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            background = gradient(Color.rgb(27, 48, 68), Color.rgb(14, 27, 43), 13,
                Color.rgb(40, 66, 91))
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(43), dp(43)))
        val index = text("  •  LIVE", 7f, accent, true).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), 0, 0, 0)
        }
        row.addView(index)
        card.addView(row)
        card.addView(text(title, 13f, white, true).apply {
            setPadding(0, dp(12), 0, dp(4))
            maxLines = 1
        })
        card.addView(text(detail, 9f, muted).apply { maxLines = 1 })
        val accentLine = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accent, Color.TRANSPARENT))
        }
        card.addView(accentLine, LinearLayout.LayoutParams(dp(52), dp(2)).apply {
            topMargin = dp(11)
        })
        return card
    }

    private fun actionButton(value: String, color: Int, foreground: Int, action: () -> Unit) =
        TextView(this).apply {
            text = value
            textSize = 10f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(foreground)
            background = gradient(color, color, 12)
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    private inner class CarArt : View(this@MainActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.2f
            paint.color = Color.rgb(0, 190, 255)
            paint.strokeCap = Paint.Cap.ROUND
            val glow = Path().apply {
                moveTo(w * .10f, h * .70f)
                cubicTo(w * .17f, h * .65f, w * .19f, h * .48f, w * .34f, h * .43f)
                lineTo(w * .63f, h * .43f)
                cubicTo(w * .73f, h * .45f, w * .79f, h * .60f, w * .90f, h * .65f)
                lineTo(w * .94f, h * .75f)
                lineTo(w * .91f, h * .82f)
                lineTo(w * .12f, h * .82f)
                close()
            }
            canvas.drawPath(glow, paint)
            paint.strokeWidth = 1.3f
            paint.color = Color.rgb(72, 151, 205)
            val glass = Path().apply {
                moveTo(w * .28f, h * .60f)
                lineTo(w * .38f, h * .47f)
                lineTo(w * .61f, h * .47f)
                lineTo(w * .72f, h * .61f)
            }
            canvas.drawPath(glass, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.rgb(0, 205, 255)
            canvas.drawCircle(w * .28f, h * .81f, h * .065f, paint)
            canvas.drawCircle(w * .76f, h * .81f, h * .065f, paint)
            paint.color = Color.rgb(9, 19, 31)
            canvas.drawCircle(w * .28f, h * .81f, h * .035f, paint)
            canvas.drawCircle(w * .76f, h * .81f, h * .035f, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = Color.argb(90, 0, 190, 255)
            canvas.drawOval(w * .08f, h * .25f, w * .92f, h * .95f, paint)
            canvas.drawOval(w * .18f, h * .33f, w * .82f, h * .88f, paint)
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
