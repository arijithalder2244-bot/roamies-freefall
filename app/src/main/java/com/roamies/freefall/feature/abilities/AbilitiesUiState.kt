package com.roamies.freefall.feature.abilities

import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.core.database.entity.TaskRunEntity
import com.roamies.freefall.core.safety.ConfirmationRequest

enum class AbilitiesTab(val label: String) {
    SKILLS("Skills"),
    HISTORY("History")
}

data class AbilitiesUiState(
    val selectedTab: AbilitiesTab = AbilitiesTab.SKILLS,
    val skills: List<SkillEntity> = emptyList(),
    val taskRuns: List<TaskRunEntity> = emptyList(),
    val selectedSkillDetail: SkillEntity? = null,
    val pendingConfirmation: ConfirmationRequest? = null,
    val pendingSkillToRun: SkillEntity? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)
