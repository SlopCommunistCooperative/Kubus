package io.github.slopcommunistcooperative.meowmos.data.constant

import io.github.slopcommunistcooperative.meowmos.data.platform.AppStrings
import net.swiftzer.semver.SemVer

object MemosVersionSupport {
    const val MEMOS_V0_MIN_VERSION_NAME = "0.21.0"
    const val MEMOS_V1_MIN_VERSION_NAME = "0.27.0"
    const val MEMOS_V1_MAX_VERSION_NAME = "0.31.0"
    const val MEMOS_CALVER_MAX_VERSION_NAME = "26.11.2"

    val MEMOS_V0_MIN_VERSION = SemVer(0, 21, 0)
    val MEMOS_V1_MIN_VERSION = SemVer(0, 27, 0)
    val MEMOS_V1_MAX_VERSION = SemVer(0, 31, 0)

    // Memos switched to calendar versions (YY.MM.N) with 26.10.0 and dropped the
    // `/api/v1` prefix; MemosApiPathInterceptor handles the new paths.
    val MEMOS_CALVER_MIN_VERSION = SemVer(26, 10, 0)
    val MEMOS_CALVER_MAX_VERSION = SemVer(26, 11, 2)
    internal val MEMOS_COMMENT_PARENT_MIN_VERSION = SemVer(26, 11, 2)

    fun supportedVersionsMessage(strings: AppStrings): String {
        return strings.memosSupportedVersions(
            v0Min = MEMOS_V0_MIN_VERSION_NAME,
            v1Min = MEMOS_V1_MIN_VERSION_NAME,
            maxRange = "$MEMOS_V1_MAX_VERSION_NAME / $MEMOS_CALVER_MAX_VERSION_NAME",
        )
    }
}
