package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.BrandPrimaryDark
import com.example.ui.theme.BrandSecondary
import com.example.ui.theme.BrandTertiary
import com.example.ui.theme.DarkBg
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.LightBg
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceVariant
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextDarkMuted
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.util.AppShortcutsManager

/**
 * Material 3 adaptive home screen widget for GameDex built with Jetpack Glance.
 *
 * Displays:
 * - Header: GameDex emblem, owned games count, and total estimated collection value in euros.
 * - Center card: "En cours" spotlight showing the first game currently being played.
 * - Direct action buttons: Scanner (`scan_game`) and Wishlist (`add_wishlist`).
 */
class GameDexWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Responsive(RESPONSIVE_SIZES)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        provideContent {
            // Observe the Glance revision preference so updates recompose immediately even during active sessions.
            val prefs = currentState<Preferences>()
            val revision = prefs[WidgetSnapshotPreferences.GLANCE_REVISION_KEY] ?: 0
            // Re-read the lightweight SharedPreferences snapshot whenever revision changes.
            val snapshot = readSnapshotForRevision(appContext, revision)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                GlanceTheme {
                    GameDexWidgetContent(
                        context = appContext,
                        snapshot = snapshot
                    )
                }
            } else {
                GlanceTheme(colors = FallbackColorProviders) {
                    GameDexWidgetContent(
                        context = appContext,
                        snapshot = snapshot
                    )
                }
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "GameDex")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    private fun readSnapshotForRevision(context: Context, @Suppress("UNUSED_PARAMETER") revision: Int): WidgetSnapshot {
        return WidgetSnapshotPreferences.loadSnapshot(context)
    }

    companion object {
        private const val ACTION_WIDGET_OPEN = "com.example.widget.ACTION_OPEN_APP"
        private const val ACTION_WIDGET_SCAN = "com.example.widget.ACTION_SCAN_GAME"
        private const val ACTION_WIDGET_WISHLIST = "com.example.widget.ACTION_ADD_WISHLIST"

        private val COMPACT_SIZE = DpSize(250.dp, 110.dp)
        private val WIDE_COMPACT_SIZE = DpSize(330.dp, 110.dp)
        private val TALL_SIZE = DpSize(250.dp, 180.dp)
        private val LARGE_SIZE = DpSize(330.dp, 200.dp)

        private val RESPONSIVE_SIZES = setOf(
            COMPACT_SIZE,
            WIDE_COMPACT_SIZE,
            TALL_SIZE,
            LARGE_SIZE
        )

        private val FallbackColorProviders = ColorProviders(
            light = lightColorScheme(
                primary = BrandPrimaryDark,
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE0E7FF),
                onPrimaryContainer = Color(0xFF312E81),
                secondary = BrandSecondary,
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFFFEF3C7),
                onSecondaryContainer = Color(0xFF92400E),
                tertiary = BrandTertiary,
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFD1FAE5),
                onTertiaryContainer = Color(0xFF065F46),
                background = LightBg,
                onBackground = TextDark,
                surface = LightSurface,
                onSurface = TextDark,
                surfaceVariant = LightSurfaceVariant,
                onSurfaceVariant = TextDarkMuted
            ),
            dark = darkColorScheme(
                primary = BrandPrimary,
                onPrimary = Color.White,
                primaryContainer = BrandPrimaryDark,
                onPrimaryContainer = Color.White,
                secondary = BrandSecondary,
                onSecondary = Color.Black,
                secondaryContainer = Color(0xFF3A2A0A),
                onSecondaryContainer = Color(0xFFFDE68A),
                tertiary = BrandTertiary,
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFF064E3B),
                onTertiaryContainer = Color(0xFFA7F3D0),
                background = DarkBg,
                onBackground = TextWhite,
                surface = DarkSurface,
                onSurface = TextWhite,
                surfaceVariant = DarkSurfaceVariant,
                onSurfaceVariant = TextMuted
            )
        )

        internal fun createOpenAppIntent(context: Context): Intent {
            return Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_OPEN
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }

        internal fun createShortcutIntent(context: Context, shortcutActionValue: String): Intent {
            val distinctAction = when (shortcutActionValue) {
                AppShortcutsManager.ACTION_VALUE_SCAN_GAME -> ACTION_WIDGET_SCAN
                AppShortcutsManager.ACTION_VALUE_ADD_WISHLIST -> ACTION_WIDGET_WISHLIST
                else -> ACTION_WIDGET_OPEN
            }
            return Intent(context, MainActivity::class.java).apply {
                action = distinctAction
                putExtra(AppShortcutsManager.EXTRA_SHORTCUT_ACTION, shortcutActionValue)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        }
    }
}

@Composable
private fun GameDexWidgetContent(
    context: Context,
    snapshot: WidgetSnapshot
) {
    val size = LocalSize.current
    val isTall = size.height >= 165.dp
    val isWide = size.width >= 310.dp

    val openAppAction = actionStartActivity(GameDexWidget.createOpenAppIntent(context))
    val scanAction = actionStartActivity(
        GameDexWidget.createShortcutIntent(context, AppShortcutsManager.ACTION_VALUE_SCAN_GAME)
    )
    val wishlistAction = actionStartActivity(
        GameDexWidget.createShortcutIntent(context, AppShortcutsManager.ACTION_VALUE_ADD_WISHLIST)
    )

    val outerPadding = if (isTall) 14.dp else 10.dp
    val sectionGap = if (isTall) 10.dp else 6.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(20.dp)
            .padding(outerPadding)
    ) {
        // 1. Header: GameDex icon, owned games count & total estimated collection value
        WidgetHeaderRow(
            snapshot = snapshot,
            isWide = isWide,
            onClick = openAppAction
        )

        Spacer(modifier = GlanceModifier.height(sectionGap))

        // 2. Center "En cours" card
        WidgetNowPlayingCard(
            snapshot = snapshot,
            isTall = isTall,
            onClick = openAppAction,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight()
        )

        Spacer(modifier = GlanceModifier.height(sectionGap))

        // 3. Quick Action Buttons: Scanner & Wishlist
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WidgetQuickActionPill(
                label = "Scanner",
                iconRes = R.drawable.ic_shortcut_scan,
                containerColor = GlanceTheme.colors.primaryContainer,
                contentColor = GlanceTheme.colors.onPrimaryContainer,
                onClick = scanAction,
                isTall = isTall,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetQuickActionPill(
                label = "Wishlist",
                iconRes = R.drawable.ic_shortcut_wishlist,
                containerColor = GlanceTheme.colors.secondaryContainer,
                contentColor = GlanceTheme.colors.onSecondaryContainer,
                onClick = wishlistAction,
                isTall = isTall,
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}

@Composable
private fun WidgetHeaderRow(
    snapshot: WidgetSnapshot,
    isWide: Boolean,
    onClick: Action
) {
    val countLabel = if (isWide) {
        WidgetSnapshotFormatter.formatGamesCountLabel(snapshot.totalGamesCount)
    } else {
        WidgetSnapshotFormatter.formatCompactGamesCountLabel(snapshot.totalGamesCount)
    }
    val valueLabel = WidgetSnapshotFormatter.formatEstimatedValue(snapshot.totalEstimatedValue)

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // GameDex emblem badge
        Box(
            modifier = GlanceModifier
                .size(34.dp)
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(10.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_launcher_foreground),
                contentDescription = "GameDex",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier.size(32.dp)
            )
        }

        Spacer(modifier = GlanceModifier.width(8.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "GameDex",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Text(
                text = countLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        // Estimated total value pill
        Box(
            modifier = GlanceModifier
                .background(GlanceTheme.colors.tertiaryContainer)
                .cornerRadius(10.dp)
                .padding(horizontal = 9.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = valueLabel,
                style = TextStyle(
                    color = GlanceTheme.colors.onTertiaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WidgetNowPlayingCard(
    snapshot: WidgetSnapshot,
    isTall: Boolean,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier
) {
    val hasPlaying = WidgetSnapshotFormatter.hasCurrentPlayingGame(snapshot)

    Row(
        modifier = modifier
            .background(GlanceTheme.colors.surfaceVariant)
            .cornerRadius(12.dp)
            .clickable(onClick)
            .padding(horizontal = 10.dp, vertical = if (isTall) 10.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_playing),
            contentDescription = "En cours",
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(if (isTall) 22.dp else 18.dp)
        )

        Spacer(modifier = GlanceModifier.width(8.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "EN COURS",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            if (hasPlaying) {
                if (isTall && snapshot.currentPlayingPlatform.isNotBlank()) {
                    Text(
                        text = snapshot.currentPlayingTitle,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = snapshot.currentPlayingPlatform,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                } else {
                    Text(
                        text = WidgetSnapshotFormatter.formatCurrentPlayingLine(snapshot),
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = WidgetSnapshotFormatter.EMPTY_PLAYING_LABEL,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WidgetQuickActionPill(
    label: String,
    iconRes: Int,
    containerColor: androidx.glance.unit.ColorProvider,
    contentColor: androidx.glance.unit.ColorProvider,
    onClick: Action,
    isTall: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    Row(
        modifier = modifier
            .height(if (isTall) 40.dp else 34.dp)
            .background(containerColor)
            .cornerRadius(12.dp)
            .clickable(onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = GlanceModifier.size(if (isTall) 20.dp else 18.dp)
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = label,
            style = TextStyle(
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}
