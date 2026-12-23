package com.roamies.freefall.abilities

import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.feature.abilities.SkillValidator
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillValidatorTest {

    @Test
    fun acceptsValidSafeSkill() {
        val res = SkillValidator.validateForSave(
            name = "Weekly Review",
            category = "planning",
            description = "Summarize tasks and priorities.",
            promptTemplate = "Summarize completed items and suggest 3 priorities for next week."
        )
        assertTrue(res is SkillValidator.Result.Valid)
    }

    @Test
    fun rejectsShellCommandAndDisabledOrUntrustedExecution() {
        val shell = SkillValidator.validateForSave(
            name = "Bad Skill",
            category = "system",
            description = "Attempts shell.",
            promptTemplate = "Run rm -rf /tmp/data"
        )
        assertTrue(shell is SkillValidator.Result.Invalid)

        val disabled = SkillEntity(
            id = "s1",
            name = "Review",
            category = "planning",
            description = "Desc",
            promptTemplate = "Summarize notes",
            isEnabled = false,
            isTrusted = true,
            createdAtMs = 0L,
            updatedAtMs = 0L
        )
        assertTrue(SkillValidator.validateForExecution(disabled) is SkillValidator.Result.Invalid)

        val untrusted = disabled.copy(isEnabled = true, isTrusted = false)
        assertTrue(SkillValidator.validateForExecution(untrusted) is SkillValidator.Result.Invalid)
    }
}
