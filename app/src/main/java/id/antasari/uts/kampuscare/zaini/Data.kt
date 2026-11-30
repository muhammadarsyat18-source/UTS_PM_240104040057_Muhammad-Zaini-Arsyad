package id.antasari.uts.kampuscare.zaini

import android.app.Application
import androidx.room3.*
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "catatan")
data class Catatan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val judul: String, val kategori: String, val lokasi: String,
    val deskripsi: String, val waktuDibuat: Long
)

@Dao
interface CatatanDao {
    @Query("SELECT * FROM catatan ORDER BY waktuDibuat ASC, id ASC")
    fun amati(): Flow<List<Catatan>>

    @Query("SELECT * FROM catatan WHERE id = :id")
    suspend fun baca(id: Long): Catatan?

    @Insert suspend fun tambah(catatan: Catatan): Long

    @Query("UPDATE catatan SET judul=:judul, kategori=:kategori, lokasi=:lokasi, deskripsi=:deskripsi WHERE id=:id")
    suspend fun ubah(id: Long, judul: String, kategori: String, lokasi: String, deskripsi: String): Int

    @Query("DELETE FROM catatan WHERE id=:id")
    suspend fun hapus(id: Long): Int
}

@Database(entities = [Catatan::class], version = 1, exportSchema = true)
abstract class KampusDb : RoomDatabase() {
    abstract fun catatan(): CatatanDao
}

data class Isian(val judul: String, val kategori: String, val lokasi: String, val deskripsi: String)
class InputError(val kolom: String, message: String) : IllegalArgumentException(message)
class Repository(private val dao: CatatanDao) {
    val daftar = dao.amati()
    suspend fun baca(id: Long) = dao.baca(id)

    suspend fun simpan(id: Long?, input: Isian): Long {
        val judul = input.judul.trim()
        val lokasi = input.lokasi.trim()
        val deskripsi = input.deskripsi.trim()
        if (judul.length !in 5..100) throw InputError("judul", "Isi judul sepanjang 5–100 karakter.")
        if (input.kategori !in kategori) throw InputError("kategori", "Pilih kategori fasilitas.")
        if (lokasi.length !in 3..80) throw InputError("lokasi", "Isi lokasi sepanjang 3–80 karakter.")
        if (deskripsi.length !in 20..500) throw InputError("deskripsi", "Isi deskripsi sepanjang 20–500 karakter.")
        if (id == null) return dao.tambah(Catatan(0, judul, input.kategori, lokasi, deskripsi, System.currentTimeMillis()))
        check(dao.ubah(id, judul, input.kategori, lokasi, deskripsi) == 1) { "Catatan tidak ditemukan." }
        return id
    }
    suspend fun hapus(id: Long) { check(dao.hapus(id) == 1) { "Catatan tidak ditemukan." } }
    companion object { val kategori = listOf("Penerangan", "Kebersihan", "Perabot", "Jaringan", "Lainnya") }
}

class KampusApp : Application() {
    private val db by lazy {
        Room.databaseBuilder<KampusDb>(this, "kampuscare.db").setDriver(AndroidSQLiteDriver()).build()
    }
    val repository by lazy { Repository(db.catatan()) }
    val prefs by lazy { getSharedPreferences("tampilan", MODE_PRIVATE) }
}
