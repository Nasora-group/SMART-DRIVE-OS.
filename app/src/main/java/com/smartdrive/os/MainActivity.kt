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
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(7), dp(10), dp(7))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(4, 8, 22), Color.rgb(7, 13, 31), Color.rgb(3, 6, 16)))
        }
        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(text("SMART DRIVE OS", 15f, white, true))
        brand.addView(text(if (appMenuVisible) "APPLICATIONS" else "HYUNDAI ELANTRA  •  DRIVE COCKPIT", 8f, Color.rgb(93, 196, 255), true).apply { setPadding(0, dp(2), 0, 0) })
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("● GPS", 8f, green, true).apply { setPadding(dp(7), dp(5), dp(7), dp(5) ) })
        header.addView(text("◈  BT", 8f, Color.rgb(115, 190, 255), true).apply { setPadding(dp(7), dp(5), dp(7), dp(5)) })
        header.addView(text("◉  LTE", 8f, Color.rgb(180, 156, 255), true).apply { setPadding(dp(7), dp(5), dp(7), dp(5)) })
        header.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "hh:mm"
            textSize = 19f; setTextColor(white)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(dp(10), 0, dp(10), 0)
        })
        header.addView(TextView(this).apply {
            text = if (appMenuVisible) "⌂" else "▦"
            textSize = 20f; gravity = Gravity.CENTER
            setTextColor(white)
            background = panel(Color.rgb(28, 54, 91), Color.rgb(13, 22, 46), 10)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            setOnClickListener { appMenuVisible = !appMenuVisible; render() }
        })
        root.addView(header, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(0, 202, 255), Color.rgb(111, 91, 255), Color.rgb(225, 73, 191)))
        }, LinearLayout.LayoutParams(-1, dp(2)).apply { topMargin = dp(4); bottomMargin = dp(8) })
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        if (appMenuVisible) renderApps(content) else renderCockpit(content)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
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
        val dashboard = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        // Left: navigation preview, route and trip data.
        val mapCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(Color.rgb(13, 25, 53), Color.rgb(4, 9, 22), 20)
            setPadding(dp(8), dp(7), dp(8), dp(7))
        }
        val mapTitle = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        mapTitle.addView(text("⌖  NAVIGATION", 9f, Color.rgb(104, 195, 255), true), LinearLayout.LayoutParams(0, -2, 1f))
        mapTitle.addView(text("APERÇU", 7f, muted, true))
        mapCard.addView(mapTitle)
        mapCard.addView(MapPreviewView(this).apply {
            setOnClickListener { openApp("com.google.android.apps.maps") }
        }, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(4) })
        mapCard.addView(text("Prochaine direction  •  Maps", 8f, muted, true).apply { setPadding(dp(3), dp(5), 0, 0) })
        dashboard.addView(mapCard, LinearLayout.LayoutParams(0, -1, 1.05f).apply { rightMargin = dp(7) })

        // Center: speed readout and animated vehicle / road.
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(12, 24, 51), Color.rgb(3, 8, 21), 20)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }
        val statusRow = LinearLayout(this).apply { gravity = Gravity.CENTER }
        statusRow.addView(text("P", 8f, muted, true).apply { setPadding(dp(5), 0, dp(5), 0) })
        statusRow.addView(text("R", 8f, muted, true).apply { setPadding(dp(5), 0, dp(5), 0) })
        statusRow.addView(text("N", 8f, muted, true).apply { setPadding(dp(5), 0, dp(5), 0) })
        statusRow.addView(text("D", 9f, green, true).apply { setPadding(dp(5), 0, dp(5), 0) })
        statusRow.addView(text("  •  DRIVE MODE", 7f, muted, true))
        center.addView(statusRow)
        val speedRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.VERTICAL }
        speedValue = text("--", 47f, white, true).apply { gravity = Gravity.CENTER }
        speedRow.addView(speedValue)
        speedRow.addView(text("km/h", 10f, Color.rgb(135, 200, 255), true).apply { gravity = Gravity.CENTER })
        gpsStatus = text("GPS EN ATTENTE", 7f, green, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(2)) }
        speedRow.addView(gpsStatus)
        center.addView(speedRow, LinearLayout.LayoutParams(-1, dp(83)))
        drivingScene = DrivingSceneView(this).apply { setSpeed(0f) }
        center.addView(drivingScene, LinearLayout.LayoutParams(-1, 0, 1f))
        val stats = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val dist = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        dist.addView(text("DISTANCE", 7f, muted, true))
        tripValue = text("0.0 km", 11f, white, true).apply { gravity = Gravity.CENTER }
        dist.addView(tripValue)
        stats.addView(dist, LinearLayout.LayoutParams(0, -2, 1f))
        val max = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        max.addView(text("VITESSE MAX", 7f, muted, true))
        maxValue = text("0 km/h", 11f, green, true).apply { gravity = Gravity.CENTER }
        max.addView(maxValue)
        stats.addView(max, LinearLayout.LayoutParams(0, -2, 1f))
        center.addView(stats)
        dashboard.addView(center, LinearLayout.LayoutParams(0, -1, 1.25f).apply { rightMargin = dp(7) })

        // Right: clock and music player.
        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val clock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = panel(Color.rgb(30, 35, 78), Color.rgb(8, 13, 31), 17)
            setPadding(dp(5), dp(7), dp(5), dp(7))
        }
        clock.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "hh:mm"
            textSize = 30f; setTextColor(white); gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        clock.addView(TextClock(this).apply {
            format24Hour = "EEE dd MMM yyyy"; format12Hour = "EEE dd MMM yyyy"
            textSize = 8f; setTextColor(Color.rgb(186, 198, 226)); gravity = Gravity.CENTER
        })
        right.addView(clock, LinearLayout.LayoutParams(-1, dp(76)))
        val audio = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = panel(Color.rgb(26, 25, 61), Color.rgb(6, 10, 25), 17)
            setPadding(dp(9), dp(8), dp(9), dp(7))
        }
        val audioHead = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        audioHead.addView(text("♫", 19f, Color.rgb(221, 112, 255), true))
        audioHead.addView(text("  AUDIO PLAYER", 9f, white, true))
        audio.addView(audioHead)
        val art = TextView(this).apply {
            text = "♫"
            textSize = 38f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(222, 185, 255))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(53, 46, 123), Color.rgb(19, 31, 72), Color.rgb(8, 15, 35))).apply { cornerRadius = dp(12).toFloat() }
        }
        audio.addView(art, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(6); bottomMargin = dp(6) })
        audio.addView(text("Aucune lecture en cours", 10f, white, true).apply { gravity = Gravity.CENTER; maxLines = 1 })
        audio.addView(text("Connectez votre lecteur musical", 7f, muted).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, dp(5)) })
        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        controls.addView(mediaButton("⏮") { mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
        controls.addView(mediaButton("▶Ⅱ") { mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) })
        controls.addView(mediaButton("⏭") { mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) })
        audio.addView(controls)
        right.addView(audio, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(7) })
        dashboard.addView(right, LinearLayout.LayoutParams(0, -1, 0.92f))

        content.addView(dashboard, LinearLayout.LayoutParams(-1, 0, 1f))
        val bottom = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        bottom.addView(text("SMART DRIVE OS  •  CONNECTED COCKPIT", 7f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        bottom.addView(actionButton("MENU  ▦", Color.rgb(0, 202, 255)) {
            appMenuVisible = true
            render()
        }, LinearLayout.LayoutParams(dp(115), dp(34)))
        content.addView(bottom, LinearLayout.LayoutParams(-1, dp(39)).apply { topMargin = dp(6) })
    }

    private class MapPreviewView(context: android.content.Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private fun px(value: Int): Float = value * resources.displayMetrics.density
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat()
            canvas.drawColor(Color.rgb(7, 16, 37))
            // Dim street grid and dark map blocks.
            p.color = Color.rgb(15, 28, 57); p.style = Paint.Style.FILL
            for (i in 0..5) for (j in 0..3) {
                val x = i * w / 5f + px(3); val y = j * h / 4f + px(3)
                canvas.drawRoundRect(RectF(x, y, x + w / 7f, y + h / 7f), 5f, 5f, p)
            }
            p.color = Color.rgb(35, 52, 86); p.strokeWidth = px(2); p.style = Paint.Style.STROKE
            for (i in 1..4) canvas.drawLine(i * w / 5f, 0f, i * w / 5f + w * .08f, h, p)
            for (i in 1..3) canvas.drawLine(0f, i * h / 4f, w, i * h / 4f + h * .08f, p)
            val route = Path().apply {
                moveTo(w * .08f, h * .72f)
                cubicTo(w * .28f, h * .72f, w * .18f, h * .35f, w * .49f, h * .42f)
                cubicTo(w * .68f, h * .47f, w * .62f, h * .18f, w * .91f, h * .13f)
            }
            p.color = Color.rgb(0, 194, 255); p.strokeWidth = px(4); p.style = Paint.Style.STROKE
            p.setShadowLayer(px(7), 0f, 0f, Color.rgb(0, 128, 255))
            canvas.drawPath(route, p); p.clearShadowLayer()
            p.style = Paint.Style.FILL; p.color = Color.WHITE
            canvas.drawCircle(w * .49f, h * .42f, px(8), p)
            p.color = Color.rgb(0, 174, 255)
            canvas.drawCircle(w * .49f, h * .42f, px(5), p)
            p.color = Color.rgb(70, 231, 172)
            canvas.drawCircle(w * .18f, h * .62f, px(4), p)
            canvas.drawCircle(w * .82f, h * .25f, px(4), p)
        }
    }

    private class DrivingSceneView(context: android.content.Context) : View(context) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var speed = 0f
        private var phase = 0f
        private var lastFrame = 0L
        private fun color(c: Int) { p.color = c; p.shader = null; p.style = Paint.Style.FILL; p.clearShadowLayer() }
        private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, col: Int, sw: Float) {
            color(col); p.style = Paint.Style.STROKE; p.strokeWidth = sw; p.strokeCap = Paint.Cap.ROUND; c.drawLine(x1,y1,x2,y2,p); p.style = Paint.Style.FILL
        }
        fun setSpeed(value: Float) { speed = value.coerceAtLeast(0f); invalidate() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat(); val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val now = System.currentTimeMillis()
            val dt = if (lastFrame == 0L) 0f else ((now-lastFrame).coerceAtMost(50L)/1000f)
            lastFrame = now
            val d = resources.displayMetrics.density
            fun dp(v: Float) = v*d
            canvas.drawColor(Color.rgb(5,11,24))
            val horizon = h*.43f
            p.shader = android.graphics.LinearGradient(0f,0f,0f,horizon,Color.rgb(30,37,75),Color.rgb(7,13,28),android.graphics.Shader.TileMode.CLAMP)
            canvas.drawRect(0f,0f,w,horizon,p); p.shader=null
            // Distant city silhouette and subtle atmospheric lighting.
            color(Color.rgb(15,25,49))
            val skyline = Path().apply {
                moveTo(0f,horizon); lineTo(0f,horizon*.67f); lineTo(w*.08f,horizon*.67f); lineTo(w*.08f,horizon*.52f)
                lineTo(w*.16f,horizon*.52f); lineTo(w*.16f,horizon*.72f); lineTo(w*.25f,horizon*.72f)
                lineTo(w*.25f,horizon*.58f); lineTo(w*.34f,horizon*.58f); lineTo(w*.34f,horizon*.76f)
                lineTo(w*.44f,horizon*.76f); lineTo(w*.44f,horizon*.49f); lineTo(w*.53f,horizon*.49f)
                lineTo(w*.53f,horizon*.7f); lineTo(w*.64f,horizon*.7f); lineTo(w*.64f,horizon*.56f)
                lineTo(w*.73f,horizon*.56f); lineTo(w*.73f,horizon*.73f); lineTo(w*.83f,horizon*.73f)
                lineTo(w*.83f,horizon*.61f); lineTo(w*.93f,horizon*.61f); lineTo(w*.93f,horizon*.69f)
                lineTo(w,horizon*.69f); lineTo(w,horizon); close()
            }
            canvas.drawPath(skyline,p)
            for(i in 0..18) {
                val x=(i+.5f)*w/19f
                color(if(i%3==0) Color.rgb(86,111,155) else Color.rgb(42,68,105))
                canvas.drawRect(x,horizon*.67f,x+dp(1.5f),horizon*.70f,p)
            }
            // Perspective road with restrained cyan and violet edge lighting.
            val road=Path().apply { moveTo(w*.37f,horizon); lineTo(w*.63f,horizon); lineTo(w*1.1f,h); lineTo(-w*.1f,h); close() }
            color(Color.rgb(14,20,35)); canvas.drawPath(road,p)
            line(canvas,0f,horizon,w,horizon,Color.rgb(86,79,143),dp(1.2f))
            val motion=if(speed>.5f)(speed/105f).coerceIn(.05f,1.65f) else 0f
            phase=(phase+dt*motion*1.5f)%1f
            for(i in 0..5) {
                val t=((i/6f)+phase)%1f
                val y=horizon+(h-horizon)*t*t
                val dashW=w*(.004f+.012f*t)
                val dashH=h*(.012f+.045f*t)
                color(if(i%2==0)Color.rgb(0,190,235) else Color.rgb(155,105,232))
                p.setShadowLayer(dp(5f),0f,0f,p.color)
                canvas.drawRoundRect(w/2-dashW/2,y,w/2+dashW/2,y+dashH,dp(3f),dp(3f),p)
                p.clearShadowLayer()
            }
            // Car suspension subtly reacts to motion; body remains still at a stop.
            val bob=if(speed>.5f)kotlin.math.sin(now/105.0).toFloat()*(speed/120f).coerceAtMost(1f)*dp(2.5f) else 0f
            val cx=w*.5f
            val carW=w*.72f
            val carH=h*.43f
            val top=h*.49f+bob
            val bottom=top+carH
            // Ground shadow.
            color(Color.argb(145,0,0,0)); canvas.drawOval(cx-carW*.56f,bottom-dp(4f),cx+carW*.56f,bottom+dp(13f),p)
            // Tyres, visible just beyond the sculpted rear body.
            color(Color.rgb(5,8,15))
            canvas.drawRoundRect(cx-carW*.51f,top+carH*.48f,cx-carW*.39f,bottom-dp(10f),dp(7f),dp(7f),p)
            canvas.drawRoundRect(cx+carW*.39f,top+carH*.48f,cx+carW*.51f,bottom-dp(10f),dp(7f),dp(7f),p)
            // Metallic body silhouette with shoulders, sloping rear glass and bumper.
            val body=Path().apply {
                moveTo(cx-carW*.49f,top+carH*.91f)
                lineTo(cx-carW*.47f,top+carH*.40f)
                quadTo(cx-carW*.45f,top+carH*.25f,cx-carW*.32f,top+carH*.20f)
                lineTo(cx-carW*.23f,top+carH*.06f)
                quadTo(cx-carW*.17f,top,cx,top)
                quadTo(cx+carW*.17f,top,cx+carW*.23f,top+carH*.06f)
                lineTo(cx+carW*.32f,top+carH*.20f)
                quadTo(cx+carW*.45f,top+carH*.25f,cx+carW*.47f,top+carH*.40f)
                lineTo(cx+carW*.49f,top+carH*.91f)
                quadTo(cx,top+carH*1.05f,cx-carW*.49f,top+carH*.91f); close()
            }
            p.shader=android.graphics.LinearGradient(0f,top,0f,bottom,Color.rgb(238,244,252),Color.rgb(91,111,140),android.graphics.Shader.TileMode.CLAMP)
            p.setShadowLayer(dp(13f),0f,dp(5f),Color.rgb(0,110,190))
            canvas.drawPath(body,p); p.shader=null; p.clearShadowLayer()
            // Upper rear glass and chrome window surround.
            val glass=Path().apply {
                moveTo(cx-carW*.29f,top+carH*.25f)
                quadTo(cx-carW*.22f,top+carH*.10f,cx-carW*.13f,top+carH*.095f)
                lineTo(cx+carW*.13f,top+carH*.095f)
                quadTo(cx+carW*.22f,top+carH*.10f,cx+carW*.29f,top+carH*.25f)
                lineTo(cx+carW*.33f,top+carH*.49f)
                quadTo(cx,top+carH*.54f,cx-carW*.33f,top+carH*.49f); close()
            }
            p.shader=android.graphics.LinearGradient(0f,top+carH*.1f,0f,top+carH*.52f,Color.rgb(24,42,66),Color.rgb(5,13,27),android.graphics.Shader.TileMode.CLAMP)
            canvas.drawPath(glass,p); p.shader=null
            p.style=Paint.Style.STROKE; p.strokeWidth=dp(1.6f); p.color=Color.rgb(175,197,220); canvas.drawPath(glass,p); p.style=Paint.Style.FILL
            // Defroster lines and central high-mounted brake light.
            for(i in 0..4) {
                val yy=top+carH*(.31f+i*.035f)
                line(canvas,cx-carW*.25f,yy,cx+carW*.25f,yy,Color.argb(90,157,184,210),dp(.65f))
            }
            color(Color.rgb(65,82,105)); canvas.drawRoundRect(cx-carW*.035f,top+carH*.555f,cx+carW*.035f,top+carH*.575f,dp(2f),dp(2f),p)
            // Trunk deck and fine chrome trim.
            color(Color.rgb(188,204,222)); canvas.drawRoundRect(cx-carW*.40f,top+carH*.59f,cx+carW*.40f,top+carH*.615f,dp(2f),dp(2f),p)
            color(Color.rgb(107,127,151)); canvas.drawRoundRect(cx-carW*.13f,top+carH*.62f,cx+carW*.13f,top+carH*.68f,dp(3f),dp(3f),p)
            // Signature full-width red LED tail lamp, with sculpted outer units.
            color(Color.rgb(66,15,31))
            canvas.drawRoundRect(cx-carW*.445f,top+carH*.66f,cx-carW*.18f,top+carH*.84f,dp(7f),dp(7f),p)
            canvas.drawRoundRect(cx+carW*.18f,top+carH*.66f,cx+carW*.445f,top+carH*.84f,dp(7f),dp(7f),p)
            color(Color.rgb(255,48,83)); p.setShadowLayer(dp(8f),0f,0f,Color.rgb(255,25,70))
            canvas.drawRoundRect(cx-carW*.43f,top+carH*.685f,cx-carW*.20f,top+carH*.755f,dp(5f),dp(5f),p)
            canvas.drawRoundRect(cx+carW*.20f,top+carH*.685f,cx+carW*.43f,top+carH*.755f,dp(5f),dp(5f),p)
            canvas.drawRoundRect(cx-carW*.18f,top+carH*.705f,cx+carW*.18f,top+carH*.735f,dp(3f),dp(3f),p)
            p.clearShadowLayer()
            // Rear bumper, diffuser and exhaust details.
            color(Color.rgb(62,78,100)); canvas.drawRoundRect(cx-carW*.43f,top+carH*.86f,cx+carW*.43f,top+carH*.965f,dp(8f),dp(8f),p)
            color(Color.rgb(19,27,42)); canvas.drawRoundRect(cx-carW*.23f,top+carH*.91f,cx+carW*.23f,top+carH*.98f,dp(5f),dp(5f),p)
            color(Color.rgb(180,196,213))
            canvas.drawRoundRect(cx-carW*.36f,top+carH*.91f,cx-carW*.29f,top+carH*.945f,dp(4f),dp(4f),p)
            canvas.drawRoundRect(cx+carW*.29f,top+carH*.91f,cx+carW*.36f,top+carH*.945f,dp(4f),dp(4f),p)
            // Reflections across the rear quarter panels.
            line(canvas,cx-carW*.44f,top+carH*.48f,cx-carW*.40f,top+carH*.62f,Color.argb(150,255,255,255),dp(1f))
            line(canvas,cx+carW*.44f,top+carH*.48f,cx+carW*.40f,top+carH*.62f,Color.argb(150,255,255,255),dp(1f))
            if(speed>.5f && isAttachedToWindow) postInvalidateDelayed(33L)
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
