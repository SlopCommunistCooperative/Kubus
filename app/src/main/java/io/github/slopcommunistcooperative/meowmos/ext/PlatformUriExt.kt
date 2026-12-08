package io.github.slopcommunistcooperative.meowmos.ext

import android.net.Uri
import androidx.core.net.toUri
import io.github.slopcommunistcooperative.meowmos.data.model.PlatformUri

fun Uri.toPlatformUri(): PlatformUri = PlatformUri(toString())

fun PlatformUri.toAndroidUri(): Uri = value.toUri()
