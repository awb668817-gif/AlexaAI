package com.mustafa.alexaai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val bg = Color.rgb(7, 16, 32)
    private val panel = Color.rgb(14, 31, 55)
    private val blue = Color.rgb(65, 165, 255)
    private lateinit var status: TextView
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        tts = TextToSpeech(this, this)
        buildScreen()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 20)
        }
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 34, 24, 24)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "أليكسا AI"
            textSize = 30f
            setTextColor(blue)
            gravity = Gravity.CENTER
        }
        page.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "مساعدتك الشخصية باللهجة العراقية"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        page.addView(subtitle, matchWrap())

        val orb = TextView(this).apply {
            text = "●"
            textSize = 76f
            setTextColor(blue)
            gravity = Gravity.CENTER
            setPadding(0, 34, 0, 20)
        }
        page.addView(orb, matchWrap())

        status = TextView(this).apply {
            text = "أهلاً مصطفى، اضغط للاستماع أو اكتب أمرك"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 20)
        }
        page.addView(status, matchWrap())

        transcript = TextView(this).apply {
            text = "المحادثة راح تظهر هنا"
            textSize = 15f
            setTextColor(Color.rgb(205, 220, 240))
            gravity = Gravity.CENTER
            setPadding(14, 18, 14, 18)
            setBackgroundColor(panel)
        }
        page.addView(transcript, LinearLayout.LayoutParams(-1, 0, 1f))

        input = EditText(this).apply {
            hint = "اكتب أمرك هنا..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 16f
            setSingleLine(true)
            setPadding(14, 12, 14, 12)
            setBackgroundColor(panel)
        }
        val inputParams = matchWrap()
        inputParams.topMargin = 18
        page.addView(input, inputParams)

        val send = Button(this).apply {
            text = "إرسال"
            setOnClickListener {
                val msg = input.text.toString().trim()
                if (msg.isNotEmpty()) {
                    input.setText("")
                    handleCommand(msg)
                }
            }
        }
        page.addView(send, matchWrap())

        val mic = Button(this).apply {
            text = "🎙 ابدئي الاستماع"
            setOnClickListener { startListening() }
        }
        val micParams = matchWrap()
        micParams.topMargin = 8
        page.addView(mic, micParams)

        val note = TextView(this).apply {
            text = "نسخة تجريبية أولى: الصوت يحتاج خدمة التعرف على الكلام في الهاتف أو الإنترنت. الاستماع الدائم بكلمة التنبيه والمهام التلقائية قيد التطوير."
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(4, 16, 4, 0)
        }
        page.addView(note, matchWrap())

        setContentView(page)
    }

    private fun matchWrap(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "خدمة التعرف على الصوت غير متوفرة بهذا الجهاز"
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 20)
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            recognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "أسمعك مصطفى..." }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "دا أحاول أفهم كلامك..." }
                override fun onError(error: Int) {
                    listening = false
                    status.text = "ما التقطت الكلام. جرّب مرة ثانية."
                }
                override fun onResults(results: Bundle?) {
                    listening = false
                    val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = words?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) handleCommand(spoken)
                }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-IQ")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "احچي أمرك")
            }
            listening = true
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            status.text = "تعذر تشغيل المايكروفون"
        }
    }

    private fun handleCommand(raw: String) {
        val msg = raw.trim()
        transcript.text = "إنت: $msg"
        val normalized = msg.lowercase(Locale.ROOT)

        when {
            normalized.contains("انهي") || normalized.contains("انهي") || normalized.contains("إنهي") -> {
                respond("تمام، أنهيت المحادثة. من تحتاجيني ناديني.")
            }
            normalized.contains("افتح ويز") || normalized.contains("waze") || normalized.contains("ويز") -> {
                val launch = packageManager.getLaunchIntentForPackage("com.waze")
                if (launch != null) {
                    startActivity(launch)
                    respond("فتحت ويز. حددلي الوجهة حتى أساعدك.")
                } else {
                    respond("تطبيق ويز مو مثبت. نزّله أولاً من المتجر.")
                }
            }
            normalized.contains("مرحبا") || normalized.contains("هلا") -> respond("هلا بيك مصطفى، شلون أساعدك؟")
            else -> respond("وصلني أمرك: $msg. هاي نسخة أولية، وتنفيذ الأوامر المتقدمة راح نضيفه بالتطوير.")
        }
    }

    private fun respond(message: String) {
        status.text = message
        transcript.text = transcript.text.toString() + "\nأليكسا: $message"
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "alexa_reply")
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("ar", "IQ"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale("ar")
            }
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
