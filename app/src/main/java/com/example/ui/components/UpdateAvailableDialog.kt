package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.update.AppUpdateInfo

@Composable
fun UpdateAvailableDialog(
    update: AppUpdateInfo,
    language: String,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val (title, body, downloadLabel, laterLabel) = when (language) {
        "en" -> Quad(
            "Update available",
            "Version ${update.versionTag} of ClearSpend is ready. Download it to get the latest improvements and fixes.",
            "Download",
            "Later"
        )
        "es" -> Quad(
            "Actualización disponible",
            "La versión ${update.versionTag} de ClearSpend está lista. Descárgala para disfrutar de las últimas mejoras.",
            "Descargar",
            "Más tarde"
        )
        else -> Quad(
            "Mise à jour disponible",
            "La version ${update.versionTag} de ClearSpend est prête. Téléchargez-la pour profiter des dernières améliorations.",
            "Télécharger",
            "Plus tard"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onDownload,
                modifier = Modifier.testTag("update_dialog_download")
            ) {
                Text(downloadLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_dialog_later")
            ) {
                Text(laterLabel)
            }
        }
    )
}

private data class Quad(
    val title: String,
    val body: String,
    val download: String,
    val later: String
)
