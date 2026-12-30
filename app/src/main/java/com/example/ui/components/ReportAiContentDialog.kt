package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.ai.AiReportFormatter
import com.example.data.model.AppUiStyle
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalGlassStyleConfig
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalUiStyleMetrics
import com.example.ui.theme.SonderStyledSubCard
import com.example.ui.theme.rememberGlassRimBrush
import com.example.ui.theme.rememberStyledModalContainerColor

@Composable
fun ReportAiContentDialog(
    target: AiReportFormatter.AiReportTarget,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var includeContextData by remember(target) { mutableStateOf(true) }
    var comments by remember(target) { mutableStateOf("") }

    val formattedReport = remember(target, includeContextData, comments) {
        AiReportFormatter.formatReport(
            target = target,
            includeContextData = includeContextData,
            userComments = comments,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            buildHash = BuildConfig.BUILD_HASH,
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        )
    }

    val activeStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current.clamped()
    val metrics = LocalUiStyleMetrics.current
    val isDark = LocalIsDarkTheme.current
    val modalColor = rememberStyledModalContainerColor()
    val dialogBorder = when {
        activeStyle.isGlassStyle -> BorderStroke(
            width = if (activeStyle == AppUiStyle.LIQUID_GLASS) 1.25.dp else 1.dp,
            brush = rememberGlassRimBrush(activeStyle, glassConfig, isDark)
        )
        activeStyle == AppUiStyle.ONE_UI -> null
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    fun launchEmailReport() {
        if (formattedReport.wasTruncatedForMailto) {
            clipboard.setText(AnnotatedString(formattedReport.fullBody))
        }
        val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(formattedReport.recipientEmail)}")
            putExtra(Intent.EXTRA_SUBJECT, formattedReport.subject)
            putExtra(Intent.EXTRA_TEXT, formattedReport.mailtoBody)
        }
        val launched = runCatching {
            context.startActivity(Intent.createChooser(mailtoIntent, "Send AI Content Report"))
        }.isSuccess
        if (launched) {
            if (formattedReport.wasTruncatedForMailto) {
                onShowMessage("Full report copied to clipboard — paste it into your email if truncated.")
            }
            onDismiss()
        } else {
            clipboard.setText(AnnotatedString(formattedReport.fullBody))
            onShowMessage("No email app found. Report copied to clipboard for ${formattedReport.recipientEmail}.")
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(metrics.cardCornerRadius),
            color = modalColor,
            tonalElevation = if (activeStyle.isGlassStyle) 0.dp else 6.dp,
            border = dialogBorder,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .testTag("report_ai_content_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OutlinedFlag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Report AI Content",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = AiReportFormatter.AI_REPORT_EMAIL,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Flagging an inaccurate, unhelpful, or concerning AI response opens a prefilled email in your mail app so you can review and send it directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Included Technical Metadata",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${target.contentType} · ${target.engineLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) · Build ${BuildConfig.BUILD_HASH}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "API keys and secrets are never included.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Include prompt & context data",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Shares the exact prompt and check-in/journal data sent to AI. Turn off if you prefer extra privacy.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = includeContextData,
                                onCheckedChange = { includeContextData = it },
                                modifier = Modifier.testTag("report_ai_include_context_switch")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = comments,
                        onValueChange = { comments = it },
                        label = { Text("Optional comments") },
                        placeholder = { Text("What felt off, inaccurate, or concerning?") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("report_ai_comments_field")
                    )

                    if (formattedReport.wasTruncatedForMailto) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "This report is long for email links. The full text will also be copied to your clipboard when opening your email app.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("report_ai_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = ::launchEmailReport,
                        modifier = Modifier.testTag("report_ai_open_email_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Email App")
                    }
                }
            }
        }
    }
}
