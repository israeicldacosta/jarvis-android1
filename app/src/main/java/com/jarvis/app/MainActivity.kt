package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private lateinit var keyInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("jarvis", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 120, 48, 48)
        }
        layout.addView(TextView(this).apply { text = "Jarvis"; textSize = 30f })
        keyInput = EditText(this).apply {
            hint = "AccessKey da Picovoice"
            setText(prefs.getString("key", ""))
        }
        layout.addView(keyInput)
        layout.addView(Button(this).apply {
            text = "Ativar Jarvis"
            setOnClickListener {
                prefs.edit().putString("key", keyInput.text.toString().trim()).apply()
                activate()
            }
        })
        setContentView(layout)
    }

    private fun activate() {
        val needed = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        if (needed.isNotEmpty()) {
            requestPermissions(needed.toTypedArray(), 1)
            toast("Permita e toque em Ativar de novo")
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            toast("Ative 'Exibir sobre outros apps' e volte")
            return
        }
        startForegroundService(Intent(this, JarvisService::class.java))
        toast("Jarvis ativo. Diga: Jarvis")
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
