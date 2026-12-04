package com.zapks.saltuk.feature.mosques

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zapks.saltuk.LocationHelper
import com.zapks.saltuk.R
import com.zapks.saltuk.data.SettingsRepository
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import javax.inject.Inject

data class MosqueUi(
    val loading: Boolean = false, val radiusKm: Int = 3, val mosques: List<Mosque> = emptyList(),
    val error: Boolean = false, val fromCache: Boolean = false, val stale: Boolean = false,
    val center: Pair<Double, Double>? = null, val usingCity: Boolean = false, val searched: Boolean = false
)

@HiltViewModel
class MosqueViewModel @Inject constructor(
    private val repo: MosqueRepository, private val settings: SettingsRepository, private val loc: LocationHelper
) : ViewModel() {
    private val _s = MutableStateFlow(MosqueUi())
    val state: StateFlow<MosqueUi> = _s

    /** hasLocation: صلاحية الموقع ممنوحة. وإلا نستخدم إحداثيات المدينة المحفوظة (بلا إذن إضافي). */
    fun search(hasLocation: Boolean, radiusKm: Int, unnamed: String) {
        _s.value = _s.value.copy(loading = true, error = false, radiusKm = radiusKm)
        viewModelScope.launch {
            var usingCity = true
            var pos: Pair<Double, Double>? = null
            if (hasLocation) loc.current()?.let { pos = it.latitude to it.longitude; usingCity = false }
            if (pos == null) settings.currentCity()?.let { pos = it.latitude to it.longitude }
            val p = pos
            if (p == null) { _s.value = _s.value.copy(loading = false, error = true, searched = true); return@launch }
            repo.search(p.first, p.second, radiusKm, unnamed).fold(
                { _s.value = MosqueUi(false, radiusKm, it.mosques, false, it.fromCache, it.offlineStale, p, usingCity, true) },
                { _s.value = MosqueUi(false, radiusKm, emptyList(), true, false, false, p, usingCity, true) }
            )
        }
    }
}

private fun fmtDistance(m: Int) = if (m < 1000) "$m m" else "%.1f km".format(java.util.Locale.US, m / 1000.0)

/** شاشة المساجد القريبة: قائمة وخريطة OpenStreetMap لنفس البيانات. الاتجاهات تُفتح في تطبيق الخرائط المثبّت. */
@Composable
fun MosquesScreen(onBack: () -> Unit, vm: MosqueViewModel = hiltViewModel()) {
    val st by vm.state.collectAsState()
    val ctx = LocalContext.current
    val unnamed = stringResource(R.string.mosque_unnamed)
    var map by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Mosque?>(null) }
    var radius by remember { mutableIntStateOf(3) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r -> vm.search(r.values.any { it }, radius, unnamed) }
    fun go(rad: Int) {
        radius = rad
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted || st.searched) vm.search(granted, rad, unnamed)
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(Unit) { go(3) }

    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.mosques_title), onBack) }, containerColor = Surface) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 3, 10).forEach { r -> FilterChip(radius == r, { go(r) }, label = { Text("$r km") }) }
                Spacer(Modifier.weight(1f))
                FilterChip(!map, { map = false }, label = { Text(stringResource(R.string.mosques_list)) })
                FilterChip(map, { map = true }, label = { Text(stringResource(R.string.mosques_map)) })
            }
            if (st.usingCity) Text(stringResource(R.string.mosques_using_city), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            if (st.stale) Text(stringResource(R.string.mosques_offline_cache), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodySmall, color = ErrorColor)
            Text(stringResource(R.string.mosques_privacy), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = Outline)
            when {
                st.loading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                st.error -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text(stringResource(R.string.mosques_error), color = ErrorColor) }
                st.searched && st.mosques.isEmpty() -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Text(stringResource(R.string.mosques_none)) }
                map -> MosqueMap(st, onSelect = { selected = it })
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    items(st.mosques, key = { it.id }) { m -> MosqueCard(m) { selected = m } }
                }
            }
        }
    }
    selected?.let { m ->
        AlertDialog(onDismissRequest = { selected = null }, containerColor = Color.White,
            title = { Text(m.name) },
            text = { Column { if (m.address.isNotBlank()) Text(m.address); Text(stringResource(R.string.mosque_distance, fmtDistance(m.distanceM))) } },
            confirmButton = {
                TextButton(onClick = {
                    val uri = Uri.parse("geo:${m.lat},${m.lon}?q=${m.lat},${m.lon}(${Uri.encode(m.name)})")
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                    selected = null
                }) { Text(stringResource(R.string.mosque_directions)) }
            },
            dismissButton = { TextButton(onClick = { selected = null }) { Text(stringResource(R.string.common_back)) } })
    }
}

@Composable
private fun MosqueCard(m: Mosque, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clickable(onClick = onClick), shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, OutlineVariant)) {
        Row(Modifier.padding(16.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(m.name, style = MaterialTheme.typography.titleMedium, color = OnSurface)
                if (m.address.isNotBlank()) Text(m.address, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            }
            Text(fmtDistance(m.distanceM), style = MaterialTheme.typography.labelLarge, color = Primary)
        }
    }
}

@Composable
private fun MosqueMap(st: MosqueUi, onSelect: (Mosque) -> Unit) {
    val ctx = LocalContext.current
    val center = st.center ?: return
    AndroidView(modifier = Modifier.fillMaxSize(), factory = { c ->
        Configuration.getInstance().apply {
            userAgentValue = c.packageName
            osmdroidBasePath = c.cacheDir; osmdroidTileCache = java.io.File(c.cacheDir, "osm")
        }
        MapView(c).apply { setTileSource(TileSourceFactory.MAPNIK); setMultiTouchControls(true) }
    }, update = { mv ->
        mv.overlays.clear()
        mv.controller.setZoom(if (st.radiusKm >= 10) 12.0 else if (st.radiusKm >= 3) 14.0 else 15.0)
        mv.controller.setCenter(GeoPoint(center.first, center.second))
        st.mosques.forEach { m ->
            mv.overlays.add(Marker(mv).apply {
                position = GeoPoint(m.lat, m.lon); title = m.name
                setOnMarkerClickListener { _, _ -> onSelect(m); true }
            })
        }
        mv.invalidate()
    }, onRelease = { it.onDetach() })
}
