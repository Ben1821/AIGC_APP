package com.example.finmaze.ui.map

import androidx.core.content.ContextCompat
import com.example.finmaze.domain.model.NodeStatus
import com.example.finmaze.state.MissionNodeState
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

object NodeMarkerRenderer {
    fun buildMarker(mapView: MapView, nodeState: MissionNodeState, onClick: () -> Unit): Marker =
        Marker(mapView).apply {
            position = GeoPoint(nodeState.node.latitude, nodeState.node.longitude)
            title = nodeState.node.title
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            icon = ContextCompat.getDrawable(
                mapView.context,
                when (nodeState.status) {
                    NodeStatus.LOCKED -> android.R.drawable.ic_lock_lock
                    NodeStatus.UNLOCKED -> android.R.drawable.star_big_on
                    NodeStatus.COMPLETED -> android.R.drawable.checkbox_on_background
                },
            )
            setOnMarkerClickListener { _, _ ->
                onClick()
                true
            }
        }
}
