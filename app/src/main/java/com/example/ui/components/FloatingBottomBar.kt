package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import com.example.R
import com.example.ui.theme.LocalLiquidGlassPalette
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.liquidGlass
import com.example.ui.theme.liquidGlassSpring
import com.example.viewmodel.MainDestination
import com.example.viewmodel.ToolOverlay
import kotlinx.coroutines.delay

@Composable
fun FloatingLiquidGlassBottomBar(
    destination: MainDestination,
    activeOverlay: ToolOverlay,
    openTabsCount: Int,
    onHomeClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCenterActionClick: () -> Unit,
    onTabsClick: () -> Unit,
    onToolsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLiquidGlassPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun dismissKeyboardAndFocus() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    // Tracks explicit user tap so pill appears only when tapped and disappears when idle
    var tappedIndex by remember { mutableIntStateOf(-1) }
    var tapPulseKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(tapPulseKey) {
        if (tappedIndex >= 0) {
            delay(650L)
            tappedIndex = -1
        }
    }

    val overlayOrTabIndex = when {
        activeOverlay == ToolOverlay.QUICK_ACTIONS || activeOverlay == ToolOverlay.BROWSER_MENU -> 2
        activeOverlay == ToolOverlay.APPS_TOOLS ||
            activeOverlay == ToolOverlay.EXTENSIONS_POPOVER ||
            activeOverlay == ToolOverlay.EXTENSIONS ||
            activeOverlay == ToolOverlay.BOOKMARKS ||
            activeOverlay == ToolOverlay.WALLET ||
            activeOverlay == ToolOverlay.DOWNLOADS ||
            activeOverlay == ToolOverlay.VIDEO_GRABBER ||
            activeOverlay == ToolOverlay.CAST_PICKER -> 4
        destination == MainDestination.TABS -> 3
        else -> -1
    }

    val activePillIndex = when {
        tappedIndex in listOf(0, 1, 3, 4) -> tappedIndex
        overlayOrTabIndex in listOf(0, 1, 3, 4) -> overlayOrTabIndex
        else -> -1
    }

    val showPill = activePillIndex in listOf(0, 1, 3, 4)
    val safeTargetIndex = if (showPill) activePillIndex else 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .focusable(false),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .height(66.dp)
                .liquidGlass(shape = RoundedCornerShape(33.dp), elevation = 16.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp)
                .focusable(false)
        ) {
            val slotWidth = maxWidth / 5
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * safeTargetIndex,
                animationSpec = liquidGlassSpring(),
                label = "gemini_capsule_pill_slide"
            )
            val pillAlpha by animateFloatAsState(
                targetValue = if (showPill) 1f else 0f,
                animationSpec = liquidGlassSpring(),
                label = "selection_pill_visibility"
            )

            val glowingPillFill = if (palette.isDark) {
                Brush.verticalGradient(
                    colors = listOf(Color(0x40FFFFFF), Color(0x24C7D2FE))
                )
            } else {
                // Light mode: soft dark pill so it contrasts against bright glass bar
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E293B).copy(alpha = 0.10f), Color(0xFF0F172A).copy(alpha = 0.08f))
                )
            }
            val glowingPillBorder = if (palette.isDark) Color(0x55FFFFFF) else Color(0x440F172A)

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 1.dp)
                    .graphicsLayer { alpha = pillAlpha }
                    .shadow(
                        elevation = if (palette.isDark) 8.dp else 6.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = if (palette.isDark) Color(0x66818CF8) else Color(0x332563EB),
                        spotColor = if (palette.isDark) Color(0x66818CF8) else Color(0x332563EB)
                    )
                    .clip(RoundedCornerShape(26.dp))
                    .background(glowingPillFill)
                    .border(1.dp, glowingPillBorder, RoundedCornerShape(26.dp))
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .focusable(false),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 0: Home
                BottomBarSlot(
                    selected = showPill && activePillIndex == 0,
                    contentDesc = stringResource(R.string.cd_nav_home),
                    tag = "nav_home_button",
                    onClick = {
                        dismissKeyboardAndFocus()
                        tappedIndex = 0
                        tapPulseKey++
                        onHomeClick()
                    },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    SolarOutlineIcon(
                        type = SolarIconType.HOME,
                        tint = tint,
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(23.dp)
                    )
                }

                // 1: Search
                BottomBarSlot(
                    selected = showPill && activePillIndex == 1,
                    contentDesc = stringResource(R.string.cd_nav_search),
                    tag = "nav_search_button",
                    onClick = {
                        tappedIndex = 1
                        tapPulseKey++
                        onSearchClick()
                    },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    SolarOutlineIcon(
                        type = SolarIconType.SEARCH,
                        tint = tint,
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 2: Glowing Purple-Blue Gradient Center Action Orb
                val orbActive = activeOverlay == ToolOverlay.QUICK_ACTIONS ||
                    activeOverlay == ToolOverlay.BROWSER_MENU
                val orbScale by animateFloatAsState(
                    targetValue = if (orbActive) 1.09f else 1f,
                    animationSpec = liquidGlassSpring(),
                    label = "center_orb_scale"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("nav_center_action_button")
                        .semantics { contentDescription = "Quick actions menu" }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 28.dp),
                            role = Role.Button,
                            onClick = {
                                dismissKeyboardAndFocus()
                                tappedIndex = -1
                                onCenterActionClick()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .graphicsLayer {
                                scaleX = orbScale
                                scaleY = orbScale
                            }
                            .shadow(
                                elevation = if (orbActive) 18.dp else 12.dp,
                                shape = CircleShape,
                                ambientColor = Color(0xCC6366F1),
                                spotColor = Color(0xCC7C3AED)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF9333EA),
                                        Color(0xFF6366F1),
                                        Color(0xFF38BDF8)
                                    )
                                )
                            )
                            .border(
                                width = 1.2.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xCCFFFFFF), Color(0x33FFFFFF))
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CenterOrbSparkleIcon(
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 3: Tabs with live badge count
                BottomBarSlot(
                    selected = showPill && activePillIndex == 3,
                    contentDesc = "${stringResource(R.string.cd_nav_tabs)} ($openTabsCount)",
                    tag = "nav_tabs_button",
                    onClick = {
                        dismissKeyboardAndFocus()
                        tappedIndex = 3
                        tapPulseKey++
                        onTabsClick()
                    },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    Box(
                        modifier = Modifier
                            .size(23.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(width = 1.6.dp, color = tint, shape = RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (openTabsCount > 99) "99" else openTabsCount.toString(),
                            color = tint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = MonoFontFamily,
                            maxLines = 1
                        )
                    }
                }

                // 4: Apps
                BottomBarSlot(
                    selected = showPill && activePillIndex == 4,
                    contentDesc = stringResource(R.string.cd_nav_tools),
                    tag = "nav_tools_button",
                    onClick = {
                        dismissKeyboardAndFocus()
                        tappedIndex = 4
                        tapPulseKey++
                        onToolsClick()
                    },
                    modifier = Modifier.weight(1f)
                ) { tint ->
                    SolarOutlineIcon(
                        type = SolarIconType.APPS,
                        tint = tint,
                        strokeWidth = 1.6.dp,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarSlot(
    selected: Boolean,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val palette = LocalLiquidGlassPalette.current
    val activeTint = if (palette.isDark) Color.White else Color(0xFF0F172A)
    val inactiveTint = if (palette.isDark) Color(0xB8E2E8F0) else Color(0xCC334155)

    val tint by animateColorAsState(
        targetValue = if (selected) activeTint else inactiveTint,
        animationSpec = liquidGlassSpring(),
        label = "slot_icon_tint"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .testTag(tag)
            .semantics { contentDescription = contentDesc }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        iconContent(tint)
    }
}
