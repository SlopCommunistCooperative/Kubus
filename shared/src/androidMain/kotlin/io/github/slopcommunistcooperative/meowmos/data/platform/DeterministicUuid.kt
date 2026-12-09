package io.github.slopcommunistcooperative.meowmos.data.platform

import java.util.UUID

internal actual fun uuidV3FromString(input: String): String =
    UUID.nameUUIDFromBytes(input.toByteArray(Charsets.UTF_8)).toString()
