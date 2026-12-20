package com.nova.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telephony.SmsManager
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var tts: TextToSpeech
    private lateinit var speechRecognizer: SpeechRecognizer
    private lateinit var characterView: NovaCharacterView
    private lateinit var statusText: TextView
    private lateinit var userSpeechText: TextView
    private var isTtsReady = false
    private var isListening = false
    private val handler = Handler(Looper.getMainLooper())

    private val riddles = listOf(
        "কোন জিনিস যত বেশি ধোবে, তত বেশি নোংরা হবে? ... উত্তর হলো: জল!",
        "এমন কী জিনিস আছে যা তোমার নিজের, কিন্তু সবাই অন্যরা ব্যবহার করে? ... উত্তর হলো: তোমার নাম!",
        "একটা ঘরের চার কোণে চারটে বিড়াল বসে আছে, প্রত্যেকটা বিড়াল বাকি তিনটেকে দেখছে। মোট কটা বিড়াল? ... উত্তর হলো: চারটে!",
        "কোন ফল পাকে কিন্তু খাওয়া যায় না? ... উত্তর হলো: চুল বা দড়ি!"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // সব জরুরি পারমিশন একবারে চেয়ে নেওয়া
        val permissions = arrayOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.SEND_SMS,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS
        )
        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 101)
        }

        // ডার্ক UI ও অ্যানিমেটেড মেয়ে রোবট ক্যারেক্টার লেআউট
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#0B0F1A"))
            setPadding(40, 80, 40, 60)
        }

        val titleText = TextView(this).apply {
            text = "NOVA AI"
            textSize = 28f
            setTextColor(Color.parseColor("#00E5FF"))
            gravity = Gravity.CENTER
            paint.isFakeBoldText = true
        }

        // আমাদের তৈরি করা কিউট মেয়ে রোবট ক্যারেক্টার
        characterView = NovaCharacterView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 650
            ).apply { topMargin = 30; bottomMargin = 20 }
        }

        statusText = TextView(this).apply {
            text = "হ্যালো! আমি নোভা। 'নোভা' বলে ডাকো বা নিচে ট্যাপ করো।"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(20, 20, 20, 20)
        }

        userSpeechText = TextView(this).apply {
            text = ""
            textSize = 15f
            setTextColor(Color.parseColor("#00FF87"))
            gravity = Gravity.CENTER
            setPadding(20, 10, 20, 30)
        }

        val micButton = Button(this).apply {
            text = "কথা বলো (MIC)"
            textSize = 16f
            setTextColor(Color.BLACK)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#00E5FF"))
                cornerRadius = 50f
            }
            setPadding(60, 25, 60, 25)
            setOnClickListener { startListening() }
        }

        val rgbButton = Button(this).apply {
            text = "RGB লাইট চালু / বন্ধ"
            textSize = 14f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FF4081"))
                cornerRadius = 50f
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 30 }
            setPadding(50, 20, 50, 20)
            setOnClickListener {
                startService(Intent(this@MainActivity, NovaOverlayService::class.java))
            }
        }

        rootLayout.addView(titleText)
        rootLayout.addView(characterView)
        rootLayout.addView(statusText)
        rootLayout.addView(userSpeechText)
        rootLayout.addView(micButton)
        rootLayout.addView(rgbButton)
        setContentView(rootLayout)

        // TTS সেটআপ
        tts = TextToSpeech(this, this)
        val wakeIntent = Intent(this, NovaWakeService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(wakeIntent)
        } else {
            startService(wakeIntent)
        }

        // Speech Recognizer সেটআপ
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        setupRecognizer()

        // অ্যাপ ওপেন হলেই নিজে থেকে শোনা শুরু করবে
        handler.postDelayed({ startListening() }, 1200)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val bnLocale = Locale("bn", "IN")
            val result = tts.setLanguage(bnLocale)
            isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            if (isTtsReady) {
                tts.setPitch(1.25f)
                tts.setSpeechRate(0.95f)
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        runOnUiThread {
                            characterView.isSpeaking = true
                            characterView.isListening = false
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        runOnUiThread {
                            characterView.isSpeaking = false
                            // কথা শেষ হলেই আবার হ্যান্ডস-ফ্রি শুনতে শুরু করবে
                            handler.postDelayed({ startListening() }, 500)
                        }
                    }

                    override fun onError(utteranceId: String?) {
                        runOnUiThread {
                            characterView.isSpeaking = false
                            handler.postDelayed({ startListening() }, 500)
                        }
                    }
                })
                speak("হ্যালো! আমি নোভা, তোমার পার্সোনাল এআই অ্যাসিস্ট্যান্ট। বলো, কী সাহায্য করতে পারি?")
            }
        }
    }

    private fun setupRecognizer() {
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                characterView.isListening = true
                statusText.text = "শুনছি..."
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
                characterView.isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
                characterView.isListening = false
                // কোনো এরর বা নীরবতা হলে আবার নিজে থেকেই শুনবে
                handler.postDelayed({ startListening() }, 1000)
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                characterView.isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val command = matches[0]
                    userSpeechText.text = "তুমি বললে: $command"
                    handleCommand(command.lowercase(Locale.getDefault()))
                } else {
                    handler.postDelayed({ startListening() }, 800)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) return
        if (isListening || characterView.isSpeaking) return

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            speechRecognizer.startListening(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun speak(text: String) {
        statusText.text = text
        if (isTtsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "NOVA_ID_${System.currentTimeMillis()}")
        }
    }

    private fun handleCommand(cmd: String) {
        when {
            cmd.contains("হ্যালো") || cmd.contains("নোভা") || cmd.contains("nova") || cmd.contains("কেমন আছো") -> {
                speak("হ্যালো! আমি একদম ভালো আছি। বলো, আজকে কী করতে হবে?")
            }

            cmd.contains("সময়") || cmd.contains("কটা বাজে") || cmd.contains("time") -> {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                speak("এখন সময় হলো $time")
            }

            cmd.contains("তারিখ") || cmd.contains("date") || cmd.contains("আজ কি বার") -> {
                val date = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale.getDefault()).format(Date())
                speak("আজকের তারিখ হলো $date")
            }

            cmd.contains("ধাঁধা") || cmd.contains("riddle") -> {
                speak(riddles.random())
            }

            cmd.contains("ইউটিউব") || cmd.contains("youtube") -> {
                speak("ইউটিউব ওপেন করছি।")
                openApp("com.google.android.youtube", "https://www.youtube.com")
            }

            cmd.contains("হোয়াটসঅ্যাপ") || cmd.contains("whatsapp") -> {
                speak("হোয়াটসঅ্যাপ ওপেন করছি।")
                openApp("com.whatsapp", "https://wa.me/")
            }

            cmd.contains("ইনস্টাগ্রাম") || cmd.contains("instagram") -> {
                speak("ইনস্টাগ্রাম ওপেন করছি।")
                openApp("com.instagram.android", "https://www.instagram.com")
            }

            cmd.contains("ফেসবুক") || cmd.contains("facebook") -> {
                speak("ফেসবুক ওপেন করছি।")
                openApp("com.facebook.katana", "https://www.facebook.com")
            }

            cmd.contains("কল") || cmd.contains("call") -> {
                val digits = cmd.replace(Regex("[^0-9]"), "")
                if (digits.length >= 10) {
                    speak("$digits নম্বরে কল করছি।")
                    val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$digits"))
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                        == PackageManager.PERMISSION_GRANTED
                    ) startActivity(callIntent)
                } else {
                    speak("কল করার জন্য দয়া করে নম্বরটা বলো।")
                }
            }

            cmd.contains("মেসেজ") || cmd.contains("sms") -> {
                val digits = cmd.replace(Regex("[^0-9]"), "")
                if (digits.length >= 10) {
                    try {
                        SmsManager.getDefault().sendTextMessage(digits, null, "হ্যালো! নোভা এআই থেকে পাঠানো হলো।", null, null)
                        speak("$digits নম্বরে মেসেজ পাঠিয়ে দিয়েছি।")
                    } catch (e: Exception) {
                        speak("মেসেজ পাঠাতে পারলাম না।")
                    }
                } else {
                    speak("মেসেজ পাঠানোর জন্য নম্বরটা বলো।")
                }
            }

            cmd.contains("স্ট্যাটাস") || cmd.contains("স্টোরি") || cmd.contains("শেয়ার") -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Nova AI দিয়ে তৈরি আমার নতুন স্ট্যাটাস!")
                }
                startActivity(Intent.createChooser(shareIntent, "স্ট্যাটাস/স্টোরি শেয়ার করো"))
                speak("শেয়ার করার অপশন খুলে দিয়েছি।")
            }

            cmd.contains("লাইট") || cmd.contains("rgb") -> {
                startService(Intent(this, NovaOverlayService::class.java))
                speak("আরজিবি এজ লাইট চালু করে দিয়েছি।")
            }

            else -> {
                speak("তুমি বলেছ: $cmd। আমি এখনই এটা শিখে নিচ্ছি!")
            }
        }
    }

    private fun openApp(packageName: String, fallbackUrl: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        if (::speechRecognizer.isInitialized) {
            speechRecognizer.destroy()
        }
    }
}
