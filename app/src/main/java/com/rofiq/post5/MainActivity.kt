package com.rofiq.post5

import com.rofiq.post5.Post
import com.rofiq.post5.PostAdapter
import com.rofiq.post5.User
import com.rofiq.post5.UserAdapter
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView // (BARU) Import TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide // (BARU) Import Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    // Untuk User (Horizontal)
    private lateinit var rvUsers: RecyclerView
    private lateinit var userAdapter: UserAdapter
    private var userList = mutableListOf<User>()

    // (BARU) Untuk Post (Vertikal)
    private lateinit var rvPosts: RecyclerView
    private lateinit var postAdapter: PostAdapter
    private var postList = mutableListOf<Post>()

    // (BARU) Untuk Dialog & Image Picker
    private var selectedImageUri: Uri? = null
    private var dialogView: View? = null
    private var currentDialog: AlertDialog? = null

    // (BARU) Launcher untuk memilih gambar
    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            // Tampilkan preview di dialog yang sedang terbuka
            dialogView?.findViewById<ImageView>(R.id.ivImagePreview)?.apply {
                setImageURI(it)
                visibility = View.VISIBLE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // --- Setup User RecyclerView (Seperti sebelumnya) ---
        rvUsers = findViewById(R.id.rvUsers)
        loadDummyUsers()
        userAdapter = UserAdapter(userList)
        rvUsers.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvUsers.adapter = userAdapter

        // --- (MODIFIKASI) Setup Post RecyclerView ---
        rvPosts = findViewById(R.id.rvPosts)
        // (MODIFIKASI) Tambahkan onEditClickListener
        postAdapter = PostAdapter(this, postList, onEditClickListener = { position ->
            // Ambil data post yang akan diedit
            val postToEdit = postList[position]
            // Panggil dialog edit
            showEditPostDialog(position, postToEdit)
        })
        rvPosts.layoutManager = LinearLayoutManager(this) // Default: Vertikal
        rvPosts.adapter = postAdapter

        // --- (BARU) Setup FAB Click Listener ---
        val fabAdd: FloatingActionButton = findViewById(R.id.fabAdd)
        fabAdd.setOnClickListener {
            showCreatePostDialog()
        }
    }

    // (BARU) Fungsi untuk menampilkan dialog
    private fun showCreatePostDialog() {
        // Inflate layout dialog
        dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_post, null)

        // Dapatkan view di dalam dialog
        val etUsername = dialogView!!.findViewById<TextInputEditText>(R.id.etUsername)
        val etCaption = dialogView!!.findViewById<TextInputEditText>(R.id.etCaption)
        val btnTambahGambar = dialogView!!.findViewById<Button>(R.id.btnTambahGambar)
        val btnBatal = dialogView!!.findViewById<Button>(R.id.btnBatal)
        val btnSimpan = dialogView!!.findViewById<Button>(R.id.btnSimpan)
        // (Kita tidak perlu tvDialogTitle atau ivImagePreview di sini, tapi tidak apa-apa)

        // Buat Dialog
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)
        currentDialog = builder.create()

        // Set background transparan agar background drawable kita terlihat
        currentDialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // --- Atur Aksi Tombol ---

        btnTambahGambar.setOnClickListener {
            imagePickerLauncher.launch("image/*") // Buka galeri
        }

        btnBatal.setOnClickListener {
            currentDialog?.dismiss()
        }

        btnSimpan.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val caption = etCaption.text.toString().trim()

            // Validasi input
            if (username.isEmpty()) {
                etUsername.error = "Username tidak boleh kosong"
                return@setOnClickListener
            }
            if (caption.isEmpty()) {
                etCaption.error = "Caption tidak boleh kosong"
                return@setOnClickListener
            }
            if (selectedImageUri == null) {
                // Tampilkan pesan error jika gambar belum dipilih
                Snackbar.make(rvPosts, "Silakan pilih gambar", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Jika semua valid, buat post baru
            val newPost = Post(username, caption, selectedImageUri!!)

            // Tambahkan post ke list (di posisi paling atas)
            postList.add(0, newPost)

            // Beri tahu adapter ada data baru di posisi 0
            postAdapter.notifyItemInserted(0)

            // Scroll ke atas
            rvPosts.scrollToPosition(0)

            // Tutup dialog
            currentDialog?.dismiss()

            // Tampilkan Snackbar "Post tersimpan"
            Snackbar.make(rvPosts, "Post tersimpan", Snackbar.LENGTH_SHORT).show()
        }

        // Reset URI saat dialog ditutup
        currentDialog?.setOnDismissListener {
            selectedImageUri = null
            dialogView = null
            currentDialog = null
        }

        // Tampilkan dialog
        currentDialog?.show()
    }

    // --- (FUNGSI BARU) Untuk Edit Post ---
    private fun showEditPostDialog(position: Int, postToEdit: Post) {
        // Inflate layout dialog (menggunakan layout yang sama)
        dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_create_post, null)

        // Dapatkan view di dalam dialog
        val tvDialogTitle = dialogView!!.findViewById<TextView>(R.id.tvDialogTitle)
        val etUsername = dialogView!!.findViewById<TextInputEditText>(R.id.etUsername)
        val etCaption = dialogView!!.findViewById<TextInputEditText>(R.id.etCaption)
        val btnTambahGambar = dialogView!!.findViewById<Button>(R.id.btnTambahGambar)
        val ivImagePreview = dialogView!!.findViewById<ImageView>(R.id.ivImagePreview)
        val btnBatal = dialogView!!.findViewById<Button>(R.id.btnBatal)
        val btnSimpan = dialogView!!.findViewById<Button>(R.id.btnSimpan)

        // --- (MODIFIKASI) Isi data yang sudah ada ---
        tvDialogTitle.text = "Edit Post"
        etUsername.setText(postToEdit.username)
        etCaption.setText(postToEdit.caption)

        // Tampilkan gambar yang ada
        Glide.with(this).load(postToEdit.imageUrl).into(ivImagePreview)
        ivImagePreview.visibility = View.VISIBLE

        // Set URI yang dipilih saat ini ke gambar yang ada
        selectedImageUri = postToEdit.imageUrl

        // Ubah teks tombol simpan
        btnSimpan.text = "Update"

        // Buat Dialog
        val builder = AlertDialog.Builder(this)
        builder.setView(dialogView)
        currentDialog = builder.create()

        // Set background transparan
        currentDialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        // --- Atur Aksi Tombol ---

        btnTambahGambar.setOnClickListener {
            // Launcher akan menangani pembaruan selectedImageUri dan ivImagePreview
            imagePickerLauncher.launch("image/*")
        }

        btnBatal.setOnClickListener {
            currentDialog?.dismiss()
        }

        btnSimpan.setOnClickListener {
            val newUsername = etUsername.text.toString().trim()
            val newCaption = etCaption.text.toString().trim()

            // Validasi input
            if (newUsername.isEmpty()) {
                etUsername.error = "Username tidak boleh kosong"
                return@setOnClickListener
            }
            if (newCaption.isEmpty()) {
                etCaption.error = "Caption tidak boleh kosong"
                return@setOnClickListener
            }
            // selectedImageUri sudah pasti tidak null karena di-set di awal
            if (selectedImageUri == null) {
                Snackbar.make(rvPosts, "Gambar tidak valid", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // --- (MODIFIKASI) Update data di list ---
            val updatedPost = postList[position]
            updatedPost.username = newUsername
            updatedPost.caption = newCaption
            updatedPost.imageUrl = selectedImageUri!! // Ambil URI yang mungkin baru

            // (MODIFIKASI) Beri tahu adapter bahwa item di posisi ini BERUBAH
            postAdapter.notifyItemChanged(position)

            // Tutup dialog
            currentDialog?.dismiss()

            // Tampilkan Snackbar "Post diperbarui"
            Snackbar.make(rvPosts, "Post diperbarui", Snackbar.LENGTH_SHORT).show()
        }

        // Reset URI saat dialog ditutup
        currentDialog?.setOnDismissListener {
            selectedImageUri = null
            dialogView = null
            currentDialog = null
        }

        // Tampilkan dialog
        currentDialog?.show()
    }
    // --- Akhir Fungsi Baru ---


    private fun loadDummyUsers() {
        // ... (Fungsi loadDummyUsers Anda yang sudah ada) ...
        userList.add(User("ariel", R.color.avatar_1_ariel))
        userList.add(User("uadreceh", R.color.avatar_2_uadreceh))
        userList.add(User("zijant", R.color.avatar_3_zijant))
        userList.add(User("athallah", R.color.avatar_4_athallah))
        userList.add(User("fadli", R.color.avatar_5_fadli))
        userList.add(User("dena", R.color.avatar_6_dena))
        userList.add(User("rifqi", R.color.avatar_7_rifqi))
        userList.add(User("primus", R.color.avatar_8_primus))
    }
}