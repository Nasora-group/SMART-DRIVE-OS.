package com.smartdrive.os

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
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
    private val bg = Color.rgb(5, 9, 15)
    private val panel = Color.rgb(12, 19, 29)
    private val white = Color.rgb(241, 247, 253)
    private val muted = Color.rgb(122, 143, 164)
    private val blue = Color.rgb(0, 190, 255)
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    private lateinit var speedValue: TextView
    private lateinit var gpsStatus: TextView
    private var locationManager: LocationManager? = null
    private var gpsActive = false
    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val kmh = if (location.hasSpeed()) (location.speed * 3.6f).toInt() else 0
            if (::speedValue.isInitialized) speedValue.text = kmh.toString()
            if (::gpsStatus.isInitialized) gpsStatus.text = if (location.accuracy <= 35f) "GPS • SIGNAL STABLE" else "GPS • PRÉCISION LIMITÉE"
            if (::status.isInitialized) status.text = "VITESSE GPS ACTUALISÉE"
        }
        @Deprecated("API compatible Android 8")
        override fun onStatusChanged(provider: String?, state: Int, extras: android.os.Bundle?) {}
        override fun onProviderEnabled(provider: String) { if (::gpsStatus.isInitialized) gpsStatus.text = "GPS • RECHERCHE DU SIGNAL" }
        override fun onProviderDisabled(provider: String) {
            if (::speedValue.isInitialized) speedValue.text = "--"
            if (::gpsStatus.isInitialized) gpsStatus.text = "GPS • DÉSACTIVÉ"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        render()
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) tts?.setLanguage(Locale.FRANCE)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun shape(a: Int, b: Int, radius: Int, stroke: Int = 0) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply {
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            includeFontPadding = false
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(14), dp(24), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(10, 18, 29), bg, Color.rgb(3, 6, 11)))
        }

        // Top navigation bar
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val mark = TextView(this).apply {
            text = "S"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            background = shape(blue, Color.rgb(0, 105, 190), 12)
        }
        top.addView(mark, LinearLayout.LayoutParams(dp(40), dp(38)))
        val identity = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }
        identity.addView(label("SMART DRIVE", 16f, white, true))
        identity.addView(label("ELANTRA  /  INTELLIGENT COCKPIT", 8f, muted, true).apply {
            letterSpacing = .13f
            setPadding(0, dp(4), 0, 0)
        })
        top.addView(identity, LinearLayout.LayoutParams(0, -2, 1f))
        val connection = TextView(this).apply {
            text = "●  SYSTÈME ACTIF"
            textSize = 8f
            letterSpacing = .08f
            setTextColor(Color.rgb(99, 225, 181))
            gravity = Gravity.CENTER
            background = shape(Color.rgb(13, 43, 39), Color.rgb(9, 27, 29), 20, Color.rgb(25, 83, 72))
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        top.addView(connection)
        val clock = TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "hh:mm"
            textSize = 23f
            setTextColor(white)
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(dp(19), 0, 0, 0)
        }
        top.addView(clock)
        root.addView(top, LinearLayout.LayoutParams(-1, dp(42)))

        val divider = View(this).apply { setBackgroundColor(Color.rgb(30, 47, 65)) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(10); bottomMargin = dp(12)
        })

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        // Main hero area
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(15))
            background = shape(Color.rgb(17, 35, 53), Color.rgb(8, 15, 25), 22, Color.rgb(25, 77, 108))
        }
        val eyebrow = label("HYUNDAI  •  ELANTRA 2013", 9f, blue, true).apply { letterSpacing = .12f }
        hero.addView(eyebrow)
        hero.addView(label("LA ROUTE\nVOUS ATTEND.", 29f, white, true).apply {
            letterSpacing = -.025f
            setPadding(0, dp(8), 0, 0)
        })
        hero.addView(label("Votre univers de conduite, prêt à démarrer.", 10f, muted).apply {
            setPadding(0, dp(6), 0, 0)
        })
        hero.addView(CarArt(), LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(3); bottomMargin = dp(4)
        })
        val nav = TextView(this).apply {
            text = "⌖     LANCER LA NAVIGATION      →"
            textSize = 10f
            letterSpacing = .04f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.BLACK)
            background = shape(Color.rgb(47, 211, 255), Color.rgb(0, 151, 221), 12)
            isClickable = true
            isFocusable = true
            setOnClickListener { openApp("com.google.android.apps.maps") }
        }
        hero.addView(nav, LinearLayout.LayoutParams(-1, dp(42)))
        val voiceRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3), dp(9), dp(3), 0)
            isClickable = true
            setOnClickListener { listen() }
        }
        voiceRow.addView(label("✦", 17f, blue, true))
        voiceRow.addView(label("  ASSISTANT VOCAL", 9f, white, true))
        voiceRow.addView(label("  •  Touchez pour parler", 8f, muted))
        voiceRow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        voiceRow.addView(label("MIC  ↗", 8f, blue, true))
        hero.addView(voiceRow)
        content.addView(hero, LinearLayout.LayoutParams(0, -1, 1.12f).apply {
            rightMargin = dp(14)
        })

        // Right-hand application panel
        val side = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(1), dp(1), 0)
        }
        val sideHead = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        sideHead.addView(label("VOS APPLICATIONS", 10f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        sideHead.addView(label("ACCÈS RAPIDE  /  06", 7f, muted, true))
        side.addView(sideHead, LinearLayout.LayoutParams(-1, dp(23)))

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(tile("⌖", "MAPS", "Navigation GPS", blue) {
            openApp("com.google.android.apps.maps")
        }, tileParams())
        row1.addView(tile("➤", "WAZE", "Trafic en direct", Color.rgb(71, 213, 201)) {
            openApp("com.waze")
        }, tileParams().apply { leftMargin = dp(10) })
        side.addView(row1, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(9) })

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(tile("♫", "MUSIQUE", "Spotify & audio", Color.rgb(100, 221, 151)) {
            openApp("com.spotify.music")
        }, tileParams())
        row2.addView(tile("☎", "TÉLÉPHONE", "Appels mains libres", Color.rgb(91, 207, 155)) {
            openSettings(Intent(Intent.ACTION_DIAL))
        }, tileParams().apply { leftMargin = dp(10) })
        side.addView(row2, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) })

        val row3 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row3.addView(tile("ᛒ", "BLUETOOTH", "Audio & appareils", Color.rgb(113, 166, 255)) {
            openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
        }, tileParams())
        row3.addView(tile("◉", "CAMÉRA", "Système d'origine", Color.rgb(185, 153, 255)) {
            info("La caméra de recul reste gérée par le système d'origine de l'autoradio.")
        }, tileParams().apply { leftMargin = dp(10) })
        side.addView(row3, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(10) })

        content.addView(side, LinearLayout.LayoutParams(0, -1, 1f))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        // Footer
        val footer = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(3), dp(9), dp(2), 0)
        }
        footer.addView(label("SMART DRIVE OS", 8f, muted, true))
        footer.addView(label("   /   DRIVE WITH CONFIDENCE", 8f, Color.rgb(76, 101, 126)))
        footer.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        status = label("PRÊT À PRENDRE LA ROUTE", 8f, Color.rgb(99, 205, 173), true)
        footer.addView(status)
        val settings = TextView(this).apply {
            text = "   ⚙  PARAMÈTRES"
            textSize = 8f
            setTextColor(Color.rgb(165, 186, 207))
            gravity = Gravity.CENTER
            setOnClickListener { openSettings(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        }
        footer.addView(settings)
        root.addView(footer)
        setContentView(root)
    }

    private fun tileParams() = LinearLayout.LayoutParams(0, -1, 1f)

    private fun tile(iconText: String, title: String, detail: String, accent: Int,
                     action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), dp(10), dp(8), dp(9))
            background = shape(Color.rgb(20, 31, 45), Color.rgb(10, 17, 27), 17, Color.rgb(34, 52, 71))
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val glyph = TextView(this).apply {
            text = iconText
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = shape(Color.rgb(27, 47, 65), Color.rgb(15, 27, 41), 12)
        }
        top.addView(glyph, LinearLayout.LayoutParams(dp(39), dp(37)))
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(label("↗", 12f, accent, true))
        card.addView(top)
        card.addView(label(title, 11f, white, true).apply {
            setPadding(0, dp(10), 0, dp(4))
            letterSpacing = .025f
            maxLines = 1
        })
        card.addView(label(detail, 8f, muted).apply { maxLines = 1 })
        card.addView(View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(accent, Color.TRANSPARENT))
        }, LinearLayout.LayoutParams(dp(42), dp(2)).apply { topMargin = dp(9) })
        return card
    }

    private inner class CarArt : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            // Soft horizon and road rings
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1f
            p.color = Color.argb(38, 0, 190, 255)
            canvas.drawOval(w * .10f, h * .20f, w * .91f, h * 1.12f, p)
            canvas.drawOval(w * .20f, h * .30f, w * .81f, h * .98f, p)
            p.color = Color.argb(90, 0, 190, 255)
            p.strokeWidth = 1.4f
            canvas.drawLine(w * .06f, h * .88f, w * .94f, h * .88f, p)

            // Car silhouette
            val body = Path().apply {
                moveTo(w * .08f, h * .70f)
                cubicTo(w * .13f, h * .64f, w * .19f, h * .63f, w * .25f, h * .61f)
                lineTo(w * .35f, h * .43f)
                cubicTo(w * .40f, h * .35f, w * .48f, h * .34f, w * .60f, h * .37f)
                cubicTo(w * .69f, h * .39f, w * .73f, h * .49f, w * .79f, h * .59f)
                lineTo(w * .90f, h * .64f)
                cubicTo(w * .94f, h * .67f, w * .95f, h * .73f, w * .94f, h * .79f)
                lineTo(w * .09f, h * .79f)
                close()
            }
            p.style = Paint.Style.FILL
            p.shader = android.graphics.LinearGradient(0f, h * .35f, 0f, h * .82f,
                intArrayOf(Color.rgb(35, 83, 111), Color.rgb(8, 22, 36), Color.rgb(4, 11, 19)),
                null, android.graphics.Shader.TileMode.CLAMP)
            canvas.drawPath(body, p)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2.2f
            p.strokeJoin = Paint.Join.ROUND
            p.color = Color.rgb(0, 195, 255)
            canvas.drawPath(body, p)

            val glass = Path().apply {
                moveTo(w * .29f, h * .60f)
                lineTo(w * .38f, h * .44f)
                cubicTo(w * .43f, h * .39f, w * .54f, h * .39f, w * .61f, h * .42f)
                lineTo(w * .71f, h * .60f)
                close()
            }
            p.color = Color.rgb(82, 170, 211)
            p.strokeWidth = 1.3f
            canvas.drawPath(glass, p)
            p.style = Paint.Style.STROKE
            p.color = Color.rgb(0, 207, 255)
            p.strokeWidth = 2.4f
            canvas.drawLine(w * .10f, h * .72f, w * .20f, h * .72f, p)
            canvas.drawLine(w * .83f, h * .72f, w * .92f, h * .72f, p)

            p.style = Paint.Style.FILL
            p.color = Color.rgb(3, 8, 14)
            canvas.drawCircle(w * .27f, h * .79f, h * .105f, p)
            canvas.drawCircle(w * .75f, h * .79f, h * .105f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f
            p.color = Color.rgb(0, 190, 255)
            canvas.drawCircle(w * .27f, h * .79f, h * .075f, p)
            canvas.drawCircle(w * .75f, h * .79f, h * .075f, p)
            p.strokeWidth = 1f
            p.color = Color.rgb(90, 130, 157)
            canvas.drawCircle(w * .27f, h * .79f, h * .035f, p)
            canvas.drawCircle(w * .75f, h * .79f, h * .035f, p)
        }
    }

    private fun openApp(pkg: String) {
        try {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent == null) {
                Toast.makeText(this, "Cette application n'est pas installée.", Toast.LENGTH_SHORT).show()
                return
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Impossible d'ouvrir cette application.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { Toast.makeText(this, "Réglage indisponible.", Toast.LENGTH_SHORT).show() }
    }

    private fun info(message: String) {
        if (::status.isInitialized) status.text = message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun listen() {
        try {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dites : ouvre Maps, Waze, musique ou téléphone")
            }
            startActivityForResult(i, 42)
        } catch (_: Exception) { info("Reconnaissance vocale indisponible sur cet autoradio.") }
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
                if (::status.isInitialized) status.text = "COMMANDE NON RECONNUE"
                tts?.speak("Je n'ai pas reconnu cette commande.", TextToSpeech.QUEUE_FLUSH, null, "drive-command")
            }
        }
    }

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
