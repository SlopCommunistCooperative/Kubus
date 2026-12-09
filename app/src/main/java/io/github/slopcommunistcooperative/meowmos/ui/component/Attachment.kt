package io.github.slopcommunistcooperative.meowmos.ui.component

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.core.net.toUri
import io.github.slopcommunistcooperative.meowmos.data.model.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.slopcommunistcooperative.meowmos.KubusFileProvider
import io.github.slopcommunistcooperative.meowmos.R
import io.github.slopcommunistcooperative.meowmos.data.local.entity.ResourceEntity
import io.github.slopcommunistcooperative.meowmos.data.model.ResourceRepresentable
import io.github.slopcommunistcooperative.meowmos.ext.string
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCardShape
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusCobalt
import io.github.slopcommunistcooperative.meowmos.ui.theme.KubusTheme
import io.github.slopcommunistcooperative.meowmos.ext.toPlatformUri
import io.github.slopcommunistcooperative.meowmos.ui.util.currentAccountHttpClient
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalMemos
import io.github.slopcommunistcooperative.meowmos.ui.page.common.LocalUserState
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File

@Composable
fun Attachment(
    resource: ResourceRepresentable,
    onRemove: (() -> Unit)? = null,
    gallery: Boolean = false,
    supportingText: String? = null,
) {
    val context = LocalContext.current
    val memosViewModel = LocalMemos.current
    val userStateViewModel = LocalUserState.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    var opening by remember { mutableStateOf(false) }

    fun openAttachment() {
        if (opening) {
            return
        }
        scope.launch {
            opening = true
            try {
                val localFile = resolveAttachmentFile(
                    context = context,
                    resource = resource,
                    okHttpClient = context.currentAccountHttpClient(),
                    cacheCanonical = { resourceIdentifier, downloadedUri ->
                        val result = memosViewModel.cacheResourceFile(resourceIdentifier, downloadedUri.toPlatformUri())
                        if (result is ApiResult.Success) {
                            memosViewModel.getResourceById(resourceIdentifier)
                        } else {
                            null
                        }
                    }
                )
                if (localFile == null) {
                    Toast.makeText(context, R.string.failed_to_open_attachment.string, Toast.LENGTH_SHORT).show()
                    return@launch
                }
                val fileUri = KubusFileProvider.getFileUri(context, localFile)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = resolveMimeType(resource, localFile)
                    putExtra(Intent.EXTRA_STREAM, fileUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newUri(
                        context.contentResolver,
                        resource.filename.ifBlank { "attachment" },
                        fileUri
                    )
                }
                context.startActivity(Intent.createChooser(shareIntent, null))
            } catch (e: Throwable) {
                Timber.d(e)
                Toast.makeText(context, R.string.failed_to_open_attachment.string, Toast.LENGTH_SHORT).show()
            } finally {
                opening = false
                menuExpanded = false
            }
        }
    }

    Surface(
        onClick = {
            if (onRemove == null) openAttachment() else menuExpanded = true
        },
        enabled = !opening,
        shape = if (gallery) KubusCardShape else MaterialTheme.shapes.medium,
        color = if (gallery) KubusTheme.colors.cardSurface else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = KubusCobalt, contentColor = Color.White) {
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        ImageVector.vectorResource(R.drawable.symbol_attachment),
                        contentDescription = null,
                        Modifier.size(20.dp),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    resource.filename, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (!supportingText.isNullOrBlank()) Text(
                    supportingText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (onRemove != null) Icon(
                ImageVector.vectorResource(R.drawable.symbol_more_vert),
                contentDescription = null,
                Modifier.size(20.dp),
            )
        }
    }

    if (onRemove != null) {
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            shape = KubusCardShape,
            containerColor = KubusTheme.colors.menuSurface,
            shadowElevation = 0.dp,
            properties = PopupProperties(focusable = false),
        ) {
            DropdownMenuItem(
                text = { Text(R.string.open.string) },
                onClick = {
                    openAttachment()
                },
                leadingIcon = {
                    Icon(
                        ImageVector.vectorResource(R.drawable.symbol_open_in_new),
                        contentDescription = null
                    )
                }
            )
            DropdownMenuItem(
                text = { Text(R.string.remove.string) },
                onClick = {
                    onRemove()
                    menuExpanded = false
                },
                leadingIcon = {
                    Icon(
                        ImageVector.vectorResource(R.drawable.symbol_delete),
                        contentDescription = null
                    )
                }
            )
        }
    }
}

private suspend fun resolveAttachmentFile(
    context: Context,
    resource: ResourceRepresentable,
    okHttpClient: OkHttpClient,
    cacheCanonical: suspend (resourceIdentifier: String, downloadedUri: android.net.Uri) -> ResourceEntity?
): File? {
    existingLocalFile(resource)?.let { return it }

    val uri = resource.uri.toUri()
    if (uri.scheme != "http" && uri.scheme != "https") {
        return null
    }

    val downloaded = downloadAttachment(context, okHttpClient, resource.uri, resource.filename) ?: return null
    val resourceEntity = resource as? ResourceEntity ?: return downloaded

    val cached = cacheCanonical(resourceEntity.identifier, downloaded.toUri())
    val canonical = cached?.localUri
        ?.toUri()
        ?.takeIf { it.scheme == "file" }
        ?.path
        ?.let(::File)
        ?.takeIf { it.exists() }

    downloaded.delete()
    return canonical
}

private fun existingLocalFile(resource: ResourceRepresentable): File? {
    val local = (resource.localUri ?: resource.uri).toUri()
    if (local.scheme != "file") {
        return null
    }
    val path = local.path ?: return null
    return File(path).takeIf { it.exists() }
}

private suspend fun downloadAttachment(
    context: Context,
    okHttpClient: OkHttpClient,
    url: String,
    filename: String
): File? = withContext(Dispatchers.IO) {
    val request = Request.Builder().url(url).get().build()
    okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
            return@withContext null
        }
        val body = response.body
        val dir = File(context.cacheDir, "image_cache").also { it.mkdirs() }
        val suffix = "_${sanitizeFilename(filename.ifBlank { "attachment" })}"
        val target = File.createTempFile("attachment_", suffix, dir)
        body.byteStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        target
    }
}

private fun sanitizeFilename(filename: String): String {
    return filename.replace(Regex("[^A-Za-z0-9._-]"), "_")
}

private fun resolveMimeType(resource: ResourceRepresentable, file: File): String {
    resource.mimeType?.takeIf { it.isNotBlank() }?.let { return it }
    val ext = file.extension.lowercase()
    if (ext.isBlank()) {
        return "*/*"
    }
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
}
