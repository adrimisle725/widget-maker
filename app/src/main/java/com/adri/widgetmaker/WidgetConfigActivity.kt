package com.adri.widgetmaker

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class WidgetConfigActivity : Activity() {
    private var id=AppWidgetManager.INVALID_APPWIDGET_ID
    private var selectedUri:String?=null
    private lateinit var type: Spinner; private lateinit var title: EditText; private lateinit var body: EditText; private lateinit var chosen: TextView
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID); if(id==AppWidgetManager.INVALID_APPWIDGET_ID){ finish(); return }; configure() }
    private fun configure() {
        val p=getSharedPreferences("widgets", MODE_PRIVATE)
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,24,22,20); setBackgroundColor(0xFF121212.toInt()) }
        page.addView(TextView(this).apply { text="Configurar widget"; textSize=25f; setTextColor(0xFFFFFFFF.toInt()); setTypeface(null,1) })
        page.addView(TextView(this).apply { text="Elige el contenido de este widget"; textSize=15f; setPadding(0,8,0,16); setTextColor(0xFFB0B8D0.toInt()) })
        type=Spinner(this); val kinds=listOf("Foto","Video","Archivo","Música","Texto","HTML"); type.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,kinds); page.addView(type)
        title=EditText(this).apply { hint="Nombre del widget"; setText(p.getString("title_$id", "")) }; page.addView(title)
        body=EditText(this).apply { hint="Texto, título o código HTML"; minLines=3; gravity=Gravity.TOP or Gravity.START; setText(p.getString("body_$id", "")) }; page.addView(body)
        chosen=TextView(this).apply { text=""; setPadding(0,8,0,8); setTextColor(0xFFD0D5E8.toInt()) }; page.addView(chosen)
        val pick=Button(this).apply { text="Elegir foto, video, archivo o música"; setOnClickListener { pickFile() } }; page.addView(pick)
        page.addView(TextView(this).apply { text="Para que el widget ocupe más o menos espacio, cambia su tamaño desde la pantalla de inicio. Android permite redimensionarlo desde el mínimo compatible con tu launcher."; textSize=13f; setPadding(0,8,0,8); setTextColor(0xFFB0B8D0.toInt()) })
        page.addView(Button(this).apply { text="Guardar widget"; setOnClickListener { save() } })
        val scroll=ScrollView(this); scroll.addView(page); setContentView(scroll)
        val saved=p.getString("type_$id", null); if(saved!=null){ val i=kinds.indexOf(saved); if(i>=0) type.setSelection(i) }; selectedUri=p.getString("uri_$id",null); chosen.text=selectedUri?.let { "Archivo seleccionado" } ?: "Sin archivo seleccionado"
    }
    private fun pickFile() { val t=type.selectedItem.toString(); val mime=when(t){"Foto"->"image/*";"Video"->"video/*";"Música"->"audio/*";else->"*/*"}; val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); this.type=mime; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }; startActivityForResult(i,41) }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){ super.onActivityResult(requestCode,resultCode,data); if(requestCode==41 && resultCode==RESULT_OK){ data?.data?.let { uri-> selectedUri=uri.toString(); try { contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_:Exception){}; chosen.text="Archivo seleccionado" } } }
    private fun finishSave(kind:String, titleText:String, text:String, imgPath:String?) {
        val ed=getSharedPreferences("widgets",MODE_PRIVATE).edit().putString("type_$id",kind).putString("title_$id",titleText).putString("body_$id",text)
        if(selectedUri!=null) ed.putString("uri_$id",selectedUri) else ed.remove("uri_$id")
        if(imgPath!=null) ed.putString("img_$id",imgPath) else ed.remove("img_$id")
        ed.apply(); MakerWidgetProvider.render(this,AppWidgetManager.getInstance(this),id); setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)); finish()
    }
    private fun saveBitmap(b:android.graphics.Bitmap):String { val f=java.io.File(filesDir,"w_$id.png"); java.io.FileOutputStream(f).use { b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }; return f.absolutePath }
    private fun save(){
        val kind=type.selectedItem.toString(); val titleText=title.text.toString().trim().ifEmpty { kind }; val text=body.text.toString()
        if(kind=="Foto" && selectedUri!=null){
            try { val o=android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }; contentResolver.openInputStream(Uri.parse(selectedUri))?.use { android.graphics.BitmapFactory.decodeStream(it,null,o) }
                var s=1; while(o.outWidth/s>900||o.outHeight/s>900) s*=2
                val o2=android.graphics.BitmapFactory.Options().apply { inSampleSize=s }
                val b=contentResolver.openInputStream(Uri.parse(selectedUri))?.use { android.graphics.BitmapFactory.decodeStream(it,null,o2) }
                finishSave(kind,titleText,text,b?.let { saveBitmap(it) }) } catch(e:Exception){ Toast.makeText(this,"No se pudo leer la foto",Toast.LENGTH_LONG).show() }
            return
        }
        if(kind=="HTML" && text.isNotBlank()){
            val w=900; val h=900
            val web=android.webkit.WebView(this); web.settings.javaScriptEnabled=true; web.setBackgroundColor(0xFFFFFFFF.toInt())
            web.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,android.view.View.MeasureSpec.EXACTLY),android.view.View.MeasureSpec.makeMeasureSpec(h,android.view.View.MeasureSpec.EXACTLY)); web.layout(0,0,w,h)
            Toast.makeText(this,"Generando widget…",Toast.LENGTH_SHORT).show()
            var done=false
            web.webViewClient=object: android.webkit.WebViewClient(){ override fun onPageFinished(view:android.webkit.WebView?, url:String?){ web.postDelayed({ if(done) return@postDelayed; done=true
                try { val b=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888); web.draw(android.graphics.Canvas(b)); finishSave(kind,titleText,text,saveBitmap(b)) } catch(e:Exception){ finishSave(kind,titleText,text,null) } },1200) } }
            web.loadDataWithBaseURL(null,text,"text/html","UTF-8",null)
            return
        }
        finishSave(kind,titleText,text,null)
    }
}
