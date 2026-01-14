@file:Suppress("DEPRECATION")
package com.yourapp.photoview6
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.GestureDetectorCompat
import com.bumptech.glide.Glide
import com.yourapp.photoview6.model.Photo
import com.yourapp.photoview6.utils.ImageUtils
import com.yourapp.photoview6.view.ZoomImageView
import kotlinx.coroutines.launch
@Suppress("DEPRECATION")
class PhotoDetailActivity : BaseActivity() {
    private lateinit var zoomImageView: ZoomImageView
    private lateinit var infoLayout: LinearLayout
    private lateinit var filenameTextView: TextView
    private lateinit var sizeTextView: TextView
    private lateinit var descriptionTextView: TextView
    private lateinit var tagsTextView: TextView
    private lateinit var favoriteButton: ImageButton
    private lateinit var closeButton: ImageButton
    private lateinit var gestureDetector: GestureDetectorCompat
    private lateinit var currentPhoto: Photo
    private lateinit var allPhotos: List<Photo>
    private var currentIndex = 0
    private var isFromFavorites = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.Theme_PhotoViewer_Light_FullScreen)
        setContentView(R.layout.activity_photo_detail)
        currentPhoto = intent.getSerializableExtra("photo") as Photo
        isFromFavorites = intent.getBooleanExtra("from_favorites", false)
        allPhotos = getPhotosFromIntent()
        currentIndex = allPhotos.indexOfFirst { it.id == currentPhoto.id }
        if (currentIndex == -1) currentIndex = 0
        initViews()
        setupGestureDetector()
        loadPhotoDetails()
        updateFavoriteButton()
        favoriteButton.setOnClickListener {
            toggleFavorite()
        }
        closeButton.setOnClickListener {
            onBackPressed()
        }
        zoomImageView.setOnClickListener {
            toggleInfoVisibility()
        }
        setupInitialZoom()
    }
    @Suppress("UNCHECKED_CAST")
    private fun getPhotosFromIntent(): List<Photo> {
        return when {
            isFromFavorites -> {
                val allPhotosFromIntent = intent.getSerializableExtra("all_photos") as? ArrayList<Photo> ?: emptyList()
                val favoriteIds = prefs.getFavorites()
                allPhotosFromIntent.filter { favoriteIds.contains(it.id.toString()) }
            }
            else -> {
                intent.getSerializableExtra("all_photos") as? ArrayList<Photo> ?: emptyList()
            }
        }
    }
    private fun initViews() {
        zoomImageView = findViewById(R.id.zoomImageView)
        infoLayout = findViewById(R.id.infoLayout)
        filenameTextView = findViewById(R.id.filenameTextView)
        sizeTextView = findViewById(R.id.sizeTextView)
        descriptionTextView = findViewById(R.id.descriptionTextView)
        tagsTextView = findViewById(R.id.tagsTextView)
        favoriteButton = findViewById(R.id.favoriteButton)
        closeButton = findViewById(R.id.closeButton)
    }
    private fun setupGestureDetector() {
        gestureDetector = GestureDetectorCompat(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                val swipeThreshold = 100
                val velocityThreshold = 1000
                try {
                    val diffY = e2.y - (e1?.y ?: 0f)
                    val diffX = e2.x - (e1?.x ?: 0f)
                    if (Math.abs(diffX) > Math.abs(diffY)) {
                        if (Math.abs(diffX) > swipeThreshold && Math.abs(velocityX) > velocityThreshold) {
                            if (diffX > 0) {
                                showPreviousPhoto()
                            } else {
                                showNextPhoto()
                            }
                            return true
                        }
                    } else {
                        if (Math.abs(diffY) > swipeThreshold && Math.abs(velocityY) > velocityThreshold) {
                            if (diffY > 0) {
                                onBackPressed()
                            }
                            return true
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                return false
            }
        })
        zoomImageView.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }
    }
    private fun setupInitialZoom() {
        zoomImageView.post {
            zoomImageView.resetZoom()
        }
    }
    private fun loadPhotoDetails() {
        Glide.with(this)
            .load(currentPhoto.getImageUrl())
            .placeholder(R.drawable.placeholder)
            .error(R.drawable.error)
            .into(zoomImageView)
        filenameTextView.text = currentPhoto.filename
        sizeTextView.text = getString(R.string.size) + " " + currentPhoto.getFormattedSize()
        descriptionTextView.text = getString(R.string.description) + " " + (currentPhoto.description ?: getString(R.string.no_description))
        val tags = currentPhoto.tags?.joinToString(", ") ?: getString(R.string.no_tags)
        tagsTextView.text = getString(R.string.tags) + " " + tags
        zoomImageView.resetZoom()
    }
    private fun toggleFavorite() {
        if (prefs.isFavorite(currentPhoto.id)) {
            prefs.removeFavorite(currentPhoto.id)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                ImageUtils.deleteFavoriteImage(currentPhoto.id)
            }
            Toast.makeText(this, getString(R.string.removed_from_favorites), Toast.LENGTH_SHORT).show()
            if (isFromFavorites) {
                val favoriteIds = prefs.getFavorites()
                allPhotos = allPhotos.filter { favoriteIds.contains(it.id.toString()) }
                if (allPhotos.isEmpty()) {
                    finish()
                    return
                }
                if (currentIndex >= allPhotos.size) {
                    currentIndex = allPhotos.size - 1
                }
                if (currentIndex >= 0 && currentIndex < allPhotos.size) {
                    currentPhoto = allPhotos[currentIndex]
                    loadPhotoDetails()
                }
            }
        } else {
            prefs.addFavorite(currentPhoto.id)
            if (prefs.isAutoDownloadFavorites()) {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    val success = ImageUtils.downloadFavoriteImage(
                        this@PhotoDetailActivity,
                        currentPhoto
                    )
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        if (success) {
                            Toast.makeText(
                                this@PhotoDetailActivity,
                                getString(R.string.photo_added_and_downloaded),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this@PhotoDetailActivity,
                                getString(R.string.photo_added_download_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, getString(R.string.added_to_favorites), Toast.LENGTH_SHORT).show()
            }
        }
        updateFavoriteButton()
    }
    private fun updateFavoriteButton() {
        val drawable = if (prefs.isFavorite(currentPhoto.id)) {
            R.drawable.ic_favorite_filled
        } else {
            R.drawable.ic_favorite_border
        }
        favoriteButton.setImageResource(drawable)
        val color = if (prefs.isFavorite(currentPhoto.id)) {
            android.R.color.holo_red_dark
        } else {
            android.R.color.white
        }
        favoriteButton.setColorFilter(
            resources.getColor(color, theme),
            android.graphics.PorterDuff.Mode.SRC_IN
        )
    }
    private fun toggleInfoVisibility() {
        if (infoLayout.visibility == View.VISIBLE) {
            infoLayout.visibility = View.GONE
        } else {
            infoLayout.visibility = View.VISIBLE
        }
    }
    private fun showNextPhoto() {
        if (currentIndex < allPhotos.size - 1) {
            currentIndex++
            currentPhoto = allPhotos[currentIndex]
            loadPhotoDetails()
            updateFavoriteButton()
            zoomImageView.resetZoom()
        } else {
            Toast.makeText(this, getString(R.string.last_photo), Toast.LENGTH_SHORT).show()
        }
    }
    private fun showPreviousPhoto() {
        if (currentIndex > 0) {
            currentIndex--
            currentPhoto = allPhotos[currentIndex]
            loadPhotoDetails()
            updateFavoriteButton()
            zoomImageView.resetZoom()
        } else {
            Toast.makeText(this, getString(R.string.first_photo), Toast.LENGTH_SHORT).show()
        }
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event)
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        super.onBackPressed()
        overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
    }
}