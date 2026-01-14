package com.yourapp.photoview6
import android.os.Bundle
import android.widget.ProgressBar
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.yourapp.photoview6.adapter.PhotoAdapter
import com.yourapp.photoview6.model.Photo
import com.yourapp.photoview6.network.ApiClient
import com.yourapp.photoview6.utils.ImageUtils
import com.yourapp.photoview6.utils.LanguageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.ArrayList
@Suppress("DEPRECATION")
class MainActivity : BaseActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var photoAdapter: PhotoAdapter
    private var photos = mutableListOf<Photo>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initViews()
        setupRecyclerView()
        setupNavigation()
        loadPhotos()
        swipeRefresh.setOnRefreshListener {
            loadPhotos()
        }
    }
    private fun initViews() {
        recyclerView = findViewById(R.id.photosRecyclerView)
        swipeRefresh = findViewById(R.id.swipeRefreshLayout)
        progressBar = findViewById(R.id.progressBar)
        bottomNavigationView = findViewById(R.id.bottomNavigationView)
    }
    private fun setupNavigation() {
        bottomNavigationView.selectedItemId = R.id.navigation_home
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    true
                }
                R.id.navigation_favorites -> {
                    val intent = android.content.Intent(this, FavoritesActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                R.id.navigation_settings -> {
                    val intent = android.content.Intent(this, SettingsActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    true
                }
                else -> false
            }
        }
        val downloadButton = findViewById<com.google.android.material.button.MaterialButton>(R.id.downloadButton)
        downloadButton.setOnClickListener {
            downloadAllPhotos()
        }
    }
    private fun setupRecyclerView() {
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        photoAdapter = PhotoAdapter(
            photos,
            onItemClick = { photo ->
                val intent = android.content.Intent(this, PhotoDetailActivity::class.java)
                intent.putExtra("photo", photo)
                intent.putExtra("all_photos", ArrayList(photos))
                intent.putExtra("from_favorites", false)
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            },
            onFavoriteClick = { photo ->
                toggleFavorite(photo)
            }
        )
        photoAdapter.setPreferenceHelper(prefs)
        recyclerView.adapter = photoAdapter
    }
    private fun toggleFavorite(photo: Photo) {
        if (prefs.isFavorite(photo.id)) {
            prefs.removeFavorite(photo.id)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                ImageUtils.deleteFavoriteImage(photo.id)
            }
            showFavoriteNotification(false, photo.filename)
        } else {
            prefs.addFavorite(photo.id)
            if (prefs.isAutoDownloadFavorites()) {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    val success = ImageUtils.downloadFavoriteImage(
                        this@MainActivity,
                        photo
                    )
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (success) {
                            showFavoriteNotification(true, photo.filename, true)
                        } else {
                            showFavoriteNotification(true, photo.filename, false, true)
                        }
                    }
                }
            } else {
                showFavoriteNotification(true, photo.filename, false)
            }
        }
        photoAdapter.notifyDataSetChanged()
    }
    private fun showFavoriteNotification(isAdded: Boolean, filename: String,
                                         downloaded: Boolean = false,
                                         downloadError: Boolean = false) {
        val message = if (isAdded) {
            if (downloaded) {
                getString(R.string.favorite_added_with_download, filename)
            } else if (downloadError) {
                getString(R.string.favorite_added_with_error, filename)
            } else {
                getString(R.string.favorite_added)
            }
        } else {
            getString(R.string.favorite_removed_message, filename)
        }
        val snackbar = Snackbar.make(
            findViewById(android.R.id.content),
            message,
            Snackbar.LENGTH_LONG
        )
        snackbar.setAction(getString(R.string.dismiss)) {
            snackbar.dismiss()
        }
        val backgroundColor = if (isAdded) {
            if (downloadError) {
                android.R.color.holo_orange_dark
            } else {
                android.R.color.holo_green_dark
            }
        } else {
            android.R.color.holo_red_dark
        }
        snackbar.view.setBackgroundColor(
            resources.getColor(backgroundColor, theme)
        )
        snackbar.show()
    }
    private fun loadPhotos() {
        progressBar.visibility = android.view.View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = ApiClient.apiService.getAllPhotos()
                withContext(Dispatchers.Main) {
                    progressBar.visibility = android.view.View.GONE
                    swipeRefresh.isRefreshing = false
                    if (response.isSuccessful) {
                        photos.clear()
                        response.body()?.data?.let { photoList ->
                            photos.addAll(photoList)
                            photoAdapter.updatePhotos(photos)
                        }
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            getString(R.string.error_loading_photos),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    progressBar.visibility = android.view.View.GONE
                    swipeRefresh.isRefreshing = false
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.network_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    private fun downloadAllPhotos() {
        val downloadedFilenames = ImageUtils.getDownloadedFilenames().toSet()
        val newPhotos = photos.filter { photo ->
            !downloadedFilenames.contains(photo.filename)
        }
        if (newPhotos.isEmpty()) {
            showDownloadOptionsDialog()
            return
        }
        startDownloadProcess(newPhotos)
    }
    private fun showDownloadOptionsDialog() {
        val downloadedCount = ImageUtils.getAllDownloadedFiles().size
        val builder = android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.photos_already_downloaded))
            .setMessage(getString(R.string.downloaded_count_found, downloadedCount))
            .setPositiveButton(getString(R.string.check_again)) { dialog, _ ->
                dialog.dismiss()
                val currentDownloaded = ImageUtils.getDownloadedFilenames().toSet()
                val reallyNewPhotos = photos.filter { !currentDownloaded.contains(it.filename) }
                if (reallyNewPhotos.isEmpty()) {
                    Toast.makeText(this, getString(R.string.all_photos_already_downloaded), Toast.LENGTH_SHORT).show()
                } else {
                    startDownloadProcess(reallyNewPhotos)
                }
            }
            .setNegativeButton(getString(R.string.delete_all)) { dialog, _ ->
                dialog.dismiss()
                showDeleteConfirmationDialog()
            }
            .setNeutralButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
        builder.show()
    }
    private fun showDeleteConfirmationDialog() {
        val downloadedCount = ImageUtils.getAllDownloadedFiles().size
        android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.delete_confirmation))
            .setMessage(getString(R.string.delete_confirmation_message, downloadedCount))
            .setPositiveButton(getString(R.string.delete)) { dialog, _ ->
                dialog.dismiss()
                deleteAllDownloadedPhotos()
            }
            .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
    private fun deleteAllDownloadedPhotos() {
        CoroutineScope(Dispatchers.IO).launch {
            val success = ImageUtils.deleteAllDownloadedFiles()
            withContext(Dispatchers.Main) {
                if (success) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.all_downloaded_deleted),
                        Toast.LENGTH_SHORT
                    ).show()
                    prefs.saveDownloadedIds(emptySet())
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.delete_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    private fun startDownloadProcess(newPhotos: List<Photo>) {
        val progressDialog = android.app.ProgressDialog(this).apply {
            setTitle(getString(R.string.download_progress))
            setMessage(getString(R.string.preparing))
            setCancelable(false)
            setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL)
            max = newPhotos.size
            show()
        }
        CoroutineScope(Dispatchers.IO).launch {
            var successCount = 0
            val downloadedIds = prefs.getDownloadedIds().toMutableSet()
            newPhotos.forEachIndexed { index, photo ->
                withContext(Dispatchers.Main) {
                    progressDialog.setMessage(getString(R.string.downloading_file, photo.filename))
                    progressDialog.progress = index
                }
                val success = ImageUtils.downloadImage(
                    this@MainActivity,
                    photo.getImageUrl(),
                    photo.filename
                )
                if (success) {
                    successCount++
                    downloadedIds.add(photo.id.toString())
                }
            }
            prefs.saveDownloadedIds(downloadedIds)
            withContext(Dispatchers.Main) {
                progressDialog.dismiss()
                if (successCount > 0) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.download_completed, successCount, newPhotos.size),
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.download_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    override fun onResume() {
        super.onResume()
        bottomNavigationView.selectedItemId = R.id.navigation_home
        loadPhotos()
    }
}