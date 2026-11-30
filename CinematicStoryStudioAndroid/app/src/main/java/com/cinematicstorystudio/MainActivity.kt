package com.cinematicstorystudio

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.view.View
import android.widget.*
import android.text.InputType
import android.media.MediaMetadataRetriever

class MainActivity : Activity() {
    private lateinit var story: EditText
    private lateinit var title: EditText
    private lateinit var statusLabel: TextView
    private lateinit var scenesBox: LinearLayout
    private val images = mutableListOf<Uri>()
    private var audio: Uri? = null
    private val prefs by lazy { getSharedPreferences("studio", MODE_PRIVATE) }
    private val bg = Color.rgb(12,16,25)
    private val panel = Color.rgb(27,35,50)
    private val blue = Color.rgb(75,130,220)
    private val REQUEST_IMAGES=101
    private val REQUEST_AUDIO=102
    private val REQUEST_TEXT=103
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor=bg;window.navigationBarColor=bg
        buildUi()
        story.setText(prefs.getString("story",""));title.setText(prefs.getString("title",""));images.addAll(prefs.getStringSet("images",emptySet())!!.map{Uri.parse(it)});audio=prefs.getString("audio",null)?.let{Uri.parse(it)}
        handleIntent(intent);if(story.text.isNotBlank())showScenes()
    }
    override fun onNewIntent(intent:Intent){super.onNewIntent(intent);setIntent(intent);handleIntent(intent)}
    private fun handleIntent(i:Intent?){
        if(i==null||!::story.isInitialized)return
        when(i.action){
            Intent.ACTION_SEND -> {
                val t=i.getStringExtra(Intent.EXTRA_TEXT)
                if(!t.isNullOrBlank()){story.setText(t);save();showScenes();status("Shared text imported.")}
                val u=i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if(u!=null&&i.type?.startsWith("image/")==true){retain(u,i);images.add(u);save();showScenes();status("Shared image imported.")}
                if(u!=null&&i.type?.startsWith("audio/")==true){retain(u,i);audio=u;save();status("Shared audio imported.")}
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streams=i.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                streams?.forEach{retain(it,i)}
                if(i.type?.startsWith("image/")==true&&streams!=null){images.clear();images.addAll(streams);save();showScenes();status("${images.size} shared images imported.")}
            }
        }
    }
    private fun retain(uri:Uri,i:Intent){try{contentResolver.takePersistableUriPermission(uri,i.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION))}catch(_:Exception){}}
    private fun buildUi(){
        val scroll=ScrollView(this);val page=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(24),dp(18),dp(30));setBackgroundColor(bg)};scroll.addView(page);setContentView(scroll)
        page.addView(label("CINEMATIC STORY STUDIO",25,true,Color.WHITE));page.addView(label("IMPORT • ASSEMBLE • AUTOMATE",13,true,blue))
        page.addView(label("Bring your AI story and assets together. Scene timing is estimated from narration length.",14,false,Color.LTGRAY))
        title=edit("Project title");page.addView(title)
        card(page,"1  IMPORT YOUR STORY")
        story=edit("Paste your complete ChatGPT/Gemini conversation, screenplay or story. Include scene headings if possible.");story.minLines=10;page.addView(story)
        page.addView(action("Import story text file"){pickText()})
        page.addView(action("Analyze story & build timeline"){save();showScenes()})
        card(page,"2  COLLECT MEDIA")
        page.addView(action("Import scene images (multiple)"){pickImages()})
        page.addView(action("Import narration / music audio"){pickAudio()})
        page.addView(label("Images: ${images.size}   •   Audio: ${if(audio==null)"not attached" else "attached"}",13,false,Color.LTGRAY))
        page.addView(action("Clear imported images"){images.clear();save();showScenes();status("Images cleared.")})
        card(page,"3  AUTO STORYBOARD & TIMING")
        scenesBox=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};page.addView(scenesBox)
        page.addView(action("Recalculate scene timings"){showScenes()})
        card(page,"4  SAVE / EXPORT")
        page.addView(action("Save project on this phone"){save();status("Saved locally.")})
        page.addView(action("Export storyboard & edit plan"){share(buildExport(),"Story edit plan")})
        page.addView(action("Send images + audio to video editor"){handoffMedia()})
        page.addView(action("Open video editor"){openUrl("https://play.google.com/store/apps/details?id=com.camerasideas.instashot")})
        statusLabel=label("Ready • No paid APIs required",13,false,Color.rgb(120,220,170));page.addView(statusLabel)
        page.addView(label("Android cannot silently read private ChatGPT/Gemini chats. Import via Share, copy/paste or exported files. This version organizes assets and estimates timing; final MP4 rendering is handed to a compatible editor, not rendered inside this app yet.",12,false,Color.GRAY))
    }
    private data class Scene(val name:String,val text:String,val seconds:Int)
    private fun scenes():List<Scene>{
        val raw=story.text.toString().trim();if(raw.isEmpty())return emptyList()
        val lines=raw.lines();val starts=mutableListOf<Int>()
        lines.forEachIndexed{idx,line->if(line.trim().matches(Regex("(?i)^(scene\\s*\\d+.*|chapter\\s*\\d+.*|shot\\s*\\d+.*|\\d+[.)]\\s+.*)$")))starts.add(idx)}
        if(starts.isEmpty())return raw.split(Regex("\\n\\s*\\n")).filter{it.trim().isNotEmpty()}.mapIndexed{i,s->makeScene("Scene ${i+1}",s)}
        val chunks=mutableListOf<Pair<String,String>>()
        if(starts.first()>0){val pre=lines.take(starts.first()).joinToString("\\n").trim();if(pre.isNotBlank())chunks.add("Opening" to pre)}
        starts.forEachIndexed{i,at->val end=if(i+1<starts.size)starts[i+1] else lines.size;chunks.add(lines[at].trim() to lines.subList(at,end).joinToString("\\n").trim())}
        val base=chunks.map{makeScene(it.first,it.second)}
        val audioSeconds=audio?.let{uri->try{val r=MediaMetadataRetriever();r.setDataSource(this,uri);val ms=r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?:0L;r.release();(ms/1000).toInt()}catch(_:Exception){0}}
        if(audioSeconds!=null&&audioSeconds>0&&base.isNotEmpty()){val weights=base.map{it.seconds.coerceAtLeast(1)};val sum=weights.sum();return base.mapIndexed{i,s->s.copy(seconds=if(i==base.lastIndex)audioSeconds-weights.dropLast(1).map{(it*audioSeconds)/sum}.sum() else (weights[i]*audioSeconds)/sum).let{it.copy(seconds=it.seconds.coerceAtLeast(1))}}}
        return base
    }
    private fun makeScene(name:String,text:String):Scene{val words=text.split(Regex("\\s+")).size;return Scene(name,text,(words/2.35).toInt().coerceIn(4,90))}
    private fun showScenes(){
        if(!::scenesBox.isInitialized)return
        scenesBox.removeAllViews();val list=scenes();if(list.isEmpty()){scenesBox.addView(label("Paste or import story text to detect scenes.",13,false,Color.GRAY));return}
        var total=0
        list.forEachIndexed{i,s->total+=s.seconds;val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(12),dp(10),dp(12),dp(10));setBackgroundColor(panel)}
            box.addView(label("${s.name} • ${s.seconds}s",16,true,Color.WHITE));box.addView(label(s.text.take(420)+(if(s.text.length>420)"…" else ""),13,false,Color.LTGRAY))
            box.addView(label(if(i<images.size)"Image asset #${i+1} matched by order" else "Image: not assigned",12,false,blue));scenesBox.addView(box);scenesBox.addView(space(8))}
        scenesBox.addView(label("Detected ${list.size} scenes • Estimated total ${total/60}m ${total%60}s • Images: ${images.size}",14,true,Color.rgb(120,220,170)))
    }
    private fun buildExport():String{val ss=scenes();var t=0;return buildString{append("CINEMATIC STORY STUDIO\\nPROJECT: ${title.text}\\n\\n");ss.forEachIndexed{i,s->append("SCENE ${i+1}: ${s.name}\\nTIME: ${fmt(t)} - ${fmt(t+s.seconds)} (${s.seconds}s)\\n");append(s.text+"\\n\\n");t+=s.seconds};append("TOTAL: ${fmt(t)}\\nIMAGES: ${images.size}\\nAUDIO ATTACHED: ${audio!=null}\\n")}}
    private fun fmt(sec:Int)="%02d:%02d".format(sec/60,sec%60)
    private fun save(){prefs.edit().putString("story",story.text.toString()).putString("title",title.text.toString()).putStringSet("images",images.map{it.toString()}.toSet()).putString("audio",audio?.toString()).apply()}
    private fun handoffMedia(){if(images.isEmpty()&&audio==null){status("Import images or audio first.");return};val list=ArrayList<Uri>();list.addAll(images);audio?.let{list.add(it)};val i=Intent(Intent.ACTION_SEND_MULTIPLE).apply{type="*/*";putParcelableArrayListExtra(Intent.EXTRA_STREAM,list);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)};try{startActivity(Intent.createChooser(i,"Continue editing media"))}catch(_:Exception){status("No compatible app found.")}}
    private fun pickText(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="text/*";addCategory(Intent.CATEGORY_OPENABLE)};startActivityForResult(i,REQUEST_TEXT)}
    private fun pickAudio(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="audio/*";addCategory(Intent.CATEGORY_OPENABLE)};startActivityForResult(i,REQUEST_AUDIO)}
    private fun pickImages(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{type="image/*";addCategory(Intent.CATEGORY_OPENABLE);putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true)};startActivityForResult(i,REQUEST_IMAGES)}
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK||data==null)return;val uris=mutableListOf<Uri>();data.clipData?.let{clip->for(k in 0 until clip.itemCount)uris.add(clip.getItemAt(k).uri)};data.data?.let{if(uris.isEmpty())uris.add(it)};uris.forEach{uri->retain(uri,data)};when(requestCode){REQUEST_IMAGES->{images.clear();images.addAll(uris);status("${images.size} images imported.");save();showScenes()};REQUEST_AUDIO->{audio=uris.firstOrNull();save();status("Audio attached and permission retained.")};REQUEST_TEXT->{uris.firstOrNull()?.let{readText(it)?.let{txt->story.setText(txt);save();showScenes();status("Story imported.")}}}}}
    private fun readText(uri:Uri):String?=try{contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()}}catch(_:Exception){null}
    private fun share(s:String,t:String){startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_TEXT,s)},t))}
    private fun openUrl(url:String){try{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}catch(_:Exception){}}
    private fun status(s:String){if(::statusLabel.isInitialized)statusLabel.text=s}
    private fun card(p:LinearLayout,t:String){p.addView(space(12));p.addView(label(t,16,true,blue))}
    private fun label(s:String,n:Int,b:Boolean,c:Int)=TextView(this).apply{text=s;textSize=n.toFloat();setTextColor(c);if(b)setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);setPadding(0,dp(5),0,dp(7))}
    private fun edit(h:String)=EditText(this).apply{hint=h;textSize=15f;setTextColor(Color.WHITE);setHintTextColor(Color.GRAY);setPadding(dp(12),dp(12),dp(12),dp(12));setBackgroundColor(panel);minHeight=dp(52);inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE}
    private fun action(s:String,fn:()->Unit)=Button(this).apply{text=s;isAllCaps=false;setTextColor(Color.WHITE);setBackgroundTintList(android.content.res.ColorStateList.valueOf(blue));setOnClickListener{fn()};layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(6)}}
    private fun space(n:Int)=View(this).apply{layoutParams=LinearLayout.LayoutParams(1,dp(n))}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
}