package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OperationStatus
import com.example.domain.CardCodeValidation
import com.example.domain.Carrier
import com.example.domain.UssdFormatter
import com.example.ui.components.AppDarkBackground
import com.example.ui.components.AppTopBar
import com.example.ui.components.CarrierDisplayName
import com.example.ui.components.CarrierLogoBadge
import com.example.ui.theme.AlmadarGreenEnd
import com.example.ui.theme.AlmadarGreenStart
import com.example.ui.theme.LibyanaPinkEnd
import com.example.ui.theme.LibyanaPinkStart
import com.example.ui.theme.NavyBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.PrimaryCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class DialFeedbackState {
    NONE,
    LAUNCHED,
    FAILED
}

@Composable
fun RechargeScreen(
    carrier: Carrier,
    initialCardCode: String = "",
    onBackClick: () -> Unit,
    onOpenScannerClick: () -> Unit,
    onOperationRecorded: (Carrier, OperationStatus) -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var cardInput by rememberSaveable(initialCardCode) { mutableStateOf(initialCardCode) }
    var showValidationError by rememberSaveable { mutableStateOf(false) }
    var dialFeedback by rememberSaveable { mutableStateOf(DialFeedbackState.NONE) }

    val validation = UssdFormatter.validateCardCode(cardInput)
    val errorText = when {
        !showValidationError && validation !is CardCodeValidation.NonDigits -> null
        validation is CardCodeValidation.Empty -> stringResource(R.string.recharge_error_empty)
        validation is CardCodeValidation.NonDigits -> stringResource(R.string.recharge_error_non_digits)
        else -> null
    }

    val previewUssd = if (validation is CardCodeValidation.Valid) {
        UssdFormatter.formatRechargeUssd(carrier, validation.cardCode)
    } else {
        "*${carrier.ussdPrefix}*...#"
    }

    val carrierGradient = when (carrier) {
        Carrier.LIBYANA -> listOf(LibyanaPinkStart, LibyanaPinkEnd)
        Carrier.ALMADAR -> listOf(AlmadarGreenStart, AlmadarGreenEnd)
    }

    val accentColor = when (carrier) {
        Carrier.LIBYANA -> LibyanaPinkEnd
        Carrier.ALMADAR -> AlmadarGreenEnd
    }

    fun submitRecharge() {
        keyboardController?.hide()
        when (val result = UssdFormatter.validateCardCode(cardInput)) {
            is CardCodeValidation.Empty,
            is CardCodeValidation.NonDigits -> {
                showValidationError = true
                dialFeedback = DialFeedbackState.NONE
            }
            is CardCodeValidation.Valid -> {
                showValidationError = false
                val ussdCode = UssdFormatter.formatRechargeUssd(carrier, result.cardCode)
                val dialIntent = Intent(Intent.ACTION_DIAL, UssdFormatter.buildDialUri(ussdCode))
                val launched = try {
                    context.startActivity(dialIntent)
                    true
                } catch (_: ActivityNotFoundException) {
                    false
                } catch (_: Exception) {
                    false
                }
                if (launched) {
                    onOperationRecorded(carrier, OperationStatus.DIAL_LAUNCHED)
                    dialFeedback = DialFeedbackState.LAUNCHED
                } else {
                    onOperationRecorded(carrier, OperationStatus.DIAL_FAILED)
                    dialFeedback = DialFeedbackState.FAILED
                }
            }
        }
    }

    AppDarkBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            AppTopBar(
                title = stringResource(R.string.recharge_screen_title),
                onBackClick = onBackClick,
                backTestTag = "recharge_back_button"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Carrier identity header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.horizontalGradient(carrierGradient))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CarrierLogoBadge(carrier = carrier, size = 62.dp, cornerRadius = 16.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = CarrierDisplayName(carrier),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "*${carrier.ussdPrefix}*CARD_CODE#",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }
                }

                // Card code input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(NavySurface)
                        .border(1.dp, NavyBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = stringResource(R.string.recharge_card_label),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = cardInput,
                            onValueChange = { updated ->
                                cardInput = updated
                                showValidationError = false
                                dialFeedback = DialFeedbackState.NONE
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.recharge_card_placeholder),
                                    color = TextMuted,
                                    textAlign = TextAlign.Start
                                )
                            },
                            singleLine = true,
                            isError = errorText != null,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitRecharge() }
                            ),
                            trailingIcon = {
                                if (cardInput.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            cardInput = ""
                                            showValidationError = false
                                            dialFeedback = DialFeedbackState.NONE
                                        },
                                        modifier = Modifier.testTag("clear_card_input_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = null,
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = NavyBorder,
                                errorBorderColor = StatusError,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = PrimaryCyan,
                                focusedContainerColor = NavySurfaceElevated,
                                unfocusedContainerColor = NavySurfaceElevated
                            ),
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_code_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (errorText != null) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusError,
                            modifier = Modifier.testTag("card_input_error_text")
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.recharge_card_hint_digits_only),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }

                // Live USSD preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(NavySurface)
                        .border(1.dp, NavyBorder.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .padding(16.dp)
                        .testTag("ussd_preview_card"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.recharge_ussd_preview_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NavySurfaceElevated)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = previewUssd,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (validation is CardCodeValidation.Valid) {
                                    PrimaryCyan
                                } else {
                                    TextMuted
                                },
                                modifier = Modifier.testTag("ussd_preview_text")
                            )
                        }
                    }
                }

                // Primary prepare button
                Button(
                    onClick = { submitRecharge() },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("prepare_recharge_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.recharge_prepare_button),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                // Dial status feedback banner
                AnimatedVisibility(visible = dialFeedback != DialFeedbackState.NONE) {
                    val isLaunched = dialFeedback == DialFeedbackState.LAUNCHED
                    val bannerColor = if (isLaunched) StatusSuccess else StatusError
                    val bannerText = if (isLaunched) {
                        stringResource(R.string.recharge_dial_launched_notice)
                    } else {
                        stringResource(R.string.recharge_dial_failed_notice)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(bannerColor.copy(alpha = 0.14f))
                            .border(1.dp, bannerColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                            .testTag("dial_status_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isLaunched) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = bannerColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }

                // Shortcut to barcode scanner
                OutlinedButton(
                    onClick = onOpenScannerClick,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("recharge_scan_shortcut_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = PrimaryCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.recharge_scan_instead_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = PrimaryCyan
                    )
                }
            }
        }
    }
}
