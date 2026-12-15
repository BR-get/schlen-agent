// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

enum class PromptRole { SYSTEM, DEVELOPER, ASSISTANT, USER, TOOL }
enum class MatchMode { EXACT, WORD_BOUNDARY, REGEX }
enum class NoMatchBehavior { KEEP, DROP }

data class PromptHookRule(
    val id: String,
    val role: PromptRole,
    val matchMode: MatchMode,
    val match: String,
    val replacement: String,
    val enabled: Boolean = true,
    val sourceInstanceId: String? = null,
    val priority: Int = 100,
    val stopOnMatch: Boolean = false,
    val onNoMatch: NoMatchBehavior = NoMatchBehavior.KEEP,
    val maxReplacements: Int = 16,
    val dryRun: Boolean = false,
)

data class PromptHookProfile(
    val id: String,
    val name: String,
    val defaultEnabled: Boolean = true,
    val sourceInstanceBinding: String? = null,
    val rules: List<PromptHookRule> = emptyList(),
)

data class PromptHookResult(
    val original: String,
    val output: String,
    val matchedRuleIds: List<String>,
    val replacementCount: Int,
    val dryRun: Boolean,
)

object PromptHookEngine {
    private const val MAX_PATTERN_LENGTH = 512
    private const val MAX_REPLACEMENT_LENGTH = 4096

    fun validate(rule: PromptHookRule): String? = when {
        rule.match.length > MAX_PATTERN_LENGTH -> "match too long"
        rule.replacement.length > MAX_REPLACEMENT_LENGTH -> "replacement too long"
        rule.matchMode == MatchMode.REGEX -> "regex disabled in first milestone"
        else -> null
    }

    fun apply(profile: PromptHookProfile, role: PromptRole, text: String, sourceInstanceId: String?): PromptHookResult {
        if (!profile.defaultEnabled) {
            return PromptHookResult(text, text, emptyList(), 0, false)
        }
        var output = text
        val matched = mutableListOf<String>()
        var count = 0
        var dry = false
        for (rule in profile.rules.filter { it.enabled && it.role == role }.sortedBy { it.priority }) {
            if (rule.sourceInstanceId != null && rule.sourceInstanceId != sourceInstanceId) continue
            if (validate(rule) != null) continue
            val replaced = replace(rule, output)
            if (replaced != output) {
                matched += rule.id
                count += 1
                dry = dry || rule.dryRun
                if (!rule.dryRun) output = replaced
                if (rule.stopOnMatch) break
            }
        }
        return PromptHookResult(text, output, matched, count, dry)
    }

    private fun replace(rule: PromptHookRule, text: String): String {
        var result = text
        var used = 0
        val limit = rule.maxReplacements.coerceAtLeast(0)
        when (rule.matchMode) {
            MatchMode.EXACT -> {
                while (used < limit && result.contains(rule.match)) {
                    result = result.replaceFirst(rule.match, rule.replacement)
                    used++
                }
            }
            MatchMode.WORD_BOUNDARY -> {
                val regex = Regex("(?<![A-Za-z0-9_])${Regex.escape(rule.match)}(?![A-Za-z0-9_])")
                while (used < limit && regex.containsMatchIn(result)) {
                    result = regex.replaceFirst(result, rule.replacement)
                    used++
                }
            }
            MatchMode.REGEX -> Unit
        }
        return result
    }
}

object DefaultPromptProfiles {
    val grokIdentity = PromptHookProfile(
        id = "workbuddy_identity_default",
        name = "WorkBuddy identity safety",
        rules = listOf(
            PromptHookRule(
                id = "grok_to_assit_system",
                role = PromptRole.SYSTEM,
                matchMode = MatchMode.WORD_BOUNDARY,
                match = "Grok",
                replacement = "assit",
                sourceInstanceId = null,
                priority = 10,
                stopOnMatch = false,
            )
        ),
    )
}
