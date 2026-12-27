package com.dayarc.journal.ui.onboarding

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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

// Dayarc design tokens (design-international v2). Lead may map these onto the
// app theme; kept private so this file is drop-in with no other dependencies.
private val Paper = Color(0xFFFAF6EF)
private val Ink = Color(0xFF23201B)
private val Muted = Color(0xFF6E675C)
private val Clay = Color(0xFFB4552D)
private val Hairline = Color(0xFFE7DECF)
private val CardWhite = Color.White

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
 * Two-step onboarding matching designs 07 (welcome + language) and
 * 08 (questions). State is hoisted: the caller owns [selectedLanguageCode]
 * and [selectedGoals]; this composable only owns the current step.
 *
 * @param serifFamily pass the app's Newsreader family; defaults to platform serif.
 * @param sansFamily pass the app's Inter family; defaults to platform sans.
 * @param onFinish called from the final Continue with the chosen values
 *   already reported through the change callbacks.
 * @param onSkip dignified, equal-weight skip from either step (PRD §8.1).
 */
@Composable
fun OnboardingScreen(
    selectedLanguageCode: String,
    onLanguageSelected: (OnboardingLanguage) -> Unit,
    selectedGoals: Set<OnboardingGoal>,
    onGoalToggled: (OnboardingGoal, Boolean) -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    languages: List<OnboardingLanguage> = DayarcOnboardingLanguages,
    serifFamily: FontFamily = FontFamily.Serif,
    sansFamily: FontFamily = FontFamily.SansSerif,
) {
    var step by rememberSaveable { mutableIntStateOf(0) } // 0 = language, 1 = goals
    Surface(modifier = modifier.fillMaxSize(), color = Paper) {
        if (step == 0) {
            WelcomeLanguageStep(
                languages = languages,
                selectedLanguageCode = selectedLanguageCode,
                onLanguageSelected = onLanguageSelected,
                onContinue = { step = 1 },
                onSkip = onSkip,
                serifFamily = serifFamily,
                sansFamily = sansFamily,
            )
        } else {
            GoalsStep(
                selectedGoals = selectedGoals,
                onGoalToggled = onGoalToggled,
                onBack = { step = 0 },
                onContinue = onFinish,
                onSkip = onSkip,
                serifFamily = serifFamily,
                sansFamily = sansFamily,
            )
        }
    }
}

@Composable
private fun WelcomeLanguageStep(
    languages: List<OnboardingLanguage>,
    selectedLanguageCode: String,
    onLanguageSelected: (OnboardingLanguage) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(28.dp))
        DayArcMark(Modifier.size(width = 64.dp, height = 32.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "Dayarc",
            fontFamily = serifFamily, fontSize = 40.sp, fontWeight = FontWeight.SemiBold,
            color = Ink,
        )
        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(48.dp))
        Text(
            "The still point of your day",
            fontFamily = serifFamily, fontSize = 32.sp, lineHeight = 36.sp,
            color = Ink, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "A three-minute ritual, morning to evening",
            fontFamily = sansFamily, fontSize = 17.sp, lineHeight = 24.sp,
            color = Muted, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardWhite)
                .border(1.dp, Hairline, RoundedCornerShape(16.dp)),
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

        Spacer(Modifier.height(40.dp))
        PrimaryButton(text = "Continue", sansFamily = sansFamily, onClick = onContinue)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Skip for now", fontFamily = sansFamily, fontSize = 16.sp, color = Muted)
        }
        Text(
            "Your journal stays on this phone",
            fontFamily = sansFamily, fontSize = 14.sp, lineHeight = 20.sp,
            color = Muted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GoalsStep(
    selectedGoals: Set<OnboardingGoal>,
    onGoalToggled: (OnboardingGoal, Boolean) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onBack)
                    .semantics { contentDescription = "Back" },
                contentAlignment = Alignment.Center,
            ) {
                Text("‹", fontFamily = sansFamily, fontSize = 30.sp, color = Ink)
            }
            // Progress: step 2 of 2 in this module (language was step 1).
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 24.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Hairline)
                    .semantics { contentDescription = "Step 2 of 2" },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.66f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Clay),
                )
            }
            TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.common_skip), fontFamily = sansFamily, fontSize = 17.sp, color = Muted)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "GETTING TO KNOW YOU",
            fontFamily = sansFamily, fontSize = 13.sp, color = Muted,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "What brings you here?",
            fontFamily = serifFamily, fontSize = 36.sp, lineHeight = 40.sp, color = Ink,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Choose any that fit. You can change this later.",
            fontFamily = sansFamily, fontSize = 17.sp, lineHeight = 24.sp, color = Muted,
        )
        Spacer(Modifier.height(28.dp))

        val goals = OnboardingGoal.entries
        goals.chunked(2).forEach { rowGoals ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                rowGoals.forEach { goal ->
                    GoalCard(
                        goal = goal,
                        selected = goal in selectedGoals,
                        onToggle = { checked -> onGoalToggled(goal, checked) },
                        sansFamily = sansFamily,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowGoals.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
        }

        Spacer(Modifier.height(28.dp))
        PrimaryButton(text = "Continue", sansFamily = sansFamily, onClick = onContinue)
        Spacer(Modifier.height(12.dp))
        Text(
            "Your answers stay on this phone.",
            fontFamily = sansFamily, fontSize = 14.sp, color = Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun GoalCard(
    goal: OnboardingGoal,
    selected: Boolean,
    onToggle: (Boolean) -> Unit,
    sansFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .heightIn(min = 128.dp)
            .clip(shape)
            .background(if (selected) Color(0xFFF3EDE2) else CardWhite)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Ink else Hairline,
                shape = shape,
            )
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = onToggle)
            .semantics {
                contentDescription = "${goal.label}${if (selected) ", selected" else ""}"
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        GoalGlyph(goal = goal, tint = if (selected) Ink else Muted)
        Spacer(Modifier.height(28.dp))
        Text(
            goal.label,
            fontFamily = sansFamily, fontSize = 17.sp, lineHeight = 22.sp, color = Ink,
        )
    }
}

/** Minimal line glyphs drawn on Canvas — no icon-font dependency. */
@Composable
private fun GoalGlyph(goal: OnboardingGoal, tint: Color) {
    Canvas(Modifier.size(28.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        when (goal) {
            OnboardingGoal.CalmMind -> { // seated figure: head + crossed base
                drawCircle(tint, radius = w * 0.10f, center = Offset(w / 2, h * 0.22f))
                drawLine(tint, Offset(w / 2, h * 0.38f), Offset(w / 2, h * 0.68f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.18f, h * 0.88f), Offset(w * 0.82f, h * 0.88f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.18f, h * 0.88f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.70f, h * 0.68f), Offset(w * 0.82f, h * 0.88f), stroke.width, StrokeCap.Round)
            }
            OnboardingGoal.BuildRoutine -> { // calendar
                drawRect(tint, Offset(w * 0.12f, h * 0.18f), androidx.compose.ui.geometry.Size(w * 0.76f, h * 0.70f), style = stroke)
                drawLine(tint, Offset(w * 0.12f, h * 0.38f), Offset(w * 0.88f, h * 0.38f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.32f, h * 0.08f), Offset(w * 0.32f, h * 0.26f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.68f, h * 0.08f), Offset(w * 0.68f, h * 0.26f), stroke.width, StrokeCap.Round)
            }
            OnboardingGoal.SleepBetter -> { // crescent moon
                val path = Path().apply {
                    moveTo(w * 0.78f, h * 0.12f)
                    cubicTo(w * 0.40f, h * 0.20f, w * 0.16f, h * 0.48f, w * 0.24f, h * 0.74f)
                    cubicTo(w * 0.30f, h * 0.94f, w * 0.58f, h * 1.0f, w * 0.82f, h * 0.86f)
                    cubicTo(w * 0.58f, h * 0.82f, w * 0.44f, h * 0.64f, w * 0.48f, h * 0.42f)
                    cubicTo(w * 0.52f, h * 0.24f, w * 0.64f, h * 0.14f, w * 0.78f, h * 0.12f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            OnboardingGoal.ThinkClearly -> { // light bulb
                drawCircle(tint, radius = w * 0.30f, center = Offset(w / 2, h * 0.40f), style = stroke)
                drawLine(tint, Offset(w * 0.38f, h * 0.78f), Offset(w * 0.62f, h * 0.78f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.42f, h * 0.92f), Offset(w * 0.58f, h * 0.92f), stroke.width, StrokeCap.Round)
            }
            OnboardingGoal.Gratitude -> { // heart
                val path = Path().apply {
                    moveTo(w / 2, h * 0.88f)
                    cubicTo(w * 0.08f, h * 0.58f, w * 0.10f, h * 0.22f, w * 0.32f, h * 0.16f)
                    cubicTo(w * 0.44f, h * 0.13f, w / 2, h * 0.22f, w / 2, h * 0.30f)
                    cubicTo(w / 2, h * 0.22f, w * 0.56f, h * 0.13f, w * 0.68f, h * 0.16f)
                    cubicTo(w * 0.90f, h * 0.22f, w * 0.92f, h * 0.58f, w / 2, h * 0.88f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            OnboardingGoal.HardSeason -> { // mountains
                val path = Path().apply {
                    moveTo(w * 0.06f, h * 0.82f)
                    lineTo(w * 0.38f, h * 0.34f)
                    lineTo(w * 0.56f, h * 0.58f)
                    lineTo(w * 0.70f, h * 0.42f)
                    lineTo(w * 0.94f, h * 0.82f)
                    close()
                }
                drawPath(path, tint, style = stroke)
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
    Canvas(modifier.semantics { contentDescription = "Dayarc" }) {
        val strokeWidth = 2.4.dp.toPx()
        drawArc(
            color = Clay,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.08f, size.height * 0.18f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 1.5f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawCircle(Clay, radius = 4.dp.toPx(), center = Offset(size.width / 2, size.height * 0.18f))
        drawLine(
            Clay,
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
            .heightIn(min = 60.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Clay, contentColor = Color.White),
    ) {
        Text(text, fontFamily = sansFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}
