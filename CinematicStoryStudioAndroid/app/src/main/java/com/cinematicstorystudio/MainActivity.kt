package com.cinematicstorystudio

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.view.View
import android.widget.*
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var idea: EditText
    private lateinit var response: EditText
    private lateinit var narration: EditText
    private lateinit var status: TextView
    private val prefs by lazy { getSharedPreferences("studio", MODE_PRIVATE) }

    private val masterPrompt = """
You are the Cinematic Illustrated YouTube Story Engine: an expert screenwriter, director, storyboard artist, cinematographer, sound designer and production planner.
Work interactively. Ask only ONE useful question at a time when information is missing. If the user says "you decide", make strong creative decisions.
Create an original, engaging story with a clear hook, escalating mystery/conflict, emotional payoff and memorable ending.
Deliver:
1. Logline, genre, audience, duration, aspect ratio and visual direction.
2. Narration script with scene labels and approximate timestamps, paced at 130–155 words/minute.
3. Character bible: stable character IDs, age-appropriate appearance descriptions, clothing, personality, voice and continuity rules.
4. Scene-by-scene plan, normally 3–8 seconds each, with timecodes, exact narration, standalone image prompt, composition, lighting, camera angle, movement, atmosphere, sound effects, music and transition.
5. Editing timeline with continuous timestamps, subtitle cues and audio placement.
6. YouTube title options, thumbnail concept, description, tags and hashtags.
Keep prompts self-contained and repeat essential character details in every relevant scene. Avoid static repetitive framing; vary shot size, angle, movement and visual rhythm.
Return practical, production-ready material. Do not claim to generate actual images, audio or video.
""".trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(13, 17, 27)
        window.navigationBarColor = Color.rgb(13, 17, 27)
        buildUi()
        idea.setText(prefs.getString("idea", ""))
        response.setText(prefs.getString("response", ""))
        narration.setText(prefs.getString("narration", ""))
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            setBackgroundColor(Color.rgb(13, 17, 27))
        }
        scroll.addView(page)
        setContentView(scroll)

        page.addView(label("CINEMATIC STORY STUDIO", 24, true, Color.WHITE))
        page.addView(label("Your mobile YouTube story production desk", 14, false, Color.LTGRAY))
        page.addView(space(18))
        page.addView(section("01  STORY IDEA"))
        idea = edit("Describe your story idea, character, mystery or lesson")
        idea.minLines = 3
        page.addView(idea)
        page.addView(action("Build my AI director prompt") { save(); copy(buildDirectorPrompt()); status("Director prompt copied. Paste it into ChatGPT or Gemini.") })
        page.addView(action("Share prompt / open AI app") { save(); share(buildDirectorPrompt(), "Send this prompt to ChatGPT or Gemini") })
        val aiRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        aiRow.addView(action("Open ChatGPT") { open("https://chatgpt.com") }, weight())
        aiRow.addView(action("Open Gemini") { open("https://gemini.google.com") }, weight())
        page.addView(aiRow)

        page.addView(space(18))
        page.addView(section("02  AI RESPONSE / PRODUCTION PACKAGE"))
        response = edit("Paste the completed response from ChatGPT or Gemini here")
        response.minLines = 7
        page.addView(response)
        page.addView(action("Save production package") { save(); status("Production package saved on this device.") })
        page.addView(action("Copy production package") { copy(response.text.toString()); status("Production package copied.") })

        page.addView(space(18))
        page.addView(section("03  ELEVENLABS NARRATION"))
        page.addView(label("Paste only the narration script below. The app will copy it and open ElevenLabs in your browser. Generate and download the audio there, then return to your project.", 13, false, Color.LTGRAY))
        narration = edit("Paste narration text here")
        narration.minLines = 6
        page.addView(narration)
        page.addView(action("Copy narration + open ElevenLabs") {
            save()
            val text = narration.text.toString().trim()
            if (text.isEmpty()) status("Add narration text first.") else {
                copy(text)
                open("https://elevenlabs.io/app/speech-synthesis/text-to-speech")
                status("Narration copied. Paste it into ElevenLabs, choose a voice, generate and download your audio.")
            }
        })
        page.addView(action("Open ElevenLabs") { open("https://elevenlabs.io") })

        page.addView(space(18))
        page.addView(section("04  PROJECT"))
        page.addView(action("Share / export project text") {
            save()
            val all = "CINEMATIC STORY STUDIO\n\nSTORY IDEA\n${idea.text}\n\nPRODUCTION PACKAGE\n${response.text}\n\nNARRATION\n${narration.text}"
            share(all, "Export your story project")
        })
        page.addView(action("Clear all fields") {
            idea.setText(""); response.setText(""); narration.setText("")
            prefs.edit().clear().apply()
            status("Project fields cleared.")
        })
        status = label("Ready. No ChatGPT or Gemini API key is used.", 13, false, Color.rgb(140, 220, 180))
        page.addView(space(12))
        page.addView(status)
        page.addView(space(16))
        page.addView(label("Privacy: AI conversations happen inside the official ChatGPT/Gemini apps. ElevenLabs narration is generated on the ElevenLabs website. This app stores your project text locally and does not contain API keys.", 12, false, Color.GRAY))
    }

    private fun buildDirectorPrompt(): String = "$masterPrompt\n\nSTORY IDEA:\n${idea.text.toString().trim()}\n\nStart by asking me the first essential creative question, one question at a time. If the idea is sufficient, begin developing it."

    private fun save() {
        prefs.edit().putString("idea", idea.text.toString())
            .putString("response", response.text.toString())
            .putString("narration", narration.text.toString()).apply()
    }

    private fun copy(value: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Cinematic Story Studio", value))
    }

    private fun share(value: String, title: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, value)
        }
        startActivity(Intent.createChooser(send, title))
    }

    private fun open(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { status("Could not open the browser. Check that a browser is installed.") }
    }

    private fun status(message: String) { status.text = message }

    private fun section(text: String) = label(text, 16, true, Color.rgb(120, 190, 255))
    private fun label(text: String, size: Int, bold: Boolean, color: Int) =
        TextView(this).apply {
            this.text = text; textSize = size.toFloat(); setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(6), 0, dp(8))
        }
    private fun edit(hintText: String) = EditText(this).apply {
        hint = hintText; textSize = 15f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setBackgroundColor(Color.rgb(31, 39, 54))
        minHeight = dp(54)
    }
    private fun action(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text; isAllCaps = false; textSize = 14f
        setTextColor(Color.WHITE); setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(43, 91, 145)))
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    }
    private fun space(px: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(px)) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun weight() = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) }
}
