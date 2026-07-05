package com.example.finmaze.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat
import com.example.finmaze.domain.model.PartStatus
import com.example.finmaze.state.MissionPartState
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * 地圖地點圖示,依 PartStatus 換圖、依 zoom 等級縮放大小(SPEC §4.4)。
 */
object PartMarkerRenderer {
    const val BASE_ZOOM = 16.5
    const val BASE_ICON_SIZE_DP = 36
    const val MIN_ICON_SIZE_DP = 20
    const val MAX_ICON_SIZE_DP = 56

    fun computeIconSizeDp(zoomLevel: Double): Int {
        val scale = zoomLevel / BASE_ZOOM
        val sizeDp = (BASE_ICON_SIZE_DP * scale).toInt()
        return sizeDp.coerceIn(MIN_ICON_SIZE_DP, MAX_ICON_SIZE_DP)
    }

    fun iconResFor(status: PartStatus): Int = when (status) {
        PartStatus.LOCKED -> android.R.drawable.ic_lock_lock
        PartStatus.TARGET -> android.R.drawable.star_big_on
        PartStatus.COMPLETED -> android.R.drawable.checkbox_on_background
    }

    fun buildMarker(mapView: MapView, partState: MissionPartState, zoomLevel: Double, onClick: () -> Unit): Marker {
        val sizePx = (computeIconSizeDp(zoomLevel) * mapView.context.resources.displayMetrics.density).toInt()
        val baseDrawable = ContextCompat.getDrawable(mapView.context, iconResFor(partState.status))!!
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        baseDrawable.setBounds(0, 0, sizePx, sizePx)
        baseDrawable.draw(Canvas(bitmap))

        return Marker(mapView).apply {
            position = GeoPoint(partState.part.latitude, partState.part.longitude)
            title = partState.part.locationLabel
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = BitmapDrawable(mapView.context.resources, bitmap)
            setOnMarkerClickListener { _, _ ->
                onClick()
                true
            }
        }
    }
}
