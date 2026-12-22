package com.example.feature.settings.language

import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.LocaleListCompat
import com.example.core.design.Dimens
import com.example.core.design.Shapes
import com.example.data.PreferencesManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class LanguageOption(
    val tag: String,
    val nativeLabel: String,
    val englishLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSelectionScreen(
    preferencesManager: PreferencesManager,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val persistedTag by preferencesManager.languageFlow.collectAsState(initial = "")
    var applyingTag by remember { mutableStateOf<String?>(null) }

    // Dynamic RTL handling if Selected tag is Urdu ("ur")
    val currentSelectedTagByDelegate = remember(persistedTag) {
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (currentLocales.isEmpty) "" else currentLocales.get(0)?.language ?: ""
    }

    val resolvedSelectedTag = currentSelectedTagByDelegate.ifEmpty { persistedTag }
    val layoutDirection = if (resolvedSelectedTag == "ur") LayoutDirection.Rtl else LayoutDirection.Ltr

    val systemDefaultText = stringResource(id = R.string.system_default)
    val languages = remember(resolvedSelectedTag, systemDefaultText) {
        listOf(
            LanguageOption("", systemDefaultText, "Follow Device Language"),
            LanguageOption("en", "English", "English"),
            LanguageOption("hi", "हिन्दी", "Hindi"),
            LanguageOption("as", "অসমীয়া", "Assamese"),
            LanguageOption("bn", "বাংলা", "Bengali"),
            LanguageOption("ja", "日本語", "Japanese"),
            LanguageOption("mr", "मराठी", "Marathi"),
            LanguageOption("te", "తెలుగు", "Telugu"),
            LanguageOption("ta", "தமிழ்", "Tamil"),
            LanguageOption("gu", "ગુજરાતી", "Gujarati"),
            LanguageOption("ur", "اردو", "Urdu"),
            LanguageOption("kn", "ಕನ್ನಡ", "Kannada"),
            LanguageOption("or", "ଓଡ଼ିଆ", "Odia"),
            LanguageOption("ml", "മലയാളം", "Malayalam"),
            LanguageOption("pa", "ਪੰਜਾਬੀ", "Punjabi")
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Soft circular back button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { onNavigateBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(Dimens.SpaceMedium))

                        Text(
                            text = stringResource(id = R.string.language),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            modifier = Modifier.testTag("language_screen_title"),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    )
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(paddingValues)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceMedium),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(languages) { option ->
                        val isSelected = option.tag == resolvedSelectedTag

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("lang_item_${option.tag}"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = 1.3.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!isSelected && applyingTag == null) {
                                            applyingTag = option.tag
                                            coroutineScope.launch {
                                                preferencesManager.setLanguage(option.tag)
                                                // Small delay for smooth UX transition
                                                delay(250)
                                                val appLocale = if (option.tag.isEmpty()) {
                                                    LocaleListCompat.getEmptyLocaleList()
                                                } else {
                                                    LocaleListCompat.forLanguageTags(option.tag)
                                                }
                                                AppCompatDelegate.setApplicationLocales(appLocale)
                                                applyingTag = null
                                            }
                                        }
                                    }
                                    .padding(horizontal = Dimens.SpaceLarge, vertical = Dimens.SpaceLarge),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.nativeLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            // Secure spacing for Indican/East-Asian lines rendering
                                            lineHeight = 24.sp,
                                            fontSize = 16.sp
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (option.tag.isNotEmpty()) {
                                        Text(
                                            text = option.englishLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                            .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                // Smooth premium overlay loader when language recreation happens
                if (applyingTag != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable(enabled = false) {}, // consume clicks
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = Shapes.CardRefined,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Applying language...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
