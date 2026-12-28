package com.dayarc.journal.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.dayarc.journal.R

// Theme-aware tokens: these screens follow Light/Dark/Sunlight like the rest
// of the app instead of pinning the light palette.
private val Paper: Color @Composable get() = MaterialTheme.colorScheme.background
private val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
private val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Clay: Color @Composable get() = MaterialTheme.colorScheme.primary
private val Hairline: Color @Composable get() = MaterialTheme.colorScheme.outline
private val CardWhite: Color @Composable get() = MaterialTheme.colorScheme.surface

/** Language offered on the welcome step. [code] is a BCP-47 tag for persistence. */
data class OnboardingLanguage(val code: String, val nativeName: String)

val DayarcOnboardingLanguages: List<OnboardingLanguage> = listOf(
    OnboardingLanguage("en", "English"),
    OnboardingLanguage("es", "Español"),
    OnboardingLanguage("pt", "Português"),
    OnboardingLanguage("de", "Deutsch"),
    OnboardingLanguage("fr", "Français"),
    OnboardingLanguage("hi", "हिन्दी"),
)

/** "What brings you here?" goals. Ids are stable keys for local storage. */
enum class OnboardingGoal(val id: String, val label: String) {
    CalmMind("calm_mind", "Calm my mind"),
    BuildRoutine("build_routine", "Build a routine"),
    SleepBetter("sleep_better", "Sleep better"),
    ThinkClearly("think_clearly", "Think clearly"),
    Gratitude("gratitude", "Practice gratitude"),
    HardSeason("hard_season", "A hard season"),
}

/**
 * One-screen onboarding: arc mark, headline, language, Continue.
 * Goals are no longer asked; [selectedGoals]/[onGoalToggled] stay in the
 * signature for call-site compatibility and are never invoked.
 *
 * @param serifFamily pass the app's Newsreader family; defaults to platform serif.
 * @param sansFamily pass the app's Inter family; defaults to platform sans.
 * @param onFinish called from Continue with the language already reported
 *   through [onLanguageSelected].
 * @param onSkip dignified, equal-weight skip (PRD \u00a78.1).
 */
@Composable
fun OnboardingScreen(
    selectedLanguageCode: String,
    onLanguageSelected: (OnboardingLanguage) -> Unit,
    @Suppress("UNUSED_PARAMETER") selectedGoals: Set<OnboardingGoal>,
    @Suppress("UNUSED_PARAMETER") onGoalToggled: (OnboardingGoal, Boolean) -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    languages: List<OnboardingLanguage> = DayarcOnboardingLanguages,
    serifFamily: FontFamily = FontFamily.Serif,
    sansFamily: FontFamily = FontFamily.SansSerif,
) {
    Surface(modifier = modifier.fillMaxSize(), color = Paper) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            DayArcMark(Modifier.size(width = 96.dp, height = 48.dp))
            Spacer(Modifier.height(32.dp))
            Text(
                "The still point of your day",
                fontFamily = serifFamily, fontSize = 32.sp, lineHeight = 36.sp,
                color = Ink, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(40.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(CardWhite)
                    .border(1.dp, Hairline, RoundedCornerShape(20.dp)),
            ) {
                languages.forEachIndexed { index, language ->
                    val selected = language.code == selectedLanguageCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onLanguageSelected(language) },
                            )
                            .semantics {
                                contentDescription =
                                    "${language.nativeName}${if (selected) ", selected" else ""}"
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            language.nativeName,
                            fontFamily = sansFamily, fontSize = 18.sp, color = Ink,
                            modifier = Modifier.weight(1f),
                        )
                        SelectionDot(selected = selected)
                    }
                    if (index < languages.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Hairline),
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
            PrimaryButton(text = "Continue", sansFamily = sansFamily, onClick = onFinish)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_skip), fontFamily = sansFamily, fontSize = 16.sp, color = Muted)
            }
        }
    }
}

@Composable
private fun SelectionDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) Clay else Color.Transparent)
            .border(1.4.dp, if (selected) Clay else Hairline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Canvas(Modifier.size(16.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.18f, size.height * 0.55f)
                    lineTo(size.width * 0.42f, size.height * 0.78f)
                    lineTo(size.width * 0.84f, size.height * 0.24f)
                }
                drawPath(path, Color.White, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            }
        }
    }
}

/** Signature Day Arc mark: arc + sun dot + horizon line. */
@Composable
private fun DayArcMark(modifier: Modifier = Modifier) {
    val clay = Clay
    Canvas(modifier.semantics { contentDescription = "Dayarc" }) {
        val strokeWidth = 2.4.dp.toPx()
        drawArc(
            color = clay,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.08f, size.height * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 1.5f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawCircle(clay, radius = 4.dp.toPx(), center = Offset(size.width / 2, size.height * 0.18f))
        drawLine(
            clay,
            Offset(0f, size.height * 0.94f),
            Offset(size.width, size.height * 0.94f),
            strokeWidth,
            StrokeCap.Round,
        )
    }
}

@Composable
private fun PrimaryButton(text: String, sansFamily: FontFamily, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Color.White),
    ) {
        Text(text, fontFamily = sansFamily, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
