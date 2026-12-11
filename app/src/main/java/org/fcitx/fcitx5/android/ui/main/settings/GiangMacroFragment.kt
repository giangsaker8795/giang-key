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
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.reloadUniKeyMacro
import org.fcitx.fcitx5.android.data.giang.MacroTable
import org.fcitx.fcitx5.android.utils.appContext
import org.fcitx.fcitx5.android.utils.onPositiveButtonClick
import org.fcitx.fcitx5.android.utils.str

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
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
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

    private fun textInput(hintRes: Int): Pair<TextInputLayout, TextInputEditText> {
        val editText = TextInputEditText(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val layout = TextInputLayout(requireContext()).apply {
            hint = getString(hintRes)
            addView(editText)
        }
        return layout to editText
    }

    private fun showEditor(container: LinearLayout, current: Pair<String, String>?) {
        val (keywordLayout, keywordField) = textInput(R.string.giang_macro_keyword_hint)
        val (replacementLayout, replacementField) = textInput(R.string.giang_macro_replacement_hint)
        current?.let {
            keywordField.setText(it.first)
            replacementField.setText(it.second)
        }
        val density = resources.displayMetrics.density
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (20 * density).toInt(),
                (10 * density).toInt(),
                (20 * density).toInt(),
                0
            )
            addView(keywordLayout, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(replacementLayout, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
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
