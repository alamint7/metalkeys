package com.ghosttypewriter

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("ghost_kb_prefs", Context.MODE_PRIVATE)

        val bg = Color.parseColor("#ECEEEF")
        val card = Color.parseColor("#FFFFFF")
        val dark = Color.parseColor("#1E2124")
        val muted = Color.parseColor("#6B7279")

        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(36), dp(20), dp(28))
        }

        container.addView(TextView(this).apply {
            text = "Ghost Typewriter"
            textSize = 27f
            typeface = Typeface.SERIF
            setTextColor(dark)
        })
        container.addView(TextView(this).apply {
            text = "Mechanical Typewriter • Ghost Voice Typing • অভ্র • প্রভাত • EN"
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(4), 0, dp(18))
        })

        val setup = makeCard(card)
        setup.addView(makeTitle("Setup (3 Steps)", dark))
        setup.addView(makeButton("1. Enable Ghost Typewriter", dark, Color.WHITE) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        setup.addView(makeButton("2. Select Ghost Typewriter", Color.parseColor("#454C54"), Color.WHITE) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        setup.addView(makeButton("3. Allow Microphone (For Ghost Mode 👻)", Color.parseColor("#D32F2F"), Color.WHITE) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            }
        })
        container.addView(setup)

        val settings = makeCard(card)
        settings.addView(makeTitle("Typewriter Settings", dark))
        settings.addView(Switch(this).apply {
            text = "Typewriter Click & Bell Sound"
            textSize = 15f
            setTextColor(dark)
            isChecked = prefs.getBoolean("sound", true)
            setPadding(0, dp(6), 0, dp(6))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("sound", checked).apply() }
        })
        settings.addView(Switch(this).apply {
            text = "Key Vibration (Haptic)"
            textSize = 15f
            setTextColor(dark)
            isChecked = prefs.getBoolean("vibrate", true)
            setPadding(0, dp(6), 0, dp(10))
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("vibrate", checked).apply() }
        })
        settings.addView(TextView(this).apply {
            text = "Default Layout"
            textSize = 13f
            setTextColor(muted)
        })
        val rg = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val savedMode = prefs.getString("default_mode", "AVRO")
        listOf("AVRO" to "অভ্র", "PROBHAT" to "প্রভাত", "ENGLISH" to "EN").forEach { (k, label) ->
            rg.addView(RadioButton(this).apply {
                text = label
                setTextColor(dark)
                isChecked = savedMode == k
                setPadding(0, 0, dp(14), 0)
                setOnClickListener { prefs.edit().putString("default_mode", k).apply() }
            })
        }
        settings.addView(rg)
        container.addView(settings)

        val test = makeCard(card)
        test.addView(makeTitle("Test Typewriter & Ghost Mode", dark))
        test.addView(TextView(this).apply {
            text = "Tap the 👻 icon on the keyboard, pick বাংলা or English, and speak!"
            textSize = 12f
            setTextColor(muted)
            setPadding(0, 0, 0, dp(8))
        })
        test.addView(EditText(this).apply {
            hint = "Tap here to type or speak..."
            setHintTextColor(muted)
            setTextColor(dark)
            textSize = 16f
            typeface = Typeface.SERIF
            minHeight = dp(96)
            gravity = Gravity.TOP or Gravity.START
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Color.parseColor("#F5F6F8"))
                setStroke(dp(1), Color.parseColor("#D5DAE0"))
            }
        })
        container.addView(test)

        scroll.addView(container)
        setContentView(scroll)
    }

    private fun makeCard(color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = GradientDrawable().apply {
            cornerRadius = dp(14).toFloat()
            setColor(color)
            setStroke(dp(1), Color.parseColor("#DCE0E4"))
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(16) }
    }

    private fun makeTitle(text: String, color: Int) = TextView(this).apply {
        this.text = text
        textSize = 16f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(color)
        setPadding(0, 0, 0, dp(10))
    }

    private fun makeButton(text: String, bgColor: Int, txtColor: Int, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        isAllCaps = false
        textSize = 14.5f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(txtColor)
        background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            setColor(bgColor)
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(46)
        ).apply { bottomMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    private fun dp(value: Int) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics
    ).toInt()
}
