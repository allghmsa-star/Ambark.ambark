package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.Carrier
import com.example.ui.components.AppDarkBackground
import com.example.ui.components.AppTopBar
import com.example.ui.components.CarrierLogoBadge
import com.example.ui.theme.AlmadarGreenEnd
import com.example.ui.theme.AlmadarGreenStart
import com.example.ui.theme.LibyanaPinkEnd
import com.example.ui.theme.LibyanaPinkStart
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CarrierSelectionScreen(
    onBackClick: () -> Unit,
    onCarrierSelected: (Carrier) -> Unit
) {
    AppDarkBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            AppTopBar(
                title = stringResource(R.string.carrier_screen_title),
                onBackClick = onBackClick,
                backTestTag = "carrier_back_button"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.carrier_screen_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )

                CarrierBrandCard(
                    carrier = Carrier.LIBYANA,
                    title = stringResource(R.string.carrier_libyana_name),
                    subtitle = stringResource(R.string.carrier_libyana_desc),
                    ussdPattern = "*120*...#",
                    gradientColors = listOf(LibyanaPinkStart, LibyanaPinkEnd),
                    testTag = "libyana_carrier_card",
                    onClick = { onCarrierSelected(Carrier.LIBYANA) }
                )

                CarrierBrandCard(
                    carrier = Carrier.ALMADAR,
                    title = stringResource(R.string.carrier_almadar_name),
                    subtitle = stringResource(R.string.carrier_almadar_desc),
                    ussdPattern = "*112*...#",
                    gradientColors = listOf(AlmadarGreenStart, AlmadarGreenEnd),
                    testTag = "almadar_carrier_card",
                    onClick = { onCarrierSelected(Carrier.ALMADAR) }
                )
            }
        }
    }
}

@Composable
private fun CarrierBrandCard(
    carrier: Carrier,
    title: String,
    subtitle: String,
    ussdPattern: String,
    gradientColors: List<Color>,
    testTag: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.horizontalGradient(colors = gradientColors))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CarrierLogoBadge(
                carrier = carrier,
                size = 68.dp,
                cornerRadius = 18.dp
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.22f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.carrier_ussd_prefix_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = ussdPattern,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}
