package com.adri.widgetmaker

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import java.io.File
import java.io.FileOutputStream

class WidgetConfigActivity : Activity() {
    private var id = AppWidgetManager.INVALID_APPWIDGET_ID
    private var selectedUri: String? = null
    private var selectedName: String? = null
    private val kinds = listOf("Foto", "Video", "Archivo", "Música", "Texto", "HTML")
    private var current = "Foto"
    private lateinit var spinner: Spinner
    private lateinit var titleEdit: EditText
    private lateinit var section: LinearLayout
    private var bodyEdit: EditText? = null
    private var status: TextView? = null
    private lateinit var page: LinearLayout

    private fun tv(t: String, size: Float = 15f, color: Long = 0xFFB0B8D0) = TextView(this).apply { text = t; textSize = size; setTextColor(color.toInt()); setPadding(0, 8, 0, 8) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        val p = getSharedPreferences("widgets", MODE_PRIVATE)
        page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 28, 24, 24); setBackgroundColor(0xFF121212.toInt()) }
        page.addView(tv("Configurar widget", 26f, 0xFFFFFFFF))
        page.addView(tv("1. Elige qué tipo de widget quieres"))
        spinner = Spinner(this); spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, kinds); page.addView(spinner)
        page.addView(tv("2. Ponle un nombre (opcional)"))
        titleEdit = EditText(this).apply { hint = "Nombre del widget"; setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF7A829B.toInt()); setText(p.getString("title_$id", "")) }
        page.addView(titleEdit)
        page.addView(tv("3. Completa lo que necesita este tipo"))
        section = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 8, 16, 8); setBackgroundColor(0xFF1E2233.toInt()) }
        page.addView(section)
        page.addView(Button(this).apply { text = "Guardar widget"; setOnClickListener { save() } }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 })
        setContentView(ScrollView(this).apply { setBackgroundColor(0xFF121212.toInt()); addView(page) })
        val saved = p.getString("type_$id", null)
        if (saved != null) { current = saved; selectedUri = p.getString("uri_$id", null); selectedName = p.getString("name_$id", null); spinner.setSelection(kinds.indexOf(saved).coerceAtLeast(0)) }
        buildSection()
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, l: Long) {
                val k = kinds[pos]; if (k != current) { current = k; selectedUri = null; selectedName = null; buildSection() }
            }
            override fun onNothingSelected(a: AdapterView<*>?) {}
        }
    }

    private fun pickButton(label: String) {
        section.addView(Button(this).apply { text = label; setOnClickListener { pickFile() } })
        status = tv(if (selectedName != null) "Elegido: $selectedName" else "Todavía no has elegido nada", 14f, 0xFFD0D5E8)
        section.addView(status)
    }

    private fun buildSection() {
        section.removeAllViews(); bodyEdit = null; status = null
        val savedBody = getSharedPreferences("widgets", MODE_PRIVATE).let { if (it.getString("type_$id", null) == current) it.getString("body_$id", "") else "" }
        when (current) {
            "Foto" -> { section.addView(tv("Se mostrará la foto dentro del widget. Al tocarla se abre en grande.", 14f)); pickButton("Elegir foto") }
            "Video" -> { section.addView(tv("El widget muestra la portada del video. Al tocarlo, se reproduce.", 14f)); pickButton("Elegir video") }
            "Archivo" -> { section.addView(tv("El widget muestra el nombre del archivo. Al tocarlo, se abre con la app adecuada.", 14f)); pickButton("Elegir archivo") }
            "Música" -> { section.addView(tv("El widget tendrá botones de reproducir/pausa y detener.", 14f)); pickButton("Elegir canción") }
            "Texto" -> {
                section.addView(tv("Escribe o pega tu texto, o carga un archivo de texto. En el widget podrás desplazarlo.", 14f))
                bodyEdit = EditText(this).apply { hint = "Tu texto aquí"; minLines = 5; gravity = Gravity.TOP or Gravity.START; setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF7A829B.toInt()); setText(savedBody) }
                section.addView(bodyEdit)
                section.addView(Button(this).apply { text = "Cargar archivo de texto"; setOnClickListener { pickFile() } })
            }
            "HTML" -> {
                section.addView(tv("Pega tu código HTML completo. El widget muestra cómo se ve; al tocarlo se abre funcionando (botones, JavaScript, etc.).", 14f))
                bodyEdit = EditText(this).apply { hint = "<html>…</html>"; minLines = 8; gravity = Gravity.TOP or Gravity.START; setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF7A829B.toInt()); setText(savedBody) }
                section.addView(bodyEdit)
            }
        }
    }

    private fun pickFile() {
        val mime = when (current) { "Foto" -> "image/*"; "Video" -> "video/*"; "Música" -> "audio/*"; "Texto" -> "text/*"; else -> "*/*" }
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = mime; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) }, 41)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 41 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        var name = "archivo"
        try { contentResolver.query(uri, null, null, null, null)?.use { if (it.moveToFirst()) { val i = it.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) name = it.getString(i) } } } catch (_: Exception) {}
        if (current == "Texto") {
            try { val t = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""; bodyEdit?.setText(t.take(200000)) } catch (_: Exception) { toast("No se pudo leer el archivo") }
            return
        }
        selectedUri = uri.toString(); selectedName = name; status?.text = "Elegido: $name"
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()
    private fun widgetPx(): Pair<Int, Int> {
        val o = AppWidgetManager.getInstance(this).getAppWidgetOptions(id); val d = resources.displayMetrics.density
        val w = ((o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) * d * 1.5f).toInt()).coerceIn(300, 900)
        val h = ((o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 250) * d * 1.5f).toInt()).coerceIn(300, 900)
        return Pair(w, h)
    }
    private fun saveBitmap(b: Bitmap): String { val f = File(filesDir, "w_${id}_${System.currentTimeMillis()}.png"); FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }; return f.absolutePath }
    private fun loadPhoto(u: String): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(Uri.parse(u))?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1; while (o.outWidth / s > 1000 || o.outHeight / s > 1000) s *= 2
        return contentResolver.openInputStream(Uri.parse(u))?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
    }
    private fun loadFrame(u: String): Bitmap? {
        val r = MediaMetadataRetriever()
        return try { r.setDataSource(this, Uri.parse(u)); val f = r.getFrameAtTime(1_000_000) ?: r.getFrameAtTime(0); f?.let { val sc = 800f / maxOf(it.width, it.height); if (sc < 1f) Bitmap.createScaledBitmap(it, (it.width * sc).toInt(), (it.height * sc).toInt(), true) else it } } catch (_: Exception) { null } finally { r.release() }
    }

    private fun commit(kind: String, title: String, body: String, img: String?) {
        val e = getSharedPreferences("widgets", MODE_PRIVATE).edit().putString("type_$id", kind).putString("title_$id", title).putString("body_$id", body).putBoolean("playing_$id", false)
        if (selectedUri != null && kind != "Texto" && kind != "HTML") e.putString("uri_$id", selectedUri) else e.remove("uri_$id")
        if (selectedName != null) e.putString("name_$id", selectedName) else e.remove("name_$id")
        if (img != null) e.putString("img_$id", img) else e.remove("img_$id")
        e.apply()
        MakerWidgetProvider.render(this, AppWidgetManager.getInstance(this), id)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)); finish()
    }

    private fun save() {
        val t = titleEdit.text.toString().trim()
        when (current) {
            "Foto", "Video" -> {
                val u = selectedUri ?: return toast("Primero elige un archivo")
                val b = try { if (current == "Foto") loadPhoto(u) else loadFrame(u) } catch (_: Exception) { null }
                if (b == null) return toast("No se pudo leer el archivo")
                commit(current, t.ifEmpty { selectedName ?: current }, "", saveBitmap(b))
            }
            "Archivo", "Música" -> { selectedUri ?: return toast("Primero elige un archivo"); commit(current, t.ifEmpty { selectedName ?: current }, "", null) }
            "Texto" -> { val x = bodyEdit?.text.toString(); if (x.isBlank()) return toast("Escribe o carga un texto"); commit("Texto", t.ifEmpty { "Texto" }, x, null) }
            "HTML" -> {
                val code = bodyEdit?.text.toString(); if (code.isBlank()) return toast("Pega tu código HTML")
                val (w, h) = widgetPx(); toast("Generando widget…")
                val web = WebView(this); web.settings.javaScriptEnabled = true; web.settings.domStorageEnabled = true; web.setBackgroundColor(0xFFFFFFFF.toInt()); web.alpha = 0.01f
                addContentView(web, FrameLayout.LayoutParams(w, h))
                var done = false
                web.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        web.postDelayed({
                            if (done) return@postDelayed; done = true
                            try { val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); web.draw(Canvas(b)); commit("HTML", t.ifEmpty { "HTML" }, code, saveBitmap(b)) } catch (_: Exception) { commit("HTML", t.ifEmpty { "HTML" }, code, null) }
                        }, 1500)
                    }
                }
                web.loadDataWithBaseURL("https://widget.local/", code, "text/html", "UTF-8", null)
            }
        }
    }
}
