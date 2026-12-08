package io.github.slopcommunistcooperative.meowmos.data.model

import kotlin.time.Instant

data class Resource(
    override val remoteId: String,
    override val date: Instant,
    override val filename: String,
    override val mimeType: String? = null,
    override val uri: String,
    override val localUri: String? = null,
) : ResourceRepresentable
