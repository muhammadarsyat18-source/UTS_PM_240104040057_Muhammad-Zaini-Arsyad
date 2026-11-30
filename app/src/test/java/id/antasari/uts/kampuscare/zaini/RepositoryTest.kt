package id.antasari.uts.kampuscare.zaini

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private class Dao : CatatanDao {
        val isi = MutableStateFlow<List<Catatan>>(emptyList())
        override fun amati() = isi
        override suspend fun baca(id: Long) = isi.value.find { it.id == id }
        override suspend fun tambah(catatan: Catatan): Long {
            val id = (isi.value.maxOfOrNull { it.id } ?: 0L) + 1
            isi.value += catatan.copy(id = id)
            return id
        }
        override suspend fun ubah(id: Long, judul: String, kategori: String, lokasi: String, deskripsi: String): Int {
            if (baca(id) == null) return 0
            isi.value = isi.value.map { if (it.id == id) it.copy(judul=judul, kategori=kategori, lokasi=lokasi, deskripsi=deskripsi) else it }
            return 1
        }
        override suspend fun hapus(id: Long): Int {
            val count = isi.value.size
            isi.value = isi.value.filter { it.id != id }
            return count - isi.value.size
        }
    }
    private val dao = Dao()
    private val repo = Repository(dao)
    private val valid = Isian("Lampu","Penerangan","Lab","a".repeat(20))

    @Test fun panjangMinimumDanPemangkasan() = runBlocking {
        val id = repo.simpan(null, valid.copy(judul=" Lampu ", lokasi=" Lab ", deskripsi=" "+valid.deskripsi+" "))
        val saved = dao.baca(id)!!
        assertEquals(valid.judul, saved.judul)
        assertEquals(valid.lokasi, saved.lokasi)
        assertEquals(valid.deskripsi, saved.deskripsi)
    }

    @Test fun panjangMaksimumDiterima() = runBlocking {
        repo.simpan(null, valid.copy(judul="j".repeat(100),lokasi="l".repeat(80),deskripsi="d".repeat(500)))
        assertEquals(1,dao.isi.value.size)
    }

    @Test fun isianDiLuarBatasTidakDitulis() = runBlocking {
        val cases = listOf("judul" to valid.copy(judul=" 1234 "), "judul" to valid.copy(judul="j".repeat(101)),
            "kategori" to valid.copy(kategori="Pilih kategori"), "lokasi" to valid.copy(lokasi="AB"),
            "lokasi" to valid.copy(lokasi="l".repeat(81)), "deskripsi" to valid.copy(deskripsi="d".repeat(19)),
            "deskripsi" to valid.copy(deskripsi="d".repeat(501)))
        for ((kolom,isian) in cases) {
            val error = runCatching { repo.simpan(null,isian) }.exceptionOrNull()
            assertEquals(kolom,(error as InputError).kolom)
        }
        assertTrue(dao.isi.value.isEmpty())
    }

    @Test fun ubahMempertahankanIdDanWaktu() = runBlocking {
        val id = repo.simpan(null,valid)
        val waktu = dao.baca(id)!!.waktuDibuat
        assertEquals(id,repo.simpan(id,valid.copy(judul="Lampu diperiksa")))
        assertEquals(waktu,dao.baca(id)!!.waktuDibuat)
        assertEquals(1,dao.isi.value.size)
    }

    @Test fun idHilangTidakMembuatPengganti() = runBlocking {
        assertTrue(runCatching { repo.simpan(-99,valid) }.isFailure)
        assertTrue(runCatching { repo.hapus(-99) }.isFailure)
        assertTrue(dao.isi.value.isEmpty())
    }
}
