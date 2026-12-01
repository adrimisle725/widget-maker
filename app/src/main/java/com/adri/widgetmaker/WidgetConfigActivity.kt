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
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,24,22,20); setBackgroundColor(0xFFF7F8FC.toInt()) }
        page.addView(TextView(this).apply { text="Configurar widget"; textSize=25f; setTextColor(0xFF17213A.toInt()); setTypeface(null,1) })
        page.addView(TextView(this).apply { text="Elige el contenido de este widget"; textSize=15f; setPadding(0,8,0,16); setTextColor(0xFF536078.toInt()) })
        type=Spinner(this); val kinds=listOf("Foto","Video","Archivo","Música","Texto","HTML"); type.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,kinds); page.addView(type)
        title=EditText(this).apply { hint="Nombre del widget"; setText(p.getString("title_$id", "")) }; page.addView(title)
        body=EditText(this).apply { hint="Texto, título o código HTML"; minLines=3; gravity=Gravity.TOP or Gravity.START; setText(p.getString("body_$id", "")) }; page.addView(body)
        chosen=TextView(this).apply { text=""; setPadding(0,8,0,8); setTextColor(0xFF34405E.toInt()) }; page.addView(chosen)
        val pick=Button(this).apply { text="Elegir foto, video, archivo o música"; setOnClickListener { pickFile() } }; page.addView(pick)
        page.addView(TextView(this).apply { text="Para que el widget ocupe más o menos espacio, cambia su tamaño desde la pantalla de inicio. Android permite redimensionarlo desde el mínimo compatible con tu launcher."; textSize=13f; setPadding(0,8,0,8); setTextColor(0xFF536078.toInt()) })
        page.addView(Button(this).apply { text="Guardar widget"; setOnClickListener { save() } })
        val scroll=ScrollView(this); scroll.addView(page); setContentView(scroll)
        val saved=p.getString("type_$id", null); if(saved!=null){ val i=kinds.indexOf(saved); if(i>=0) type.setSelection(i) }; selectedUri=p.getString("uri_$id",null); chosen.text=selectedUri?.let { "Archivo seleccionado" } ?: "Sin archivo seleccionado"
    }
    private fun pickFile() { val t=type.selectedItem.toString(); val mime=when(t){"Foto"->"image/*";"Video"->"video/*";"Música"->"audio/*";else->"*/*"}; val i=Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); this.type=mime; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }; startActivityForResult(i,41) }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){ super.onActivityResult(requestCode,resultCode,data); if(requestCode==41 && resultCode==RESULT_OK){ data?.data?.let { uri-> selectedUri=uri.toString(); try { contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_:Exception){}; chosen.text="Archivo seleccionado" } } }
    private fun save(){ val kind=type.selectedItem.toString(); val titleText=title.text.toString().trim().ifEmpty { kind }; val text=body.text.toString(); getSharedPreferences("widgets",MODE_PRIVATE).edit().putString("type_$id",kind).putString("title_$id",titleText).putString("body_$id",text).apply { if(selectedUri!=null) putString("uri_$id",selectedUri) else remove("uri_$id") }.apply(); MakerWidgetProvider.render(this,AppWidgetManager.getInstance(this),id); setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)); finish() }
}
