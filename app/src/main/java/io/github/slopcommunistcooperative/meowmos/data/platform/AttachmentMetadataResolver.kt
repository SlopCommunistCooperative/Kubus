package io.github.slopcommunistcooperative.meowmos.data.platform

import io.github.slopcommunistcooperative.meowmos.data.model.PlatformUri

data class ResolvedAttachmentMetadata(
    val filename: String,
    val mimeType: String?,
)

fun interface AttachmentMetadataResolver {
    fun resolve(uri: PlatformUri): ResolvedAttachmentMetadata
}
