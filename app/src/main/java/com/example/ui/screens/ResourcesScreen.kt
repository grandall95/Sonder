package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class SupportWebLink(
    val title: String,
    val description: String,
    val url: String,
    val testTagName: String
)

private val crisisWebLinks = listOf(
    SupportWebLink(
        title = "988 Suicide & Crisis Lifeline",
        description = "Free, confidential 24/7 crisis support by phone, text, or online chat in the US & Canada.",
        url = "https://988lifeline.org/",
        testTagName = "resource_link_988"
    ),
    SupportWebLink(
        title = "Crisis Text Line",
        description = "Free, 24/7 confidential text support with trained crisis counselors.",
        url = "https://www.crisistextline.org/",
        testTagName = "resource_link_crisis_text_line"
    ),
    SupportWebLink(
        title = "Find A Helpline (International)",
        description = "Directory of free, confidential crisis lines and support services in 130+ countries.",
        url = "https://findahelpline.com/",
        testTagName = "resource_link_find_a_helpline"
    )
)

private val adultSupportLinks = listOf(
    SupportWebLink(
        title = "SAMHSA National Helpline",
        description = "24/7 treatment referral and information service for individuals and families facing mental health or substance use challenges.",
        url = "https://www.samhsa.gov/find-help/national-helpline",
        testTagName = "resource_link_samhsa"
    ),
    SupportWebLink(
        title = "NAMI HelpLine",
        description = "National Alliance on Mental Illness peer support, education, and local mental health resources.",
        url = "https://www.nami.org/support-education/nami-helpline/",
        testTagName = "resource_link_nami"
    ),
    SupportWebLink(
        title = "Mental Health America",
        description = "Guides for finding therapy, community support groups, and navigating care.",
        url = "https://mhanational.org/finding-help",
        testTagName = "resource_link_mha"
    )
)

private val youthSupportLinks = listOf(
    SupportWebLink(
        title = "The Trevor Project",
        description = "24/7 crisis intervention and suicide prevention for LGBTQ+ young people.",
        url = "https://www.thetrevorproject.org/get-help/",
        testTagName = "resource_link_trevor_project"
    ),
    SupportWebLink(
        title = "Teen Line",
        description = "Confidential teen-to-teen support through calls, texts, and messages backed by professionals.",
        url = "https://www.teenline.org/",
        testTagName = "resource_link_teen_line"
    ),
    SupportWebLink(
        title = "Love Is Respect",
        description = "24/7 support and guidance for teens and young adults experiencing unhealthy relationships.",
        url = "https://www.loveisrespect.org/",
        testTagName = "resource_link_love_is_respect"
    ),
    SupportWebLink(
        title = "The Jed Foundation",
        description = "Emotional health and suicide prevention resources tailored for teens and young adults.",
        url = "https://jedfoundation.org/mental-health-resource-center/",
        testTagName = "resource_link_jed"
    )
)

@Composable
fun ResourcesScreen(
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    SettingsDetailScaffold(
        title = "Support & Crisis Resources",
        subtitle = "Free, confidential help is available 24/7",
        onBack = onBack
    ) {
        // Immediate Call & Text Crisis Options (Zero-permission ACTION_DIAL & ACTION_SENDTO)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Immediate Support",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "If you or someone you know is in immediate danger or emotional crisis, reaching out right now can help. These buttons open your phone or messaging app directly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 911 Emergency
                    HotlineActionBlock(
                        title = "Emergency Services (911)",
                        subtitle = "For immediate life-threatening emergencies (US & Canada). Text-to-911 availability varies by area.",
                        isEmergency = true,
                        callLabel = "Call 911",
                        textLabel = "Text 911",
                        callTag = "resource_call_911_button",
                        textTag = "resource_text_911_button",
                        onCall = { launchDialer(context, "911", onShowMessage) },
                        onText = { launchSms(context, "911", null, onShowMessage) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // 988 Suicide & Crisis Lifeline
                    HotlineActionBlock(
                        title = "988 Suicide & Crisis Lifeline",
                        subtitle = "Free, confidential 24/7 support in English and Spanish (US & Canada).",
                        isEmergency = false,
                        callLabel = "Call 988",
                        textLabel = "Text 988",
                        callTag = "resource_call_988_button",
                        textTag = "resource_text_988_button",
                        onCall = { launchDialer(context, "988", onShowMessage) },
                        onText = { launchSms(context, "988", null, onShowMessage) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Crisis Text Line (741741)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Crisis Text Line (741741)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Text HOME to 741741 to connect with a volunteer crisis counselor 24/7.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { launchSms(context, "741741", "HOME", onShowMessage) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("resource_text_crisis_line_button")
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Text HOME to 741741")
                        }
                    }
                }
            }
        }

        item {
            ResourceLinkGroupCard(
                title = "Suicide & Crisis Helplines",
                links = crisisWebLinks,
                onOpenUrl = { url -> launchBrowser(context, url, onShowMessage) }
            )
        }

        item {
            ResourceLinkGroupCard(
                title = "Adult Mental Health Resources",
                links = adultSupportLinks,
                onOpenUrl = { url -> launchBrowser(context, url, onShowMessage) }
            )
        }

        item {
            ResourceLinkGroupCard(
                title = "Youth & Young Adult Resources",
                links = youthSupportLinks,
                onOpenUrl = { url -> launchBrowser(context, url, onShowMessage) }
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Sonder is a personal wellness and journaling companion, not a substitute for professional medical care or emergency intervention. Outside the US & Canada, please use Find A Helpline above or contact your local emergency number.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun HotlineActionBlock(
    title: String,
    subtitle: String,
    isEmergency: Boolean,
    callLabel: String,
    textLabel: String,
    callTag: String,
    textTag: String,
    onCall: () -> Unit,
    onText: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isEmergency) {
                Icon(
                    imageVector = Icons.Outlined.Emergency,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (isEmergency) {
                Button(
                    onClick = onCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag(callTag)
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(callLabel)
                }
            } else {
                Button(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(callTag)
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(callLabel)
                }
            }
            OutlinedButton(
                onClick = onText,
                modifier = Modifier
                    .weight(1f)
                    .testTag(textTag)
            ) {
                Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(textLabel)
            }
        }
    }
}

@Composable
private fun ResourceLinkGroupCard(
    title: String,
    links: List<SupportWebLink>,
    onOpenUrl: (String) -> Unit
) {
    SettingsSectionCard(title = title) {
        links.forEachIndexed { idx, link ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenUrl(link.url) }
                    .padding(vertical = 6.dp)
                    .testTag(link.testTagName),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = link.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = link.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                    contentDescription = "Open ${link.title} in web browser",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (idx < links.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

private fun launchDialer(context: Context, number: String, onError: (String) -> Unit) {
    val ok = runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
    if (!ok) {
        onError("No phone app found to dial $number.")
    }
}

private fun launchSms(context: Context, number: String, body: String?, onError: (String) -> Unit) {
    val ok = runCatching {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
            if (!body.isNullOrBlank()) {
                putExtra("sms_body", body)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.isSuccess
    if (!ok) {
        onError("No messaging app found to text $number.")
    }
}

private fun launchBrowser(context: Context, url: String, onError: (String) -> Unit) {
    val ok = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.isSuccess
    if (!ok) {
        onError("No web browser found to open this resource.")
    }
}
