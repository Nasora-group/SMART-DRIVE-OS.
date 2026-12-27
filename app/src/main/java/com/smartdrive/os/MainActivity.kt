package com.smartdrive.os

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextClock
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener, SensorEventListener {
    private val bg = Color.rgb(5, 7, 18)
    private val white = Color.rgb(244, 249, 255)
    private val muted = Color.rgb(164, 174, 198)
    private val blue = Color.rgb(0, 205, 255)
    private val green = Color.rgb(66, 225, 166)
    private var tts: TextToSpeech? = null
    private lateinit var status: TextView
    private lateinit var speedValue: TextView
    private lateinit var gpsStatus: TextView
    private lateinit var compassValue: TextView
    private lateinit var tripValue: TextView
    private lateinit var maxValue: TextView
    private var locationManager: LocationManager? = null
    private var lastLocation: Location? = null
    private var tripKm = 0.0
    private var maxSpeed = 0
    private var sensorManager: SensorManager? = null
    private var rotationSensor: Sensor? = null
    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val kmh = if (location.hasSpeed()) (location.speed * 3.6f).toInt().coerceAtLeast(0) else 0
            if (::speedValue.isInitialized) speedValue.text = kmh.toString()
            drivingScene?.setSpeed(kmh.toFloat())
            if (kmh > maxSpeed) maxSpeed = kmh
            if (::maxValue.isInitialized) maxValue.text = maxSpeed.toString() + " km/h"
            if (::gpsStatus.isInitialized) gpsStatus.text =
                if (location.accuracy <= 25f) "SIGNAL GPS STABLE" else "PRÉCISION GPS LIMITÉE"
            val previous = lastLocation
            if (previous != null) {
                val distance = previous.distanceTo(location).toDouble()
                if (distance in 2.0..1500.0) tripKm += distance / 1000.0
            }
            lastLocation = Location(location)
            if (::tripValue.isInitialized) tripValue.text = String.format(Locale.US, "%.1f km", tripKm)
        }
        @Deprecated("Android 8 compatibility")
        override fun onStatusChanged(provider: String?, state: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {
            if (::gpsStatus.isInitialized) gpsStatus.text = "RECHERCHE DU SIGNAL GPS"
        }
        override fun onProviderDisabled(provider: String) {
            if (::speedValue.isInitialized) speedValue.text = "--"
            drivingScene?.setSpeed(0f)
            if (::gpsStatus.isInitialized) gpsStatus.text = "GPS DÉSACTIVÉ"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        render()
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) tts?.setLanguage(Locale.FRANCE)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun panel(a: Int = Color.rgb(17, 27, 41), b: Int = Color.rgb(9, 16, 27), radius: Int = 16) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(87, 67, 139))
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            includeFontPadding = false
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private var appMenuVisible = false
    private var drivingScene: DrivingSceneView? = null

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(31, 13, 47), Color.rgb(9, 14, 34), Color.rgb(3, 7, 18)))
        }
        val sidebar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = panel(Color.rgb(40, 29, 91), Color.rgb(16, 20, 52), 20)
            setPadding(dp(7), dp(12), dp(7), dp(10))
        }
        val mark = text("S", 25f, white, true).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(186, 72, 255), Color.rgb(25, 190, 255))).apply { cornerRadius = dp(13).toFloat() }
        }
        sidebar.addView(mark, LinearLayout.LayoutParams(dp(43), dp(43)))
        sidebar.addView(sideButton("⌂", "ACCUEIL") { appMenuVisible = false; render() })
        sidebar.addView(sideButton("▦", "APPS") { appMenuVisible = true; render() })
        sidebar.addView(sideButton("⌖", "MAPS") { openApp("com.google.android.apps.maps") })
        sidebar.addView(sideButton("♫", "AUDIO") { openMusic() })
        sidebar.addView(sideButton("☎", "APPELS") { openDialer() })
        val fill = View(this)
        sidebar.addView(fill, LinearLayout.LayoutParams(1, 0, 1f))
        sidebar.addView(sideButton("⚙", "RÉGLAGES") { openSettings(Intent(android.provider.Settings.ACTION_SETTINGS)) })
        root.addView(sidebar, LinearLayout.LayoutParams(dp(66), -1).apply { rightMargin = dp(10) })

        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("SMART DRIVE", 17f, white, true))
        brand.addView(text(if (appMenuVisible) "CENTRE D’APPLICATIONS" else "HYUNDAI ELANTRA  •  COCKPIT", 9f, Color.rgb(237, 164, 255), true).apply { setPadding(0, dp(3), 0, 0) })
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("● CONNECTÉ", 9f, green, true).apply {
            background = panel(Color.rgb(20, 64, 62), Color.rgb(9, 31, 39), 18)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        })
        header.addView(TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "hh:mm"
            textSize = 25f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(dp(16), 0, dp(5), 0)
        })
        content.addView(header, LinearLayout.LayoutParams(-1, dp(48)))
        content.addView(View(this).apply { setBackgroundColor(Color.rgb(151, 65, 176)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(5); bottomMargin = dp(10) })

        if (appMenuVisible) {
            renderApps(content)
        } else {
            renderCockpit(content)
        }
        root.addView(content, LinearLayout.LayoutParams(0, -1, 1f))
        setContentView(root)
    }

    private fun sideButton(symbol: String, caption: String, action: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        isClickable = true
        isFocusable = true
        setOnClickListener { action() }
        addView(text(symbol, 24f, white, true).apply { gravity = Gravity.CENTER })
        addView(text(caption, 7f, Color.rgb(205, 203, 230), true).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
        setPadding(0, dp(11), 0, dp(11))
    }

    private fun renderCockpit(content: LinearLayout) {
        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

        val left = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val speedCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(38, 34, 91), Color.rgb(8, 17, 38), 20)
            setPadding(dp(10), dp(12), dp(10), dp(10))
        }
        speedCard.addView(text("VITESSE GPS", 10f, Color.rgb(189, 183, 255), true).apply { gravity = Gravity.CENTER })
        speedValue = text("--", 54f, white, true).apply { gravity = Gravity.CENTER }
        speedCard.addView(speedValue)
        speedCard.addView(text("km/h", 12f, blue, true).apply { gravity = Gravity.CENTER })
        gpsStatus = text("EN ATTENTE DU GPS", 8f, green, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(7), 0, 0) }
        speedCard.addView(gpsStatus)
        left.addView(speedCard, LinearLayout.LayoutParams(-1, 0, 1f))
        val distanceCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(31, 30, 69), Color.rgb(8, 16, 30), 16)
            setPadding(dp(8), dp(9), dp(8), dp(9))
        }
        distanceCard.addView(text("DISTANCE PARCOURUE", 8f, muted, true))
        tripValue = text("0.0 km", 22f, white, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0) }
        distanceCard.addView(tripValue)
        distanceCard.addView(text("GPS  •  TRAJET EN COURS", 7f, green, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0) })
        left.addView(distanceCard, LinearLayout.LayoutParams(-1, dp(95)).apply { topMargin = dp(8) })
        body.addView(left, LinearLayout.LayoutParams(0, -1, 0.82f).apply { rightMargin = dp(8) })

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(36, 22, 67), Color.rgb(4, 11, 24), 20)
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        drivingScene = DrivingSceneView(this).apply { setSpeed(0f) }
        center.addView(drivingScene, LinearLayout.LayoutParams(-1, 0, 1f))
        center.addView(text("HYUNDAI ELANTRA", 9f, Color.rgb(221, 181, 255), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(6))
        })
        body.addView(center, LinearLayout.LayoutParams(0, -1, 1.45f).apply { rightMargin = dp(8) })

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val clockCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(74, 31, 89), Color.rgb(14, 17, 42), 18)
        }
        clockCard.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "hh:mm"; textSize = 36f
            setTextColor(white); gravity = Gravity.CENTER
        })
        clockCard.addView(TextClock(this).apply {
            format24Hour = "EEE dd MMM yyyy"; format12Hour = "EEE dd MMM yyyy"
            textSize = 10f; setTextColor(Color.rgb(173, 207, 237)); gravity = Gravity.CENTER
        })
        right.addView(clockCard, LinearLayout.LayoutParams(-1, dp(105)))
        val media = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(Color.rgb(50, 27, 76), Color.rgb(6, 16, 32), 18)
            setPadding(dp(10), dp(10), dp(10), dp(8))
        }
        media.addView(text("♫  AUDIO", 10f, Color.rgb(255, 160, 225), true))
        media.addView(text("Aucune lecture en cours", 12f, white, true).apply { setPadding(0, dp(12), 0, dp(10)) })
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        controls.addView(mediaButton("◀◀") { mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
        controls.addView(mediaButton("▶ / ❚❚") { mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) })
        controls.addView(mediaButton("▶▶") { mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) })
        media.addView(controls)
        right.addView(media, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(8) })
        body.addView(right, LinearLayout.LayoutParams(0, -1, 1.0f))
        content.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        val menu = actionButton("▦   MENU APPLICATIONS", Color.rgb(0, 195, 255)) {
            appMenuVisible = true
            render()
        }
        content.addView(menu, LinearLayout.LayoutParams(dp(230), dp(43)).apply {
            gravity = Gravity.CENTER
            topMargin = dp(8)
        })
        val footer = text("SMART DRIVE OS  •  GPS  •  AUDIO", 8f, green, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(5), 0, 0) }
        content.addView(footer)
    }

    private class DrivingSceneView(context: android.content.Context) : View(context) {
        private val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 205, 255)
            strokeWidth = 4f
            style = Paint.Style.STROKE
            setShadowLayer(10f, 0f, 0f, Color.rgb(0, 150, 255))
        }
        private val carPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var speed = 0f
        private var phase = 0f
        private var lastFrame = 0L

        fun setSpeed(value: Float) {
            speed = value.coerceAtLeast(0f)
            if (speed <= 0.5f) {
                phase = phase % 1f
                invalidate()
            } else if (!isAttachedToWindow) invalidate() else invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val now = System.currentTimeMillis()
            val dt = if (lastFrame == 0L) 0f else ((now - lastFrame).coerceAtMost(50L) / 1000f)
            lastFrame = now

            canvas.drawColor(Color.rgb(5, 13, 27))
            val horizon = h * 0.48f
            val sky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(0f, 0f, 0f, horizon,
                    Color.rgb(55, 26, 91), Color.rgb(5, 13, 28), android.graphics.Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w, horizon, sky)

            val road = Path().apply {
                moveTo(w * 0.36f, horizon)
                lineTo(w * 0.64f, horizon)
                lineTo(w * 1.08f, h)
                lineTo(-w * 0.08f, h)
                close()
            }
            roadPaint.color = Color.rgb(17, 22, 42)
            canvas.drawPath(road, roadPaint)

            val horizonGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(188, 67, 255)
                strokeWidth = 2f
                setShadowLayer(12f, 0f, 0f, Color.BLUE)
            }
            canvas.drawLine(0f, horizon, w, horizon, horizonGlow)

            val motion = if (speed > 0.5f) (speed / 110f).coerceIn(0.06f, 1.8f) else 0f
            phase = (phase + dt * motion * 1.8f) % 1f
            for (i in 0..5) {
                val t = ((i / 6f) + phase) % 1f
                val y = horizon + (h - horizon) * t * t
                val half = w * (0.018f + 0.31f * t)
                val dashWidth = w * (0.006f + 0.018f * t)
                val dashHeight = h * (0.012f + 0.07f * t)
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (i % 2 == 0) Color.rgb(0, 205, 255) else Color.rgb(211, 75, 255)
                    setShadowLayer(8f, 0f, 0f, Color.rgb(137, 57, 255))
                }
                canvas.drawRoundRect(w / 2f - dashWidth / 2f, y, w / 2f + dashWidth / 2f, y + dashHeight, 8f, 8f, p)
                canvas.drawLine(w / 2f - half, y, w / 2f - half - dashWidth, y + dashHeight, linePaint)
                canvas.drawLine(w / 2f + half, y, w / 2f + half + dashWidth, y + dashHeight, linePaint)
            }

            // Stylized front view of the Elantra; gentle body motion follows vehicle speed.
            val bob = if (speed > 0.5f) kotlin.math.sin(now / 85.0).toFloat() * (speed / 110f).coerceAtMost(1f) * h * 0.006f else 0f
            val cx = w / 2f
            val carY = h * 0.69f + bob
            val carW = w * 0.47f
            val carH = h * 0.25f
            val bodyPath = Path().apply {
                moveTo(cx - carW * 0.48f, carY + carH * 0.76f)
                lineTo(cx - carW * 0.39f, carY + carH * 0.28f)
                quadTo(cx - carW * 0.31f, carY, cx - carW * 0.12f, carY - carH * 0.04f)
                lineTo(cx + carW * 0.12f, carY - carH * 0.04f)
                quadTo(cx + carW * 0.31f, carY, cx + carW * 0.39f, carY + carH * 0.28f)
                lineTo(cx + carW * 0.48f, carY + carH * 0.76f)
                quadTo(cx, carY + carH, cx - carW * 0.48f, carY + carH * 0.76f)
                close()
            }
            carPaint.shader = android.graphics.LinearGradient(0f, carY, 0f, carY + carH,
                Color.rgb(220, 237, 250), Color.rgb(49, 86, 123), android.graphics.Shader.TileMode.CLAMP)
            carPaint.setShadowLayer(12f, 0f, 5f, Color.rgb(174, 75, 255))
            canvas.drawPath(bodyPath, carPaint)
            carPaint.shader = null
            carPaint.clearShadowLayer()
            carPaint.color = Color.rgb(15, 31, 49)
            val windshield = Path().apply {
                moveTo(cx - carW * 0.29f, carY + carH * 0.29f)
                quadTo(cx - carW * 0.20f, carY + carH * 0.08f, cx, carY + carH * 0.08f)
                quadTo(cx + carW * 0.20f, carY + carH * 0.08f, cx + carW * 0.29f, carY + carH * 0.29f)
                lineTo(cx + carW * 0.33f, carY + carH * 0.55f)
                lineTo(cx - carW * 0.33f, carY + carH * 0.55f)
                close()
            }
            canvas.drawPath(windshield, carPaint)
            carPaint.color = Color.rgb(255, 87, 190)
            carPaint.setShadowLayer(8f, 0f, 0f, Color.BLUE)
            canvas.drawRoundRect(RectF(cx - carW * 0.43f, carY + carH * 0.58f, cx - carW * 0.28f, carY + carH * 0.68f), 6f, 6f, carPaint)
            canvas.drawRoundRect(RectF(cx + carW * 0.28f, carY + carH * 0.58f, cx + carW * 0.43f, carY + carH * 0.68f), 6f, 6f, carPaint)
            carPaint.clearShadowLayer()
            carPaint.color = Color.rgb(235, 244, 255)
            canvas.drawRoundRect(RectF(cx - carW * 0.08f, carY + carH * 0.67f, cx + carW * 0.08f, carY + carH * 0.72f), 5f, 5f, carPaint)

            if (speed > 0.5f && isAttachedToWindow) postInvalidateDelayed(33L)
        }
    }

    private fun quickApp(label: String, glyph: String, accent: Int, action: () -> Unit) = TextView(this).apply {
        text = "$glyph  $label"
        textSize = 10f
        gravity = Gravity.CENTER
        setTextColor(white)
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        background = panel(Color.rgb(48, 47, 112), Color.rgb(20, 25, 65), 12)
        isClickable = true
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = dp(4); rightMargin = dp(4) }
    }

    private fun renderApps(content: LinearLayout) {
        content.addView(text("TOUTES VOS APPLICATIONS", 12f, white, true).apply { setPadding(dp(3), dp(2), 0, dp(8)) })
        val scroll = android.widget.ScrollView(this)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.FRENCH) }
        val cols = 5
        apps.chunked(cols).forEach { rowApps ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowApps.forEach { info ->
                val appView = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = panel(Color.rgb(85, 39, 116), Color.rgb(19, 25, 62), 17)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                        if (launch != null) startActivity(launch) else info("Application indisponible.")
                    }
                }
                val icon = android.widget.ImageView(this).apply {
                    setImageDrawable(info.loadIcon(packageManager))
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                }
                appView.addView(icon, LinearLayout.LayoutParams(dp(47), dp(47)))
                appView.addView(text(info.loadLabel(packageManager).toString(), 9f, white, true).apply {
                    gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(dp(2), dp(6), dp(2), 0)
                })
                row.addView(appView, LinearLayout.LayoutParams(0, dp(105), 1f).apply {
                    leftMargin = dp(4); rightMargin = dp(4); bottomMargin = dp(8)
                })
            }
            repeat(cols - rowApps.size) { row.addView(View(this), LinearLayout.LayoutParams(0, dp(105), 1f)) }
            grid.addView(row)
        }
        if (apps.isEmpty()) grid.addView(text("Aucune application détectée.", 12f, muted))
        scroll.addView(grid)
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun actionButton(title: String, accent: Int, action: () -> Unit) = TextView(this).apply {
        text = title
        textSize = 10f
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setTextColor(Color.BLACK)
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(0, 214, 255), Color.rgb(186, 83, 255), accent)).apply { cornerRadius = dp(10).toFloat() }
        isClickable = true
        setOnClickListener { action() }
    }

    private fun tile(icon: String, title: String, detail: String, accent: Int, action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(11), dp(7), dp(7), dp(7))
            background = panel()
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }
        val glyph = TextView(this).apply {
            text = icon
            textSize = 21f
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(76, 43, 102), Color.rgb(13, 25, 39))).apply { cornerRadius = dp(10).toFloat() }
        }
        card.addView(glyph, LinearLayout.LayoutParams(dp(40), dp(39)))
        val labels = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        labels.addView(text(title, 10f, white, true).apply { maxLines = 1 })
        labels.addView(text(detail, 8f, muted).apply { setPadding(0, dp(4), 0, 0); maxLines = 1 })
        card.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(text("›", 20f, accent, true))
        return card
    }

    private fun mediaButton(caption: String, action: () -> Unit) = TextView(this).apply {
        text = caption
        textSize = 12f
        gravity = Gravity.CENTER
        setTextColor(white)
        background = panel(Color.rgb(27, 43, 61), Color.rgb(13, 22, 34), 9)
        isClickable = true
        setOnClickListener { action() }
        setPadding(dp(10), dp(7), dp(10), dp(7))
        val lp = LinearLayout.LayoutParams(-2, dp(30))
        lp.leftMargin = dp(6)
        layoutParams = lp
    }

    private fun openApp(packageName: String) {
        try {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
            if (launch == null) {
                info("Application non installée. Installez-la depuis le Play Store.")
                return
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        } catch (_: Exception) { info("Impossible d'ouvrir cette application.") }
    }

    private fun openMusic() {
        val candidates = listOf("com.spotify.music", "com.google.android.apps.youtube.music")
        val installed = candidates.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }
        if (installed != null) openApp(installed) else info("Installez Spotify ou YouTube Music pour écouter vos titres.")
    }

    private fun openDialer() = openSettings(Intent(Intent.ACTION_DIAL))
    private fun openContacts() = openSettings(Intent(Intent.ACTION_VIEW).setType("vnd.android.cursor.dir/contact"))
    private fun openSettings(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { info("Fonction indisponible sur cet autoradio.") }
    }

    private fun mediaKey(code: Int) {
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            val down = KeyEvent(KeyEvent.ACTION_DOWN, code)
            val up = KeyEvent(KeyEvent.ACTION_UP, code)
            audio.dispatchMediaKeyEvent(down)
            audio.dispatchMediaKeyEvent(up)
        } catch (_: Exception) { info("Aucun lecteur audio actif.") }
    }

    private fun volume(up: Boolean) {
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
    }

    private fun listen() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dites : Maps, Waze, musique, téléphone ou Bluetooth")
            }
            startActivityForResult(intent, 42)
        } catch (_: Exception) { info("Assistant vocal indisponible. Vérifiez le service vocal Android.") }
    }

    @Deprecated("Android 8 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 42 || resultCode != RESULT_OK) return
        val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()?.lowercase(Locale.FRENCH) ?: return
        when {
            "waze" in phrase -> openApp("com.waze")
            "spotify" in phrase || "musique" in phrase || "audio" in phrase -> openMusic()
            "téléphone" in phrase || "appel" in phrase -> openDialer()
            "contact" in phrase -> openContacts()
            "maps" in phrase || "navigation" in phrase || "itinéraire" in phrase -> openApp("com.google.android.apps.maps")
            "bluetooth" in phrase -> openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS))
            "paramètre" in phrase || "réglage" in phrase -> openSettings(Intent(android.provider.Settings.ACTION_SETTINGS))
            "volume" in phrase && ("plus" in phrase || "augmente" in phrase) -> volume(true)
            "volume" in phrase && ("moins" in phrase || "baisse" in phrase) -> volume(false)
            "pause" in phrase || "reprends" in phrase || "lecture" in phrase -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            else -> {
                status.text = "COMMANDE NON RECONNUE"
                tts?.speak("Je n'ai pas reconnu cette commande.", TextToSpeech.QUEUE_FLUSH, null, "drive-command")
            }
        }
    }

    private fun info(message: String) {
        if (::status.isInitialized) status.text = message.uppercase(Locale.FRENCH)
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onResume() {
        super.onResume()
        if (rotationSensor != null) sensorManager?.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        startGps()
    }

    override fun onPause() {
        locationManager?.removeUpdates(gpsListener)
        sensorManager?.unregisterListener(this)
        super.onPause()
    }

    private fun startGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 7)
            return
        }
        try {
            if (locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true) {
                locationManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, gpsListener)
                locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { gpsListener.onLocationChanged(it) }
                gpsStatus.text = "RECHERCHE DU SIGNAL GPS"
            } else gpsStatus.text = "ACTIVEZ LA LOCALISATION GPS"
        } catch (_: SecurityException) { gpsStatus.text = "AUTORISATION GPS REQUISE" }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == 7 && results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) startGps()
        else if (requestCode == 7) gpsStatus.text = "AUTORISATION GPS REFUSÉE"
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
        val matrix = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(matrix, event.values)
        SensorManager.getOrientation(matrix, orientation)
        var degrees = Math.toDegrees(orientation[0].toDouble()).toInt()
        degrees = (degrees + 360) % 360
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        val direction = directions[((degrees + 22) / 45) % 8]
        if (::compassValue.isInitialized) compassValue.text = "  $degrees°  $direction"
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onDestroy() {
        tts?.shutdown()
        super.onDestroy()
    }
}
