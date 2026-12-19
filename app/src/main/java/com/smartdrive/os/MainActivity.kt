package com.smartdrive.os

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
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
    private val bg = Color.rgb(4, 8, 15)
    private val white = Color.rgb(244, 249, 255)
    private val muted = Color.rgb(145, 165, 187)
    private val blue = Color.rgb(0, 195, 255)
    private val green = Color.rgb(76, 224, 170)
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
            setStroke(dp(1), Color.rgb(34, 57, 78))
        }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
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
            setPadding(dp(20), dp(10), dp(20), dp(9))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(9, 19, 31), bg, Color.rgb(2, 5, 10)))
        }

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "S"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(75, 225, 255), Color.rgb(0, 116, 208))).apply { cornerRadius = dp(11).toFloat() }
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(42), dp(39)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), 0, 0, 0)
        }
        brand.addView(text("SMART DRIVE OS", 16f, white, true))
        brand.addView(text("HYUNDAI ELANTRA 2013  •  COCKPIT", 8f, muted, true).apply { setPadding(0, dp(3), 0, 0) })
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("●  EN LIGNE", 9f, green, true).apply {
            background = panel(Color.rgb(13, 47, 42), Color.rgb(8, 25, 25), 20)
            setPadding(dp(12), dp(9), dp(12), dp(9))
        })
        header.addView(TextClock(this).apply {
            format24Hour = "HH:mm"
            format12Hour = "hh:mm"
            textSize = 25f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(dp(18), 0, 0, 0)
        })
        root.addView(header, LinearLayout.LayoutParams(-1, dp(42)))
        root.addView(View(this).apply { setBackgroundColor(Color.rgb(31, 52, 72)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(8); bottomMargin = dp(10) })

        val body = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val drive = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(17), dp(14), dp(17), dp(12))
            background = panel(Color.rgb(19, 39, 59), Color.rgb(7, 15, 26), 20)
        }
        drive.addView(text("VITESSE INSTANTANÉE", 10f, blue, true).apply { letterSpacing = .08f })
        val speedRow = LinearLayout(this).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL }
        speedValue = text("--", 65f, white, true).apply { gravity = Gravity.CENTER }
        speedRow.addView(speedValue)
        speedRow.addView(text(" km/h", 14f, muted, true).apply { setPadding(dp(7), 0, 0, dp(10)) })
        drive.addView(speedRow, LinearLayout.LayoutParams(-1, dp(90)))
        gpsStatus = text("EN ATTENTE DU GPS", 9f, green, true).apply { gravity = Gravity.CENTER }
        drive.addView(gpsStatus)
        drive.addView(View(this).apply { setBackgroundColor(Color.rgb(38, 66, 89)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(11); bottomMargin = dp(9) })
        val stats = LinearLayout(this).apply { gravity = Gravity.CENTER }
        val tripCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        tripCol.addView(text("TRAJET", 8f, muted, true))
        tripValue = text("0.0 km", 16f, white, true).apply { setPadding(0, dp(4), 0, 0) }
        tripCol.addView(tripValue)
        val maxCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
        maxCol.addView(text("MAX GPS", 8f, muted, true))
        maxValue = text("0 km/h", 16f, white, true).apply { setPadding(0, dp(4), 0, 0) }
        maxCol.addView(maxValue)
        stats.addView(tripCol, LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(View(this).apply { setBackgroundColor(Color.rgb(39, 59, 77)) },
            LinearLayout.LayoutParams(dp(1), dp(35)))
        stats.addView(maxCol, LinearLayout.LayoutParams(0, -2, 1f))
        drive.addView(stats)
        val compassRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }
        compassRow.addView(text("BOUSSOLE", 8f, muted, true))
        compassValue = text("  --°  N", 12f, blue, true)
        compassRow.addView(compassValue)
        drive.addView(compassRow)
        val navButton = actionButton("⌖  NAVIGATION GPS", blue) { openApp("com.google.android.apps.maps") }
        drive.addView(navButton, LinearLayout.LayoutParams(-1, dp(39)).apply { topMargin = dp(10) })
        body.addView(drive, LinearLayout.LayoutParams(0, -1, 0.92f).apply { rightMargin = dp(12) })

        val right = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(text("VOTRE ENVIRONNEMENT DE CONDUITE", 10f, white, true),
            LinearLayout.LayoutParams(0, dp(22), 1f))
        titleRow.addView(text("RACCOURCIS", 8f, muted, true))
        right.addView(titleRow)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        data class TileDef(val icon: String, val title: String, val detail: String, val accent: Int)
        val defs = listOf(
            TileDef("⌖", "GOOGLE MAPS", "Navigation GPS", blue),
            TileDef("➤", "WAZE", "Trafic & alertes", Color.rgb(63, 220, 202)),
            TileDef("♫", "MUSIQUE", "Spotify / audio", green),
            TileDef("☎", "TÉLÉPHONE", "Appels mains libres", Color.rgb(93, 205, 155)),
            TileDef("ᛒ", "BLUETOOTH", "Appareils connectés", Color.rgb(118, 171, 255)),
            TileDef("◉", "CONTACTS", "Répertoire", Color.rgb(193, 159, 255)),
            TileDef("✦", "ASSISTANT VOCAL", "Commandes vocales", blue),
            TileDef("⚙", "PARAMÈTRES", "Système Android", muted)
        )
        for (r in 0..3) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0..1) {
                val index = r * 2 + c
                val d = defs[index]
                val click: () -> Unit = when (index) {
                    0 -> ({ openApp("com.google.android.apps.maps") })
                    1 -> ({ openApp("com.waze") })
                    2 -> ({ openMusic() })
                    3 -> ({ openDialer() })
                    4 -> ({ openSettings(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) })
                    5 -> ({ openContacts() })
                    6 -> ({ listen() })
                    else -> ({ openSettings(Intent(android.provider.Settings.ACTION_SETTINGS)) })
                }
                line.addView(tile(d.first, d.second, d.third, d.fourth, click),
                    LinearLayout.LayoutParams(0, -1, 1f).apply {
                        if (c == 1) leftMargin = dp(9)
                    })
            }
            grid.addView(line, LinearLayout.LayoutParams(-1, 0, 1f).apply {
                if (r > 0) topMargin = dp(8)
            })
        }
        right.addView(grid, LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(5) })
        body.addView(right, LinearLayout.LayoutParams(0, -1, 1.55f))
        root.addView(body, LinearLayout.LayoutParams(-1, 0, 1f))

        val media = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = panel(Color.rgb(15, 27, 42), Color.rgb(7, 13, 22), 13)
            setPadding(dp(13), dp(5), dp(13), dp(5))
        }
        media.addView(text("AUDIO", 9f, muted, true))
        media.addView(text("  CONTRÔLES MULTIMÉDIAS", 8f, muted).apply { letterSpacing = .04f },
            LinearLayout.LayoutParams(0, -2, 1f))
        media.addView(mediaButton("◀◀") { mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) })
        media.addView(mediaButton("▶ / ❚❚") { mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) })
        media.addView(mediaButton("▶▶") { mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) })
        media.addView(mediaButton("−") { volume(false) })
        media.addView(mediaButton("+") { volume(true) })
        root.addView(media, LinearLayout.LayoutParams(-1, dp(42)).apply { topMargin = dp(9) })

        val foot = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(2), dp(6), dp(2), 0) }
        status = text("PRÊT À PRENDRE LA ROUTE", 8f, green, true)
        foot.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        foot.addView(text("GPS • AUDIO • CONNECTIVITÉ", 8f, muted, true))
        root.addView(foot)
        setContentView(root)
    }

    private fun actionButton(title: String, accent: Int, action: () -> Unit) = TextView(this).apply {
        text = title
        textSize = 10f
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setTextColor(Color.BLACK)
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.rgb(87, 226, 255), accent)).apply { cornerRadius = dp(10).toFloat() }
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
                intArrayOf(Color.rgb(35, 59, 79), Color.rgb(13, 25, 39))).apply { cornerRadius = dp(10).toFloat() }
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
