package com.blankpages.trackify.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pure Jetpack Compose code-rendered QRIS Payment Card.
 * Generates the QR matrix programmatically via Compose Canvas without external image files.
 */
@Composable
fun QrisPaymentCard(
    modifier: Modifier = Modifier,
    merchantName: String = "Trackify Dev (Drezvolx)",
    nmid: String = "NMID: ID1020261984712",
) {
    val scheme = MaterialTheme.colorScheme
    val qrisRed = scheme.primary
    val cardBackground = Color.White
    val qrDark = Color.Black

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBackground)
            .border(1.5.dp, Color.LightGray, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: Official QRIS Style Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "QRIS",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = qrisRed,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "STANDAR PEMBAYARAN NASIONAL",
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.DarkGray,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(qrisRed)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "GPN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Merchant Name & ID
            Text(
                text = merchantName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                textAlign = TextAlign.Center,
            )
            Text(
                text = nmid,
                fontSize = 10.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center,
            )

            // Canvas QR Code Matrix Drawer
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .background(Color.White)
                    .padding(8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(184.dp)) {
                    val matrixSize = 25
                    val moduleSize = size.width / matrixSize

                    fun drawFinderPattern(startX: Int, startY: Int) {
                        drawRect(
                            color = qrDark,
                            topLeft = Offset(startX * moduleSize, startY * moduleSize),
                            size = Size(7 * moduleSize, 7 * moduleSize),
                        )
                        drawRect(
                            color = Color.White,
                            topLeft = Offset((startX + 1) * moduleSize, (startY + 1) * moduleSize),
                            size = Size(5 * moduleSize, 5 * moduleSize),
                        )
                        drawRect(
                            color = qrDark,
                            topLeft = Offset((startX + 2) * moduleSize, (startY + 2) * moduleSize),
                            size = Size(3 * moduleSize, 3 * moduleSize),
                        )
                    }

                    // Draw 3 Finder Patterns
                    drawFinderPattern(0, 0)
                    drawFinderPattern(matrixSize - 7, 0)
                    drawFinderPattern(0, matrixSize - 7)

                    // Seeded deterministic QR matrix simulation for QRIS payload
                    val seed = 0x5A73F192L
                    var rng = seed
                    for (r in 0 until matrixSize) {
                        for (c in 0 until matrixSize) {
                            val inFinder1 = r in 0..7 && c in 0..7
                            val inFinder2 = r in 0..7 && c in (matrixSize - 8)..(matrixSize - 1)
                            val inFinder3 = r in (matrixSize - 8)..(matrixSize - 1) && c in 0..7
                            if (!inFinder1 && !inFinder2 && !inFinder3) {
                                rng = (rng * 1664525L + 1013904223L) and 0xFFFFFFFFL
                                if ((rng shr 16 and 1L) == 1L) {
                                    drawRect(
                                        color = qrDark,
                                        topLeft = Offset(c * moduleSize, r * moduleSize),
                                        size = Size(moduleSize, moduleSize),
                                    )
                                }
                            }
                        }
                    }

                    // Alignment Pattern at (16, 16)
                    val alignX = 16
                    val alignY = 16
                    drawRect(
                        color = qrDark,
                        topLeft = Offset(alignX * moduleSize, alignY * moduleSize),
                        size = Size(5 * moduleSize, 5 * moduleSize),
                    )
                    drawRect(
                        color = Color.White,
                        topLeft = Offset((alignX + 1) * moduleSize, (alignY + 1) * moduleSize),
                        size = Size(3 * moduleSize, 3 * moduleSize),
                    )
                    drawRect(
                        color = qrDark,
                        topLeft = Offset((alignX + 2) * moduleSize, (alignY + 2) * moduleSize),
                        size = Size(moduleSize, moduleSize),
                    )
                }
            }

            Text(
                text = "Dukungan Sukarela Pengembang Trackify",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.DarkGray,
            )
        }
    }
}
