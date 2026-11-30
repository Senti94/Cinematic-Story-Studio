package com.cinematicstorystudio

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.widget.*
import android.text.InputType

class MainActivity : Activity() {
    private lateinit var idea: EditText
    private lateinit var response: EditText
    private lateinit var narration: EditText
    private lateinit var projectName: EditText
    private lateinit var status: TextView
    private val prefs by lazy { getSharedPreferences("studio", MODE_PRIVATE) }
    private val blue = Color.rgb(89, 160, 255)
    private val bg = Color.rgb(11, 15, 25)
    private val panel = Color.rgb(25, 33, 48)

    private val director = """
You are an expert cinematic YouTube story director, screenwriter, storyboard artist, cinematographer, sound designer and production planner. Work interactively and ask only one essential question at a time. If the user says you decide, make creative decisions.
Build a compelling original story with hook, escalating conflict, emotional payoff and memorable ending.
Provide: logline, genre, audience, duration, aspect ratio, visual direction; narration paced 130-155 words/minute; character bible with stable IDs, appearance, clothing, personality, voice and continuity; scene breakdown typically 3-8 seconds including narration, standalone image prompt, composition, lens/angle, movement, lighting, mood, sound, music and transitions; editing timeline, subtitles; YouTube titles, thumbnail, description, tags and hashtags. Keep image prompts self-contained and consistent. Do not claim to create actual media.
""".trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg; window.navigationBarColor = bg
        buildUi()
        projectName.setText(prefs.getString("name", "My Story"))
        idea.setText(prefs.getString("idea", ""))
        response.setText(prefs.getString("response", ""))
        narration.setText(prefs.getString("narration", ""))
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(18),dp(24),dp(18),dp(30)); setBackgroundColor(bg) }
        scroll.addView(page); setContentView(scroll)
        page.addView(label("CINEMATIC",28,true,Color.WHITE))
        page.addView(label("STORY STUDIO  •  MOBILE PRODUCTION WORKSPACE",12,true,blue))
        page.addView(label("Plan. Write. Produce. Organize.",16,false,Color.LTGRAY))
        card(page,"PROJECT WORKSPACE")
        projectName=edit("Project name"); page.addView(projectName)
        page.addView(action("Save project on this device"){save();status("Project saved locally.")})
        page.addView(action("Export / share project"){save();share(projectText(),"Export project")})
        page.addView(action("Story idea starter templates"){showTemplates()})
        page.addView(action("Start a new project"){idea.setText("");response.setText("");narration.setText("");projectName.setText("New Story");save();status("New workspace ready.")})

        card(page,"01  STORY DEVELOPMENT")
        idea=edit("Describe your idea, theme, characters or story...");idea.minLines=4;page.addView(idea)
        page.addView(action("Create complete AI director prompt"){save();copy(buildPrompt("full"));status("Full production prompt copied. Open an AI assistant.")})
        page.addView(action("Develop story & screenplay prompt"){save();copy(buildPrompt("script"));status("Screenplay prompt copied.")})
        page.addView(action("Create character bible prompt"){save();copy(buildPrompt("characters"));status("Character bible prompt copied.")})
        page.addView(action("Build storyboard & image prompts"){save();copy(buildPrompt("storyboard"));status("Storyboard prompt copied.")})
        page.addView(action("Generate image prompts only"){save();copy(buildPrompt("images"));status("Image prompt pack copied.")})
        page.addView(action("Generate AI video prompts"){save();copy(buildPrompt("video"));status("Video prompt pack copied.")})
        page.addView(action("Create sound & music plan"){save();copy(buildPrompt("audio"));status("Sound plan prompt copied.")})
        page.addView(action("Create editing timeline prompt"){save();copy(buildPrompt("timeline"));status("Editing timeline prompt copied.")})
        page.addView(action("Create YouTube publishing pack"){save();copy(buildPrompt("youtube"));status("Publishing pack prompt copied.")})

        card(page,"AI ASSISTANTS")
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        row.addView(action("ChatGPT"){open("https://chatgpt.com")},weight())
        row.addView(action("Gemini"){open("https://gemini.google.com")},weight())
        page.addView(row)
        page.addView(action("AI tools & integrations"){integrationInfo()})

        card(page,"02  PRODUCTION PACKAGE")
        response=edit("Paste or write your script, scenes, image prompts and production notes");response.minLines=8;page.addView(response)
        page.addView(action("Save production package"){save();status("Production package saved.")})
        page.addView(action("Copy production package"){copy(response.text.toString());status("Package copied.")})
        page.addView(action("Send package to another app"){share(response.text.toString(),"Share production package")})

        card(page,"03  NARRATION & AUDIO")
        page.addView(label("Prepare narration for voice synthesis. Copy it into ElevenLabs to generate audio.",13,false,Color.LTGRAY))
        narration=edit("Paste narration text");narration.minLines=5;page.addView(narration)
        page.addView(action("Copy narration + open ElevenLabs"){save();val t=narration.text.toString().trim();if(t.isEmpty())status("Enter narration first.")else{copy(t);open("https://elevenlabs.io/app/speech-synthesis/text-to-speech");status("Narration copied. Paste into ElevenLabs.")}})
        page.addView(action("Open ElevenLabs"){open("https://elevenlabs.io")})

        card(page,"04  CREATOR TOOLS")
        page.addView(action("YouTube Studio"){open("https://studio.youtube.com")})
        page.addView(action("Canva – thumbnails & graphics"){open("https://www.canva.com")})
        page.addView(action("Google Drive – project storage"){open("https://drive.google.com")})
        page.addView(action("CapCut – video editing"){open("https://www.capcut.com")})
        page.addView(action("Google account & permissions"){open("https://myaccount.google.com/permissions")})

        card(page,"05  PROJECT DATA")
        page.addView(action("Copy full project text"){copy(projectText());status("Project text copied.")})
        page.addView(action("Clear workspace"){idea.setText("");response.setText("");narration.setText("");projectName.setText("");prefs.edit().clear().apply();status("Workspace cleared.")})
        status=label("Ready • Projects stored locally • No API key required",13,false,Color.rgb(125,220,170));page.addView(status)
        page.addView(space(12))
        page.addView(label("Privacy: text is stored on this device. External AI, voice and cloud services open separately and require their own sign-in and permissions. This app does not have Gmail access or Google OAuth configured.",12,false,Color.GRAY))
    }

    private fun showTemplates(){
        val choices=arrayOf("Historical / documentary","Bible / faith story","Fantasy / adventure","Horror / suspense","Short emotional story","Science fiction","Educational explainer","Custom / blank")
        AlertDialog.Builder(this).setTitle("Choose a story starter").setItems(choices){_,which->
            val starters=arrayOf(
                "Create a cinematic historical documentary. Establish historical context, compelling narrative, grounded details, visual continuity and a thoughtful ending.",
                "Create a cinematic Bible or faith-based story. Respect the biblical narrative, use reverent visual storytelling, emotionally compelling narration and a clear spiritual takeaway.",
                "Create a cinematic fantasy adventure with a distinctive world, protagonist, stakes, escalating challenges, visual wonder and satisfying resolution.",
                "Create a suspenseful cinematic horror story with atmosphere, mystery, restrained scares, tension and an original twist. Avoid gratuitous violence.",
                "Create a short emotional story about human connection, a difficult choice, meaningful character development and an earned emotional ending.",
                "Create a visually engaging science-fiction story with a coherent speculative premise, human stakes and cinematic world-building.",
                "Create a clear, engaging educational explainer using simple language, memorable examples, visual metaphors and scene-based structure.",
                ""
            )
            if(starters[which].isNotEmpty()){idea.setText(starters[which]);status("Starter added. Customize the idea and generate a prompt.")}else{idea.setText("");status("Blank story workspace ready.")}
        }.setNegativeButton("Cancel",null).show()
    }

    private fun buildPrompt(mode:String):String {
        val task=when(mode){
            "script"->"Develop the premise into an engaging screenplay and narration. Include scene labels, pacing, dialogue, emotional arc and narration timing."
            "characters"->"Create a detailed character bible with stable character IDs, age-appropriate appearance, wardrobe, personality, voice, and continuity notes. Provide reusable image-generation descriptions."
            "storyboard"->"Create a scene-by-scene cinematic storyboard. For every scene include duration, narration, a self-contained image prompt, composition, camera angle, lens feel, movement, lighting, mood, sound, music and transition. Maintain character continuity."
            "images"->"Generate a sequential image-generation prompt pack for the entire story. Number every image, describe setting, subject, action, composition, camera, lighting, style and mood. Each prompt must stand alone and repeat character continuity details. Avoid text embedded in images. Include negative prompts and aspect ratio recommendations."
            "video"->"Create individual AI video-generation prompts for each shot. Specify shot duration, subject motion, camera movement, environment motion, framing, lighting, mood, visual continuity, transition and negative constraints. Avoid complex multi-action shots. Include prompts suitable for common AI video generators."
            "audio"->"Design the audio production: narration delivery, sound effects per scene, ambience, music mood, musical transitions, silence and mix notes. Provide practical search terms for royalty-free sounds and music; do not assert that any audio has been licensed."
            "timeline"->"Create a detailed post-production timeline with scene timestamps, narration, subtitles, visual instructions, audio, effects, transitions and pacing."
            "youtube"->"Prepare a publishing pack: 10 title ideas, 3 thumbnail concepts with image prompts, video description, chapters based on estimated timeline, tags, hashtags, audience positioning and a pinned-comment suggestion. Do not promise performance."
            else->"Create a complete production-ready illustrated YouTube story package: logline, genre, audience, duration, aspect ratio, visual style, full narration, character bible, storyboard scene prompts, camera directions, lighting, sound design, music, editing timeline, subtitles, YouTube title choices, thumbnail prompt, description, tags and hashtags."
        }
        return "$director\n\nTASK: $task\n\nPROJECT: ${projectName.text}\nSTORY IDEA:\n${idea.text.toString().trim()}\n\nExisting notes/package:\n${response.text.toString().trim()}\n\nStart working directly. Ask one concise question only if essential information is missing."
    }

    private fun projectText()="CINEMATIC STORY STUDIO\nPROJECT: ${projectName.text}\n\nIDEA\n${idea.text}\n\nPRODUCTION PACKAGE\n${response.text}\n\nNARRATION\n${narration.text}"
    private fun save(){prefs.edit().putString("name",projectName.text.toString()).putString("idea",idea.text.toString()).putString("response",response.text.toString()).putString("narration",narration.text.toString()).apply()}
    private fun copy(s:String){(getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cinematic Story Studio",s))}
    private fun share(s:String,title:String){val i=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,s)};startActivity(Intent.createChooser(i,title))}
    private fun open(url:String){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(e:Exception){status("Unable to open link.")}}
    private fun integrationInfo(){AlertDialog.Builder(this).setTitle("Connect your creative tools").setMessage("Google Drive, YouTube Studio, ChatGPT, Gemini, ElevenLabs, Canva and CapCut open as external services. Sign in directly with each service. Google OAuth and API integrations have not yet been configured in this app, so it does not request Gmail or unrestricted account access.").setPositiveButton("OK",null).show()}
    private fun status(s:String){status.text=s}
    private fun card(p:LinearLayout,t:String){p.addView(space(16));p.addView(label(t,16,true,blue))}
    private fun label(s:String,size:Int,b:Boolean,c:Int)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(c);if(b)setTypeface(null,Typeface.BOLD);setPadding(0,dp(5),0,dp(7))}
    private fun edit(h:String)=EditText(this).apply{hint=h;textSize=15f;setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setPadding(dp(12),dp(12),dp(12),dp(12));setBackgroundColor(panel);minHeight=dp(52)}
    private fun action(s:String,fn:()->Unit)=Button(this).apply{text=s;isAllCaps=false;textSize=14f;setTextColor(Color.WHITE);setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(43,82,135)));setOnClickListener{fn()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)}}
    private fun space(n:Int)=View(this).apply{layoutParams=LinearLayout.LayoutParams(1,dp(n))}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun weight()=LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(4)}
}
