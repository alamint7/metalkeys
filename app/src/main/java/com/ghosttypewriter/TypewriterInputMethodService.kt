package com.ghosttypewriter

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class TypewriterInputMethodService : InputMethodService() {

    private lateinit var prefs: SharedPreferences
    private lateinit var rootContainer: LinearLayout
    private lateinit var topBar: LinearLayout
    private lateinit var emojiStrip: HorizontalScrollView
    private lateinit var keyboardDeck: FrameLayout
    private lateinit var mechanismView: TypewriterMechanismView
    private lateinit var rowsContainer: LinearLayout
    private val ghostKeyViews = mutableMapOf<Char, TextView>()
    private val ghostKeyPressBackgrounds = mutableMapOf<TextView, Drawable>()
    private val ghostKeyBaseBackgrounds = mutableMapOf<TextView, Drawable>()

    private var currentMode: KeyboardMode = KeyboardMode.ENGLISH
    private var lastTextMode: KeyboardMode = KeyboardMode.ENGLISH
    private var shifted: Boolean = false
    private var avroBuffer = StringBuilder()

    // Ghost Mode (voice typing)
    private var ghostActive = false
    private var ghostLangCode = "bn-BD" // Default Bangla; user can toggle English ▾ / বাংলা ▾
    private var speechRecognizer: SpeechRecognizer? = null
    private var ghostWaveView: GhostWaveView? = null
    private var isListening = false

    private val handler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null
    private var spaceDownX = 0f
    private var spaceSwiped = false

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("ghost_kb_prefs", Context.MODE_PRIVATE)
        currentMode = when (prefs.getString("default_mode", "AVRO")) {
            "ENGLISH" -> KeyboardMode.ENGLISH
            "PROBHAT" -> KeyboardMode.PROBHAT
            else -> KeyboardMode.AVRO
        }
        lastTextMode = currentMode
        ghostLangCode = prefs.getString("ghost_lang", "bn-BD") ?: "bn-BD"
    }

    override fun onCreateInputView(): View {
        rootContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#EBEEF0"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Top bar (suggestions OR Ghost Mode bar)
        topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#F5F6F8"))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
            )
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }

        // Scrollable emoji panel (hidden unless Emoji mode is open)
        emojiStrip = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#F5F6F8"))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(86)
            )
        }
        val emojiRowWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val er1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val er2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        KeyboardLayouts.emojis.forEachIndexed { idx, emo ->
            val tv = TextView(this).apply {
                text = emo
                textSize = 24f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(2), dp(8), dp(2))
                setOnClickListener {
                    playTypewriterFeedback(0.5f)
                    currentInputConnection?.commitText(emo, 1)
                }
            }
            if (idx % 2 == 0) er1.addView(tv) else er2.addView(tv)
        }
        emojiRowWrapper.addView(er1)
        emojiRowWrapper.addView(er2)
        emojiStrip.addView(emojiRowWrapper)

        // Keyboard deck with real animated metal lever bars behind the round keys!
        keyboardDeck = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(236)
            )
        }

        mechanismView = TypewriterMechanismView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        rowsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(4), dp(14), dp(4), dp(10))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        keyboardDeck.addView(mechanismView)
        keyboardDeck.addView(rowsContainer)

        rootContainer.addView(topBar)
        rootContainer.addView(emojiStrip)
        rootContainer.addView(keyboardDeck)

        renderAll()
        return rootContainer
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        commitAvroBuffer()
        renderAll()
    }

    override fun onFinishInput() {
        stopGhostListening()
        commitAvroBuffer()
        super.onFinishInput()
    }

    override fun onDestroy() {
        destroySpeechRecognizer()
        super.onDestroy()
    }

    private fun renderAll() {
        if (!::rootContainer.isInitialized) return
        emojiStrip.visibility = if (currentMode == KeyboardMode.EMOJI) View.VISIBLE else View.GONE
        renderTopBar()
        renderRows()
    }

    private fun renderTopBar() {
        topBar.removeAllViews()

        // Left button: quick cycle language / mode (EN -> অভ্র -> প্রভাত)
        val langCycleBtn = TextView(this).apply {
            text = when (lastTextMode) {
                KeyboardMode.ENGLISH -> "EN"
                KeyboardMode.AVRO -> "অভ্র"
                KeyboardMode.PROBHAT -> "প্রভ"
                else -> "EN"
            }
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#212121"))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#E3E6EA"))
                setStroke(dp(1), Color.parseColor("#C7CCD1"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(32)).apply { rightMargin = dp(8) }
            setOnClickListener {
                playTypewriterFeedback(0.05f)
                val next = when (lastTextMode) {
                    KeyboardMode.ENGLISH -> KeyboardMode.AVRO
                    KeyboardMode.AVRO -> KeyboardMode.PROBHAT
                    else -> KeyboardMode.ENGLISH
                }
                switchMode(next)
            }
        }
        topBar.addView(langCycleBtn)

        // Center area: either Ghost Voice Mode (language dropdown + glowing waveform) OR suggestions
        if (ghostActive) {
            val langPick = TextView(this).apply {
                text = if (ghostLangCode == "bn-BD") "বাংলা ▾" else "English ▾"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#202124"))
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = GradientDrawable().apply {
                    cornerRadius = dp(8).toFloat()
                    setColor(Color.parseColor("#E7EAEE"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(32)
                ).apply { rightMargin = dp(8) }
                setOnClickListener {
                    ghostLangCode = if (ghostLangCode == "bn-BD") "en-US" else "bn-BD"
                    prefs.edit().putString("ghost_lang", ghostLangCode).apply()
                    playTypewriterFeedback(0.25f)
                    if (isListening) {
                        stopGhostListening()
                        startGhostListening()
                    }
                    renderTopBar()
                }
            }
            topBar.addView(langPick)

            val wave = GhostWaveView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                    rightMargin = dp(6)
                }
                setListening(isListening)
                setOnClickListener {
                    if (isListening) stopGhostListening() else startGhostListening()
                }
            }
            ghostWaveView = wave
            topBar.addView(wave)
        } else {
            val centerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }

            if (currentMode == KeyboardMode.AVRO && avroBuffer.isNotEmpty()) {
                val raw = avroBuffer.toString()
                for (cand in AvroPhonetic.suggestions(raw)) {
                    val tv = TextView(this).apply {
                        text = cand
                        textSize = 16f
                        typeface = Typeface.SERIF
                        gravity = Gravity.CENTER
                        setTextColor(Color.parseColor("#111111"))
                        setPadding(dp(10), 0, dp(10), 0)
                        setOnClickListener {
                            playTypewriterFeedback(0.5f)
                            currentInputConnection?.commitText(cand, 1)
                            avroBuffer.clear()
                            renderTopBar()
                        }
                    }
                    centerRow.addView(tv)
                }
                val rawView = TextView(this).apply {
                    text = "($raw)"
                    textSize = 12f
                    setTextColor(Color.parseColor("#757B82"))
                }
                centerRow.addView(rawView)
            } else {
                val labels = if (lastTextMode == KeyboardMode.ENGLISH) listOf("I'm", "I", "The")
                             else listOf("আমি", "তুমি", "ভালো")
                labels.forEachIndexed { idx, w ->
                    val tv = TextView(this).apply {
                        text = w
                        textSize = 15f
                        typeface = Typeface.DEFAULT
                        gravity = Gravity.CENTER
                        setTextColor(Color.parseColor("#2A2E33"))
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                        setOnClickListener {
                            playTypewriterFeedback(0.5f)
                            ghostTypeText("$w ")
                        }
                    }
                    centerRow.addView(tv)
                    if (idx < labels.lastIndex) {
                        centerRow.addView(View(this).apply {
                            setBackgroundColor(Color.parseColor("#D6DADE"))
                            layoutParams = LinearLayout.LayoutParams(dp(1), dp(20))
                        })
                    }
                }
            }
            topBar.addView(centerRow)
        }

        // Clipboard button
        val clipBtn = TextView(this).apply {
            text = "📋"
            textSize = 16f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
            setOnClickListener {
                playTypewriterFeedback(0.8f)
                pasteFromClipboard()
            }
        }
        topBar.addView(clipBtn)

        // Ghost Mode button (👻) — toggles voice auto-typing mode!
        val ghostBtn = TextView(this).apply {
            text = if (ghostActive) "●" else "👻"
            textSize = if (ghostActive) 18f else 17f
            gravity = Gravity.CENTER
            setTextColor(if (ghostActive) Color.WHITE else Color.parseColor("#111111"))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(if (ghostActive) Color.parseColor("#0D0F12") else Color.parseColor("#E3E6EA"))
            }
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(34)).apply { leftMargin = dp(4) }
            setOnClickListener {
                toggleGhostMode()
            }
        }
        topBar.addView(ghostBtn)
    }

    private fun renderRows() {
        rowsContainer.removeAllViews()
        ghostKeyViews.clear()
        ghostKeyPressBackgrounds.clear()
        ghostKeyBaseBackgrounds.clear()
        val rows = KeyboardLayouts.getRows(currentMode, shifted)

        for ((rowIndex, row) in rows.withIndex()) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(51)
                ).apply {
                    topMargin = dp(3)
                }
                if (rowIndex == 1) {
                    setPadding(dp(16), 0, dp(16), 0)
                }
            }

            val count = row.size
            row.forEachIndexed { keyIdx, spec ->
                val normX = (keyIdx + 0.5f) / count.toFloat()
                val baseBg = makeTypewriterKeyDrawable(pressed = false, isRed = spec.isRed, isRound = spec.isRound)
                val pressBg = makeTypewriterKeyDrawable(pressed = true, isRed = spec.isRed, isRound = spec.isRound)

                val keyView = TextView(this).apply {
                    text = spec.label
                    gravity = Gravity.CENTER
                    typeface = if (spec.isRound && spec.label.length == 1 && spec.label[0].isLetter())
                        Typeface.SERIF else Typeface.DEFAULT
                    setTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        when {
                            spec.code == "ENTER" -> 22f
                            spec.code == "BACK" -> 20f
                            spec.code == "SHIFT" -> 20f
                            spec.code == "EMOJI" -> 18f
                            spec.code == "SYM" || spec.code == "BACK_MODE" -> 14f
                            spec.code == "SPACE" -> 12f
                            else -> 19f
                        }
                    )
                    setTextColor(
                        when {
                            spec.isRed -> Color.parseColor("#2B0505")
                            spec.code == "SPACE" -> Color.parseColor("#6E747C")
                            else -> Color.parseColor("#1D2024")
                        }
                    )
                    background = baseBg
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        if (spec.isRound) dp(44) else dp(44),
                        spec.weight
                    ).apply {
                        leftMargin = dp(2)
                        rightMargin = dp(2)
                    }
                    isClickable = true
                    isFocusable = false
                }

                ghostKeyPressBackgrounds[keyView] = pressBg
                ghostKeyBaseBackgrounds[keyView] = baseBg
                if (spec.code == "SPACE") {
                    ghostKeyViews[' '] = keyView
                } else if (spec.code.isEmpty() && spec.output.isNotEmpty()) {
                    spec.output.forEach { ghostKeyViews[it.lowercaseChar()] = keyView }
                    spec.label.forEach { if (it.isLetterOrDigit()) ghostKeyViews[it.lowercaseChar()] = keyView }
                }

                keyView.setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            v.background = pressBg
                            v.animate().scaleX(0.91f).scaleY(0.91f).translationY(dp(3).toFloat()).setDuration(45).start()
                            playTypewriterFeedback(normX, isEnter = spec.code == "ENTER")
                            if (spec.code == "SPACE") {
                                spaceDownX = event.x
                                spaceSwiped = false
                            } else if (spec.code == "BACK") {
                                handleBackspace()
                                startRepeat {
                                    mechanismView.triggerLeverAtNormalizedX(normX)
                                    handleBackspace()
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (spec.code == "SPACE" && !spaceSwiped) {
                                val dx = event.x - spaceDownX
                                val threshold = dp(40).toFloat()
                                if (kotlin.math.abs(dx) >= threshold) {
                                    spaceSwiped = true
                                    cycleLanguageMode(forward = dx > 0)
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP -> {
                            v.background = baseBg
                            v.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(90).start()
                            stopRepeat()
                            if (spec.code == "SPACE") {
                                if (!spaceSwiped) handleKeyPress(spec)
                                spaceSwiped = false
                            } else if (spec.code != "BACK") {
                                handleKeyPress(spec)
                            }
                            true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            v.background = baseBg
                            v.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(90).start()
                            stopRepeat()
                            spaceSwiped = false
                            true
                        }
                        else -> false
                    }
                }
                rowLayout.addView(keyView)
            }
            rowsContainer.addView(rowLayout)
        }
    }

    /**
     * Vintage round/pill chrome-rimmed typewriter key matching the user's screenshots.
     */
    private fun makeTypewriterKeyDrawable(pressed: Boolean, isRed: Boolean, isRound: Boolean): Drawable {
        val radius = if (isRound) dp(30).toFloat() else dp(22).toFloat()

        val shadow = GradientDrawable().apply {
            cornerRadius = radius
            setColor(Color.parseColor("#35000000"))
        }

        val outerRimColors = if (isRed) {
            intArrayOf(Color.parseColor("#F58A8A"), Color.parseColor("#C62828"), Color.parseColor("#7F0000"))
        } else {
            intArrayOf(Color.parseColor("#FFFFFF"), Color.parseColor("#A4ACB4"), Color.parseColor("#6E767E"))
        }
        val outerRim = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, outerRimColors).apply {
            cornerRadius = radius
        }

        val faceColors = when {
            isRed && pressed -> intArrayOf(Color.parseColor("#B71C1C"), Color.parseColor("#E53935"))
            isRed -> intArrayOf(Color.parseColor("#EF5350"), Color.parseColor("#D32F2F"))
            pressed -> intArrayOf(Color.parseColor("#C8CDD2"), Color.parseColor("#E6E9EC"))
            else -> intArrayOf(Color.parseColor("#FAFBFD"), Color.parseColor("#E2E6EA"))
        }
        val face = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, faceColors).apply {
            cornerRadius = radius - dp(2)
            setStroke(dp(1), if (isRed) Color.parseColor("#8E0000") else Color.parseColor("#BDC4CB"))
        }

        val layers = LayerDrawable(arrayOf(shadow, outerRim, face))
        layers.setLayerInset(1, 0, 0, 0, if (pressed) dp(1) else dp(3))
        layers.setLayerInset(2, dp(2), dp(2), dp(2), if (pressed) dp(2) else dp(5))
        return layers
    }

    // ---------- Ghost Mode (Voice Auto-Typing with Typewriter Animation!) ----------

    private fun toggleGhostMode() {
        if (!ghostActive) {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Grant Microphone permission in Ghost Typewriter app first!", Toast.LENGTH_LONG).show()
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
                return
            }
            ghostActive = true
            renderTopBar()
            startGhostListening()
        } else {
            ghostActive = false
            stopGhostListening()
            renderTopBar()
        }
    }

    private fun startGhostListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "Speech recognition not available on this device", Toast.LENGTH_SHORT).show()
            return
        }
        destroySpeechRecognizer()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    ghostWaveView?.setListening(true)
                }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {
                    ghostWaveView?.updateRms(rmsdB)
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onError(error: Int) {
                    isListening = false
                    ghostWaveView?.setListening(false)
                    if (ghostActive && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        handler.postDelayed({ if (ghostActive) startGhostListening() }, 350)
                    }
                }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull()?.trim()
                    if (!spoken.isNullOrEmpty()) {
                        currentInputConnection?.finishComposingText()
                        ghostTypeText("$spoken ")
                    }
                    isListening = false
                    ghostWaveView?.setListening(false)
                    if (ghostActive) {
                        handler.postDelayed({ if (ghostActive) startGhostListening() }, 350)
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull()
                    if (!partial.isNullOrEmpty()) {
                        currentInputConnection?.setComposingText(partial, 1)
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, ghostLangCode)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            isListening = false
        }
    }

    private fun stopGhostListening() {
        isListening = false
        ghostWaveView?.setListening(false)
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
    }

    private fun destroySpeechRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    /**
     * Ghost auto-types the text character-by-character while kicking the typewriter levers
     * and playing the mechanical click sound!
     */
    private fun ghostTypeText(text: String) {
        val ic = currentInputConnection ?: return
        var index = 0
        val step = object : Runnable {
            override fun run() {
                if (index < text.length) {
                    val ch = text[index]
                    ic.commitText(ch.toString(), 1)
                    animateGhostKey(ch)
                    if (prefs.getBoolean("sound", true) && ch != ' ') {
                        TypewriterSound.playClick()
                    }
                    index++
                    handler.postDelayed(this, 32L)
                }
            }
        }
        handler.post(step)
    }

    private fun pasteFromClipboard() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val item = cm.primaryClip?.getItemAt(0)?.text?.toString()
        if (!item.isNullOrEmpty()) {
            currentInputConnection?.commitText(item, 1)
        }
    }

    private fun cycleLanguageMode(forward: Boolean) {
        val order = listOf(KeyboardMode.ENGLISH, KeyboardMode.AVRO, KeyboardMode.PROBHAT)
        val idx = order.indexOf(lastTextMode).let { if (it == -1) 0 else it }
        val nextIdx = if (forward) (idx + 1) % order.size else (idx - 1 + order.size) % order.size
        val nextMode = order[nextIdx]
        switchMode(nextMode)
        val label = when (nextMode) {
            KeyboardMode.ENGLISH -> "English"
            KeyboardMode.AVRO -> "অভ্র (Avro)"
            KeyboardMode.PROBHAT -> "প্রভাত (Probhat)"
            else -> ""
        }
        if (label.isNotEmpty()) {
            Toast.makeText(this, label, Toast.LENGTH_SHORT).show()
        }
    }

    private fun switchMode(mode: KeyboardMode) {
        commitAvroBuffer()
        if (mode == KeyboardMode.ENGLISH || mode == KeyboardMode.AVRO || mode == KeyboardMode.PROBHAT) {
            lastTextMode = mode
        }
        currentMode = mode
        shifted = false
        renderAll()
    }

    private fun handleKeyPress(spec: KeySpec) {
        val ic = currentInputConnection ?: return
        when (spec.code) {
            "SHIFT" -> {
                shifted = !shifted
                renderRows()
            }
            "SYM" -> {
                commitAvroBuffer()
                currentMode = KeyboardMode.SYMBOLS
                shifted = false
                renderAll()
            }
            "EMOJI" -> {
                commitAvroBuffer()
                currentMode = if (currentMode == KeyboardMode.EMOJI) lastTextMode else KeyboardMode.EMOJI
                shifted = false
                renderAll()
            }
            "BACK_MODE" -> {
                currentMode = lastTextMode
                shifted = false
                renderAll()
            }
            "SPACE" -> {
                if (currentMode == KeyboardMode.AVRO && avroBuffer.isNotEmpty()) commitAvroBuffer()
                ic.commitText(" ", 1)
            }
            "ENTER" -> {
                if (currentMode == KeyboardMode.AVRO && avroBuffer.isNotEmpty()) commitAvroBuffer()
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                    ?: EditorInfo.IME_ACTION_NONE
                if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                    ic.performEditorAction(action)
                } else {
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
                    ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
                }
            }
            else -> {
                val out = spec.output
                if (currentMode == KeyboardMode.AVRO && out.length == 1 && out[0].isLetter()) {
                    avroBuffer.append(out)
                    ic.setComposingText(AvroPhonetic.transliterate(avroBuffer.toString()), 1)
                    if (shifted) { shifted = false; renderRows() }
                    renderTopBar()
                } else {
                    if (currentMode == KeyboardMode.AVRO && avroBuffer.isNotEmpty()) commitAvroBuffer()
                    ic.commitText(out, 1)
                    if (shifted && (currentMode == KeyboardMode.ENGLISH || currentMode == KeyboardMode.PROBHAT)) {
                        shifted = false
                        renderRows()
                    }
                }
            }
        }
    }

    /**
     * Visually strikes the matching on-screen key during Ghost Mode voice typing.
     * The metal lever, chrome keycap and key travel animate together for every character.
     */
    private fun animateGhostKey(ch: Char) {
        val key = ghostKeyViews[ch.lowercaseChar()] ?: ghostKeyViews[ch]
        if (key == null) {
            mechanismView.triggerLeverAtNormalizedX(0.5f)
            return
        }
        val pressBg = ghostKeyPressBackgrounds[key]
        if (pressBg != null) key.background = pressBg
        key.animate().cancel()
        key.animate()
            .scaleX(0.91f)
            .scaleY(0.91f)
            .translationY(dp(3).toFloat())
            .setDuration(45L)
            .withEndAction {
                handler.postDelayed({
                    if (!isFinishingKeyboardView()) {
                        ghostKeyBaseBackgrounds[key]?.let { key.background = it }
                    }
                    key.animate().scaleX(1f).scaleY(1f).translationY(0f).setDuration(85L).start()
                }, 75L)
            }
            .start()
        val x = if (rowsContainer.width > 0) {
            (key.left + key.width / 2f) / rowsContainer.width.toFloat()
        } else 0.5f
        mechanismView.triggerLeverAtNormalizedX(x.coerceIn(0f, 1f))
    }

    private fun isFinishingKeyboardView(): Boolean = !::rowsContainer.isInitialized || !rowsContainer.isAttachedToWindow

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return
        if (currentMode == KeyboardMode.AVRO && avroBuffer.isNotEmpty()) {
            avroBuffer.deleteCharAt(avroBuffer.length - 1)
            if (avroBuffer.isEmpty()) ic.setComposingText("", 0)
            else ic.setComposingText(AvroPhonetic.transliterate(avroBuffer.toString()), 1)
            renderTopBar()
            return
        }
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) ic.commitText("", 1)
        else ic.deleteSurroundingText(1, 0)
    }

    private fun commitAvroBuffer() {
        if (avroBuffer.isNotEmpty()) {
            currentInputConnection?.commitText(AvroPhonetic.transliterate(avroBuffer.toString()), 1)
            avroBuffer.clear()
        }
    }

    private fun playTypewriterFeedback(normX: Float, isEnter: Boolean = false) {
        mechanismView.triggerLeverAtNormalizedX(normX)
        if (prefs.getBoolean("sound", true)) {
            if (isEnter) TypewriterSound.playBell() else TypewriterSound.playClick()
        }
        if (prefs.getBoolean("vibrate", true)) {
            vibrate()
        }
    }

    private fun startRepeat(action: () -> Unit) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                action()
                handler.postDelayed(this, 65)
            }
        }
        repeatRunnable = r
        handler.postDelayed(r, 380)
    }

    private fun stopRepeat() {
        repeatRunnable?.let { handler.removeCallbacks(it) }
        repeatRunnable = null
    }

    @Suppress("DEPRECATION")
    private fun vibrate() {
        try {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
            } else v.vibrate(14)
        } catch (_: Exception) {
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
