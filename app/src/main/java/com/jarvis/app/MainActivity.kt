package com.jarvis.app

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var orb: TextView
    private lateinit var status: TextView
    private lateinit var button: Button

    private val cyan = Color.parseColor("#00E5FF")
    private val gray = Color.parseColor("#7A8CA3")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun bg(
        fill: Int,
        stroke: Int? = null,
        radius: Float = 0f,
        oval: Boolean = false,
        strokeDp: Int = 1
    ) = GradientDrawable().apply {
        if (oval) setShape(GradientDrawable.OVAL) else cornerRadius = radius
        setColor(fill)
        if (stroke != null) setStroke(dp(strokeDp), stroke)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.parseColor("#050B14")
        window.navigationBarColor = Color.parseColor("#050B14")

        val root = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#050B14")) }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(48), dp(24), dp(32))
        }
        root.addView(col)

        col.addView(TextView(this).apply {
            text = "J A R V I S"
            textSize = 28f
            setTextColor(cyan)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        })
        col.addView(TextView(this).apply {
            text = "Seu assistente pessoal"
            textSize = 14f
            setTextColor(gray)
        })

        orb = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
        }
        col.addView(orb, LinearLayout.LayoutParams(dp(170), dp(170)).apply { topMargin = dp(40) })

        status = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
        }
        col.addView(
            status,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(20) }
        )

        button = Button(this).apply {
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.parseColor("#001018"))
            setOnClickListener { toggle() }
        }
        col.addView(
            button,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
                .apply { topMargin = dp(28) }
        )

        val card = TextView(this).apply {
            text = "Experimente dizer:\n\n" +
                "•  Jarvis, abrir WhatsApp\n" +
                "•  Jarvis, tocar Coldplay\n" +
                "•  Jarvis, vídeo de receita de bolo"
            textSize = 14f
            setTextColor(Color.parseColor("#C5D3E6"))
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = bg(Color.parseColor("#0E1A2B"), Color.parseColor("#17304D"), dp(16).toFloat())
        }
        col.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(32) }
        )

        val miui = Button(this).apply {
            text = "Permissões do Xiaomi"
            isAllCaps = false
            setTextColor(cyan)
            background = bg(Color.TRANSPARENT, Color.parseColor("#17304D"), dp(28).toFloat(), false, 2)
            setOnClickListener { openMiuiPermissions() }
        }
        col.addView(
            miui,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
                .apply { topMargin = dp(20) }
        )
        col.addView(
            TextView(this).apply {
                text = "No Xiaomi, ative \"Exibir pop-ups durante execução em segundo plano\" " +
                    "e \"Iniciar em segundo plano\" pra o Jarvis conseguir abrir apps."
                textSize = 12f
                setTextColor(gray)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        )

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    @Suppress("DEPRECATION")
    private fun isRunning(): Boolean {
        val am = getSystemService(ActivityManager::class.java)
        return am.getRunningServices(Int.MAX_VALUE)
            .any { it.service.className == JarvisService::class.java.name }
    }

    private fun refresh() {
        val on = isRunning()
        orb.text = if (on) "ON" else "OFF"
        orb.setTextColor(if (on) cyan else gray)
        orb.background = bg(
            if (on) Color.argb(60, 0, 229, 255) else Color.parseColor("#0E1A2B"),
            if (on) cyan else Color.parseColor("#2A3A52"),
            0f, true, 3
        )
        status.text = if (on) "Escutando... diga \"Jarvis\"" else "Desligado"
        status.setTextColor(if (on) cyan else gray)
        button.text = if (on) "Desativar Jarvis" else "Ativar Jarvis"
        button.background = bg(
            if (on) Color.parseColor("#FF5470") else cyan,
            null, dp(28).toFloat()
        )
    }

    private fun toggle() {
        if (isRunning()) {
            stopService(Intent(this, JarvisService::class.java))
            button.postDelayed({ refresh() }, 600)
            return
        }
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
        button.postDelayed({ refresh() }, 600)
    }

    private fun openMiuiPermissions() {
        try {
            val i = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.permissions.PermissionsEditorActivity"
                )
                putExtra("extra_pkgname", packageName)
            }
            startActivity(i)
        } catch (e: Exception) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
