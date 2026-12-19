package com.nova.ai

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var chatLog: TextView
    private lateinit var statusText: TextView
    private lateinit var tts: TextToSpeech
    private var isTtsReady = false

    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                handleUserCommand(spokenText)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        // মেইন ডার্ক ব্যাকগ্রাউন্ড লেআউট
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0D1117"))
            setPadding(48, 80, 48, 64)
        }

        // টাইটেল
        val title = TextView(this).apply {
            text = "✦ NOVA AI"
            textSize = 26f
            setTextColor(Color.parseColor("#58A6FF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }
        root.addView(title)

        // স্ট্যাটাস টেক্সট
        statusText = TextView(this).apply {
            text = "কথা বলতে নিচের বাটনে ট্যাপ করো"
            textSize = 14f
            setTextColor(Color.parseColor("#8B949E"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        root.addView(statusText)

        // চ্যাট লগ (স্ক্রল করা যাবে)
        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            val cardBg = GradientDrawable().apply {
                setColor(Color.parseColor("#161B22"))
                cornerRadius = 32f
                setStroke(2, Color.parseColor("#30363D"))
            }
            background = cardBg
            setPadding(36, 36, 36, 36)
        }

        chatLog = TextView(this).apply {
            text = "Nova: হ্যালো! আমি Nova AI। আজকে তোমাকে কীভাবে সাহায্য করতে পারি?\n\n"
            textSize = 17f
            setTextColor(Color.parseColor("#E6EDF3"))
            setLineSpacing(10f, 1.2f)
        }
        scrollView.addView(chatLog)
        root.addView(scrollView)

        // মাইক বাটন
        val micButton = Button(this).apply {
            text = "🎤  কথা বলুন"
            textSize = 18f
            setTextColor(Color.WHITE)
            isAllCaps = false
            val btnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#238636"))
                cornerRadius = 100f
            }
            background = btnBg
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                150
            )
            params.topMargin = 48
            layoutParams = params

            setOnClickListener {
                startVoiceInput()
            }
        }
        root.addView(micButton)

        setContentView(root)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val bnLocale = Locale("bn", "IN")
            val result = tts.setLanguage(bnLocale)
            isTtsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Nova শুনছে... বাংলায় বলো")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            addMessage("Nova", "তোমার ফোনে ভয়েস রিকগনিশন পাওয়া যায়নি।")
        }
    }

    private fun handleUserCommand(input: String) {
        addMessage("তুমি", input)
        val cmd = input.lowercase()

        val reply = when {
            cmd.contains("হ্যালো") || cmd.contains("হাই") || cmd.contains("hello") ->
                "হ্যালো! বলো, আমি Nova, তোমার জন্য কী করতে পারি?"

            cmd.contains("নাম") ->
                "আমার নাম Nova AI। আমি তোমার নিজের তৈরি পার্সোনাল অ্যাসিস্ট্যান্ট!"

            cmd.contains("কেমন আছ") ->
                "আমি একদম দারুণ আছি! তুমি কেমন আছ?"

            cmd.contains("সময়") || cmd.contains("কটা বাজে") || cmd.contains("time") -> {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                "এখন সময় $time"
            }

            cmd.contains("তারিখ") || cmd.contains("আজকে") || cmd.contains("date") -> {
                val date = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
                "আজকের তারিখ $date"
            }

            cmd.contains("youtube") || cmd.contains("ইউটিউব") -> {
                val ytIntent = packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                startActivity(ytIntent)
                "ঠিক আছে, ইউটিউব খুলে দিচ্ছি।"
            }

            else -> "তুমি বলেছ: $input। আমি এখনো শিখছি, খুব তাড়াতাড়ি আরও স্মার্ট হবো!"
        }

        addMessage("Nova", reply)
        speak(reply)
    }

    private fun addMessage(sender: String, message: String) {
        chatLog.append("$sender: $message\n\n")
    }

    private fun speak(text: String) {
        if (isTtsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
        super.onDestroy()
    }
}
