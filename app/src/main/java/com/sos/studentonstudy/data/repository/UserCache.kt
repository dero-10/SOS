package com.sos.studentonstudy.data.repository

import com.sos.studentonstudy.data.local.UserDao
import com.sos.studentonstudy.data.local.UserEntity
import com.sos.studentonstudy.data.remote.ProfileDto

/** Inserts or updates the Room copy of another user's public profile and returns its local id. */
internal suspend fun UserDao.cacheProfile(profile: ProfileDto): Long {
    // Room needs a unique email; fall back to a placeholder when the profile has none.
    val email = profile.email.trim().lowercase().ifEmpty { "${profile.id}@users.sos.invalid" }
    // Profiles without a name would show up as "Accept 's help?"; use the same fallback as chat.
    val name = profile.name.ifBlank { "Student" }
    val existing = findByRemoteId(profile.id) ?: findByEmail(email)
    if (existing == null) {
        return insert(
            UserEntity(
                name = name, email = email, passwordHash = "", major = profile.major,
                university = profile.university, linkedinUrl = profile.linkedinUrl, balance = 0, remoteId = profile.id
            )
        )
    }
    updatePublicProfile(existing.id, profile.id, name, email, profile.major, profile.university, profile.linkedinUrl)
    return existing.id
}
