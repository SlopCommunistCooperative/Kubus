package io.github.slopcommunistcooperative.meowmos

internal object KubusFeatureFlags {
    /**
     * When true, compact layouts use the Material 3 Expressive floating capsule navigation bar
     * with a paired compose FAB. When false, falls back to the docked baseline ShortNavigationBar.
     */
    const val EXPRESSIVE_FLEXIBLE_NAV_BAR: Boolean = true
}
