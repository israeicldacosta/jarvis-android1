package com.jarvis.app

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import java.text.Normalizer

class JarvisService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var running = false
    private var awaitingUntil = 0L
    private var overlay: PulseView? = null
    private val hideRunnable = Runnable { hideOverlay() }
    private val wakeWords = listOf("jarvis", "jarves", "jarbis", "garvis", "iarvis", "ja vis")

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channelId = "jarvis"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(channelId, "Jarvis", NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Jarvis ativo")
            .setContentText("Escutando...")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .build()
        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (!running) {
            running = true
            startListening()
        }
        return START_STICKY
    }

    // ---------- ESCUTA ----------

    private fun startListening() {
        if (!running) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) { handleFinal(results); restart() }
                override fun onPartialResults(partialResults: Bundle?) { handlePartial(partialResults) }
                override fun onError(error: Int) {
                    if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) stopSelf() else restart()
                }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer?.startListening(intent)
    }

    private fun restart() {
        handler.postDelayed({ startListening() }, 500)
    }

    private fun norm(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun firstText(b: Bundle?): String? =
        b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { norm(it) }

    private fun findWake(t: String): String? = wakeWords.firstOrNull { t.contains(it) }

    private fun handlePartial(b: Bundle?) {
        val t = firstText(b) ?: return
        if (overlay == null && findWake(t) != null) showOverlay("Estou ouvindo...")
    }

    private fun handleFinal(b: Bundle?) {
        val t = firstText(b) ?: return
        val waiting = System.currentTimeMillis() < awaitingUntil
        val wake = findWake(t)
        val command = when {
            wake != null -> t.substringAfter(wake).trim()
            waiting -> t
            else -> return
        }
        if (command.isNotEmpty()) {
            awaitingUntil = 0
            execute(command)
        } else {
            awaitingUntil = System.currentTimeMillis() + 8000
            showOverlay("Estou ouvindo...")
        }
    }

    // ---------- COMANDOS ----------

    private fun execute(cmd: String) {
        val c = cmd.replace(Regex("^(colocar|coloca|mostrar|mostra) (video|videos)\\b"), "video")

        val videoRe = Regex("^(assistir|assista|video|videos)( video| videos)?( de| da| do| sobre)? (.+)$")
        val openRe = Regex("^(abrir|abre|abra|iniciar|inicia) (o |a )?(.+)$")
        val playRe = Regex("^(tocar|toca|toque|ouvir|escutar|colocar|coloca) (a |o )?(musica |som |cancao )?(de |da |do )?(.+)$")

        videoRe.find(c)?.let { searchYoutube(it.groupValues.last()); return }
        openRe.find(c)?.let { openApp(it.groupValues.last()); return }
        playRe.find(c)?.let { playMusic(it.groupValues.last()); return }

        showOverlay("Não entendi: " + cmd.take(30), 4)
    }

    private fun launch(intent: Intent): Boolean = try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        true
    } catch (e: Exception) {
        false
    }

    private fun openApp(name: String) {
        val aliases = mapOf(
            "zap" to "whatsapp", "zap zap" to "whatsapp", "insta" to "instagram",
            "face" to "facebook", "tik tok" to "tiktok", "you tube" to "youtube"
        )
        val target = aliases[name] ?: name
        val pm = packageManager
        val apps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val labeled = apps.map { norm(it.loadLabel(pm).toString()) to it.activityInfo.packageName }
        val pkg = labeled.firstOrNull { it.first == target }?.second
            ?: labeled.firstOrNull { it.first.contains(target) }?.second
            ?: labeled.firstOrNull { it.first.length >= 3 && target.contains(it.first) }?.second
        val intent = pkg?.let { pm.getLaunchIntentForPackage(it) }
        if (intent != null && launch(intent)) {
            showOverlay("Abrindo $name", 3)
        } else {
            showOverlay("Não consegui abrir $name", 4)
        }
    }

    private fun playMusic(q: String) {
        showOverlay("Tocando: $q", 4)
        val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, q)
        }
        if (!launch(i)) searchYoutube(q)
    }

    private fun searchYoutube(q: String) {
        showOverlay("Procurando: $q", 4)
        val yt = Intent(Intent.ACTION_SEARCH)
            .setPackage("com.google.android.youtube")
            .putExtra(SearchManager.QUERY, q)
        if (!launch(yt)) {
            launch(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q))
                )
            )
        }
    }

    // ---------- ANIMAÇÃO NA TELA ----------

    private fun showOverlay(msg: String, seconds: Long = 8) {
        if (!Settings.canDrawOverlays(this)) return
        if (overlay == null) {
            val v = PulseView(this)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            getSystemService(WindowManager::class.java).addView(v, params)
            v.start()
            overlay = v
        }
        overlay?.label = msg
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, seconds * 1000)
    }

    private fun hideOverlay() {
        overlay?.let {
            it.stop()
            try { getSystemService(WindowManager::class.java).removeView(it) } catch (_: Exception) {}
        }
        overlay = null
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        hideOverlay()
        recognizer?.destroy()
        recognizer = null
        super.onDestroy()
    }
}
