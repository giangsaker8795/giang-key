package app.funput.funput.ui.settings.data

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import app.funput.funput.R
import app.funput.funput.ui.AppVersionProvider
import app.funput.funput.ui.kit.cards.FunputDivider
import app.funput.funput.ui.kit.cards.FunputSection
import app.funput.funput.ui.kit.icons.FunputIcons
import app.funput.funput.ui.kit.overlays.FunputDialog
import app.funput.funput.ui.kit.rows.ActionRow
import app.funput.funput.ui.kit.rows.FunputRowDefaults
import app.funput.funput.ui.kit.theme.FunputTint
import app.funput.funput.ui.settings.sectionTitle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What can be erased, and the words the confirmation uses for it. */
private enum class DataAction(
    @param:StringRes val title: Int,
    @param:StringRes val body: Int,
    @param:StringRes val confirm: Int,
) {
    SUGGESTIONS(
        R.string.settings_personal_suggestions_reset_title,
        R.string.settings_personal_suggestions_reset_body,
        R.string.settings_personal_suggestions_reset_confirm,
    ),
    CLIPBOARD(
        R.string.settings_clipboard_clear_dialog_title,
        R.string.settings_clipboard_clear_dialog_body,
        R.string.settings_clipboard_clear,
    ),
}

/** A finished export/import (or a refused one) waiting to be told to the user. */
private sealed interface BackupNotice {
    data class Exported(val fileCount: Int) : BackupNotice
    data class Imported(val fileCount: Int) : BackupNotice
    data object ExportFailed : BackupNotice
    data object ImportFailed : BackupNotice
}

/**
 * Data Funput keeps on the device: a manual config export/import that does not depend on Google
 * backup, plus erasing learned words and clipboard history. The export whitelist never contains
 * clipboard or learned words. Erasing is destructive and asks first; importing asks before it
 * replaces anything, and a refused file changes nothing.
 */
@Composable
internal fun DataSection(onResetPersonalSuggestions: () -> Unit, onClearClipboardHistory: () -> Unit) {
    var pending by rememberSaveable { mutableStateOf<DataAction?>(null) }
    var notice by remember { mutableStateOf<BackupNotice?>(null) }
    var importCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    var importManifest by remember { mutableStateOf<Pair<String, String>?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val filesDir = context.filesDir
    val sharedPrefsDir = File(context.dataDir, "shared_prefs")

    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            notice = withContext(Dispatchers.IO) {
                runCatching {
                    val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        ConfigBackup.export(
                            filesDir, sharedPrefsDir, out,
                            AppVersionProvider.versionName(context), stamp,
                        )
                    } ?: error("no output stream")
                }.fold(
                    onSuccess = { BackupNotice.Exported(it.fileCount) },
                    onFailure = { BackupNotice.ExportFailed },
                )
            }
        }
    }
    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val manifest = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { ConfigBackup.readManifest(it) }
                }.getOrNull()
            }
            if (manifest == null) {
                notice = BackupNotice.ImportFailed
            } else {
                importCandidate = uri.toString()
                importManifest = manifest.exportedAt to manifest.appVersion
            }
        }
    }

    FunputSection(
        title = sectionTitle(R.string.settings_section_data),
        footer = stringResource(R.string.settings_data_backup_footer),
        modifier = Modifier.testTag(DataSettingsSectionTag),
    ) {
        ActionRow(
            title = stringResource(R.string.settings_data_export_title),
            summary = stringResource(R.string.settings_data_export_summary),
            onClick = {
                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                exportPicker.launch(ConfigBackup.suggestedFileName(stamp))
            },
            icon = FunputIcons.Data,
            tint = FunputTint.GREEN,
        )
        FunputDivider(startInset = FunputRowDefaults.IconDividerInset)
        ActionRow(
            title = stringResource(R.string.settings_data_import_title),
            summary = stringResource(R.string.settings_data_import_summary),
            onClick = { importPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
            icon = FunputIcons.Restore,
            tint = FunputTint.BLUE,
        )
        FunputDivider(startInset = FunputRowDefaults.IconDividerInset)
        ActionRow(
            title = stringResource(R.string.settings_data_suggestions_title),
            summary = stringResource(R.string.settings_data_suggestions_summary),
            onClick = { pending = DataAction.SUGGESTIONS },
            icon = FunputIcons.Delete,
            tint = FunputTint.RED,
            destructive = true,
        )
        FunputDivider(startInset = FunputRowDefaults.IconDividerInset)
        ActionRow(
            title = stringResource(R.string.settings_data_clipboard_title),
            summary = stringResource(R.string.settings_data_clipboard_summary),
            onClick = { pending = DataAction.CLIPBOARD },
            icon = FunputIcons.Clear,
            tint = FunputTint.RED,
            destructive = true,
        )
    }
    pending?.let { action ->
        FunputDialog(
            title = stringResource(action.title),
            message = stringResource(action.body),
            confirmLabel = stringResource(action.confirm),
            onConfirm = {
                pending = null
                when (action) {
                    DataAction.SUGGESTIONS -> onResetPersonalSuggestions()
                    DataAction.CLIPBOARD -> onClearClipboardHistory()
                }
            },
            onDismiss = { pending = null },
            dismissLabel = stringResource(R.string.settings_clipboard_clear_dialog_cancel),
            destructive = true,
        )
    }
    val candidate = importCandidate
    val manifest = importManifest
    if (candidate != null && manifest != null) {
        FunputDialog(
            title = stringResource(R.string.settings_data_import_confirm_title),
            message = stringResource(
                R.string.settings_data_import_confirm_body, manifest.first, manifest.second,
            ),
            confirmLabel = stringResource(R.string.settings_data_import_confirm),
            onConfirm = {
                importCandidate = null
                importManifest = null
                scope.launch {
                    notice = withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(Uri.parse(candidate))?.use { input ->
                                ConfigBackup.import(filesDir, sharedPrefsDir, context.cacheDir, input)
                            } ?: error("no input stream")
                        }.fold(
                            onSuccess = { BackupNotice.Imported(it.fileCount) },
                            onFailure = { BackupNotice.ImportFailed },
                        )
                    }
                }
            },
            onDismiss = {
                importCandidate = null
                importManifest = null
            },
            dismissLabel = stringResource(R.string.settings_clipboard_clear_dialog_cancel),
        )
    }
    notice?.let { current ->
        when (current) {
            is BackupNotice.Exported -> FunputDialog(
                title = stringResource(R.string.settings_data_export_done_title),
                message = stringResource(R.string.settings_data_export_done_body, current.fileCount),
                confirmLabel = stringResource(R.string.settings_data_backup_ok),
                onConfirm = { notice = null },
                onDismiss = { notice = null },
            )
            is BackupNotice.Imported -> FunputDialog(
                title = stringResource(R.string.settings_data_import_done_title),
                message = stringResource(R.string.settings_data_import_done_body, current.fileCount),
                confirmLabel = stringResource(R.string.settings_data_import_restart),
                onConfirm = {
                    notice = null
                    restartApp(context)
                },
                onDismiss = { notice = null },
                dismissLabel = stringResource(R.string.settings_data_import_later),
            )
            BackupNotice.ExportFailed -> FunputDialog(
                title = stringResource(R.string.settings_data_export_failed_title),
                message = stringResource(R.string.settings_data_backup_failed_body),
                confirmLabel = stringResource(R.string.settings_data_backup_ok),
                onConfirm = { notice = null },
                onDismiss = { notice = null },
            )
            BackupNotice.ImportFailed -> FunputDialog(
                title = stringResource(R.string.settings_data_import_failed_title),
                message = stringResource(R.string.settings_data_backup_failed_body),
                confirmLabel = stringResource(R.string.settings_data_backup_ok),
                onConfirm = { notice = null },
                onDismiss = { notice = null },
            )
        }
    }
}

/** Relaunches the app so DataStore and the IME reread the imported files from disk. */
private fun restartApp(context: android.content.Context) {
    val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    if (intent != null) context.startActivity(intent)
    Runtime.getRuntime().exit(0)
}

/** Test tag of the data section. */
internal const val DataSettingsSectionTag = "settings-section-data"
