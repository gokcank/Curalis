package com.gokcank.curalis.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.MedicationForm

/**
 * İlacın kendi rengi ve şekli (Bugün satırları, İlaçlar listesi, İlaç sayfası). Rengi okunamayan
 * eski kayıtlar ve ilacı bulunamayan dozlar temanın rengini alır. Ad her yerde yazıyla durduğu için
 * simge ekran okuyucuya okunmaz.
 */
@Composable
fun MedicationBadge(medication: Medication?, size: Int, modifier: Modifier = Modifier) {
    val medColor = medication?.colorHex?.let { hex -> runCatching { Color(hex.toColorInt()) }.getOrNull() }
    Surface(
        shape = CircleShape,
        color = medColor ?: MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = medication?.shapeIcon() ?: MedicationForm.PILL.shapeIcon(),
                contentDescription = null,
                tint = if (medColor != null) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size((size / 2).dp)
            )
        }
    }
}
