package com.zapks.saltuk.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.zapks.saltuk.R
import com.zapks.saltuk.data.CityEntity
import com.zapks.saltuk.ui.*
import com.zapks.saltuk.ui.theme.*

/** الشاشة 3: اختيار المدينة، حقل بحث داكن وصفوف مدن بنمط التصميم الجديد. */
@Composable
fun CityScreen(onBack: () -> Unit, onSelected: () -> Unit, vm: CityViewModel = hiltViewModel(), locVm: LocationViewModel = hiltViewModel()) {
    val query by vm.query.collectAsState()
    val results by vm.results.collectAsState()
    val suggested by vm.suggested.collectAsState()
    val current by vm.current.collectAsState()
    val loc by locVm.state.collectAsState()
    val ar = isArabic()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) locVm.detect { ok -> if (ok) onSelected() }
    }
    val searching = query.trim().length >= 2
    val list = if (searching) results else suggested
    Scaffold(topBar = { SaltukTopBar(stringResource(R.string.city_title), onBack) }, containerColor = MintBg) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 16.dp)) {
            // حقل البحث الداكن
            Surface(shape = CircleShape, color = DarkCard, modifier = Modifier.fillMaxWidth()) {
                TextField(
                    value = query, onValueChange = { vm.query.value = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.city_search_hint), color = OnDarkMuted) },
                    trailingIcon = { Icon(Icons.Filled.Search, null, tint = GoldLight) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                        cursorColor = Gold, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                if (loc == LocState.LOADING) stringResource(R.string.loc_detecting) else stringResource(R.string.city_use_current),
                Icons.Filled.MyLocation, enabled = loc != LocState.LOADING,
                onClick = { launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }
            )
            if (loc == LocState.FAILED) Text(stringResource(R.string.loc_failed), color = ErrorRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
            SectionLabel(if (searching) stringResource(R.string.city_results) else stringResource(R.string.city_suggested))
            if (searching && list.isEmpty()) {
                Text(stringResource(R.string.city_none), color = MutedText, modifier = Modifier.padding(16.dp))
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(list, key = { it.id }) { c ->
                    val isCurrent = current?.let { it.name == c.name && it.countryCode == c.countryCode } == true
                    CityRow(c, ar, isCurrent) { vm.select(c, onSelected) }
                }
            }
        }
    }
}

@Composable
private fun CityRow(c: CityEntity, ar: Boolean, isCurrent: Boolean, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = DarkCard, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Filled.LocationOn, bg = MaterialTheme.colorScheme.surfaceContainer, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(cityDisplayName(c.nameAr, c.name, ar, c.countryCode), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                // في العربية: الدولة وحدها، والاسم الإنجليزي سطر ثانوي معزول الاتجاه
                val sub = if (ar) countryName(c.countryCode, ar) else cityAltName(c.nameAr, c.name, ar).ifBlank { countryName(c.countryCode, ar) }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = OnDarkMuted)
            }
            // الصف كله يختار المدينة، وعلامة الاختيار تدل على المدينة الحالية
            if (isCurrent) Icon(Icons.Filled.CheckCircle, stringResource(R.string.city_current), tint = GoldLight, modifier = Modifier.size(20.dp))
        }
    }
}
