package id.antasari.uts.kampuscare.zaini

import android.os.Bundle
import android.content.Intent
import android.util.Log
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import id.antasari.uts.kampuscare.zaini.databinding.ActivityMainBinding
import java.text.DateFormat
import java.util.Date

const val CATATAN_ID = "catatan_id"
fun waktu(value: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(value))
fun areaAman(view: View) {
    ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
        val i = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
        v.setPadding(i.left, i.top, i.right, i.bottom)
        insets
    }
    ViewCompat.requestApplyInsets(view)
}
fun <T> Fragment.amati(flow: Flow<T>, render: (T) -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect { render(it) } }
    }
}
abstract class Layar(layout: Int) : Fragment(layout) {
    val host get() = requireActivity() as MainActivity
    val model get() = host.model
}
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    val model by lazy { androidx.lifecycle.ViewModelProvider(this)[KampusModel::class.java] }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        areaAman(binding.root)
        binding.back.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        supportFragmentManager.addOnBackStackChangedListener { header() }
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(R.id.host, Beranda(), "Beranda").commitNow()
            if (intent.hasExtra(CATATAN_ID)) detail(intent.getLongExtra(CATATAN_ID, -1))
        }
        header()
        Log.i("KampusCare", "MainActivity onCreate, restored=" + (savedInstanceState != null))
    }
    private fun header() {
        binding.titleBar.text = supportFragmentManager.findFragmentById(R.id.host)?.tag ?: "Beranda"
        binding.back.visibility = if (supportFragmentManager.backStackEntryCount == 0) View.GONE else View.VISIBLE
    }
    fun buka(fragment: Fragment, label: String) {
        val manager = supportFragmentManager
        if (manager.isStateSaved) return
        manager.executePendingTransactions()
        if (manager.findFragmentById(R.id.host)?.tag == label) return
        manager.beginTransaction().setReorderingAllowed(true).replace(R.id.host, fragment, label).addToBackStack(label).commit()
    }
    fun detail(id: Long) = buka(Rincian().apply { arguments = Bundle().apply { putLong(CATATAN_ID,id) } }, "Rincian Catatan")
    fun form(id: Long? = null) {
        startActivity(Intent(this, FormActivity::class.java).apply { if (id != null) putExtra(CATATAN_ID,id) })
    }
    override fun onStart() { super.onStart(); Log.i("KampusCare","MainActivity onStart") }
    override fun onStop() { super.onStop(); Log.i("KampusCare","MainActivity onStop") }
}
