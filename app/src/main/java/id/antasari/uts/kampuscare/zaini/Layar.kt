package id.antasari.uts.kampuscare.zaini

import android.os.Bundle
import android.view.View
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.recyclerview.widget.*
import id.antasari.uts.kampuscare.zaini.databinding.*

class Beranda : Layar(R.layout.home) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = HomeBinding.bind(view)
        b.add.setOnClickListener { host.form() }
        b.list.setOnClickListener { host.buka(Daftar(), "Daftar Catatan") }
        b.settings.setOnClickListener { host.buka(Pengaturan(), "Pengaturan") }
        amati(model.daftar) { s ->
            b.jumlah.text = s.gagal ?: if (s.memuat) "Memuat catatan…" else "${s.items.size} catatan di perangkat"
            b.emptyHint.isVisible = !s.memuat && s.gagal == null && s.items.isEmpty()
        }
    }
}

private class BarisAdapter(private val pilih: (Long) -> Unit) : ListAdapter<Catatan, BarisAdapter.Holder>(object : DiffUtil.ItemCallback<Catatan>() {
    override fun areItemsTheSame(a: Catatan, b: Catatan) = a.id == b.id
    override fun areContentsTheSame(a: Catatan, b: Catatan) = a == b
}) {
    class Holder(val b: RowBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
        Holder(RowBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.b) {
            judul.text = item.judul
            info.text = "${item.kategori} · ${item.lokasi}"
            waktu.text = waktu(item.waktuDibuat)
            root.setOnClickListener { pilih(item.id) }
        }
    }
}
class Daftar : Layar(R.layout.list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = ListBinding.bind(view)
        val adapter = BarisAdapter { host.detail(it) }
        b.rows.layoutManager = LinearLayoutManager(requireContext())
        b.rows.adapter = adapter
        b.add.setOnClickListener { host.form() }
        amati(model.daftar) { s ->
            b.status.text = s.gagal ?: when {
                s.memuat -> "Memuat catatan…"
                s.items.isEmpty() -> "Belum ada catatan. Tekan Tambah Catatan untuk mulai."
                else -> "${s.items.size} catatan · " + if (model.terbaru.value) "Terbaru lebih dahulu" else "Terlama lebih dahulu"
            }
            adapter.submitList(s.items)
        }
    }
    override fun onDestroyView() {
        view?.findViewById<RecyclerView>(R.id.rows)?.adapter = null
        super.onDestroyView()
    }
}
class Rincian : Layar(R.layout.detail) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = DetailBinding.bind(view)
        val id = requireArguments().getLong(CATATAN_ID)
        b.kembali.setOnClickListener { host.onBackPressedDispatcher.onBackPressed() }
        b.ubah.setOnClickListener { host.form(id) }
        amati(model.daftar) { s ->
            val item = s.items.find { it.id == id }
            b.judul.text = s.gagal ?: item?.judul ?: if (s.memuat) "Memuat catatan…" else "Catatan tidak ditemukan."
            b.ubah.isVisible = item != null
            b.hapus.isVisible = item != null
            b.info.text = item?.let { "${it.kategori} · ${it.lokasi}" }.orEmpty()
            b.waktu.text = item?.let { "Dibuat ${waktu(it.waktuDibuat)}" }.orEmpty()
            b.deskripsi.text = item?.deskripsi.orEmpty()
            b.status.text = if (item != null) "Tersimpan di perangkat" else if (!s.memuat) "Kembali untuk memilih catatan lain." else ""
            if (item != null) b.hapus.setOnClickListener {
                AlertDialog.Builder(requireContext()).setTitle("Hapus catatan?")
                    .setMessage("Hapus “${item.judul}” dari perangkat?")
                    .setNegativeButton("Batal", null).setPositiveButton("Hapus") { _, _ -> model.hapus(id) }.show()
            }
        }
        amati(model.hasilHapus) { pesan ->
            if (pesan != null) {
                model.hasilHapus.value = null
                Toast.makeText(requireContext(), pesan, Toast.LENGTH_SHORT).show()
                if (pesan == "Catatan dihapus.") host.onBackPressedDispatcher.onBackPressed()
            }
        }
    }
}
class Pengaturan : Layar(R.layout.settings) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = SettingsBinding.bind(view)
        b.order.check(if (model.terbaru.value) R.id.newest else R.id.oldest)
        b.order.setOnCheckedChangeListener { _, checked -> model.aturUrutan(checked == R.id.newest) }
    }
}
