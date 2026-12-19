package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.BankCatalog
import com.example.ui.theme.QrCanvasPureWhite

/**
 * Displays the official horizontal bank / e-wallet logo from VietQR.io on a crisp pure-white
 * neutral container, falling back gracefully to a Graphite monogram when offline.
 */
@Composable
fun BankLogoBadge(
    bankBin: String,
    bankShortName: String,
    logoUrl: String,
    modifier: Modifier = Modifier,
    width: Dp = 56.dp,
    height: Dp = 36.dp,
    cornerRadius: Dp = 10.dp
) {
    val resolvedUrl = BankCatalog.resolveLogoUrl(bankBin, logoUrl)
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .width(width)
            .height(height),
        shape = RoundedCornerShape(cornerRadius),
        color = QrCanvasPureWhite,
        border = BorderStroke(1.dp, Color(0xFFE4E7EC))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (resolvedUrl.isNotBlank()) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(resolvedUrl)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Logo $bankShortName",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        BankFallbackMonogram(bankShortName)
                    },
                    error = {
                        BankFallbackMonogram(bankShortName)
                    }
                )
            } else {
                BankFallbackMonogram(bankShortName)
            }
        }
    }
}

@Composable
private fun BankFallbackMonogram(bankShortName: String) {
    Text(
        text = bankShortName.take(4).uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF181D27),
        maxLines = 1,
        overflow = TextOverflow.Clip
    )
}
