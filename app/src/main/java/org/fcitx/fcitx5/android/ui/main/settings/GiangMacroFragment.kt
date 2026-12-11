/* SPDX-License-Identifier: LGPL-2.1-or-later
 * Giang Key — biên tập cặp gõ tắt dùng đúng định dạng macro gốc của UniKey.
 */
package org.fcitx.fcitx5.android.ui.main.settings

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.reloadUniKeyMacro
import org.fcitx.fcitx5.android.data.giang.MacroTable
import org.fcitx.fcitx5.android.utils.appContext
import org.fcitx.fcitx5.android.utils.materialTextInput
import org.fcitx.fcitx5.android.utils.onPositiveButtonClick
import org.fcitx.fcitx5.android.utils.str
import splitties.views.dsl.core.add
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.verticalLayout
import splitties.views.setPaddingDp

class GiangMacroFragment : Fragment() {
    private val macroFile
        get() = MacroTable.file(appContext.getExternalFilesDir(null) ?: appContext.filesDir)

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val list = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingDp(20, 20, 20, 20)
        }
        reloadList(list)
        return list
    }

    private fun reloadList(container: LinearLayout) {
        container.removeAllViews()
        lifecycleScope.launch {
            val entries = withContext(Dispatchers.IO) { MacroTable.load(macroFile) }
            if (entries.isEmpty()) {
                container.addView(android.widget.TextView(requireContext()).apply {
                    text = getString(R.string.giang_macro_empty)
                })
            }
            entries.forEach { (keyword, replacement) ->
                val row = MaterialButton(requireContext()).apply {
                    text = "$keyword → $replacement"
                    setOnClickListener { showEditor(container, keyword to replacement) }
                }
                container.addView(row)
            }
            val add = MaterialButton(requireContext()).apply {
                text = getString(R.string.giang_macro_add)
                setOnClickListener { showEditor(container, null) }
            }
            container.addView(add)
        }
    }

    private fun showEditor(container: LinearLayout, current: Pair<String, String>?) {
        val (keywordLayout, keywordField) = materialTextInput { setHint(R.string.giang_macro_keyword_hint) }
        val (replacementLayout, replacementField) = materialTextInput { setHint(R.string.giang_macro_replacement_hint) }
        current?.let {
            keywordField.setText(it.first)
            replacementField.setText(it.second)
        }
        val layout = verticalLayout {
            setPaddingDp(20, 10, 20, 0)
            add(keywordLayout, lParams(matchParent))
            add(replacementLayout, lParams(matchParent))
        }
        val builder = AlertDialog.Builder(requireContext())
            .setTitle(if (current == null) R.string.giang_macro_add else R.string.giang_macro_edit)
            .setView(layout)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(android.R.string.cancel, null)
        if (current != null) {
            builder.setNeutralButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    val entries = withContext(Dispatchers.IO) { MacroTable.load(macroFile) }
                    withContext(Dispatchers.IO) {
                        MacroTable.save(macroFile, entries.filterNot { it.first.equals(current.first, ignoreCase = true) })
                    }
                    org.fcitx.fcitx5.android.daemon.FcitxDaemon.getFirstConnectionOrNull()
                        ?.runIfReady { reloadUniKeyMacro() }
                    reloadList(container)
                }
            }
        }
        builder.show().onPositiveButtonClick onClick@{
            val keyword = keywordField.str.trim()
            val replacement = replacementField.str
            if (keyword.isBlank()) {
                keywordField.error = getString(R.string.giang_macro_keyword_required)
                keywordField.requestFocus()
                return@onClick false
            }
            if (!MacroTable.isValidKey(keyword)) {
                keywordField.error = getString(R.string.giang_macro_keyword_invalid)
                keywordField.requestFocus()
                return@onClick false
            }
            if (replacement.isEmpty() || replacement.contains('\n') || replacement.contains('\r')) {
                replacementField.error = getString(R.string.giang_macro_replacement_required)
                replacementField.requestFocus()
                return@onClick false
            }
            lifecycleScope.launch {
                val entries = withContext(Dispatchers.IO) { MacroTable.load(macroFile) }.toMutableList()
                current?.let { old -> entries.removeAll { it.first.equals(old.first, ignoreCase = true) } }
                entries += keyword to replacement
                withContext(Dispatchers.IO) { MacroTable.save(macroFile, entries) }
                org.fcitx.fcitx5.android.daemon.FcitxDaemon.getFirstConnectionOrNull()
                    ?.runIfReady { reloadUniKeyMacro() }
                reloadList(container)
            }
            return@onClick true
        }
    }
}

