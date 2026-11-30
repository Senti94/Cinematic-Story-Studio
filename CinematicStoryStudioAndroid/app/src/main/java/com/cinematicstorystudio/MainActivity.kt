package com.cinematicstorystudio

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.View
import android.widget.*
import android.text.InputType
import android.text.TextWatcher
import android.text.Editable
import android.media.MediaMetadataRetriever
import org.json.JSONObject
import org.json.JSONArray

class MainActivity : Activity() {
    private lateinit var story: EditText
    private lateinit var title: EditText
    private lateinit var statusLabel: TextView
    private lateinit var scenesBox: LinearLayout
    private lateinit var mediaLabel: TextView
    private val images = mutableListOf<Uri>()
    private var audio: Uri? = null
    private val durationOverrides = mutableMapOf<Int,Int>()
    private val prefs by lazy { getSharedPreferences("studio", MODE_PRIVATE) }
    private val bg = Color.rgb(12,16,25)
    private val panel = Color.rgb(27,35,50)
    private val blue = Color.rgb(75,130,220)
    private val REQUEST_IMAGES=101
    private val REQUEST_AUDIO=102
    private val REQUEST_TEXT=103
    private val REQUEST_PROJECT=104
    private val REQUEST_EXPORT_PROJECT=105

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=bg;window.navigationBarColor=bg
        buildUi()
        loadSaved()
        handleIntent(intent)
        if(story.text.isNotBlank())showScenes()
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);setIntent(intent);handleIntent(intent)}
    override fun onPause(){save();super.onPause()}
    private fun loadSaved(){
        story.setText(prefs.getString("story",""));title.setText(prefs.getString("title",""))
        images.clear();images.addAll(prefs.getStringSet("images",emptySet())?.map{Uri.parse(it)}?:emptyList())
        audio=prefs.getString("audio",null)?.let{Uri.parse(it)}
        durationOverrides.clear()
        prefs.getStringSet("durations",emptySet())?.forEach { entry ->
            val parts=entry.split("=",limit=2);if(parts.size==2)parts[0].toIntOrNull()?.let{idx->parts[1].toIntOrNull()?.let{durationOverrides[idx]=it}}
        }
        refreshMediaLabel()
    }
    private fun handleIntent(i:Intent?){
        if(i==null)return
        when(i.action){
            Intent.ACTION_SEND -> {
                val t=i.getStringExtra(Intent.EXTRA_TEXT)
                if(!t.isNullOrBlank()){story.setText(t);save();showScenes();status("Shared story text imported.")}
                val u=i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if(u!=null&&i.type?.startsWith("image/")==true){retain(u,i);images.add(u);save();showScenes();refreshMediaLabel();status("Shared image imported.")}
                if(u!=null&&i.type?.startsWith("audio/")==true){retain(u,i);audio=u;save();refreshMediaLabel();showScenes();status("Shared audio imported.")}
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streams=i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                if(streams!=null){
                    streams.forEach{retain(it,i)}
                    when{
                        i.type?.startsWith("image/")==true->{images.addAll(streams);save();showScenes();refreshMediaLabel();status("${streams.size} shared images imported.")}
                        i.type?.startsWith("audio/")==true->{audio=streams.firstOrNull();save();refreshMediaLabel();showScenes();status("Shared audio imported.")}
                    }
                }
            }
        }
    }
    private fun retain(uri:Uri,i:Intent){
        val flags=i.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        if(flags!=0)try{contentResolver.takePersistableUriPermission(uri,flags)}catch(_:Exception){}
    }
    private fun buildUi(){
        val scroll=ScrollView(this);val page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(24),dp(18),dp(30));setBackgroundColor(bg)};scroll.addView(page);setContentView(scroll)
        page.addView(label("CINEMATIC STORY STUDIO",25,true,Color.WHITE));page.addView(label("IMPORT • ORGANIZE • TIME • EXPORT",13,true,blue))
        page.addView(label("Bring your AI story, images and narration together. Build a scene timeline and export a portable project.",14,false,Color.LTGRAY))
        title=edit("Project title");page.addView(title)
        card(page,"1  IMPORT YOUR STORY")
        story=edit("Paste your complete ChatGPT/Gemini conversation, screenplay or story. Add scene headings if possible.");story.minLines=10;page.addView(story)
        page.addView(action("Import story text file"){pickText()})
        page.addView(action("Import project JSON"){pickProject()})
        page.addView(action("Analyze story & build timeline"){save();showScenes()})
        card(page,"2  COLLECT MEDIA")
        mediaLabel=label("Images: 0 • Audio: none",13,false,Color.LTGRAY);page.addView(mediaLabel)
        page.addView(action("Import scene images (multiple)"){pickImages()})
        page.addView(action("Import narration / music audio"){pickAudio()})
        page.addView(action("Clear imported images"){images.clear();save();showScenes();refreshMediaLabel();status("Images cleared.")})
        page.addView(action("Remove narration audio"){audio=null;save();showScenes();refreshMediaLabel();status("Narration removed.")})
        card(page,"3  AUTO STORYBOARD & TIMING")
        scenesBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};page.addView(scenesBox)
        page.addView(action("Recalculate scene timings"){showScenes()})
        card(page,"4  SAVE / EXPORT")
        page.addView(action("Save project on this phone"){save();status("Saved locally.")})
        page.addView(action("Export portable project JSON"){createProjectFile()})
        page.addView(action("Export storyboard & edit plan"){share(buildExport(),"Story edit plan")})
        page.addView(action("Send images + audio to video editor"){handoffMedia()})
        page.addView(action("Open video editor"){openUrl("https://play.google.com/store/apps/details?id=com.camerasideas.instashot")})
        statusLabel=label("Ready • No paid APIs required",13,false,Color.rgb(120,220,170));page.addView(statusLabel)
        page.addView(label("This version imports shared text and media, persists selected file access, organizes scenes and timing, and exports a project. It does not yet render MP4 or generate narration. ChatGPT/Gemini private chats cannot be read automatically; use Share, copy/paste or exported files.",12,false,Color.GRAY))
        val watcher=object:TextWatcher{
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){save()}
            override fun afterTextChanged(s:Editable?){}
        }
        story.addTextChangedListener(watcher);title.addTextChangedListener(watcher)
    }
    private data class Scene(val name:String,val text:String,val seconds:Int)
    private fun scenes():List<Scene>{
        val raw=story.text.toString().trim();if(raw.isEmpty())return emptyList()
        val lines=raw.lines();val starts=mutableListOf<Int>()
        val heading=Regex("(?i)^(scene\\s*\\d+.*|chapter\\s*\\d+.*|shot\\s*\\d+.*|\\d+[.)]\\s+.*|(?:INT\\.|EXT\\.|INT/EXT\\.|EXT/INT\\.).*)$")
        lines.forEachIndexed{idx,line->if(line.trim().matches(heading))starts.add(idx)}
        val chunks=mutableListOf<Pair<String,String>>()
        if(starts.isEmpty()){
            raw.split(Regex("\\n\\s*\\n")).filter{it.trim().isNotEmpty()}.forEachIndexed{n,s->chunks.add("Scene ${n+1}" to s.trim())}
        }else{
            if(starts.first()>0){val pre=lines.take(starts.first()).joinToString("\n").trim();if(pre.isNotBlank())chunks.add("Opening" to pre)}
            starts.forEachIndexed{idx,at->val end=if(idx+1<starts.size)starts[idx+1] else lines.size;chunks.add(lines[at].trim() to lines.subList(at,end).joinToString("\n").trim())}
        }
        val base=chunks.map{makeScene(it.first,it.second)}
        val totalAudio=audioDurationSeconds()
        if(totalAudio!=null&&totalAudio>0&&base.isNotEmpty()){
            val total=totalAudio.coerceAtLeast(base.size)
            val weights=base.mapIndexed{idx,s->durationOverrides[idx]?.coerceAtLeast(1)?:s.seconds.coerceAtLeast(1)}
            val sum=weights.sum().toDouble()
            var assigned=0
            return base.mapIndexed{idx,s->
                val secs=if(idx==base.lastIndex)total-assigned else ((weights[idx]/sum)*total).toInt().coerceAtLeast(1).also{assigned+=it}
                s.copy(seconds=secs.coerceAtLeast(1))
            }
        }
        return base.mapIndexed{idx,s->durationOverrides[idx]?.let{ s.copy(seconds=it.coerceIn(4,600)) }?:s}
    }
    private fun audioDurationSeconds():Int?{
        val uri=audio?:return null
        val r=MediaMetadataRetriever()
        return try{r.setDataSource(this,uri);(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.div(1000)?.toInt()?:0).also{r.release()}}catch(_:Exception){try{r.release()}catch(_:Exception){};null}
    }
    private fun makeScene(name:String,text:String):Scene{val words=text.trim().split(Regex("\\s+")).filter{it.isNotEmpty()}.size;return Scene(name,text,(words/2.35).toInt().coerceIn(4,90))}
    private fun showScenes(){
        if(!::scenesBox.isInitialized)return
        scenesBox.removeAllViews();val list=scenes();if(list.isEmpty()){scenesBox.addView(label("Paste or import story text to detect scenes.",13,false,Color.GRAY));return}
        var total=0
        list.forEachIndexed{idx,s->
            total+=s.seconds
            val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(10),dp(12),dp(10));setBackgroundColor(panel)}
            box.addView(label("${idx+1}. ${s.name} • ${s.seconds}s",16,true,Color.WHITE))
            box.addView(label(s.text.take(420)+(if(s.text.length>420)"…" else ""),13,false,Color.LTGRAY))
            box.addView(label(if(idx<images.size)"Image asset #${idx+1} • ordered match" else "Image: not assigned",12,false,blue))
            val controls=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
            controls.addView(action("-5 sec"){durationOverrides[idx]=(durationOverrides[idx]?:s.seconds)-5;durationOverrides[idx]=durationOverrides[idx]!!.coerceAtLeast(4);save();showScenes()}.apply{layoutParams=LinearLayout.LayoutParams(0,-2,1f)})
            controls.addView(action("+5 sec"){durationOverrides[idx]=(durationOverrides[idx]?:s.seconds)+5;durationOverrides[idx]=durationOverrides[idx]!!.coerceAtMost(600);save();showScenes()}.apply{layoutParams=LinearLayout.LayoutParams(0,-2,1f)})
            box.addView(controls);scenesBox.addView(box);scenesBox.addView(space(8))
        }
        scenesBox.addView(label("Detected ${list.size} scenes • Timeline ${fmt(total)} • ${images.size} images",14,true,Color.rgb(120,220,170)))
        if(audio!=null)scenesBox.addView(label("Narration duration is the timeline target. Scene +/- controls change relative scene weighting.",12,false,Color.GRAY))
    }
    private fun buildExport():String{
        val ss=scenes();var t=0
        return buildString{
            append("CINEMATIC STORY STUDIO\nPROJECT: ${title.text}\n\n")
            ss.forEachIndexed{i,s->append("SCENE ${i+1}: ${s.name}\nTIME: ${fmt(t)} - ${fmt(t+s.seconds)} (${s.seconds}s)\n");append(s.text+"\n\n");t+=s.seconds}
            append("TOTAL: ${fmt(t)}\nIMAGES: ${images.size}\nAUDIO ATTACHED: ${audio!=null}\n")
        }
    }
    private fun projectJson():String{
        val ss=scenes()
        val o=JSONObject().put("format","CinematicStoryStudioProject").put("version",1).put("title",title.text.toString()).put("story",story.text.toString())
        val imageArray=JSONArray();images.forEach{imageArray.put(it.toString())};o.put("images",imageArray).put("audio",audio?.toString()?:JSONObject.NULL)
        val durations=JSONArray();ss.forEachIndexed{i,s->durations.put(JSONObject().put("name",s.name).put("seconds",s.seconds))};o.put("timeline",durations)
        val overrides=JSONObject();durationOverrides.forEach{(i,v)->overrides.put(i.toString(),v)};o.put("durationOverrides",overrides)
        return o.toString(2)
    }
    private fun importProject(json:String){
        val o=JSONObject(json)
        if(o.optString("format")!="CinematicStoryStudioProject")throw IllegalArgumentException("This file is not a Cinematic Story Studio project.")
        title.setText(o.optString("title",""));story.setText(o.optString("story",""))
        images.clear();val arr=o.optJSONArray("images")?:JSONArray();for(i in 0 until arr.length())try{images.add(Uri.parse(arr.getString(i)))}catch(_:Exception){}
        audio=if(o.isNull("audio"))null else try{Uri.parse(o.getString("audio"))}catch(_:Exception){null}
        durationOverrides.clear();val overrides=o.optJSONObject("durationOverrides");if(overrides!=null){val keys=overrides.keys();while(keys.hasNext()){val k=keys.next();k.toIntOrNull()?.let{idx->overrides.optInt(k,-1).takeIf{it>0}?.let{durationOverrides[idx]=it}}}}
        save();refreshMediaLabel();showScenes();status("Project imported. URI assets may only work on this device.")
    }
    private fun fmt(sec:Int)="%02d:%02d".format(sec/60,sec%60)
    private fun save(){
        if(!::story.isInitialized||!::title.isInitialized)return
        val durationSet=durationOverrides.map{ "${it.key}=${it.value}" }.toSet()
        prefs.edit().putString("story",story.text.toString()).putString("title",title.text.toString()).putStringSet("images",images.map{it.toString()}.toSet()).putString("audio",audio?.toString()).putStringSet("durations",durationSet).apply()
    }
    private fun handoffMedia(){
        if(images.isEmpty()&&audio==null){status("Import images or audio first.");return}
        val list=ArrayList<Uri>();list.addAll(images);audio?.let{list.add(it)}
        val i=Intent(Intent.ACTION_SEND_MULTIPLE).apply{type="*/*";putParcelableArrayListExtra(Intent.EXTRA_STREAM,list);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)}
        try{startActivity(Intent.createChooser(i,"Continue editing media"))}catch(_:Exception){status("No compatible app found.")}
    }
    private fun pickText(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="text/*";addCategory(Intent.CATEGORY_OPENABLE)};startActivityForResult(i,REQUEST_TEXT)}
    private fun pickProject(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="*/*";addCategory(Intent.CATEGORY_OPENABLE)};startActivityForResult(i,REQUEST_PROJECT)}
    private fun pickAudio(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="audio/*";addCategory(Intent.CATEGORY_OPENABLE)};startActivityForResult(i,REQUEST_AUDIO)}
    private fun pickImages(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE);putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)};startActivityForResult(i,REQUEST_IMAGES)}
    private fun createProjectFile(){val i=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="application/json";putExtra(Intent.EXTRA_TITLE,(title.text.toString().ifBlank{"Story"}).replace(Regex("[^A-Za-z0-9_-]"),"_")+".cstory.json")};startActivityForResult(i,REQUEST_EXPORT_PROJECT)}
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
        super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK||data==null)return
        val uris=mutableListOf<Uri>();data.clipData?.let{clip->for(k in 0 until clip.itemCount)uris.add(clip.getItemAt(k).uri)};data.data?.let{if(uris.isEmpty())uris.add(it)}
        uris.forEach{retain(it,data)}
        when(requestCode){
            REQUEST_IMAGES->{images.clear();images.addAll(uris);status("${images.size} images imported.");save();showScenes();refreshMediaLabel()}
            REQUEST_AUDIO->{audio=uris.firstOrNull();save();showScenes();refreshMediaLabel();status("Audio attached.")}
            REQUEST_TEXT->{uris.firstOrNull()?.let{readText(it)?.let{txt->story.setText(txt);save();showScenes();status("Story imported.")}}}
            REQUEST_PROJECT->{uris.firstOrNull()?.let{u->readText(u)?.let{txt->try{importProject(txt)}catch(e:Exception){status("Could not import project: ${e.message?: "invalid file"}")}}}}
            REQUEST_EXPORT_PROJECT->{val uri=data.data;uri?.let{try{contentResolver.openOutputStream(it)?.use{out->out.write(projectJson().toByteArray(Charsets.UTF_8));out.flush()};status("Project JSON exported.")}catch(e:Exception){status("Export failed: ${e.message}")}}}
        }
    }
    private fun readText(uri:Uri):String?=try{contentResolver.openInputStream(uri)?.bufferedReader().use{it?.readText()}}catch(_:Exception){null}
    private fun share(s:String,t:String){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,s)},t))}
    private fun openUrl(url:String){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(_:Exception){}}
    private fun status(s:String){if(::statusLabel.isInitialized)statusLabel.text=s}
    private fun refreshMediaLabel(){if(::mediaLabel.isInitialized)mediaLabel.text="Images: ${images.size} • Audio: ${if(audio==null)"none" else "attached"}"}
    private fun card(p:LinearLayout,t:String){p.addView(space(12));p.addView(label(t,16,true,blue))}
    private fun label(s:String,n:Int,b:Boolean,c:Int)=TextView(this).apply{text=s;textSize=n.toFloat();setTextColor(c);if(b)setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);setPadding(0,dp(5),0,dp(7))}
    private fun edit(h:String)=EditText(this).apply{hint=h;textSize=15f;setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setPadding(dp(12),dp(12),dp(12),dp(12));setBackgroundColor(panel);minHeight=dp(52);inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE}
    private fun action(s:String,fn:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setTextColor(Color.WHITE);setBackgroundTintList(android.content.res.ColorStateList.valueOf(blue));setOnClickListener{fn()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)}}
    private fun space(n:Int)=View(this).apply{layoutParams=LinearLayout.LayoutParams(1,dp(n))}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
}
