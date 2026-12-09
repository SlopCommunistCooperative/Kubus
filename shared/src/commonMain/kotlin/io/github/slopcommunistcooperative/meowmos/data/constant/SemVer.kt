package io.github.slopcommunistcooperative.meowmos.data.constant

/**
 * Lightweight Semantic Versioning value object for comparing Memos server versions
 * (both classic 0.x.y and CalVer YY.MM.N) without JVM-only dependencies.
 */
data class SemVer(
    val major: Int,
    val minor: Int = 0,
    val patch: Int = 0,
    val preRelease: String? = null,
    val buildMetadata: String? = null,
) : Comparable<SemVer> {

    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        if (patch != other.patch) return patch.compareTo(other.patch)
        if (preRelease == other.preRelease) return 0
        if (preRelease == null) return 1
        if (other.preRelease == null) return -1
        val aParts = preRelease.split('.')
        val bParts = other.preRelease.split('.')
        val minSize = minOf(aParts.size, bParts.size)
        for (i in 0 until minSize) {
            val a = aParts[i]
            val b = bParts[i]
            if (a == b) continue
            val aNum = a.toIntOrNull()
            val bNum = b.toIntOrNull()
            return when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> a.compareTo(b)
            }
        }
        return aParts.size.compareTo(bParts.size)
    }

    override fun toString(): String = buildString {
        append(major).append('.').append(minor).append('.').append(patch)
        if (!preRelease.isNullOrEmpty()) append('-').append(preRelease)
        if (!buildMetadata.isNullOrEmpty()) append('+').append(buildMetadata)
    }

    companion object {
        private val pattern = Regex("""^(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.-]+))?(?:\+([0-9A-Za-z.-]+))?$""")

        fun parseOrNull(raw: String): SemVer? {
            val match = pattern.matchEntire(raw.trim()) ?: return null
            val major = match.groupValues[1].toIntOrNull() ?: return null
            val minor = match.groupValues[2].ifEmpty { "0" }.toIntOrNull() ?: return null
            val patch = match.groupValues[3].ifEmpty { "0" }.toIntOrNull() ?: return null
            val pre = match.groupValues[4].ifEmpty { null }
            val build = match.groupValues[5].ifEmpty { null }
            return SemVer(major, minor, patch, pre, build)
        }
    }
}
