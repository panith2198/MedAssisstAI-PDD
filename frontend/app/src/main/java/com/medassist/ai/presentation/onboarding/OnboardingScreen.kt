package com.medassist.ai.presentation.onboarding

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medassist.ai.R
import com.medassist.ai.presentation.components.*
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val title: String,
    val description: String,
    val imageRes: Int,
    val accentColor: Color,
    val accentColorDark: Color
)

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()

    val uiState by viewModel.uiState.collectAsState()
    val currentPage = uiState.currentPage
    val selectedLang = uiState.selectedLanguage

    val pagerState = rememberPagerState(pageCount = { 3 })

    // Synchronize ViewModel's currentPage state and PagerState
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage > currentPage) {
            viewModel.onEvent(OnboardingEvent.NextPage)
        } else if (pagerState.currentPage < currentPage) {
            viewModel.onEvent(OnboardingEvent.PreviousPage)
        }
    }

    LaunchedEffect(currentPage) {
        if (currentPage != pagerState.currentPage) {
            pagerState.animateScrollToPage(currentPage)
        }
    }

    // Handle ViewModel Effects
    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is OnboardingEffect.NavigateToLogin -> onFinish()
            }
        }
    }

    val slides = listOf(
        OnboardingSlide(
            title = "Check Your Symptoms",
            description = "Describe symptoms in any language. Our AI analyzes patterns and provides instant health guidance with urgency-based recommendations.",
            imageRes = R.drawable.onboard_symptoms,
            accentColor = MedPrimary,
            accentColorDark = MedPrimaryDark
        ),
        OnboardingSlide(
            title = "Analyze Lab Reports",
            description = "Upload PDF or photo of your lab report. AI explains results, highlights abnormal biomarkers, and provides clinical context.",
            imageRes = R.drawable.onboard_lab_report,
            accentColor = MedSecondary,
            accentColorDark = MedSecondaryDark
        ),
        OnboardingSlide(
            title = "Chat with Your AI Doctor",
            description = "Ask follow-up questions, get personalized health insights, and access your complete medical knowledge base anytime.",
            imageRes = R.drawable.onboard_ai_chat,
            accentColor = MedTertiary,
            accentColorDark = MedTertiaryDark
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) MedBackgroundDark else MedBackground)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val slide = slides[page]

            // Page offset for parallax
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Background (55% screen height) with image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.55f),
                    contentAlignment = Alignment.Center
                ) {
                    // Background image with parallax
                    Image(
                        painter = painterResource(id = slide.imageRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Parallax effect: image translates at 0.35x speed
                                translationX = pageOffset * size.width * 0.35f
                                // Subtle scale on scroll
                                val scale = 1f - (0.05f * kotlin.math.abs(pageOffset))
                                scaleX = scale.coerceAtLeast(0.9f)
                                scaleY = scale.coerceAtLeast(0.9f)
                            }
                    )

                    // Dark overlay gradient for text readability
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isDark) listOf(
                                        Color.Black.copy(alpha = 0.4f),
                                        Color.Black.copy(alpha = 0.6f)
                                    ) else listOf(
                                        Color.Black.copy(alpha = 0.05f),
                                        Color.Black.copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )

                    // Bottom gradient fade into content area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        if (isDark) MedBackgroundDark else MedBackground
                                    )
                                )
                            )
                    )
                }

                // Description Area
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 28.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    // Accent dot
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isDark) slide.accentColorDark else slide.accentColor)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = if (isDark) MedOnBackgroundDark else MedOnBackground,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = slide.description,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 24.sp
                        ),
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    // Bottom spacing prevents overlap with the fixed bottom overlays
                    Spacer(modifier = Modifier.height(160.dp))
                }
            }
        }

        // Skip Button (visible on slides 1 & 2)
        if (currentPage < 2) {
            TextButton(
                onClick = { viewModel.onEvent(OnboardingEvent.GetStarted) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 16.dp)
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom section overlay (themed surface, 28dp top corner radius)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    color = if (isDark) MedSurfaceDark else MedSurface,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                )
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ChipRow Language Picker on Slide 1
            if (currentPage == 0) {
                Text(
                    text = "Preferred Language",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LanguagePicker(
                    selectedLanguageCode = selectedLang,
                    onLanguageSelected = { code ->
                        viewModel.onEvent(OnboardingEvent.LanguageSelected(code))
                    },
                    variant = LanguagePickerVariant.ChipRow,
                    isLanguageDetectionActive = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
            }

            // Indicator Dots Row with spring animation
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 20.dp)
            ) {
                repeat(3) { index ->
                    val active = index == currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 28.dp else 8.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "dotWidth"
                    )
                    val slideAccent = if (isDark) slides[currentPage].accentColorDark else slides[currentPage].accentColor
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                color = if (active) slideAccent
                                else slideAccent.copy(alpha = 0.3f)
                            )
                    )
                }
            }

            // Next / Back / Get Started Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentPage > 0) {
                    MedSecondaryButton(
                        text = "Back",
                        onClick = { viewModel.onEvent(OnboardingEvent.PreviousPage) },
                        modifier = Modifier.weight(1f)
                    )
                }
                MedPrimaryButton(
                    text = if (currentPage == 2) "Get Started" else "Next",
                    onClick = {
                        if (currentPage == 2) {
                            viewModel.onEvent(OnboardingEvent.GetStarted)
                        } else {
                            viewModel.onEvent(OnboardingEvent.NextPage)
                        }
                    },
                    modifier = Modifier.weight(if (currentPage > 0) 1.6f else 1f)
                )
            }
        }
    }
}
