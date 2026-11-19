package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DriftEngine
import com.example.domain.LatLngPoint
import com.example.ui.theme.ResQColors
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow

data class MapMarker(
    val id: String,
    val lat: Double,
    val lng: Double,
    val color: Color,
    val sizeDp: Float = 9f,
    val label: String? = null,
    val onClick: (() -> Unit)? = null,
)

sealed class MapShape {
    abstract val id: String
    abstract val color: Color
    abstract val fillOpacity: Float
    abstract val dashed: Boolean
    abstract val label: String?
    abstract val onClick: (() -> Unit)?

    data class Circle(
        override val id: String,
        val center: LatLngPoint,
        val radiusMeters: Double,
        override val color: Color,
        override val fillOpacity: Float = 0.2f,
        override val dashed: Boolean = false,
        override val label: String? = null,
        override val onClick: (() -> Unit)? = null,
    ) : MapShape()

    data class Polygon(
        override val id: String,
        val points: List<LatLngPoint>,
        override val color: Color,
        override val fillOpacity: Float = 0.2f,
        override val dashed: Boolean = false,
        override val label: String? = null,
        override val onClick: (() -> Unit)? = null,
    ) : MapShape()

    data class Polyline(
        override val id: String,
        val points: List<LatLngPoint>,
        override val color: Color,
        override val fillOpacity: Float = 1f,
        override val dashed: Boolean = false,
        override val label: String? = null,
        override val onClick: (() -> Unit)? = null,
    ) : MapShape()
}

private val BRAHMAPUTRA_MAIN_CHANNEL = listOf(
    LatLngPoint(26.208, 91.835),
    LatLngPoint(26.197, 91.795),
    LatLngPoint(26.191, 91.762),
    LatLngPoint(26.188, 91.744),
    LatLngPoint(26.192, 91.720),
    LatLngPoint(26.186, 91.690),
)

private val LANDMARK_LABELS = listOf(
    Triple("Brahmaputra River", 26.196, 91.768),
    Triple("Pandu", 26.181, 91.741),
    Triple("Maligaon", 26.171, 91.753),
    Triple("Jalukbari", 26.189, 91.716),
    Triple("Uzan Bazar", 26.191, 91.789),
    Triple("Fatasil Ambari", 26.163, 91.774),
    Triple("Garchuk", 26.142, 91.740),
    Triple("Lokhra", 26.152, 91.791),
)

@Composable
fun FloodMapCanvas(
    center: LatLngPoint,
    modifier: Modifier = Modifier,
    height: Dp = 260.dp,
    initialZoom: Float = 13f,
    markers: List<MapMarker> = emptyList(),
    shapes: List<MapShape> = emptyList(),
    onPick: ((Double, Double) -> Unit)? = null,
    overlayBadge: @Composable (() -> Unit)? = null,
) {
    var panLat by remember(center.lat, center.lng) { mutableStateOf(center.lat) }
    var panLng by remember(center.lat, center.lng) { mutableStateOf(center.lng) }
    var zoom by remember { mutableFloatStateOf(initialZoom) }
    var lastCanvasWidth by remember { mutableFloatStateOf(1f) }
    var lastCanvasHeight by remember { mutableFloatStateOf(1f) }
    val textMeasurer = rememberTextMeasurer()

    // Scale: at zoom 13, 1 degree lat spans roughly 6500 dp -> ~0.12 deg across viewport
    fun pixelsPerDegLat(): Float = (1200.0 * 2.0.pow((zoom - 11.0).toDouble())).toFloat()
    fun cosLat(): Double = cos(Math.toRadians(panLat)).coerceAtLeast(0.2)

    fun toScreen(lat: Double, lng: Double, width: Float, heightPx: Float): Offset {
        val ppd = pixelsPerDegLat()
        val x = width / 2f + ((lng - panLng) * cosLat() * ppd).toFloat()
        val y = heightPx / 2f - ((lat - panLat) * ppd).toFloat()
        return Offset(x, y)
    }

    fun toLatLng(offset: Offset, width: Float, heightPx: Float): LatLngPoint {
        val ppd = pixelsPerDegLat()
        val lat = panLat + ((heightPx / 2f - offset.y) / ppd)
        val lng = panLng + ((offset.x - width / 2f) / (ppd * cosLat()))
        return LatLngPoint(lat, lng)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFEAF2FA))
            .testTag("flood_map_canvas"),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(markers, shapes, onPick, zoom, panLat, panLng) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()

                        if (onPick != null) {
                            val pt = toLatLng(tapOffset, w, h)
                            onPick(pt.lat, pt.lng)
                            return@detectTapGestures
                        }

                        // Hit-test markers first (closest within 32px)
                        val hitMarker = markers
                            .mapNotNull { mk ->
                                if (mk.onClick == null) return@mapNotNull null
                                val pos = toScreen(mk.lat, mk.lng, w, h)
                                val dist = hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                                if (dist <= 36f) mk to dist else null
                            }
                            .minByOrNull { it.second }
                            ?.first

                        if (hitMarker != null) {
                            hitMarker.onClick?.invoke()
                            return@detectTapGestures
                        }

                        // Hit-test circle shapes by distance
                        val tapGeo = toLatLng(tapOffset, w, h)
                        val hitCircle = shapes
                            .filterIsInstance<MapShape.Circle>()
                            .firstOrNull { c ->
                                c.onClick != null && DriftEngine.distanceM(c.center, tapGeo) <= c.radiusMeters
                            }
                        if (hitCircle != null) {
                            hitCircle.onClick?.invoke()
                            return@detectTapGestures
                        }

                        // Hit-test polygon shapes via bounding/centroid proximity
                        val hitPoly = shapes
                            .filterIsInstance<MapShape.Polygon>()
                            .firstOrNull { poly ->
                                poly.onClick != null && isPointInPolygon(tapGeo, poly.points)
                            }
                        hitPoly?.onClick?.invoke()
                    }
                }
                .pointerInput(zoom) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val ppd = pixelsPerDegLat()
                        panLng -= dragAmount.x / (ppd * cosLat())
                        panLat += dragAmount.y / ppd
                    }
                },
        ) {
            lastCanvasWidth = size.width
            lastCanvasHeight = size.height

            // 1. Subtle coordinate grid lines
            val stepDeg = 0.02
            val minLat = ((panLat - 0.1) / stepDeg).toInt() * stepDeg
            val maxLat = ((panLat + 0.1) / stepDeg).toInt() * stepDeg
            val minLng = ((panLng - 0.14) / stepDeg).toInt() * stepDeg
            val maxLng = ((panLng + 0.14) / stepDeg).toInt() * stepDeg
            var gLat = minLat
            while (gLat <= maxLat) {
                val p1 = toScreen(gLat, minLng, size.width, size.height)
                val p2 = toScreen(gLat, maxLng, size.width, size.height)
                drawLine(Color(0xFFD5E2F0), p1, p2, strokeWidth = 1.dp.toPx())
                gLat += stepDeg
            }
            var gLng = minLng
            while (gLng <= maxLng) {
                val p1 = toScreen(minLat, gLng, size.width, size.height)
                val p2 = toScreen(maxLat, gLng, size.width, size.height)
                drawLine(Color(0xFFD5E2F0), p1, p2, strokeWidth = 1.dp.toPx())
                gLng += stepDeg
            }

            // 2. Brahmaputra River channel corridor
            val riverPath = Path()
            BRAHMAPUTRA_MAIN_CHANNEL.forEachIndexed { idx, pt ->
                val p = toScreen(pt.lat, pt.lng, size.width, size.height)
                if (idx == 0) riverPath.moveTo(p.x, p.y) else riverPath.lineTo(p.x, p.y)
            }
            drawPath(
                path = riverPath,
                color = Color(0xFFB4D6FA),
                style = Stroke(width = 36.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            drawPath(
                path = riverPath,
                color = Color(0xFF8EC2F7),
                style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // 3. Landmark labels
            LANDMARK_LABELS.forEach { (name, lat, lng) ->
                val pos = toScreen(lat, lng, size.width, size.height)
                if (pos.x in -40f..(size.width + 40f) && pos.y in -20f..(size.height + 20f)) {
                    val isRiver = name.contains("River")
                    val layout = textMeasurer.measure(
                        text = name,
                        style = TextStyle(
                            fontSize = if (isRiver) 10.sp else 9.sp,
                            fontWeight = if (isRiver) FontWeight.Bold else FontWeight.Medium,
                            color = if (isRiver) Color(0xFF1D4ED8) else Color(0xFF64748B),
                        ),
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(pos.x - layout.size.width / 2f, pos.y - layout.size.height / 2f),
                    )
                }
            }

            // 4. Shapes (Circles, Polygons, Polylines)
            val ppd = pixelsPerDegLat()
            val metersToPx = (ppd / 111320.0).toFloat()
            shapes.forEach { shape ->
                val dashEffect = if (shape.dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 10f)) else null
                when (shape) {
                    is MapShape.Circle -> {
                        val c = toScreen(shape.center.lat, shape.center.lng, size.width, size.height)
                        val rPx = (shape.radiusMeters * metersToPx).toFloat().coerceAtLeast(8f)
                        drawCircle(
                            color = shape.color.copy(alpha = shape.fillOpacity),
                            radius = rPx,
                            center = c,
                        )
                        drawCircle(
                            color = shape.color,
                            radius = rPx,
                            center = c,
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = dashEffect),
                        )
                    }
                    is MapShape.Polygon -> {
                        if (shape.points.size >= 3) {
                            val path = Path()
                            shape.points.forEachIndexed { idx, pt ->
                                val p = toScreen(pt.lat, pt.lng, size.width, size.height)
                                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                            }
                            path.close()
                            drawPath(path, color = shape.color.copy(alpha = shape.fillOpacity))
                            drawPath(
                                path,
                                color = shape.color,
                                style = Stroke(width = 1.8.dp.toPx(), pathEffect = dashEffect),
                            )
                        }
                    }
                    is MapShape.Polyline -> {
                        if (shape.points.size >= 2) {
                            val path = Path()
                            shape.points.forEachIndexed { idx, pt ->
                                val p = toScreen(pt.lat, pt.lng, size.width, size.height)
                                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                            }
                            drawPath(
                                path = path,
                                color = shape.color,
                                style = Stroke(
                                    width = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = dashEffect,
                                ),
                            )
                        }
                    }
                }
            }

            // 5. Markers
            markers.forEach { mk ->
                val c = toScreen(mk.lat, mk.lng, size.width, size.height)
                val r = mk.sizeDp.dp.toPx()
                drawCircle(color = Color.White, radius = r + 2.dp.toPx(), center = c)
                drawCircle(color = mk.color, radius = r, center = c)
            }
        }

        if (overlayBadge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
            ) {
                overlayBadge()
            }
        }

        // Map zoom & recenter controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ResQColors.Card.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ResQColors.Border),
                shadowElevation = 2.dp,
            ) {
                Column {
                    IconButton(
                        onClick = { zoom = (zoom + 0.6f).coerceAtMost(16.5f) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = ResQColors.Foreground, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = { zoom = (zoom - 0.6f).coerceAtLeast(10.5f) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = ResQColors.Foreground, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            panLat = center.lat
                            panLng = center.lng
                            zoom = initialZoom
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = "Recenter map", tint = ResQColors.Primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Bottom-left hint badge
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp),
            shape = CircleShape,
            color = ResQColors.Card.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, ResQColors.Border),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (onPick != null) "Tap map to pin location · drag to pan" else "Guwahati floodplain · drag to pan",
                    style = MaterialTheme.typography.labelSmall,
                    color = ResQColors.MutedForeground,
                )
            }
        }
    }
}

private fun isPointInPolygon(pt: LatLngPoint, polygon: List<LatLngPoint>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val pi = polygon[i]
        val pj = polygon[j]
        val intersect = ((pi.lng > pt.lng) != (pj.lng > pt.lng)) &&
            (pt.lat < (pj.lat - pi.lat) * (pt.lng - pi.lng) / ((pj.lng - pi.lng).let { if (it == 0.0) 1e-9 else it }) + pi.lat)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}
