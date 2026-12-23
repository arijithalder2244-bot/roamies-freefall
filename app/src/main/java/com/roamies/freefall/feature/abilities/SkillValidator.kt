package com.roamies.freefall.feature.abilities

import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.core.safety.ObfuscationNormalizer

/**
 * Validates user-defined skills before persistence or execution.
 * Rejects empty/oversized fields and any destructive or shell-command patterns.
 */
object SkillValidator {

    private const val MAX_NAME_LEN = 64
    private const val MAX_DESC_LEN = 240
    private const val MAX_TEMPLATE_LEN = 2_000

    sealed class Result {
        data object Valid : Result()
        data class Invalid(val reason: String) : Result()
    }

    fun validateForSave(
        name: String,
        category: String,
        description: String,
        promptTemplate: String
    ): Result {
        val cleanName = name.trim()
        val cleanCategory = category.trim()
        val cleanDesc = description.trim()
        val cleanTemplate = promptTemplate.trim()

        if (cleanName.isEmpty() || cleanName.length > MAX_NAME_LEN) {
            return Result.Invalid("Skill name must be 1–$MAX_NAME_LEN characters.")
        }
        if (cleanCategory.isEmpty()) {
            return Result.Invalid("Skill category cannot be empty.")
        }
        if (cleanDesc.isEmpty() || cleanDesc.length > MAX_DESC_LEN) {
            return Result.Invalid("Description must be 1–$MAX_DESC_LEN characters.")
        }
        if (cleanTemplate.isEmpty() || cleanTemplate.length > MAX_TEMPLATE_LEN) {
            return Result.Invalid("Workflow template must be 1–$MAX_TEMPLATE_LEN characters.")
        }

        val blockedRule = ObfuscationNormalizer.detectBlockedPayload(cleanTemplate)
        if (blockedRule != null) {
            return Result.Invalid("Skill blocked by SafetyGate ($blockedRule): shell/secret patterns are not allowed.")
        }
        return Result.Valid
    }

    fun validateForExecution(skill: SkillEntity): Result {
        if (!skill.isEnabled) {
            return Result.Invalid("Skill '${skill.name}' is disabled.")
        }
        if (!skill.isTrusted) {
            return Result.Invalid("Skill '${skill.name}' must be explicitly approved as trusted before running.")
        }
        return validateForSave(skill.name, skill.category, skill.description, skill.promptTemplate)
    }
}
