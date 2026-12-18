package com.smartdrive.os

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val blue = Color.rgb(0, 174, 255)
    private var tts: TextToSpeech? = null
    private lateinit var root: LinearLayout
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        tts = TextToSpeech(this, this)
        showHome()
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) tts?.language = Locale.FRENCH
    }

    private fun base(title: String) {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 18, 26, 18)
            setBackgroundColor(Color.rgb(8, 12, 20))
        }
        val header = TextView(this).apply {
            text = "SMART DRIVE OS   /   $title"
            textSize = 22f; setTextColor(blue); gravity = Gravity.CENTER_VERTICAL
            setPadding(8, 8, 8, 18)
        }
        root.addView(header)
        status = TextView(this).apply {
            text = "PRÊT  •  HYUNDAI ELANTRA"
            textSize = 13f; setTextColor(Color.LTGRAY); setPadding(8, 8, 8, 12)
        }
        root.addView(status)
        setContentView(root)
    }

    private fun addButton(label: String, action: () -> Unit) {
        val b = Button(this).apply {
            text = label; textSize = 17f
            setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(20, 45, 65))
            isAllCaps = false
        }
        val p = LinearLayout.LayoutParams(0, 104, 1f).apply { setMargins(7, 7, 7, 7) }
        b.layoutParams = p
        b.setOnClickListener { action() }
        root.addView(b)
    }

    private fun addRow(vararg items: Pair<String, () -> Unit>) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        items.forEach { (label, action) ->
            val b = Button(this).apply {
                text = label; textSize = 16f; isAllCaps = false
                setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(20, 45, 65))
                setOnClickListener { action() }
            }
            row.addView(b, LinearLayout.LayoutParams(0, 105, 1f).apply { setMargins(6, 6, 6, 6) })
        }
        root.addView(row)
    }

    private fun showHome() {
        base("ACCUEIL")
        val welcome = TextView(this).apply {
            text = "BON VOYAGE\nVotre conduite, vos applications."
            textSize = 25f; setTextColor(Color.WHITE); setPadding(8, 8, 8, 20)
        }
        root.addView(welcome)
        addRow("NAVIGATION" to { openApp("com.google.android.apps.maps") },
               "WAZE" to { openApp("com.waze") })
        addRow("MUSIQUE" to { openApp("com.spotify.music") },
               "WHATSAPP" to { openApp("com.whatsapp") })
        addRow("BLUETOOTH" to { startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) },
               "ASSISTANT VOCAL" to { listen() })
        addRow("CAMÉRA" to { info("La caméra de recul reste gérée par le système d'origine de l'autoradio.") },
               "RÉGLAGES" to { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) })
    }

    private fun openApp(pkg: String) {
        val launch = packageManager.getLaunchIntentForPackage(pkg)
        if (launch != null) startActivity(launch)
        else Toast.makeText(this, "Application non installée", Toast.LENGTH_SHORT).show()
    }

    private fun info(message: String) {
        status.text = message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun listen() {
        try {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Dites une commande")
            }
            startActivityForResult(i, 42)
        } catch (_: Exception) { info("Reconnaissance vocale indisponible sur cet autoradio.") }
    }

    @Deprecated("Deprecated by Android but supported on API 26")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 42 && resultCode == RESULT_OK) {
            val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.lowercase(Locale.FRENCH) ?: return
            when {
                "waze" in phrase -> openApp("com.waze")
                "spotify" in phrase || "musique" in phrase -> openApp("com.spotify.music")
                "whatsapp" in phrase -> openApp("com.whatsapp")
                "google maps" in phrase || "navigation" in phrase || "itinéraire" in phrase -> openApp("com.google.android.apps.maps")
                else -> { status.text = "Commande entendue : $phrase"; tts?.speak("Je n'ai pas reconnu cette commande", TextToSpeech.QUEUE_FLUSH, null, "cmd") }
            }
        }
    }

    override fun onDestroy() { tts?.shutdown(); super.onDestroy() }
}
