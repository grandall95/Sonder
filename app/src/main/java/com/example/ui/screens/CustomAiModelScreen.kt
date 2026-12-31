package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomProviderConfig
import com.example.data.model.CustomProviderTuning
import androidx.compose.ui.graphics.Color
import com.example.ui.SonderUiState
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderStyledCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomAiModelScreen(
    state: SonderUiState,
    onSelectProvider: (CustomAiProvider) -> Unit,
    onSaveProviderConfig: (
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        newApiKey: String?,
        activateImmediately: Boolean,
        tuning: CustomProviderTuning
    ) -> Unit,
    onClearProviderKey: (CustomAiProvider) -> Unit,
    onFetchModels: (
        provider: CustomAiProvider,
        customBaseUrl: String,
        enteredApiKey: String
    ) -> Unit,
    onTestConnection: (
        provider: CustomAiProvider,
        modelId: String,
        customBaseUrl: String,
        enteredApiKey: String,
        tuning: CustomProviderTuning
    ) -> Unit,
    onClearTestResult: () -> Unit,
    onClearFetchError: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val overlayHandlesBack = com.example.ui.components.LocalOverlayHandlesBack.current
    if (!overlayHandlesBack) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val prefs = state.preferences
    var selectedProvider by remember { mutableStateOf(prefs.activeCustomProvider) }
    val savedConfig = prefs.customProviders[selectedProvider]
        ?: CustomProviderConfig(provider = selectedProvider)

    var modelIdInput by remember(selectedProvider, savedConfig.modelId) {
        mutableStateOf(savedConfig.modelId)
    }
    var customBaseUrlInput by remember(selectedProvider, savedConfig.customBaseUrl) {
        mutableStateOf(savedConfig.customBaseUrl)
    }
    var tuningDraft by remember(selectedProvider, savedConfig.tuning) {
        mutableStateOf(savedConfig.tuning)
    }
    var apiKeyDraft by remember(selectedProvider) { mutableStateOf("") }
    var showApiKey by remember(selectedProvider) { mutableStateOf(false) }
    var modelDropdownExpanded by remember(selectedProvider) { mutableStateOf(false) }

    val fetchedModels = state.fetchedModelsByProvider[selectedProvider].orEmpty()

    // Automatically open model menu hint or pre-select if current model is empty after live fetch
    LaunchedEffect(fetchedModels, selectedProvider) {
        if (fetchedModels.isNotEmpty() && modelIdInput.isBlank()) {
            modelIdInput = fetchedModels.first()
        }
    }

    val effectiveHasKey = apiKeyDraft.isNotBlank() || savedConfig.hasApiKey
    val effectiveUrlOk = !selectedProvider.requiresCustomBaseUrl ||
        customBaseUrlInput.trim().startsWith("https://")
    val canFetchModels = effectiveUrlOk &&
        (effectiveHasKey || selectedProvider == CustomAiProvider.OPENROUTER || selectedProvider.requiresCustomBaseUrl)
    val canTestOrSave = modelIdInput.isNotBlank() &&
        effectiveUrlOk &&
        (effectiveHasKey || selectedProvider.requiresCustomBaseUrl)

    // Combined menu list: fetched live models first, followed by curated preset alternatives (deduped)
    val selectableMenuModels = remember(fetchedModels, selectedProvider) {
        (fetchedModels + selectedProvider.presetModels).distinct()
    }

    val isGlass = LocalAppUiStyle.current.isGlassStyle

    SonderGlassBackdropHost(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Custom AI Model (BYOK)",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = state.activeCustomBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("custom_ai_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isGlass) Color.Transparent else MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        ) { innerPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets.navigationBars)),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 14.dp,
                    bottom = navBottom + 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // 1. Provider Switcher Strip (Gemini, OpenAI, Grok, Groq, OpenRouter, Compatible)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Provider",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(CustomAiProvider.entries, key = { it.name }) { provider ->
                                val cfg = prefs.customProviders[provider]
                                val isSelected = selectedProvider == provider
                                val hasSavedCred = cfg?.hasApiKey == true ||
                                    (provider.requiresCustomBaseUrl && cfg?.customBaseUrl?.startsWith("https://") == true)
                                com.example.ui.theme.SonderStyledSubCard(
                                    shape = RoundedCornerShape(14.dp),
                                    accented = isSelected,
                                    modifier = Modifier
                                        .clickable {
                                            selectedProvider = provider
                                            if (hasSavedCred) {
                                                onSelectProvider(provider)
                                            }
                                            onClearTestResult()
                                            onClearFetchError()
                                        }
                                        .testTag("custom_provider_${provider.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        if (hasSavedCred) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Text(
                                            text = provider.shortName,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (!effectiveHasKey && !selectedProvider.requiresCustomBaseUrl && selectedProvider != prefs.activeCustomProvider) {
                            Text(
                                text = "${selectedProvider.shortName} has no API key yet. Your active provider stays on ${prefs.activeCustomProvider.shortName} if you go back without saving a key.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Keys are encrypted on-device in Android Keystore per provider. Back them up anytime in Settings → Backup & Restore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 1b. Always-Visible Online Model Privacy, Terms & Training Warning Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.38f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("byok_privacy_warning_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Online AI Privacy Notice",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Your use of ${selectedProvider.displayName}'s online model falls under that provider's Terms of Use and Privacy Policy. These models MAY use any data communicated or shared with the AI for training purposes. Use at your discretion. For better privacy, you may consider switching to on-board Gemini Nano.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedProvider.hasLegalLinks) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (selectedProvider.termsOfUseUrl.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val ok = runCatching {
                                                        val intent = Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse(selectedProvider.termsOfUseUrl)
                                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    }.isSuccess
                                                    if (!ok) {
                                                        onShowMessage("Could not open ${selectedProvider.displayName} Terms of Use.")
                                                    }
                                                }
                                                .testTag("provider_terms_link_${selectedProvider.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "${selectedProvider.shortName} Terms of Use",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                    contentDescription = "Open ${selectedProvider.displayName} Terms of Use",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (selectedProvider.privacyPolicyUrl.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val ok = runCatching {
                                                        val intent = Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse(selectedProvider.privacyPolicyUrl)
                                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    }.isSuccess
                                                    if (!ok) {
                                                        onShowMessage("Could not open ${selectedProvider.displayName} Privacy Policy.")
                                                    }
                                                }
                                                .testTag("provider_privacy_link_${selectedProvider.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = "${selectedProvider.shortName} Privacy Policy",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                    contentDescription = "Open ${selectedProvider.displayName} Privacy Policy",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = "Review your custom endpoint provider's Terms of Use and Privacy Policy before sharing personal entries.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 2. Step 1: API Key & Developer Signup Link (API Key First!)
                item {
                    MinimalSectionCard(title = selectedProvider.displayName) {
                        if (!selectedProvider.requiresCustomBaseUrl) {
                            Text(
                                text = "Endpoint: ${selectedProvider.defaultBaseUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            OutlinedTextField(
                                value = customBaseUrlInput,
                                onValueChange = {
                                    customBaseUrlInput = it
                                    onClearTestResult()
                                    onClearFetchError()
                                },
                                label = { Text("HTTPS Base URL") },
                                placeholder = { Text("https://api.example.com/v1") },
                                supportingText = {
                                    Text("Must use HTTPS. Sonder appends /models and /chat/completions automatically.")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_base_url_input")
                            )
                        }

                        // Developer Account / API Key Creation Link for Top 5 Provider Families
                        if (selectedProvider.apiKeySignupUrl.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val ok = runCatching {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(selectedProvider.apiKeySignupUrl)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                        }.isSuccess
                                        if (!ok) {
                                            onShowMessage("Could not open a browser for ${selectedProvider.displayName}.")
                                        }
                                    }
                                    .testTag("provider_signup_link_${selectedProvider.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedProvider.apiKeyLinkLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = selectedProvider.apiKeySignupUrl,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Open ${selectedProvider.displayName} API key page in browser",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // API Key Input Section (Step 1)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Key,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "1. API Key",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (savedConfig.hasApiKey) {
                                    TextButton(
                                        onClick = {
                                            apiKeyDraft = ""
                                            onClearProviderKey(selectedProvider)
                                        },
                                        modifier = Modifier.testTag("custom_clear_key_button")
                                    ) {
                                        Text(
                                            text = "Remove Key",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (savedConfig.hasApiKey) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Encrypted on device · ${savedConfig.keyPreview}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = {
                                    apiKeyDraft = it
                                    onClearTestResult()
                                    onClearFetchError()
                                },
                                label = {
                                    Text(if (savedConfig.hasApiKey) "Replace API Key (Optional)" else "Enter or Paste API Key")
                                },
                                placeholder = { Text(selectedProvider.keyHint) },
                                singleLine = true,
                                visualTransformation = if (showApiKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
                                                if (clipText.isNotBlank()) {
                                                    apiKeyDraft = clipText
                                                    onClearTestResult()
                                                    onClearFetchError()
                                                    onShowMessage("Pasted API key from clipboard.")
                                                } else {
                                                    onShowMessage("Clipboard is empty.")
                                                }
                                            },
                                            modifier = Modifier.testTag("custom_paste_api_key_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentPaste,
                                                contentDescription = "Paste API key from clipboard"
                                            )
                                        }
                                        IconButton(
                                            onClick = { showApiKey = !showApiKey },
                                            modifier = Modifier.testTag("custom_toggle_api_key_visibility_button")
                                        ) {
                                            Icon(
                                                imageVector = if (showApiKey) {
                                                    Icons.Outlined.VisibilityOff
                                                } else {
                                                    Icons.Outlined.Visibility
                                                },
                                                contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_api_key_input")
                            )

                            FilledTonalButton(
                                onClick = {
                                    onFetchModels(
                                        selectedProvider,
                                        customBaseUrlInput,
                                        apiKeyDraft
                                    )
                                },
                                enabled = canFetchModels && !state.isFetchingModels,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_fetch_models_button")
                            ) {
                                if (state.isFetchingModels) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Loading Models from ${selectedProvider.shortName}…")
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (fetchedModels.isEmpty()) {
                                            "Load Available Models with API Key"
                                        } else {
                                            "Refresh Models (${fetchedModels.size} Loaded)"
                                        }
                                    )
                                }
                            }

                            AnimatedVisibility(visible = state.fetchModelsError != null) {
                                state.fetchModelsError?.let { err ->
                                    Text(
                                        text = "$err You can still choose a preselected alternative below.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Step 2: Model Selection Menu + Preselected Top Picks
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "2. Select Model",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            ExposedDropdownMenuBox(
                                expanded = modelDropdownExpanded,
                                onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = modelIdInput,
                                    onValueChange = {
                                        modelIdInput = it
                                        onClearTestResult()
                                    },
                                    label = {
                                        Text(
                                            if (fetchedModels.isNotEmpty()) {
                                                "Model (${fetchedModels.size} live models available)"
                                            } else {
                                                "Model ID (tap dropdown or type)"
                                            }
                                        )
                                    },
                                    placeholder = { Text(selectedProvider.presetModels.first()) },
                                    singleLine = true,
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryEditable, enabled = true)
                                        .fillMaxWidth()
                                        .testTag("custom_model_id_input")
                                )

                                ExposedDropdownMenu(
                                    expanded = modelDropdownExpanded,
                                    onDismissRequest = { modelDropdownExpanded = false }
                                ) {
                                    if (fetchedModels.isNotEmpty()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Available from your ${selectedProvider.shortName} key (${fetchedModels.size})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            onClick = {},
                                            enabled = false
                                        )
                                        fetchedModels.take(60).forEach { model ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = model,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (modelIdInput.trim() == model) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    modelIdInput = model
                                                    modelDropdownExpanded = false
                                                    onClearTestResult()
                                                }
                                            )
                                        }
                                        HorizontalDivider()
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "Preselected Top Picks",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        },
                                        onClick = {},
                                        enabled = false
                                    )
                                    selectableMenuModels
                                        .filter { it in selectedProvider.presetModels }
                                        .forEach { preset ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = preset,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = if (modelIdInput.trim() == preset) {
                                                            FontWeight.SemiBold
                                                        } else {
                                                            FontWeight.Normal
                                                        }
                                                    )
                                                },
                                                onClick = {
                                                    modelIdInput = preset
                                                    modelDropdownExpanded = false
                                                    onClearTestResult()
                                                }
                                            )
                                        }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Preselected Alternatives",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    selectedProvider.presetModels.forEach { preset ->
                                        FilterChip(
                                            selected = modelIdInput.trim() == preset,
                                            onClick = {
                                                modelIdInput = preset
                                                onClearTestResult()
                                            },
                                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) }
                                        )
                                    }
                                }
                            }
                        }

                        // Connection Test Result Banner
                        AnimatedVisibility(visible = state.customTestResult != null) {
                            val result = state.customTestResult
                            if (result != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (result.success) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (result.success) {
                                                Icons.Outlined.CheckCircle
                                            } else {
                                                Icons.Outlined.ErrorOutline
                                            },
                                            contentDescription = null,
                                            tint = if (result.success) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = result.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (result.success) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Advanced / Expert Tuning (collapsible, provider-aware)
                        CustomAiAdvancedTuningSection(
                            provider = selectedProvider,
                            tuning = tuningDraft,
                            aiAssistantName = prefs.resolvedAiName,
                            userName = prefs.effectiveAiUserName,
                            allowEmojis = prefs.aiEmojiRepliesEnabled,
                            onTuningChange = {
                                tuningDraft = it
                                onClearTestResult()
                            }
                        )

                        // Test & Save Actions
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    onTestConnection(
                                        selectedProvider,
                                        modelIdInput,
                                        customBaseUrlInput,
                                        apiKeyDraft,
                                        tuningDraft
                                    )
                                },
                                enabled = canTestOrSave && !state.isTestingCustomConnection,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_test_connection_button")
                            ) {
                                if (state.isTestingCustomConnection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Testing Connection…")
                                } else {
                                    Icon(
                                        Icons.Outlined.WifiTethering,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Test Connection")
                                }
                            }

                            Button(
                                onClick = {
                                    onSaveProviderConfig(
                                        selectedProvider,
                                        modelIdInput,
                                        customBaseUrlInput,
                                        apiKeyDraft.takeIf { it.isNotBlank() },
                                        true,
                                        tuningDraft
                                    )
                                    apiKeyDraft = ""
                                },
                                enabled = canTestOrSave,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_save_activate_button")
                            ) {
                                Text("Save & Use ${selectedProvider.shortName}")
                            }

                            TextButton(
                                onClick = {
                                    onSaveProviderConfig(
                                        selectedProvider,
                                        modelIdInput,
                                        customBaseUrlInput,
                                        apiKeyDraft.takeIf { it.isNotBlank() },
                                        false,
                                        tuningDraft
                                    )
                                    apiKeyDraft = ""
                                },
                                enabled = canTestOrSave,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_save_only_button")
                            ) {
                                Text("Save Without Switching Active Engine")
                            }
                        }
                    }
                }

                item(key = "custom_ai_version_footer") {
                    SettingsVersionFooter()
                }
            }
        }
    }
    }
}

@Composable
private fun MinimalSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
