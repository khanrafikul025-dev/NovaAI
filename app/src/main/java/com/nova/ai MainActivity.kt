package com.nova.ai

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.view.Gravity
import android.graphics.Color

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = "হ্যালো! আমি Nova AI।\nতোমার আসল Android APK তৈরি হচ্ছে!"
            textSize = 22f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0d1117"))
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
        }

        setContentView(textView)
    }
}
