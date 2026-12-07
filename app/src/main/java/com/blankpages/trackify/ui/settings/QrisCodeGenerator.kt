package com.blankpages.trackify.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyColors

@Composable
fun QrisPaymentCard(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.qris_code),
            contentDescription = "QRIS",
            modifier = Modifier
                .widthIn(max = 240.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(TrackifyColors.Inverse)
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(22.dp))
                .padding(12.dp),
            contentScale = ContentScale.Fit,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Scan dari e-wallet atau m-banking",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Naikkan kecerahan layar kalau susah discan.",
                fontSize = 12.sp,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
            )
        }
    }
}
