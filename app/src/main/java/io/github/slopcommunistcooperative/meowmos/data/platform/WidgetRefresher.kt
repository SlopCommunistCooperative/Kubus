package io.github.slopcommunistcooperative.meowmos.data.platform

fun interface WidgetRefresher {
    suspend fun refresh()

    companion object {
        val NoOp = WidgetRefresher { }
    }
}
