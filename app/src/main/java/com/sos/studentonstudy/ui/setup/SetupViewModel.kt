package com.sos.studentonstudy.ui.setup

import android.app.Application
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.UserEntity
import com.sos.studentonstudy.data.local.expertiseList
import com.sos.studentonstudy.data.local.interestList
import com.sos.studentonstudy.data.repository.ALL_ROLES
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.ROLE_STUDENT
import com.sos.studentonstudy.ui.displayLinkedin
import com.sos.studentonstudy.ui.normalizeLinkedin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The setup steps after Sign Up, in order. [dot] is the highlighted progress dot (none on the last step). */
enum class SetupStep(val dot: Int?) {
    Role(0),
    ConnectLinkedin(1),
    LinkedinConnected(2),
    Profile(3),
    Expertise(4),
    Interests(5),
    Notifications(null)
}

internal const val MIN_EXPERTISE = 3

data class SetupUiState(
    val step: SetupStep = SetupStep.Role,
    val saving: Boolean = false,
    /** Error under the current step's form (save failed, too few subjects, …). */
    val error: String? = null,

    val role: String = ROLE_STUDENT,

    val linkedinInput: String = "",
    val linkedinInputError: String? = null,
    /** Full URL saved by "Connect"; null when the LinkedIn steps were skipped. */
    val connectedLinkedin: String? = null,

    val name: String = "",
    val nameError: String? = null,
    val university: String = "",
    val major: String = "",
    val experience: String = "",
    val profileLinkedin: String = "",
    val profileLinkedinError: String? = null,
    val photoPath: String? = null,

    val expertise: Set<String> = emptySet(),
    val expertiseQuery: String = "",

    val interests: Set<String> = emptySet()
)

/**
 * Drives the setup flow after Sign Up (Figma 05–11). Every step saves its answers through
 * [AuthRepository] before moving on, so leaving the app halfway keeps what was entered.
 */
@HiltViewModel
class SetupViewModel @Inject constructor(private val app: Application, private val auth: AuthRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState: StateFlow<SetupUiState> = _uiState.asStateFlow()

    private var user: UserEntity? = null
    private var prefilled = false

    init {
        viewModelScope.launch {
            auth.currentUser.collect { current ->
                user = current
                if (current != null && !prefilled) {
                    prefilled = true
                    prefill(current)
                }
            }
        }
    }

    private fun prefill(u: UserEntity) = _uiState.update {
        it.copy(
            role = u.role.takeIf { r -> r in ALL_ROLES } ?: it.role,
            name = it.name.ifEmpty { u.name },
            university = it.university.ifEmpty { u.university },
            major = it.major.ifEmpty { u.major },
            experience = it.experience.ifEmpty { u.experience },
            profileLinkedin = it.profileLinkedin.ifEmpty { if (u.linkedinUrl.isBlank()) "" else displayLinkedin(u.linkedinUrl) },
            linkedinInput = it.linkedinInput.ifEmpty { if (u.linkedinUrl.isBlank()) "" else displayLinkedin(u.linkedinUrl) },
            photoPath = it.photoPath ?: u.photoPath,
            expertise = it.expertise.ifEmpty { u.expertiseList().toSet() },
            interests = it.interests.ifEmpty { u.interestList().toSet() }
        )
    }

    /** Name shown on the "LinkedIn connected" card. */
    val currentName: String get() = _uiState.value.name.ifBlank { user?.name.orEmpty() }
    val currentMajor: String get() = _uiState.value.major.ifBlank { user?.major.orEmpty() }
    val currentUniversity: String get() = _uiState.value.university.ifBlank { user?.university.orEmpty() }

    private fun go(step: SetupStep) = _uiState.update { it.copy(step = step, error = null, saving = false) }

    /** System Back: previous step. Returns false on the first step so the caller lets the app handle it. */
    fun back(): Boolean {
        val state = _uiState.value
        val previous = when (state.step) {
            SetupStep.Role -> return false
            SetupStep.ConnectLinkedin -> SetupStep.Role
            SetupStep.LinkedinConnected -> SetupStep.ConnectLinkedin
            SetupStep.Profile -> if (state.connectedLinkedin != null) SetupStep.LinkedinConnected else SetupStep.ConnectLinkedin
            SetupStep.Expertise -> SetupStep.Profile
            SetupStep.Interests -> SetupStep.Expertise
            SetupStep.Notifications -> SetupStep.Interests
        }
        go(previous)
        return true
    }

    // Who are you?
    fun onRoleSelected(role: String) = _uiState.update { it.copy(role = role) }

    fun submitRole() = save(SetupStep.ConnectLinkedin) { auth.updateRole(_uiState.value.role) }

    // Connect LinkedIn
    fun onLinkedinInputChange(value: String) = _uiState.update { it.copy(linkedinInput = value, linkedinInputError = null, error = null) }

    fun connectLinkedin() {
        val url = normalizeLinkedin(_uiState.value.linkedinInput)
        if (url == null) {
            _uiState.update { it.copy(linkedinInputError = LINKEDIN_ERROR) }
            return
        }
        save(SetupStep.LinkedinConnected) {
            val u = user
            val ok = auth.updateProfile(u?.name ?: currentName, u?.major.orEmpty(), u?.university.orEmpty(), url)
            if (ok) _uiState.update { it.copy(connectedLinkedin = url, profileLinkedin = displayLinkedin(url)) }
            ok
        }
    }

    /** "Skip" on Connect LinkedIn jumps over both LinkedIn steps. */
    fun skipLinkedin() = go(SetupStep.Profile)

    fun continueAfterLinkedin() = go(SetupStep.Profile)

    // Complete your profile
    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null, error = null) }
    fun onUniversityChange(value: String) = _uiState.update { it.copy(university = value, error = null) }
    fun onMajorChange(value: String) = _uiState.update { it.copy(major = value, error = null) }
    fun onExperienceChange(value: String) = _uiState.update { it.copy(experience = value, error = null) }
    fun onProfileLinkedinChange(value: String) = _uiState.update { it.copy(profileLinkedin = value, profileLinkedinError = null, error = null) }

    fun submitProfile() {
        val state = _uiState.value
        val nameError = if (state.name.isBlank()) "Name is required" else null
        val linkedin = if (state.profileLinkedin.isBlank()) "" else normalizeLinkedin(state.profileLinkedin)
        val linkedinError = if (linkedin == null) LINKEDIN_ERROR else null
        if (nameError != null || linkedin == null) {
            _uiState.update { it.copy(nameError = nameError, profileLinkedinError = linkedinError) }
            return
        }
        save(SetupStep.Expertise) {
            val ok = auth.updateProfile(state.name.trim(), state.major.trim(), state.university.trim(), linkedin)
            if (ok) auth.updateExperience(state.experience.trim())
            ok
        }
    }

    /** Copies the picked image into app storage (the picker's Uri does not stay readable) and saves its path. */
    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(app.filesDir, "profile").apply { mkdirs() }
                    val target = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                    val input = app.contentResolver.openInputStream(uri) ?: error("Cannot open $uri")
                    input.use { stream -> target.outputStream().use { stream.copyTo(it) } }
                    // Keep only the newest photo.
                    dir.listFiles()?.filter { it != target }?.forEach { it.delete() }
                    target.absolutePath
                }.onFailure { Log.w(TAG, "Could not copy profile photo", it) }.getOrNull()
            }
            if (path == null) {
                _uiState.update { it.copy(error = "Could not load that photo. Try another one") }
            } else {
                auth.updatePhoto(path)
                _uiState.update { it.copy(photoPath = path, error = null) }
            }
        }
    }

    // Set your expertise
    fun onExpertiseQueryChange(value: String) = _uiState.update { it.copy(expertiseQuery = value) }

    fun toggleExpertise(subject: String) = _uiState.update {
        it.copy(expertise = if (subject in it.expertise) it.expertise - subject else it.expertise + subject, error = null)
    }

    fun submitExpertise() {
        val chosen = _uiState.value.expertise
        if (chosen.size < MIN_EXPERTISE) {
            _uiState.update { it.copy(error = "Choose at least 3 subjects") }
            return
        }
        // Keep the order of the subject list rather than the tap order.
        val ordered = EXPERTISE_GROUPS.flatMap { it.second }.filter { it in chosen } + chosen.filter { s -> EXPERTISE_GROUPS.none { s in it.second } }
        save(SetupStep.Interests) { auth.updateExpertise(ordered) }
    }

    // What do you want to learn?
    fun toggleInterest(category: String) = _uiState.update {
        it.copy(interests = if (category in it.interests) it.interests - category else it.interests + category)
    }

    fun submitInterests() {
        val chosen = _uiState.value.interests
        save(SetupStep.Notifications) { auth.updateInterests(INTEREST_CATEGORIES.map { it.name }.filter { it in chosen }); true }
    }

    /** Runs [block] (true = saved) and moves to [next], or shows an error and stays. */
    private fun save(next: SetupStep, block: suspend () -> Boolean) {
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            val ok = runCatching { block() }.onFailure { Log.w(TAG, "Setup step failed", it) }.getOrDefault(false)
            if (ok) go(next) else _uiState.update { it.copy(saving = false, error = "Could not save. Please try again") }
        }
    }

    companion object {
        private const val TAG = "SetupViewModel"
        internal const val LINKEDIN_ERROR = "Enter your LinkedIn profile link, e.g. linkedin.com/in/yourname"
    }
}

/** Subjects on "Set your expertise", grouped as in the Figma. */
internal val EXPERTISE_GROUPS: List<Pair<String, List<String>>> = listOf(
    "Design" to listOf("UI/UX", "Figma", "Graphic Design", "Illustration", "Branding"),
    "Programming" to listOf("React", "Python", "Web Development", "Database"),
    "Academic" to listOf("Statistics", "Calculus", "Physics", "Academic Writing"),
    "Career" to listOf("CV Review", "Interview Prep", "Portfolio")
)

internal data class InterestCategory(val name: String, val helpers: Int)

/** Categories on "What do you want to learn?" with the helper counts from the Figma. */
internal val INTEREST_CATEGORIES = listOf(
    InterestCategory("Design", 140),
    InterestCategory("Programming", 210),
    InterestCategory("Mathematics", 95),
    InterestCategory("Science", 80),
    InterestCategory("Languages", 60),
    InterestCategory("Business", 45),
    InterestCategory("Career", 70),
    InterestCategory("Writing", 50)
)
