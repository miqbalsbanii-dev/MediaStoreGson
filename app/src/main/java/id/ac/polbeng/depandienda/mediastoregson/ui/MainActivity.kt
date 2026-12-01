package id.ac.polbeng.depandienda.mediastoregson.ui

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import id.ac.polbeng.depandienda.mediastoregson.R
import id.ac.polbeng.depandienda.mediastoregson.data.User
import id.ac.polbeng.depandienda.mediastoregson.data.UserRepository
import id.ac.polbeng.depandienda.mediastoregson.databinding.ActivityMainBinding
import id.ac.polbeng.depandienda.mediastoregson.helper.Config
import id.ac.polbeng.depandienda.mediastoregson.viewmodel.UserViewModel
import id.ac.polbeng.depandienda.mediastoregson.viewmodel.UserViewModelFactory

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: UserViewModel by viewModels {
        UserViewModelFactory(UserRepository(this))
    }
    private lateinit var adapter: UserAdapter
    private var selectedUser: User? = null

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(Config.MIME_TYPE)) { uri ->
            uri?.let {
                val success = viewModel.exportToUri(it)
                val msg = if (success) "Export berhasil" else "Export gagal"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { showImportDialog(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val padLeft = binding.main.paddingLeft
        val padTop = binding.main.paddingTop
        val padRight = binding.main.paddingRight
        val padBottom = binding.main.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                padLeft + systemBars.left,
                padTop + systemBars.top,
                padRight + systemBars.right,
                padBottom + systemBars.bottom
            )
            insets
        }

        setupRecyclerView()
        observeViewModel()
        setupButtons()
    }

    private fun setupRecyclerView() {
        adapter = UserAdapter(
            onEdit = { user ->
                selectedUser = user
                binding.etId.setText(user.id)
                binding.etName.setText(user.name)
                binding.etEmail.setText(user.email)
                binding.btnAdd.text = getString(R.string.update)
            },
            onDelete = { user ->
                showDeleteConfirmation(user)
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.users.observe(this) { users ->
            adapter.submitList(users)
        }
    }

    private fun setupButtons() {
        binding.btnAdd.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()

            if (name.isBlank() || email.isBlank()) {
                Toast.makeText(this, "Nama dan Email tidak boleh kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = if (selectedUser != null) {
                selectedUser!!.copy(name = name, email = email)
            } else {
                User(name = name, email = email)
            }

            viewModel.addOrUpdate(user)
            resetForm()
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch(Config.FILE_NAME)
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }
    }

    private fun resetForm() {
        selectedUser = null
        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()
        binding.btnAdd.text = getString(R.string.add)
    }

    private fun showDeleteConfirmation(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Data")
            .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}?")
            .setPositiveButton("Ya") { _, _ ->
                viewModel.deleteUser(user)
                Snackbar.make(binding.root, "Data berhasil dihapus", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        viewModel.undoDelete()
                    }.show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showImportDialog(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("Import Data")
            .setMessage("Pilih metode import:")
            .setPositiveButton("Merge") { _, _ ->
                viewModel.mergeImport(uri)
                Toast.makeText(this, "Merge berhasil", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Replace") { _, _ ->
                viewModel.importFromUri(uri)
                Toast.makeText(this, "Replace berhasil", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
