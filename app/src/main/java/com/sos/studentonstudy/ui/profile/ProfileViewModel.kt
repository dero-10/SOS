package com.sos.studentonstudy.ui.profile

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.AppLanguage
import com.sos.studentonstudy.data.AppSettings
import com.sos.studentonstudy.data.FontSize
import com.sos.studentonstudy.data.ThemeMode
import com.sos.studentonstudy.data.local.TransactionEntity
import com.sos.studentonstudy.data.local.UserEntity
import com.sos.studentonstudy.data.repository.ALL_ROLES
import com.sos.studentonstudy.data.repository.AuthRepository
import com.sos.studentonstudy.data.repository.ROLE_STUDENT
import com.sos.studentonstudy.data.repository.Reputation
import com.sos.studentonstudy.data.repository.isHelperRole
import com.sos.studentonstudy.ui.displayLinkedin
import com.sos.studentonstudy.ui.formatIdr
import com.sos.studentonstudy.ui.normalizeLinkedin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileForm(
    val name: String = "",
    val major: String = "",
    val university: String = "",
    val linkedin: String = "",
    val experience: String = "",
    val nameError: String? = null,
    val linkedinError: String? = null
)

enum class BalanceAction(val title: String, val confirm: String) {
    Withdraw("Withdraw", "Withdraw"),
    BuyCredits("Buy Credits", "Buy")
}

/** Amount prompt for Withdraw / Buy Credits; [amount] is the digits the user typed. */
data class BalanceDialog(val action: BalanceAction, val amount: String = "", val error: String? = null)

/** Role picker on the profile; [role] is the option currently selected in the dialog. */
data class RoleDialog(val role: String, val saving: Boolean = false, val error: String? = null)

/** Connect LinkedIn prompt; [link] is what the user typed. */
data class LinkedinDialog(val link: String = "", val error: String? = null)

data class ProfileUiState(
    val user: UserEntity? = null,
    /** Non-null while the user is editing their profile. */
    val form: ProfileForm? = null,
    val message: String? = null,
    val confirmLogout: Boolean = false,
    val balanceDialog: BalanceDialog? = null,
    val linkedinDialog: LinkedinDialog? = null,
    val roleDialog: RoleDialog? = null
)

private data class LocalState(
    val form: ProfileForm? = null,
    val message: String? = null,
    val confirmLogout: Boolean = false,
    val balanceDialog: BalanceDialog? = null,
    val linkedinDialog: LinkedinDialog? = null,
    val roleDialog: RoleDialog? = null
)

/** Profile, Language, Display Setting and Balance all share this ViewModel. */
@HiltViewModel
class ProfileViewModel @Inject constructor(private val auth: AuthRepository, private val settings: AppSettings) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settings.themeMode
    val fontSize: StateFlow<FontSize> = settings.fontSize
    val language: StateFlow<AppLanguage> = settings.language
    fun setThemeMode(value: ThemeMode) = settings.setThemeMode(value)
    fun setFontSize(value: FontSize) = settings.setFontSize(value)
    fun setLanguage(value: AppLanguage) = settings.setLanguage(value)

    /** Newest first as the repository returns them; null until the first load. */
    val transactions: StateFlow<List<TransactionEntity>?> =
        auth.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val local = MutableStateFlow(LocalState())

    private val _reputation = MutableStateFlow<Reputation?>(null)
    /** Profile → Reputation; null while loading or when it could not be loaded. */
    val reputation: StateFlow<Reputation?> = _reputation

    /** Reloads Reputation (called whenever the Profile tab is shown, since rewards can arrive at any time). */
    fun refreshReputation() {
        viewModelScope.launch {
            auth.refreshWallet()
            _reputation.value = auth.reputation()
        }
    }

    val uiState: StateFlow<ProfileUiState> = combine(auth.currentUser, local) { user, local ->
        ProfileUiState(user, local.form, local.message, local.confirmLogout, local.balanceDialog, local.linkedinDialog, local.roleDialog)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun startEditing() {
        val user = uiState.value.user ?: return
        local.update {
            it.copy(form = ProfileForm(user.name, user.major, user.university, displayLinkedin(user.linkedinUrl), user.experience))
        }
    }

    fun cancelEditing() = local.update { it.copy(form = null) }
    fun onNameChange(value: String) = updateForm { it.copy(name = value.take(NAME_MAX), nameError = null) }
    fun onMajorChange(value: String) = updateForm { it.copy(major = value.take(FIELD_MAX)) }
    fun onUniversityChange(value: String) = updateForm { it.copy(university = value.take(FIELD_MAX)) }
    fun onLinkedinChange(value: String) = updateForm { it.copy(linkedin = value.take(URL_MAX), linkedinError = null) }
    fun onExperienceChange(value: String) = updateForm { it.copy(experience = value.take(EXPERIENCE_MAX)) }

    fun save() {
        val current = local.value.form ?: return
        val linkedin = current.linkedin.trim()
        val url = if (linkedin.isEmpty()) "" else normalizeLinkedin(linkedin)
        val nameError = if (current.name.isBlank()) "Name is required" else null
        val linkedinError = if (url == null) LINKEDIN_ERROR else null
        if (nameError != null || url == null) {
            updateForm { it.copy(nameError = nameError, linkedinError = linkedinError) }
            return
        }
        viewModelScope.launch {
            val saved = auth.updateProfile(current.name, current.major, current.university, url)
            if (saved && current.experience.trim() != uiState.value.user?.experience.orEmpty()) {
                auth.updateExperience(current.experience)
            }
            local.update {
                if (saved) it.copy(form = null, message = "Profile saved")
                else it.copy(message = "Could not save your profile. Check your connection and try again")
            }
        }
    }

    fun openLinkedinDialog() {
        val saved = uiState.value.user?.linkedinUrl.orEmpty()
        local.update { it.copy(linkedinDialog = LinkedinDialog(if (saved.isBlank()) "" else displayLinkedin(saved))) }
    }

    fun dismissLinkedinDialog() = local.update { it.copy(linkedinDialog = null) }

    fun onLinkedinDialogChange(value: String) = local.update {
        it.copy(linkedinDialog = it.linkedinDialog?.copy(link = value.take(URL_MAX), error = null))
    }

    fun saveLinkedin() {
        val dialog = local.value.linkedinDialog ?: return
        val url = normalizeLinkedin(dialog.link)
        if (url == null) {
            local.update { it.copy(linkedinDialog = dialog.copy(error = LINKEDIN_ERROR)) }
            return
        }
        storeLinkedin(url, "LinkedIn connected")
    }

    fun removeLinkedin() = storeLinkedin("", "LinkedIn link removed")

    private fun storeLinkedin(url: String, successMessage: String) {
        val user = uiState.value.user ?: return
        viewModelScope.launch {
            val saved = auth.updateProfile(user.name, user.major, user.university, url)
            local.update {
                if (saved) it.copy(linkedinDialog = null, message = successMessage)
                else it.copy(linkedinDialog = it.linkedinDialog?.copy(error = "Could not save your profile. Check your connection and try again"))
            }
        }
    }

    fun openRoleDialog() {
        val current = uiState.value.user?.role.orEmpty()
        local.update { it.copy(roleDialog = RoleDialog(current.takeIf { r -> r in ALL_ROLES } ?: ROLE_STUDENT)) }
    }

    fun dismissRoleDialog() = local.update { it.copy(roleDialog = null) }

    fun onRoleDialogSelect(role: String) = local.update { it.copy(roleDialog = it.roleDialog?.copy(role = role, error = null)) }

    /** Mentor and Teacher list the user under Explore -> Helper; Student takes them off it. */
    fun saveRole() {
        val dialog = local.value.roleDialog ?: return
        if (dialog.saving) return
        if (dialog.role == uiState.value.user?.role) {
            dismissRoleDialog()
            return
        }
        local.update { it.copy(roleDialog = dialog.copy(saving = true, error = null)) }
        viewModelScope.launch {
            val saved = auth.updateRole(dialog.role)
            local.update {
                if (saved) {
                    val text = if (isHelperRole(dialog.role)) "You are now listed as a helper" else "You are no longer listed as a helper"
                    it.copy(roleDialog = null, message = text)
                } else {
                    it.copy(roleDialog = dialog.copy(saving = false, error = "Could not save your role. Check your connection and try again"))
                }
            }
        }
    }

    fun openBalanceDialog(action: BalanceAction) = local.update { it.copy(balanceDialog = BalanceDialog(action)) }
    fun dismissBalanceDialog() = local.update { it.copy(balanceDialog = null) }

    fun onAmountChange(value: String) = local.update {
        it.copy(balanceDialog = it.balanceDialog?.copy(amount = value.filter(Char::isDigit).take(AMOUNT_DIGITS), error = null))
    }

    fun confirmBalance() {
        val dialog = local.value.balanceDialog ?: return
        val amount = dialog.amount.toLongOrNull()
        val balance = uiState.value.user?.balance ?: 0L
        val error = when {
            amount == null || amount <= 0 -> "Enter an amount"
            dialog.action == BalanceAction.Withdraw && amount > balance -> "You only have ${formatIdr(balance)}"
            else -> null
        }
        if (error != null || amount == null) {
            local.update { it.copy(balanceDialog = dialog.copy(error = error)) }
            return
        }
        viewModelScope.launch {
            val done = when (dialog.action) {
                BalanceAction.Withdraw -> auth.withdraw(amount)
                BalanceAction.BuyCredits -> auth.topUp(amount)
            }
            local.update {
                if (done) {
                    val text = if (dialog.action == BalanceAction.Withdraw) "${formatIdr(amount)} withdrawn" else "${formatIdr(amount)} added to your balance"
                    it.copy(balanceDialog = null, message = text)
                } else {
                    val text = if (auth.isOnline) "Could not update your balance. Check your connection and try again"
                    else "Balance changed, please try again"
                    it.copy(balanceDialog = dialog.copy(error = text))
                }
            }
        }
    }

    fun showMessage(value: String) = local.update { it.copy(message = value) }
    fun messageShown() = local.update { it.copy(message = null) }
    fun requestLogout() = local.update { it.copy(confirmLogout = true) }
    fun cancelLogout() = local.update { it.copy(confirmLogout = false) }

    fun logout() {
        local.update { it.copy(confirmLogout = false) }
        auth.logout()
    }

    private fun updateForm(transform: (ProfileForm) -> ProfileForm) = local.update { state ->
        state.copy(form = state.form?.let(transform))
    }

    private companion object {
        const val NAME_MAX = 50
        const val FIELD_MAX = 60
        const val URL_MAX = 120
        const val EXPERIENCE_MAX = 300
        const val AMOUNT_DIGITS = 8
        const val LINKEDIN_ERROR = "Enter your LinkedIn profile link, e.g. linkedin.com/in/yourname"
    }
}
