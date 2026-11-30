package id.antasari.uts.kampuscare.zaini

import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.*
import kotlinx.coroutines.launch
import id.antasari.uts.kampuscare.zaini.databinding.ActivityFormBinding

class FormActivity : AppCompatActivity() {
    private lateinit var b: ActivityFormBinding
    private val model by lazy { ViewModelProvider(this)[FormModel::class.java] }
    private val id by lazy { if (intent.hasExtra(CATATAN_ID)) intent.getLongExtra(CATATAN_ID, -1L) else null }
    private var terisi = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityFormBinding.inflate(layoutInflater)
        setContentView(b.root)
        areaAman(b.root)
        b.formScroll.addOnLayoutChangeListener { scroll, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top < oldBottom - oldTop) {
                scroll.post {
                    val field = currentFocus
                    if (field is android.widget.EditText) {
                        field.requestRectangleOnScreen(android.graphics.Rect(0, 0, field.width, field.height), true)
                    }
                }
            }
        }
        terisi = savedInstanceState?.getBoolean("terisi") ?: false
        b.titleBar.text = if (id == null) "Tambah Catatan" else "Ubah Catatan"
        b.kategori.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Pilih kategori") + Repository.kategori)
        b.cancel.setOnClickListener { finish() }
        b.save.setOnClickListener {
            model.simpan(id, Isian(b.judul.text.toString(), b.kategori.selectedItem.toString(),
                b.lokasi.text.toString(), b.deskripsi.text.toString()))
        }
        model.buka(id)
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { model.state.collect { tampil(it) } } }
        Log.i("KampusCare","FormActivity onCreate, restored=" + (savedInstanceState != null))
    }
    private fun tampil(s: FormState) {
        val siap = s is FormState.Siap
        listOf(b.save, b.judul, b.kategori, b.lokasi, b.deskripsi).forEach { it.isEnabled = siap }
        b.cancel.isEnabled = s != FormState.Proses
        b.pesan.isVisible = true
        when (s) {
            FormState.Muat -> b.pesan.text = "Memuat catatan…"
            FormState.Proses -> b.pesan.text = "Menyimpan ke perangkat…"
            FormState.Selesai -> {
                Toast.makeText(this, "Catatan tersimpan di perangkat.", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            is FormState.Gagal -> b.pesan.text = s.pesan
            is FormState.Siap -> {
                if (!terisi) {
                    s.awal?.let {
                        b.judul.setText(it.judul)
                        b.lokasi.setText(it.lokasi)
                        b.deskripsi.setText(it.deskripsi)
                        b.kategori.setSelection(Repository.kategori.indexOf(it.kategori) + 1)
                    }
                    terisi = true
                }
                b.judul.error = null
                b.lokasi.error = null
                b.deskripsi.error = null
                b.pesan.isVisible = s.error != null
                b.pesan.text = s.error?.message
                s.error?.let {
                    val field = when (it.kolom) { "judul" -> b.judul; "lokasi" -> b.lokasi; "deskripsi" -> b.deskripsi; else -> null }
                    field?.error = it.message
                    (field ?: b.kategori).requestFocus()
                }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("terisi", terisi)
        super.onSaveInstanceState(outState)
        Log.i("KampusCare","FormActivity onSaveInstanceState")
    }
    override fun onStop() { super.onStop(); Log.i("KampusCare","FormActivity onStop") }
}
