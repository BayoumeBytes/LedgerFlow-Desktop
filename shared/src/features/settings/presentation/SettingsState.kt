package org.bayoumebytes.ledgerflow.features.settings.presentation

import org.bayoumebytes.ledgerflow.features.settings.data.dto.CompanyProfileDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.FinanceSettingsDto
import org.bayoumebytes.ledgerflow.features.settings.data.dto.SettingsUserDto

data class SettingsState(
    val loading: Boolean = false,
    val companyId: String? = null,
    val user: SettingsUserDto? = null,
    val company: CompanyProfileDto? = null,
    val finance: FinanceSettingsDto? = null,
    val error: String? = null,
    val userError: String? = null,
    val companyError: String? = null,
    val logoError: String? = null,
    val financeError: String? = null,
    val userSaving: Boolean = false,
    val companySaving: Boolean = false,
    val logoUploading: Boolean = false,
    val logoBytes: ByteArray? = null,
    val financeSaving: Boolean = false,
    val message: String? = null,
    val updateInfo: UpdateInfo? = null,
    val updateChecking: Boolean = false,
    /** Non-null while an update downloads. */
    val updatePercent: Int? = null,
    val updateError: String? = null,
)
