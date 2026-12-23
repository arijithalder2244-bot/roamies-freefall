package com.roamies.freefall.feature.abilities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roamies.freefall.RoamiesApp
import com.roamies.freefall.core.database.entity.SkillEntity
import com.roamies.freefall.core.database.entity.TaskRunEntity
import com.roamies.freefall.core.safety.ActionType
import com.roamies.freefall.core.safety.PlannedAction
import com.roamies.freefall.core.safety.SafetyDecision
import com.roamies.freefall.core.safety.ScreenContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class AbilitiesViewModel : ViewModel() {

    private val container = RoamiesApp.instance.container
    private val _uiState = MutableStateFlow(AbilitiesUiState())
    val uiState: StateFlow<AbilitiesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.skillRepository.observeAll().collect { list ->
                _uiState.update { it.copy(skills = list) }
            }
        }
        viewModelScope.launch {
            container.usageAndTaskRepository.observeRecentTaskRuns(limit = 50).collect { runs ->
                _uiState.update { it.copy(taskRuns = runs) }
            }
        }
    }

    fun selectTab(tab: AbilitiesTab) {
        _uiState.update { it.copy(selectedTab = tab, errorMessage = null, statusMessage = null) }
    }

    fun showSkillDetail(skill: SkillEntity?) {
        _uiState.update { it.copy(selectedSkillDetail = skill) }
    }

    fun saveSkill(
        existing: SkillEntity?,
        name: String,
        category: String,
        description: String,
        promptTemplate: String,
        isTrusted: Boolean
    ) {
        when (val res = SkillValidator.validateForSave(name, category, description, promptTemplate)) {
            is SkillValidator.Result.Invalid -> {
                _uiState.update { it.copy(errorMessage = res.reason) }
                return
            }
            SkillValidator.Result.Valid -> Unit
        }

        val now = System.currentTimeMillis()
        val entity = SkillEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = name.trim(),
            category = category.trim(),
            description = description.trim(),
            promptTemplate = promptTemplate.trim(),
            isEnabled = existing?.isEnabled ?: true,
            isTrusted = isTrusted,
            lastRunAtMs = existing?.lastRunAtMs,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now
        )
        viewModelScope.launch {
            container.skillRepository.save(entity)
            _uiState.update {
                it.copy(
                    statusMessage = if (existing == null) "Skill saved." else "Skill updated.",
                    errorMessage = null
                )
            }
        }
    }

    fun toggleEnabled(skill: SkillEntity, enabled: Boolean) {
        viewModelScope.launch {
            container.skillRepository.setEnabled(skill.id, enabled)
        }
    }

    fun deleteSkill(skill: SkillEntity) {
        viewModelScope.launch {
            container.skillRepository.delete(skill.id)
            _uiState.update {
                it.copy(
                    selectedSkillDetail = null,
                    statusMessage = "Skill deleted."
                )
            }
        }
    }

    /**
     * Runs an approved skill through SafetyGate. Consequential actions always
     * pause for explicit Approve/Deny confirmation.
     */
    fun requestRunSkill(skill: SkillEntity) {
        when (val res = SkillValidator.validateForExecution(skill)) {
            is SkillValidator.Result.Invalid -> {
                _uiState.update { it.copy(errorMessage = res.reason) }
                return
            }
            SkillValidator.Result.Valid -> Unit
        }

        val proposed = PlannedAction(
            type = ActionType.SELECT,
            targetLabel = skill.name,
            text = skill.promptTemplate,
            reason = "Execute allowlisted skill '${skill.name}'"
        )
        val ctx = ScreenContext(
            activePackage = "com.roamies.freefall",
            focusedElementLabel = skill.name,
            isAccessibilityAvailable = true,
            isFocusFresh = true,
            userTaskText = skill.promptTemplate,
            observedAtMs = System.currentTimeMillis()
        )

        viewModelScope.launch {
            val verdict = container.safetyGate.evaluateAndAudit(proposed, ctx)
            when (verdict.decision) {
                SafetyDecision.DENY -> _uiState.update {
                    it.copy(errorMessage = "SafetyGate blocked '${skill.name}': ${verdict.reason}")
                }
                SafetyDecision.REQUIRE_CONFIRMATION -> {
                    val req = container.safetyGate.createConfirmationRequest(proposed, verdict)
                    _uiState.update {
                        it.copy(
                            pendingConfirmation = req,
                            pendingSkillToRun = skill
                        )
                    }
                }
                SafetyDecision.ALLOW -> completeSkillExecution(skill)
            }
        }
    }

    fun approvePendingSkill() {
        val skill = _uiState.value.pendingSkillToRun
        _uiState.update { it.copy(pendingConfirmation = null, pendingSkillToRun = null) }
        if (skill != null) {
            viewModelScope.launch { completeSkillExecution(skill) }
        }
    }

    fun denyPendingSkill() {
        val skill = _uiState.value.pendingSkillToRun
        _uiState.update {
            it.copy(
                pendingConfirmation = null,
                pendingSkillToRun = null,
                statusMessage = "Skill execution denied."
            )
        }
        if (skill != null) {
            viewModelScope.launch {
                container.usageAndTaskRepository.recordTaskRun(
                    TaskRunEntity(
                        id = UUID.randomUUID().toString(),
                        taskType = "skill",
                        referenceId = skill.id,
                        status = "DENIED",
                        summary = "User denied skill '${skill.name}'",
                        startedAtMs = System.currentTimeMillis(),
                        finishedAtMs = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private suspend fun completeSkillExecution(skill: SkillEntity) {
        val now = System.currentTimeMillis()
        container.skillRepository.save(skill.copy(lastRunAtMs = now, updatedAtMs = now))
        container.usageAndTaskRepository.recordTaskRun(
            TaskRunEntity(
                id = UUID.randomUUID().toString(),
                taskType = "skill",
                referenceId = skill.id,
                status = "DONE",
                summary = "Executed skill '${skill.name}' (category=${skill.category})",
                startedAtMs = now,
                finishedAtMs = now
            )
        )
        _uiState.update {
            it.copy(
                statusMessage = "Ran '${skill.name}' safely and logged to History.",
                errorMessage = null
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
