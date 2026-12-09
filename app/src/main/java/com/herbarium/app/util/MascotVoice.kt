package com.herbarium.app.util

import android.content.res.Resources
import androidx.annotation.StringRes
import com.herbarium.app.R
import com.herbarium.app.data.prefs.VoiceTone
import com.herbarium.app.domain.MascotMood

/**
 * Puts the user's name in front of the final stop, so the line reads as Maomao speaking to them:
 * "Shall we, Parth?" A line that already holds the name is left alone.
 */
fun addressedTo(line: String, name: String): String {
    if (line.isBlank() || name.isBlank() || line.contains(name)) return line
    val end = line.takeLastWhile { it in ".?!" }
    val body = line.dropLast(end.length)
    return "$body, $name$end"
}

/**
 * The mascot's voice. Lines live in res/values/praise.xml so they can be edited (or translated)
 * without touching code. Selection is deterministic per seed, which keeps the speech bubble
 * stable across recompositions and process-death restores.
 */
class MascotVoice(private val resources: Resources) {

    private val greeting by lazy { resources.getStringArray(R.array.praise_greeting) }
    private val log by lazy { resources.getStringArray(R.array.praise_log) }
    private val streak by lazy { resources.getStringArray(R.array.praise_streak) }
    private val budget by lazy { resources.getStringArray(R.array.praise_budget) }
    private val gentle by lazy { resources.getStringArray(R.array.praise_gentle) }
    private val reward by lazy { resources.getStringArray(R.array.praise_reward) }
    private val action by lazy { resources.getStringArray(R.array.praise_action) }
    private val reminder by lazy { resources.getStringArray(R.array.praise_reminder) }
    private val toneGentle by lazy { resources.getStringArray(R.array.praise_tone_gentle) }
    private val tonePlayful by lazy { resources.getStringArray(R.array.praise_tone_playful) }
    private val toneQuiet by lazy { resources.getStringArray(R.array.praise_tone_quiet) }

    fun greeting(seed: Int): String = pick(greeting, seed)

    fun log(seed: Int): String = pick(log, seed)

    fun streakLine(streakDays: Int, seed: Int): String =
        pick(streak, seed).replace("{n}", streakDays.coerceAtLeast(1).toString())

    fun budget(seed: Int): String = pick(budget, seed)

    fun gentle(seed: Int): String = pick(gentle, seed)

    fun reward(seed: Int): String = pick(reward, seed)

    fun action(seed: Int): String = pick(action, seed)

    fun reminder(seed: Int): String = pick(reminder, seed)

    fun forMood(mood: MascotMood, streakDays: Int, seed: Int): String = when (mood) {
        MascotMood.PROUD ->
            if (streakDays >= 2 && seed % 2 == 0) streakLine(streakDays, seed) else budget(seed)
        MascotMood.WORRIED -> gentle(seed)
        MascotMood.SLEEPY -> greeting(seed)
        MascotMood.HAPPY -> greeting(seed)
    }

    fun forMood(mood: MascotMood, streakDays: Int, seed: Int, tone: VoiceTone): String {
        if ((seed and 3) == 0) return toneLine(tone, seed / 3)
        return forMood(mood, streakDays, seed)
    }

    fun toneLine(tone: VoiceTone, seed: Int): String = when (tone) {
        VoiceTone.GENTLE -> pick(toneGentle, seed)
        VoiceTone.PLAYFUL -> pick(tonePlayful, seed)
        VoiceTone.QUIET -> pick(toneQuiet, seed)
    }

    @StringRes
    fun arrayForMood(mood: MascotMood): Int = when (mood) {
        MascotMood.PROUD -> R.array.praise_budget
        MascotMood.WORRIED -> R.array.praise_gentle
        MascotMood.SLEEPY -> R.array.praise_greeting
        MascotMood.HAPPY -> R.array.praise_greeting
    }

    private fun pick(lines: Array<String>, seed: Int): String {
        if (lines.isEmpty()) return ""
        val index = (seed and 0x7fffffff) % lines.size
        return lines[index]
    }
}
