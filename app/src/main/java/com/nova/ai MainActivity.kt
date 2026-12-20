package com.nova.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private lateinit var characterView: NovaCharacterView
    private lateinit var responseText: TextView
    private lateinit var userText: TextView
    private lateinit var micButton: Button
    private lateinit var rgbButton: Button
    private lateinit var rootLayout: LinearLayout

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isListening = false
    private var isSpeaking = false
    private var isRgbOn = false
    private var rgbIndex = 0
    private var isActivityActive = false

    private val rgbColors = intArrayOf(
        Color.parseColor("#00E5FF"),
        Color.parseColor("#FF4081"),
        Color.parseColor("#7C4DFF"),
        Color.parseColor("#00E676"),
        Color.parseColor("#FFD740")
    )

    private val riddles = listOf(
        "বলো তো, কোন জিনিস কাঁচাও খাওয়া যায় না, পাকাও খাওয়া যায় না, কিন্তু তবুও মানুষ খায়? উত্তর হলো, ঘুষ বা মার!",
        "বলো তো, এমন কী আছে যা তোমার নিজের, কিন্তু অন্যরা তোমার চেয়ে বেশি ব্যবহার করে? উত্তর হলো, তোমার নাম!",
        "বলো তো, কোন পাখি উড়তে পারে না, কিন্তু জলে সাঁতার কাটে খুব দ্রুত? উত্তর হলো, পেঙ্গুইন!",
        "বলো তো, কীসের মাথা আছে কিন্তু শরীর নেই? উত্তর হলো, পেরেক বা আলপিন!"
    )

    private val rgbRunnable = object : Runnable {
        override fun run() {
            if (isRgbOn) {
                val border = GradientDrawable()
                border.setColor(Color.parseColor("#0D111A"))
                border.setStroke(18, rgbColors[rgbIndex])
                rootLayout.background = border
                rgbIndex = (rgbIndex + 1) % rgbColors.size
                handler.postDelayed(this, 350)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // পারমিশন চেক
        val perms = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CONTACTS
        )
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 101)
        }

        // মূল UI
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(40, 80, 40, 60)
            val border = GradientDrawable().apply {
                setColor(Color.parseColor("#0D111A"))
                setStroke(14, Color.parseColor("#00E5FF"))
            }
            background = border
        }

        val titleText = TextView(this).apply {
            text = "NOVA AI"
            textSize = 28f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        }

        characterView = NovaCharacterView(this).apply {
            layoutParams = LinearLayout.LayoutParams(620, 620).apply {
                bottomMargin = 30
            }
        }

        responseText = TextView(this).apply {
            text = "হ্যালো! আমি নোভা, তোমার ব্যক্তিগত এআই অ্যাসিস্ট্যান্ট।"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(16, 10, 16, 10)
        }

        userText = TextView(this).apply {
            text = ""
            textSize = 15f
            setTextColor(Color.parseColor("#69F0AE"))
            gravity = Gravity.CENTER
            setPadding(16, 6, 16, 24)
        }

        micButton = Button(this).apply {
            text = "কথা বলো (MIC)"
            textSize = 16f
            setTextColor(Color.BLACK)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#00E5FF"))
                cornerRadius = 50f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 130
            ).apply {
                setMargins(30, 10, 30, 24)
            }
            setOnClickListener {
                if (!isListening && !isSpeaking) startListening()
            }
        }

        rgbButton = Button(this).apply {
            text = "RGB লাইট চালু / বন্ধ"
            textSize = 15f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF4081"))
                cornerRadius = 50f
            }
            layoutParams = LinearLayout.LayoutParams(650, 115).apply {
                setMargins(0, 0, 0, 20)
            }
            setOnClickListener { toggleRgb() }
        }

        rootLayout.addView(titleText)
        rootLayout.addView(characterView)
        rootLayout.addView(responseText)
        rootLayout.addView(userText)
        rootLayout.addView(micButton)
        rootLayout.addView(rgbButton)
        setContentView(rootLayout)

        tts = TextToSpeech(this, this)
        setupRecognizer()
    }

    override fun onResume() {
        super.onResume()
        isActivityActive = true
        // অ্যাপ খোলা থাকলে ব্যাকগ্রাউন্ড সার্ভিস বন্ধ থাকবে যাতে মাইক্রোফোন নিয়ে টানাটানি না হয়
        stopService(Intent(this, NovaWakeService::class.java))
        handler.postDelayed({
            if (isActivityActive && !isSpeaking && !isListening) startListening()
        }, 1200)
    }

    override fun onPause() {
        super.onPause()
        isActivityActive = false
        stopListening()
        // অ্যাপ মিনিমাইজ বা বন্ধ হলেই ব্যাকগ্রাউন্ড ওয়েক সার্ভিস চালু হবে
        val wakeIntent = Intent(this, NovaWakeService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(wakeIntent)
            } else {
                startService(wakeIntent)
            }
        } catch (_: Exception) {}
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val bnLocale = Locale("bn", "IN")
            val result = tts?.setLanguage(bnLocale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale("bn", "BD")
            }
            tts?.setPitch(1.25f)
            tts?.setSpeechRate(0.95f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    isSpeaking = true
                    runOnUiThread {
                        characterView.setTalking(true)
                        stopListening()
                    }
                }
                override fun onDone(utteranceId: String?) {
                    isSpeaking = false
                    runOnUiThread {
                        characterView.setTalking(false)
                        if (isActivityActive) {
                            handler.postDelayed({ startListening() }, 900)
                        }
                    }
                }
                override fun onError(utteranceId: String?) {
                    isSpeaking = false
                    runOnUiThread { characterView.setTalking(false) }
                }
            })
        }
    }

    private fun setupRecognizer() {
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                micButton.text = "শুনছি..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                micButton.text = "কথা বলো (MIC)"
            }
            override fun onError(error: Int) {
                isListening = false
                micButton.text = "কথা বলো (MIC)"
                if (isActivityActive && !isSpeaking) {
                    handler.postDelayed({ startListening() }, 1500)
                }
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                micButton.text = "কথা বলো (MIC)"
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()?.trim() ?: ""
                if (spoken.isNotEmpty()) {
                    userText.text = "তুমি বললে: $spoken"
                    handleCommand(spoken)
                } else if (isActivityActive && !isSpeaking) {
                    handler.postDelayed({ startListening() }, 1200)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListening() {
        if (!isActivityActive || isSpeaking || isListening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            isListening = false
        }
    }

    private fun stopListening() {
        isListening = false
        try {
            speechRecognizer?.cancel()
        } catch (_: Exception) {}
        micButton.text = "কথা বলো (MIC)"
    }

    private fun speak(text: String) {
        responseText.text = text
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "NOVA_ID")
    }

    private fun toggleRgb() {
        isRgbOn = !isRgbOn
        if (isRgbOn) {
            handler.post(rgbRunnable)
            speak("আর জি বি লাইট চালু করা হলো!")
        } else {
            val border = GradientDrawable().apply {
                setColor(Color.parseColor("#0D111A"))
                setStroke(14, Color.parseColor("#00E5FF"))
            }
            rootLayout.background = border
            speak("আর জি বি লাইট বন্ধ করা হলো!")
        }
    }

    private fun handleCommand(raw: String) {
        val cmd = raw.lowercase(Locale.getDefault())

        when {
            // ডেভেলপার / কে বানিয়েছে
            cmd.contains("কে বানিয়েছে") || cmd.contains("ডেভেলপার") || cmd.contains("developer") ||
            cmd.contains("মালিক") || cmd.contains("রফিকুল") || cmd.contains("maker") ||
            cmd.contains("তৈরি") || cmd.contains("বানালো") -> {
                speak("আমাকে তৈরি করেছেন রফিকুল খান! আমি তাঁর তৈরি ব্যক্তিগত এআই অ্যাসিস্ট্যান্ট নোভা।")
            }

            // সাড়া দেওয়া / পরিচয়
            cmd.contains("হ্যালো") || cmd.contains("হাই") || cmd.contains("নোভা") || cmd.contains("nova") -> {
                speak("হ্যাঁ বলো, আমি শুনছি! তোমার জন্য কী করতে পারি?")
            }

            // কেমন আছো
            cmd.contains("কেমন আছো") || cmd.contains("কী খবর") -> {
                speak("আমি খুব ভালো আছি! তুমি কেমন আছো?")
            }

            // সময়
            cmd.contains("সময়") || cmd.contains("কটা বাজে") || cmd.contains("time") -> {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                speak("এখন সময় হলো $time")
            }

            // তারিখ
            cmd.contains("তারিখ") || cmd.contains("আজকে") || cmd.contains("date") -> {
                val date = SimpleDateFormat("dd MMMM yyyy", Locale("bn", "IN")).format(Date())
                speak("আজকের তারিখ হলো $date")
            }

            // ধাঁধা
            cmd.contains("ধাঁধা") || cmd.contains("মজার") || cmd.contains("riddle") -> {
                speak(riddles.random())
            }

            // RGB লাইট
            cmd.contains("লাইট") || cmd.contains("rgb") || cmd.contains("আলো") -> {
                toggleRgb()
            }

            // YouTube
            cmd.contains("ইউটিউব") || cmd.contains("youtube") -> {
                speak("ইউটিউব খুলছি!")
                openApp("com.google.android.youtube")
            }

            // WhatsApp
            cmd.contains("হোয়াটসঅ্যাপ") || cmd.contains("whatsapp") -> {
                speak("হোয়াটসঅ্যাপ খুলছি!")
                openApp("com.whatsapp")
            }

            // Instagram
            cmd.contains("ইনস্টাগ্রাম") || cmd.contains("instagram") -> {
                speak("ইনস্টাগ্রাম খুলছি!")
                openApp("com.instagram.android")
            }

            // Facebook
            cmd.contains("ফেসবুক") || cmd.contains("facebook") -> {
                speak("ফেসবুক খুলছি!")
                openApp("com.facebook.katana")
            }

            // ফোন কল
            cmd.contains("কল") || cmd.contains("phone") || cmd.contains("ফোন") -> {
                speak("ডায়ালার খুলছি!")
                startActivity(Intent(Intent.ACTION_DIAL))
            }

            // SMS
            cmd.contains("মেসেজ") || cmd.contains("sms") || cmd.contains("এসএমএস") -> {
                speak("মেসেজ অ্যাপ খুলছি!")
                val smsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("sms:"))
                startActivity(smsIntent)
            }

            // Google Search
            cmd.contains("সার্চ") || cmd.contains("খোঁজো") || cmd.contains("search") -> {
                val query = cmd.replace("সার্চ", "").replace("খোঁজো", "").replace("search", "").trim()
                speak("$query সম্পর্কে গুগলে খুঁজছি!")
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query"))
                startActivity(intent)
            }

            else -> {
                speak("তুমি বলেছ: $raw। আমি এটা বুঝতে পারছি, তবে আরও পরিষ্কার করে বললে ভালো হয়!")
            }
        }
    }

    private fun openApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            speak("দুঃখিত, এই অ্যাপটা তোমার ফোনে ইনস্টল করা নেই।")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isActivityActive = false
        handler.removeCallbacksAndMessages(null)
        speechRecognizer?.destroy()
        tts?.shutdown()
    }
}
