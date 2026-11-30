package id.antasari.uts.kampuscare.zaini

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

data class DaftarState(val items: List<Catatan> = emptyList(), val memuat: Boolean = true, val gagal: String? = null)
class KampusModel(app: Application) : AndroidViewModel(app) {
    private val sumber = app as KampusApp
    private val urutan = MutableStateFlow(sumber.prefs.getBoolean("terbaru", true))
    val terbaru = urutan.asStateFlow()
    val daftar = combine(sumber.repository.daftar, urutan) { data, baru ->
        DaftarState(if (baru) data.asReversed() else data, false)
    }.catch { emit(DaftarState(memuat = false, gagal = "Gagal membaca catatan dari perangkat.")) }
     .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DaftarState())

    fun aturUrutan(baru: Boolean) {
        sumber.prefs.edit().putBoolean("terbaru", baru).apply()
        urutan.value = baru
    }
    val hasilHapus = MutableStateFlow<String?>(null)
    private var menghapus = false
    fun hapus(id: Long) {
        if (menghapus) return
        menghapus = true
        viewModelScope.launch {
            try { sumber.repository.hapus(id); hasilHapus.value = "Catatan dihapus." }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { hasilHapus.value = "Gagal menghapus catatan." }
            finally { menghapus = false }
        }
    }
}

sealed interface FormState {
    data object Muat : FormState
    data class Siap(val awal: Catatan?, val error: InputError? = null) : FormState
    data object Proses : FormState
    data object Selesai : FormState
    data class Gagal(val pesan: String) : FormState
}
class FormModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as KampusApp).repository
    val state = MutableStateFlow<FormState>(FormState.Muat)
    private var mulai = false
    private var awal: Catatan? = null
    fun buka(id: Long?) {
        if (mulai) return
        mulai = true
        viewModelScope.launch {
            try {
                awal = id?.let { repo.baca(it) }
                state.value = if (id != null && awal == null) FormState.Gagal("Catatan tidak ditemukan.") else FormState.Siap(awal)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { state.value = FormState.Gagal("Gagal membaca catatan.") }
        }
    }
    fun simpan(id: Long?, input: Isian) {
        if (state.value !is FormState.Siap) return
        state.value = FormState.Proses
        viewModelScope.launch {
            try { repo.simpan(id,input); state.value = FormState.Selesai }
            catch (e: InputError) { state.value = FormState.Siap(awal, e) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { state.value = FormState.Gagal(e.message ?: "Gagal menyimpan catatan.") }
        }
    }
}
