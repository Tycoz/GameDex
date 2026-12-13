package com.example.ui.components.importing

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.BrandPrimary

@Composable
internal fun ImportPasteCsvCard(
    isPastingText: Boolean,
    onTogglePastingText: () -> Unit,
    pastedCsvText: String,
    onPastedCsvTextChanged: (String) -> Unit,
    isParsingPastedText: Boolean,
    onParsePastedCsv: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Card C: Paste CSV text
    OutlinedCard(
        onClick = onTogglePastingText,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("import_toggle_paste_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberGold.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Coller du texte CSV brut",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Copiez un tableau depuis Excel, Sheets ou Notes et collez-le ici.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    AnimatedVisibility(visible = isPastingText) {
        Column(modifier = Modifier.padding(top = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onPastedCsvTextChanged(
                            """
                            Titre,Plateforme,Genre,Année,Éditeur,Prix d'achat,Valeur estimée,Statut Collection
                            Super Mario 64,Nintendo 64,Plateforme,1996,Nintendo,35.00,85.00,Collection
                            The Legend of Zelda: Ocarina of Time,Nintendo 64,Action-Aventure,1998,Nintendo,45.00,95.00,Collection
                            Pokémon Version Rouge,Game Boy,RPG,1996,Nintendo,25.00,70.00,Collection
                            Castlevania: Symphony of the Night,PlayStation,Action-RPG,1997,Konami,50.00,160.00,Wishlist
                            """.trimIndent()
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_insert_sample_button")
                ) {
                    Text("Insérer exemple", fontSize = 11.sp)
                }

                OutlinedButton(
                    onClick = {
                        val template = "Titre,Plateforme,Genre,Année,Éditeur,Format,Région,Complétude,Statut,Note (/5),Prix d'achat (€),Valeur estimée (€),Statut Collection,Notes & Remarques"
                        clipboardManager.setText(AnnotatedString(template))
                        Toast.makeText(context, "Modèle d'en-têtes copié !", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_copy_template_button")
                ) {
                    Text("Copier modèle", fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = pastedCsvText,
                onValueChange = onPastedCsvTextChanged,
                placeholder = {
                    Text(
                        "Titre,Plateforme,Année,Prix d'achat\nSuper Mario World,Super Nintendo,1990,45.00\nZelda Ocarina,Nintendo 64,1998,50.00",
                        fontSize = 12.sp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag("import_paste_textfield"),
                shape = RoundedCornerShape(12.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onParsePastedCsv,
                enabled = pastedCsvText.isNotBlank() && !isParsingPastedText,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_parse_pasted_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BrandPrimary)
            ) {
                Text(if (isParsingPastedText) "Analyse..." else "Analyser le texte CSV")
            }
        }
    }
}
