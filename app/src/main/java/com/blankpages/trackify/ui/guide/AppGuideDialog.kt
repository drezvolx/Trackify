package com.blankpages.trackify.ui.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blankpages.trackify.R
import com.blankpages.trackify.ui.theme.TrackifyButton
import com.blankpages.trackify.ui.theme.TrackifyDialog
import com.blankpages.trackify.ui.theme.TrackifyTextButton

@Composable
fun AppGuideDialog(onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var currentStep by remember { mutableIntStateOf(0) }
    val totalSteps = 5

    val slideTitles = listOf(
        R.string.guide_slide1_title,
        R.string.guide_slide2_title,
        R.string.guide_slide3_title,
        R.string.guide_slide4_title,
        R.string.guide_slide5_title,
    )

    val slideDescs = listOf(
        R.string.guide_slide1_desc,
        R.string.guide_slide2_desc,
        R.string.guide_slide3_desc,
        R.string.guide_slide4_desc,
        R.string.guide_slide5_desc,
    )

    TrackifyDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.settings_app_guide),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Step Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (i in 0 until totalSteps) {
                        val isCurrent = i == currentStep
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (isCurrent) 10.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (isCurrent) scheme.primary else scheme.outlineVariant),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            stringResource(slideTitles[currentStep]),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                        )
                        Text(
                            stringResource(slideDescs[currentStep]),
                            fontSize = 13.sp,
                            color = scheme.onSurfaceVariant,
                            lineHeight = 18.sp,
                        )
                    }
                }

                // Play Protect / Sideload Tip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.secondaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.guide_play_protect_tip),
                        fontSize = 11.sp,
                        color = scheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                        lineHeight = 15.sp,
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentStep > 0) {
                    TrackifyTextButton(onClick = { currentStep-- }) {
                        Text(stringResource(R.string.action_back))
                    }
                }
                if (currentStep < totalSteps - 1) {
                    TrackifyButton(onClick = { currentStep++ }) {
                        Text(stringResource(R.string.action_done).replace("Selesai", "Lanjut").ifEmpty { "Next" })
                    }
                } else {
                    TrackifyButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        },
        dismissButton = {
            TrackifyTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}
