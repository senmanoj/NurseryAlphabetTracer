package com.nursery.littletracer

import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import java.util.Locale

class TracingActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var canvasView: TracingCanvasView
    private lateinit var tvProgress: TextView
    private lateinit var feedbackOverlay: LinearLayout
    private lateinit var tvFeedbackEmoji: TextView
    private lateinit var tvFeedbackTitle: TextView
    private lateinit var tvFeedbackSub: TextView
    private lateinit var btnFeedbackAction: MaterialButton

    private var tts: TextToSpeech? = null
    private var characters: List<String> = emptyList()
    private var currentIndex: Int = 0
    private var lastPassed: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tracing)

        tts = TextToSpeech(this, this)

        val category = intent.getStringExtra("CATEGORY") ?: "UPPER"
        characters = when (category) {
            "LOWER" -> ('a'..'z').map { it.toString() }
            "NUMBERS" -> ('0'..'9').map { it.toString() }
            else -> ('A'..'Z').map { it.toString() }
        }

        canvasView = findViewById(R.id.tracingCanvas)
        tvProgress = findViewById(R.id.tvProgress)
        feedbackOverlay = findViewById(R.id.feedbackOverlay)
        tvFeedbackEmoji = findViewById(R.id.tvFeedbackEmoji)
        tvFeedbackTitle = findViewById(R.id.tvFeedbackTitle)
        tvFeedbackSub = findViewById(R.id.tvFeedbackSub)
        btnFeedbackAction = findViewById(R.id.btnFeedbackAction)

        findViewById<MaterialButton>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnSpeak).setOnClickListener { speakCurrent() }
        findViewById<MaterialButton>(R.id.btnShowAgain).setOnClickListener {
            feedbackOverlay.visibility = View.GONE
            canvasView.highlightAndFade()
        }
        findViewById<MaterialButton>(R.id.btnClear).setOnClickListener {
            feedbackOverlay.visibility = View.GONE
            canvasView.clearDrawing()
        }
        findViewById<MaterialButton>(R.id.btnCheck).setOnClickListener { checkDrawing() }

        findViewById<MaterialButton>(R.id.btnPrev).setOnClickListener {
            if (currentIndex > 0) {
                currentIndex--
                loadCharacter()
            }
        }
        findViewById<MaterialButton>(R.id.btnNext).setOnClickListener {
            if (currentIndex < characters.size - 1) {
                currentIndex++
                loadCharacter()
            }
        }

        btnFeedbackAction.setOnClickListener {
            feedbackOverlay.visibility = View.GONE
            if (lastPassed) {
                if (currentIndex < characters.size - 1) {
                    currentIndex++
                    loadCharacter()
                } else {
                    canvasView.clearDrawing()
                    canvasView.highlightAndFade()
                }
            } else {
                canvasView.clearDrawing()
                canvasView.highlightAndFade()
            }
        }

        setupColorButtons()

        canvasView.post {
            loadCharacter()
        }
    }

    private fun setupColorButtons() {
        findViewById<MaterialButton>(R.id.colorRed).setOnClickListener {
            canvasView.setBrushColor(Color.parseColor("#FF4757"))
        }
        findViewById<MaterialButton>(R.id.colorBlue).setOnClickListener {
            canvasView.setBrushColor(Color.parseColor("#1E90FF"))
        }
        findViewById<MaterialButton>(R.id.colorGreen).setOnClickListener {
            canvasView.setBrushColor(Color.parseColor("#2ED573"))
        }
        findViewById<MaterialButton>(R.id.colorOrange).setOnClickListener {
            canvasView.setBrushColor(Color.parseColor("#FFA502"))
        }
        findViewById<MaterialButton>(R.id.colorPurple).setOnClickListener {
            canvasView.setBrushColor(Color.parseColor("#8E44AD"))
        }
    }

    private fun loadCharacter() {
        feedbackOverlay.visibility = View.GONE
        val ch = characters[currentIndex]
        tvProgress.text = "$ch  (${currentIndex + 1} / ${characters.size})"
        canvasView.setCharacter(ch)
        speakCurrent()
    }

    private fun checkDrawing() {
        val score = canvasView.evaluateAccuracy()
        feedbackOverlay.visibility = View.VISIBLE

        when {
            score >= 78 -> {
                lastPassed = true
                tvFeedbackEmoji.text = "🤩🎉🌟"
                tvFeedbackTitle.text = "GREAT!"
                tvFeedbackTitle.setTextColor(Color.parseColor("#2ECC71"))
                tvFeedbackSub.text = "Superstar tracing!"
                btnFeedbackAction.text = if (currentIndex < characters.size - 1) "Next ➡️" else "Play Again 🔄"
                speak("Great job!")
            }
            score >= 62 -> {
                lastPassed = true
                tvFeedbackEmoji.text = "😄👏✨"
                tvFeedbackTitle.text = "VERY GOOD!"
                tvFeedbackTitle.setTextColor(Color.parseColor("#27AE60"))
                tvFeedbackSub.text = "You did so well!"
                btnFeedbackAction.text = if (currentIndex < characters.size - 1) "Next ➡️" else "Play Again 🔄"
                speak("Very good!")
            }
            score >= 46 -> {
                lastPassed = true
                tvFeedbackEmoji.text = "😊👍💛"
                tvFeedbackTitle.text = "GOOD!"
                tvFeedbackTitle.setTextColor(Color.parseColor("#F39C12"))
                tvFeedbackSub.text = "Nice work!"
                btnFeedbackAction.text = if (currentIndex < characters.size - 1) "Next ➡️" else "Play Again 🔄"
                speak("Good!")
            }
            else -> {
                lastPassed = false
                tvFeedbackEmoji.text = "😠😤💢"
                tvFeedbackTitle.text = "OH NO!"
                tvFeedbackTitle.setTextColor(Color.parseColor("#E74C3C"))
                tvFeedbackSub.text = "Trace carefully and try again!"
                btnFeedbackAction.text = "Try Again 🔄"
                speak("Oh no! Try again!")
            }
        }
    }

    private fun speakCurrent() {
        if (characters.isNotEmpty()) {
            speak(characters[currentIndex])
        }
    }

    private fun speak(text: String) {
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tracer_tts")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.US
            tts?.setSpeechRate(0.85f)
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
