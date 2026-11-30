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
    private var currentId: String = ""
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
        currentId = prefs.getString("current_id", "") ?: ""
        if (currentId.isNotEmpty()) loadProject(currentId) else restoreLegacy()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(18),dp(24),dp(18),dp(30)); setBackgroundColor(bg) }
        scroll.addView(page); setContentView(scroll)
        page.addView(label("CINEMATIC",28,true,Color.WHITE))
        page.addView(label("STORY STUDIO  •  MOBILE PRODUCTION WORKSPACE",12,true,blue))
        page.addView(label("Plan. Write. Produce. Organize.",16,false,Color.LTGRAY))
        card(page,"PROJECT LIBRARY")
        page.addView(action("Open saved projects"){showLibrary()})
        page.addView(action("Save project"){save();status("Saved in your project library.")})
        page.addView(action("Create new project"){newProject()})
        page.addView(action("Import project text"){importText()})
        page.addView(action("Export / share project"){save();share(projectText(),"Export project")})
        page.addView(action("Story idea starter templates"){showTemplates()})

        card(page,"01  STORY DEVELOPMENT")
        projectName=edit("Project name");page.addView(projectName)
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
        page.addView(label("Prepare narration for voice synthesis. Copy it into ElevenLabs or a free voice tool.",13,false,Color.LTGRAY))
        narration=edit("Paste narration text");narration.minLines=5;page.addView(narration)
        page.addView(action("Copy narration + open ElevenLabs"){save();val t=narration.text.toString().trim();if(t.isEmpty())status("Enter narration first.")else{copy(t);open("https://elevenlabs.io/app/speech-synthesis/text-to-speech");status("Narration copied. Paste into the service.")}})
        page.addView(action("Open ElevenLabs"){open("https://elevenlabs.io")})

        card(page,"04  CREATOR TOOLS")
        page.addView(action("YouTube Studio"){open("https://studio.youtube.com")})
        page.addView(action("Canva – thumbnails & graphics"){open("https://www.canva.com")})
        page.addView(action("Google Drive – manual backup"){open("https://drive.google.com")})
        page.addView(action("CapCut – video editing"){open("https://www.capcut.com")})

        card(page,"05  PROJECT DATA")
        page.addView(action("Copy full project text"){copy(projectText());status("Project text copied.")})
        page.addView(action("Delete current saved project"){deleteCurrent()})
        page.addView(action("Clear current workspace"){newProject()})
        status=label("Ready • Offline project library • No API key required",13,false,Color.rgb(125,220,170));page.addView(status)
        page.addView(space(12))
        page.addView(label("Projects are stored locally on this device. Export project text for backups. External services open separately and may have their own free limits and sign-in requirements. No API keys or Gmail access are used.",12,false,Color.GRAY))
    }

    private fun showLibrary(){
        val ids=prefs.getStringSet("project_ids", emptySet())?.toList()?.sortedByDescending{it} ?: emptyList()
        if(ids.isEmpty()){status("Your library is empty. Save a project to add it.");return}
        val labels=ids.map{prefs.getString("p_"+it+"_name","Untitled project") ?: "Untitled project"}.toTypedArray()
        AlertDialog.Builder(this).setTitle("Saved projects").setItems(labels){_,i->save();loadProject(ids[i]);status("Project opened.")}.setNegativeButton("Close",null).show()
    }
    private fun newProject(){
        saveIfHasContent()
        currentId=""
        projectName.setText("New Story");idea.setText("");response.setText("");narration.setText("")
        prefs.edit().putString("current_id","").apply()
        status("New project ready. Save it to add it to your library.")
    }
    private fun saveIfHasContent(){if(::projectName.isInitialized&&::idea.isInitialized&&::response.isInitialized&&::narration.isInitialized){if(projectName.text.toString().trim().isNotEmpty()||idea.text.toString().isNotEmpty()||response.text.toString().isNotEmpty()||narration.text.toString().isNotEmpty())save()}}
    private fun save(){
        if(currentId.isEmpty())currentId=System.currentTimeMillis().toString()
        val ids=prefs.getStringSet("project_ids",emptySet())?.toMutableSet()?:mutableSetOf()
        ids.add(currentId)
        prefs.edit().putStringSet("project_ids",ids)
            .putString("p_"+currentId+"_name",projectName.text.toString())
            .putString("p_"+currentId+"_idea",idea.text.toString())
            .putString("p_"+currentId+"_package",response.text.toString())
            .putString("p_"+currentId+"_narration",narration.text.toString())
            .putString("current_id",currentId)
            .putString("name",projectName.text.toString()).putString("idea",idea.text.toString())
            .putString("response",response.text.toString()).putString("narration",narration.text.toString()).apply()
    }
    private fun loadProject(id:String){
        currentId=id
        projectName.setText(prefs.getString("p_"+id+"_name","My Story"))
        idea.setText(prefs.getString("p_"+id+"_idea",""))
        response.setText(prefs.getString("p_"+id+"_package",""))
        narration.setText(prefs.getString("p_"+id+"_narration",""))
        prefs.edit().putString("current_id",id).apply()
    }
    private fun deleteCurrent(){
        if(currentId.isEmpty()){status("Save this project first.");return}
        AlertDialog.Builder(this).setTitle("Delete project?").setMessage("This removes this saved project from this device.").setNegativeButton("Cancel",null).setPositiveButton("Delete"){_,_->
            val ids=prefs.getStringSet("project_ids",emptySet())?.toMutableSet()?:mutableSetOf();ids.remove(currentId)
            prefs.edit().putStringSet("project_ids",ids).remove("p_"+currentId+"_name").remove("p_"+currentId+"_idea").remove("p_"+currentId+"_package").remove("p_"+currentId+"_narration").putString("current_id","").apply()
            currentId="";projectName.setText("New Story");idea.setText("");response.setText("");narration.setText("");status("Project deleted.")
        }.show()
    }
    private fun importText(){
        val box=EditText(this).apply{hint="Paste an exported Cinematic Story Studio project";minLines=8;inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE}
        AlertDialog.Builder(this).setTitle("Import project text").setView(box).setPositiveButton("Import"){_,_->parseImport(box.text.toString())}.setNegativeButton("Cancel",null).show()
    }
    private fun parseImport(raw:String){
        if(raw.trim().isEmpty()){status("Nothing to import.");return}
        val name=extract(raw,"PROJECT:","\n\nIDEA")
        val i=extract(raw,"IDEA\n","\n\nPRODUCTION PACKAGE")
        val p=extract(raw,"PRODUCTION PACKAGE\n","\n\nNARRATION")
        val n=raw.substringAfter("NARRATION\n","").trim()
        currentId=""
        projectName.setText(name.ifBlank{"Imported Story"});idea.setText(i);response.setText(p);narration.setText(n)
        save();status("Imported and saved to your library.")
    }
    private fun extract(s:String,start:String,end:String):String {val a=s.indexOf(start);if(a<0)return "";val b=s.indexOf(end,a+start.length);return s.substring(a+start.length,if(b<0)s.length else b).trim()}
    private fun restoreLegacy(){projectName.setText(prefs.getString("name","My Story"));idea.setText(prefs.getString("idea",""));response.setText(prefs.getString("response",""));narration.setText(prefs.getString("narration",""))}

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
    private fun copy(s:String){(getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Cinematic Story Studio",s))}
    private fun share(s:String,title:String){val i=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,s)};startActivity(Intent.createChooser(i,title))}
    private fun open(url:String){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(e:Exception){status("Unable to open link.")}}
    private fun integrationInfo(){AlertDialog.Builder(this).setTitle("Free external tools").setMessage("This app uses no paid API and asks for no account-wide permissions. AI tools and creator services open separately in your browser or app. Their free tiers and usage limits are controlled by those providers.").setPositiveButton("OK",null).show()}
    private fun status(s:String){status.text=s}
    private fun card(p:LinearLayout,t:String){p.addView(space(16));p.addView(label(t,16,true,blue))}
    private fun label(s:String,size:Int,b:Boolean,c:Int)=TextView(this).apply{text=s;textSize=size.toFloat();setTextColor(c);if(b)setTypeface(null,Typeface.BOLD);setPadding(0,dp(5),0,dp(7))}
    private fun edit(h:String)=EditText(this).apply{hint=h;textSize=15f;setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setPadding(dp(12),dp(12),dp(12),dp(12));setBackgroundColor(panel);minHeight=dp(52)}
    private fun action(s:String,fn:()->Unit)=Button(this).apply{text=s;isAllCaps=false;textSize=14f;setTextColor(Color.WHITE);setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(43,82,135)));setOnClickListener{fn()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)}}
    private fun space(n:Int)=View(this).apply{layoutParams=LinearLayout.LayoutParams(1,dp(n))}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun weight()=LinearLayout.LayoutParams(0,-2,1f).apply{marginEnd=dp(4)}
}
