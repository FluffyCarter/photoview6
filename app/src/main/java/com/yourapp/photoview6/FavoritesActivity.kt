package com.yourapp.photoview6
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.yourapp.photoview6.adapter.FavoritesAdapter
import com.yourapp.photoview6.model.Photo
import com.yourapp.photoview6.network.ApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.ArrayList
@Suppress("DEPRECATION")
class FavoritesActivity : BaseActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyTextView: TextView
    private lateinit var backButton: ImageButton
    private lateinit var bottomNavigationView: BottomNavigationView
    private lateinit var favoritesAdapter: FavoritesAdapter
    private var allPhotos = mutableListOf<Photo>()
    private var favoritePhotos = mutableListOf<Photo>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)
        initViews()
        setupRecyclerView()
        loadAllPhotos()
        backButton.setOnClickListener {
            onBackPressed()
        }
    }
    private fun initViews() {
        recyclerView = findViewById(R.id.favoritesRecyclerView)
        emptyTextView = findViewById(R.id.emptyTextView)
        backButton = findViewById(R.id.backButton)
        bottomNavigationView = findViewById(R.id.bottomNavigationView)
        setupNavigation()
    }
    private fun setupNavigation() {
        bottomNavigationView.selectedItemId = R.id.navigation_favorites
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val intent = android.content.Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish()
                    true
                }
                R.id.navigation_favorites -> {
                    true
                }
                R.id.navigation_settings -> {
                    val intent = android.content.Intent(this, SettingsActivity::class.java)
                    startActivity(intent)
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish()
                    true
                }
                else -> false
            }
        }
    }
    private fun setupRecyclerView() {
        recyclerView.layoutManager = GridLayoutManager(this, 2)
        favoritesAdapter = FavoritesAdapter(
            favoritePhotos,
            onItemClick = { photo ->
                val intent = android.content.Intent(this, PhotoDetailActivity::class.java)
                intent.putExtra("photo", photo)
                intent.putExtra("all_photos", ArrayList(allPhotos))
                intent.putExtra("from_favorites", true)
                startActivity(intent)
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
            },
            onFavoriteClick = { photo ->
                prefs.removeFavorite(photo.id)
                updateFavorites()
                showRemovedNotification(photo.filename)
            }
        )
        recyclerView.adapter = favoritesAdapter
    }
    private fun showRemovedNotification(filename: String) {
        val snackbar = Snackbar.make(
            findViewById(android.R.id.content),
            getString(R.string.favorite_removed_message, filename),
            Snackbar.LENGTH_LONG
        )
        snackbar.setAction(getString(R.string.dismiss)) {
            snackbar.dismiss()
        }
        snackbar.view.setBackgroundColor(
            resources.getColor(android.R.color.holo_red_dark, theme)
        )
        snackbar.show()
    }
    private fun loadAllPhotos() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = ApiClient.apiService.getAllPhotos()
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        response.body()?.data?.let { photoList ->
                            allPhotos.clear()
                            allPhotos.addAll(photoList)
                            updateFavorites()
                        }
                    } else {
                        emptyTextView.text = getString(R.string.error_loading_photos)
                        emptyTextView.visibility = android.view.View.VISIBLE
                        recyclerView.visibility = android.view.View.GONE
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    emptyTextView.text = getString(R.string.network_error)
                    emptyTextView.visibility = android.view.View.VISIBLE
                    recyclerView.visibility = android.view.View.GONE
                }
            }
        }
    }
    private fun updateFavorites() {
        val favoriteIds = prefs.getFavorites()
        favoritePhotos.clear()
        favoritePhotos.addAll(allPhotos.filter { favoriteIds.contains(it.id.toString()) })
        favoritesAdapter.updateFavorites(favoritePhotos)
        if (favoritePhotos.isEmpty()) {
            emptyTextView.text = getString(R.string.no_favorites)
            emptyTextView.visibility = android.view.View.VISIBLE
            recyclerView.visibility = android.view.View.GONE
        } else {
            emptyTextView.visibility = android.view.View.GONE
            recyclerView.visibility = android.view.View.VISIBLE
        }
    }
    override fun onResume() {
        super.onResume()
        if (::bottomNavigationView.isInitialized) {
            bottomNavigationView.selectedItemId = R.id.navigation_favorites
        }
        updateFavorites()
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val intent = android.content.Intent(this, MainActivity::class.java)
        startActivity(intent)
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }
}