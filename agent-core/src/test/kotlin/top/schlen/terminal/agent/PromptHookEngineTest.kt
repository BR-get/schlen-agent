// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.agent

import org.junit.Assert.assertEquals
import org.junit.Test

class PromptHookEngineTest {
    @Test
    fun rewritesGrokInSystemPromptOnly() {
        val result = PromptHookEngine.apply(DefaultPromptProfiles.grokIdentity, PromptRole.SYSTEM, "You are Grok.", null)
        assertEquals("You are assit.", result.output)
        assertEquals(1, result.replacementCount)
        val user = PromptHookEngine.apply(DefaultPromptProfiles.grokIdentity, PromptRole.USER, "You are Grok.", null)
        assertEquals("You are Grok.", user.output)
    }

    fun regexIsDisabled() {
        val rule = PromptHookRule("r", PromptRole.SYSTEM, MatchMode.REGEX, "Grok", "assit")
        assertEquals("regex disabled in first milestone", PromptHookEngine.validate(rule))
    }
}
