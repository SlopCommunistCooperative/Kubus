package io.github.slopcommunistcooperative.meowmos.data.model

enum class UserRole {
    UNKNOWN,
    USER,
    ADMIN,
    HOST;

    val isInstanceAdmin: Boolean
        get() = this == ADMIN || this == HOST

    companion object {
        fun fromName(name: String?): UserRole {
            if (name.isNullOrBlank()) return UNKNOWN
            return entries.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: UNKNOWN
        }
    }
}
