package com.frankensosege.frankentools.ui.setting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.frankensosege.frankentools.data.model.OpenSourceLicense
import com.frankensosege.frankentools.data.model.OpenSourceLicenses
import com.frankensosege.frankentools.data.strings.AppStrings
import com.frankensosege.frankentools.ui.components.SubScreenTopBar
import com.frankensosege.frankentools.ui.home.MainHomeViewModel
import com.frankensosege.frankentools.ui.theme.FrankenToolsTheme

private const val NONE_EXPANDED = -1

@Composable
fun OpenSourceLicenseScreen(
    strings: AppStrings,
    licenses: List<OpenSourceLicense>,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedIndex by rememberSaveable { mutableIntStateOf(NONE_EXPANDED) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SubScreenTopBar(
                title = strings.licenseScreenTitle,
                backDescription = strings.licenseBackDescription,
                showBackButton = true,
                onBackClick = onBackClick,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(items = licenses, key = { _, item -> item.name }) { index, license ->
                    LicenseCard(
                        license = license,
                        typeLabel = strings.licenseTypeLabel,
                        expanded = expandedIndex == index,
                        onClick = {
                            expandedIndex = if (expandedIndex == index) NONE_EXPANDED else index
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseCard(
    license: OpenSourceLicense,
    typeLabel: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(16.dp),
        ) {
            Text(text = license.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${license.version} · $typeLabel: ${license.licenseType}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (expanded) {
                Text(
                    text = license.notice,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@Preview(name = "Portrait Dark", widthDp = 360, heightDp = 780)
@Composable
private fun OpenSourceLicenseScreenPortraitPreview() {
    FrankenToolsTheme(darkTheme = true) {
        OpenSourceLicenseScreen(
            strings = MainHomeViewModel.defaultStrings,
            licenses = OpenSourceLicenses.items,
            onBackClick = {},
        )
    }
}

@Preview(name = "Landscape Light", widthDp = 780, heightDp = 360)
@Composable
private fun OpenSourceLicenseScreenLandscapePreview() {
    FrankenToolsTheme(darkTheme = false) {
        OpenSourceLicenseScreen(
            strings = MainHomeViewModel.defaultStrings,
            licenses = OpenSourceLicenses.items,
            onBackClick = {},
        )
    }
}