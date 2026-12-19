package com.nova.ai

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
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
            } else {
                statusText.text = "কিছু শুনতে পাইনি, আবার চেষ্টা করো"
            }
        } else {
            statusText.text = "কথা বলতে নিচের বাটনে ট্যাপ করো"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0D1117"))
            setPadding(48, 80, 48, 64)
        }

        val title = TextView(this).apply {
            text = "✦ NOVA AI"
            textSize = 26f
            setTextColor(Color.parseColor("#58A6FF"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }
        root.addView(title)

        statusText = TextView(this).apply {
            text = "● অনলাইন • কথা বলতে নিচের বাটনে ট্যাপ করো"
            textSize = 14f
            setTextColor(Color.parseColor("#3FB950"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        root.addView(statusText)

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
        statusText.text = "● শুনছি... বাংলায় বলো"
        statusText.setTextColor(Color.parseColor("#58A6FF"))
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Nova শুনছে... বাংলায় বলো")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            statusText.text = "● ভয়েস সার্ভিস পাওয়া যায়নি"
            addMessage("Nova", "তোমার ফোনে ভয়েস রিকগনিশন পাওয়া যায়নি।")
        }
    }

    private fun handleUserCommand(input: String) {
        addMessage("তুমি", input)
        val cmd = input.lowercase()

        val reply = when {
            cmd.contains("ডেভলপ") || cmd.contains("ডেভেলপ") || cmd.contains("বানিয়েছে") || cmd.contains("তৈরি করেছে") || cmd.contains("মালিক") -> {
                statusText.text = "● উত্তর দিচ্ছি..."
                "আমাকে তৈরি করেছেন রফিকুল খান! আমি তার নিজের তৈরি পার্সোনাল এআই অ্যাসিস্ট্যান্ট।"
            }

            cmd.contains("স্ক্রিন লক") || cmd.contains("লক করো") || cmd.contains("screen lock") || cmd.contains("ফোন লক") -> {
                val service = NovaAccessibilityService.instance
                if (service != null) {
                    statusText.text = "● স্ক্রিন লক করছি..."
                    service.lockScreen()
                    "ঠিক আছে, স্ক্রিন লক করে দিচ্ছি।"
                } else {
                    statusText.text = "● Accessibility পারমিশন দরকার"
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    "স্ক্রিন লক করার জন্য ফোনের সেটিংস থেকে Nova AI-এর Accessibility পারমিশন অন করে দাও।"
                }
            }

            cmd.contains("হ্যালো") || cmd.contains("হাই") || cmd.contains("hello") -> {
                statusText.text = "● অনলাইন"
                "হ্যালো! বলো, আমি Nova, তোমার জন্য কী করতে পারি?"
            }

            cmd.contains("নাম") -> {
                statusText.text = "● অনলাইন"
                "আমার নাম Nova AI। আমি রফিকুল খানের তৈরি পার্সোনাল অ্যাসিস্ট্যান্ট!"
            }

            cmd.contains("কেমন আছ") -> {
                statusText.text = "● অনলাইন"
                "আমি একদম দারুণ আছি! তুমি কেমন আছ?"
            }

            cmd.contains("সময়") || cmd.contains("কটা বাজে") || cmd.contains("time") -> {
                val time = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                statusText.text = "● সময়: $time"
                "এখন সময় $time"
            }

            cmd.contains("তারিখ") || cmd.contains("আজকে") || cmd.contains("date") -> {
                val date = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date())
                statusText.text = "● তারিখ: $date"
                "আজকের তারিখ $date"
            }

            cmd.contains("youtube") || cmd.contains("ইউটিউব") -> {
                statusText.text = "● YouTube খুলছি..."
                openApp("com.google.android.youtube", "https://www.youtube.com")
                "ঠিক আছে, ইউটিউব খুলে দিচ্ছি।"
            }

            cmd.contains("whatsapp") || cmd.contains("হোয়াটসঅ্যাপ") -> {
                statusText.text = "● WhatsApp খুলছি..."
                openApp("com.whatsapp", "https://www.whatsapp.com")
                "হোয়াটসঅ্যাপ খুলে দিচ্ছি।"
            }

            cmd.contains("facebook") || cmd.contains("ফেসবুক") -> {
                statusText.text = "● Facebook খুলছি..."
                openApp("com.facebook.katana", "https://www.facebook.com")
                "ফেসবুক খুলে দিচ্ছি।"
            }

            cmd.contains("chrome") || cmd.contains("ক্রোম") -> {
                statusText.text = "● Chrome খুলছি..."
                openApp("com.android.chrome", "https://www.google.com")
                "ক্রোম ব্রাউজার খুলে দিচ্ছি।"
            }

            cmd.contains("camera") || cmd.contains("ক্যামেরা") -> {
                statusText.text = "● ক্যামেরা খুলছি..."
                startActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                "ক্যামেরা খুলে দিচ্ছি।"
            }

            else -> {
                statusText.text = "● অনলাইন • নতুন কমান্ডের জন্য প্রস্তুত"
                "তুমি বলেছ: $input। আমি এখনো শিখছি, খুব তাড়াতাড়ি আরও স্মার্ট হবো!"
            }
        }

        statusText.setTextColor(Color.parseColor("#3FB950"))
        addMessage("Nova", reply)
        speak(reply)
    }

    private fun openApp(packageName: String, fallbackUrl: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
        startActivity(intent)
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
