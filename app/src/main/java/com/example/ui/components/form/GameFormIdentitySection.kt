package com.example.ui.components.form

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.ConsoleCatalog
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.EmeraldMint

@Composable
internal fun GameFormIdentitySection(
    formState: GameFormState,
    isScrapingInline: Boolean,
    onScrapeInline: () -> Unit,
    onTakeCoverPhoto: () -> Unit,
    onAdjustCoverPhoto: () -> Unit,
    onOpenConsolePicker: () -> Unit
) {
    val context = LocalContext.current

    // Title
    OutlinedTextField(
        value = formState.title,
        onValueChange = formState::onTitleChanged,
        label = { Text("Titre du jeu *") },
        placeholder = { Text("Ex: Super Mario 64") },
        isError = formState.titleError,
        supportingText = if (formState.titleError) { { Text("Le titre est obligatoire") } } else null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("form_title_input"),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )

    // Scrape Action Button & Cover Preview
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onScrapeInline,
            shape = RoundedCornerShape(8.dp),
            color = BrandPrimary.copy(alpha = 0.12f),
            modifier = Modifier.testTag("form_scrape_inline_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isScrapingInline) {
                    CircularProgressIndicator(
                        color = BrandPrimary,
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scraping en cours...", fontSize = 11.sp, color = BrandPrimary, fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.TravelExplore,
                        contentDescription = null,
                        tint = BrandPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Scrapper les infos & jaquette",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandPrimary
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = onTakeCoverPhoto,
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.testTag("form_direct_cover_photo_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Prendre en photo la jaquette",
                        tint = BrandPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Photo",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (formState.coverUrl.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                val coverRequest = remember(context, formState.coverUrl) {
                    ImageRequest.Builder(context)
                        .data(formState.coverUrl)
                        .crossfade(true)
                        .build()
                }
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = 38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(BrandPrimary.copy(alpha = 0.15f))
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = "Jaquette",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    onClick = onAdjustCoverPhoto,
                    shape = RoundedCornerShape(6.dp),
                    color = EmeraldMint.copy(alpha = 0.15f),
                    modifier = Modifier.testTag("form_edit_cover_photo_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Crop,
                            contentDescription = "Recadrer / Réorienter",
                            tint = EmeraldMint,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Ajuster",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldMint
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Platform selection
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Plateforme / Console *",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Wikipédia : ${ConsoleCatalog.allConsoles.size} consoles",
            fontSize = 11.sp,
            color = BrandPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
    Spacer(modifier = Modifier.height(4.dp))

    OutlinedTextField(
        value = formState.platform,
        onValueChange = { formState.platform = it },
        label = { Text("Console / Support") },
        placeholder = { Text("Ex: Super Nintendo, Atari 2600, PS5...") },
        trailingIcon = {
            IconButton(
                onClick = onOpenConsolePicker,
                modifier = Modifier.testTag("open_console_picker_icon")
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = "Parcourir toutes les consoles Wikipédia",
                    tint = BrandPrimary
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("form_platform_input"),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )

    Spacer(modifier = Modifier.height(6.dp))

    OutlinedButton(
        onClick = onOpenConsolePicker,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandPrimary),
        border = BorderStroke(1.2.dp, BrandPrimary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("form_browse_consoles_btn")
    ) {
        Icon(
            imageVector = Icons.Default.SportsEsports,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Parcourir la liste Wikipédia (1re à 9e génération)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    Spacer(modifier = Modifier.height(6.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ConsoleCatalog.popularPlatforms.forEach { plat ->
            val isSelected = formState.platform.equals(plat, ignoreCase = true)
            FilterChip(
                selected = isSelected,
                onClick = { formState.applyPopularPlatform(plat) },
                label = { Text(plat, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = BrandPrimary,
                    selectedLabelColor = Color.White
                )
            )
        }
    }
}
