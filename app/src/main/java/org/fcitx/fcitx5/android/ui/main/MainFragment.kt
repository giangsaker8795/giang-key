/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2025 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import java.text.Normalizer
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatRadioButton
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.fcitx.fcitx5.android.BuildConfig
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.readUnikeyInputMethod
import org.fcitx.fcitx5.android.core.updateUnikey
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.ui.main.giang.GiangDesign
import org.fcitx.fcitx5.android.ui.main.giang.GiangPreferences
import org.fcitx.fcitx5.android.ui.main.settings.SettingsRoute
import org.fcitx.fcitx5.android.utils.InputMethodUtil
import org.fcitx.fcitx5.android.utils.navigateWithAnim
import kotlin.math.max

/** Trang chủ Giang Key: mọi nút đều thao tác thật hoặc nói rõ phạm vi nhịp A. */
class MainFragment : Fragment() {
    private val viewModel: MainViewModel by activityViewModels()
    private lateinit var design: GiangDesign
    private var enableSummary: TextView? = null
    private var selectSummary: TextView? = null
    private var styleStatus: TextView? = null
    private var styleGroup: RadioGroup? = null
    private var styleRetry: View? = null
    private var appearanceGroup: RadioGroup? = null
    private var languageGroup: RadioGroup? = null
    private var clipboardSwitch: SwitchCompat? = null
    private var autoCapSwitch: SwitchCompat? = null
    private var doubleSpaceSwitch: SwitchCompat? = null
    private var numberRowSwitch: SwitchCompat? = null
    private val exportLocalLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(org.fcitx.fcitx5.android.data.giang.GiangLocalBackup.exportJson(requireContext()).toByteArray())
                }
                toast(R.string.giang_local_exported)
            } catch (_: Exception) {
                toast(R.string.giang_local_import_failed)
            }
        }
    private val importLocalLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                val text = requireContext().contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val ok = text != null && org.fcitx.fcitx5.android.data.giang.GiangLocalBackup.importJson(requireContext(), text)
                toast(if (ok) R.string.giang_local_imported else R.string.giang_local_import_failed)
            } catch (_: Exception) {
                toast(R.string.giang_local_import_failed)
            }
        }
    private val logoImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@registerForActivityResult
            logoCropLauncher.launch(
                org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropOption.Edit(
                    width = 512,
                    height = 512,
                    sourceUri = uri
                )
            )
        }
    private val logoCropLauncher =
        registerForActivityResult(org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropContract()) { result ->
            if (result !is org.fcitx.fcitx5.android.ui.main.CropImageActivity.CropResult.Success) {
                toast(R.string.giang_logo_failed)
                return@registerForActivityResult
            }
            when (org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.saveFromUri(requireContext(), android.net.Uri.fromFile(result.file))) {
                org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.SaveResult.Success -> toast(R.string.giang_logo_saved)
                org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.SaveResult.TooLarge -> toast(R.string.giang_logo_too_large)
                org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.SaveResult.Failed -> toast(R.string.giang_logo_failed)
            }
        }

    private var pageScroll: NestedScrollView? = null
    private var savedScrollY = 0
    private var savedAdvancedExpanded = false
    private var settingsSearchResults: LinearLayout? = null
    private var savedSearchQuery: String? = null
    private var testEditor: AppCompatEditText? = null
    private var sourcesDialog: AlertDialog? = null
    private var configJob: Job? = null
    private var currentInputMethod: String? = null
    private var bindingControls = false

    private data class Choice(val value: String, @StringRes val label: Int)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        design = GiangDesign(requireContext())
        val scroll = NestedScrollView(requireContext()).apply {
            id = R.id.giang_home_scroll
            isFillViewport = true
            setBackgroundColor(design.background)
            isFocusableInTouchMode = true
            descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
            clipToPadding = false
        }
        pageScroll = scroll
        val content = design.column().apply {
            setPadding(design.dp(16), design.dp(18), design.dp(16), design.dp(20))
        }
        scroll.addView(content, ViewGroup.LayoutParams(-1, -2))
        addSettingsSearch(content)
        addCover(content)
        design.note(content, R.string.giang_home_intro)
        addSetup(content)
        addTypingStyle(content)
        addTestEditor(content)
        addTypingHelpers(content)
        addAppearance(content)
        addMacrosAndQuickPhrases(content)
        addClipboard(content)
        addVoiceAndPrivacy(content)
        addLanguage(content)
        addAbout(content)
        addAdvanced(content)
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val bottom = max(insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom,
                insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            view.setPadding(0, 0, 0, bottom)
            insets
        }
        return scroll
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.requestApplyInsets(view)
        // Khôi phục vị trí cuộn sau khi layout xong (trước layout sẽ bị clamp về 0).
        // Chỉ giữ trong instance của fragment, không ghi prefs nên mở lạnh vẫn về đầu trang.
        if (savedScrollY > 0) {
            view.post { pageScroll?.scrollTo(0, savedScrollY) }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.setToolbarTitle(getString(R.string.giang_name))
        viewModel.disableToolbarShadow()
    }

    override fun onResume() {
        super.onResume()
        refreshSetup()
        selectChoice(appearanceGroup, GiangPreferences.appearance().name)
        selectChoice(languageGroup, GiangPreferences.language(requireContext()))
        bindingControls = true
        clipboardSwitch?.isChecked = AppPrefs.getInstance().clipboard.clipboardListening.getValue()
        autoCapSwitch?.isChecked = AppPrefs.getInstance().keyboard.autoCapitalize.getValue()
        doubleSpaceSwitch?.isChecked = AppPrefs.getInstance().keyboard.doubleSpaceToPeriod.getValue()
        numberRowSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangNumberRow.getValue()
        voiceModeSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangVoiceMode.getValue()
        advancedTelexSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangAdvancedTelex.getValue()
        consonantShortcutSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangConsonantShortcut.getValue()
        nextWordSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangNextWordSuggestions.getValue()
        smartCorrectionSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangSmartCorrection.getValue()
        floatingSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangFloatingKeyboard.getValue()
        lightModeSwitch?.isChecked = AppPrefs.getInstance().keyboard.giangLightMode.getValue()
        selectChoice(
            oneHandGroup,
            AppPrefs.getInstance().keyboard.giangOneHandMode.getValue()
        )
        selectChoice(
            voiceLanguageGroup,
            AppPrefs.getInstance().keyboard.giangVoiceLanguage.getValue()
        )
        val spaceLabelText = AppPrefs.getInstance().keyboard.giangSpacebarLabel.getValue()
        if (spacebarLabelField?.text?.toString() != spaceLabelText) {
            spacebarLabelField?.setText(spaceLabelText)
            spacebarLabelField?.setSelection(spaceLabelText.length)
        }
        bindingControls = false
        // Đồng bộ cả khi người dùng vừa chọn theme trong màn hình Fcitx chi tiết.
        GiangPreferences.applySavedAppearance()
        loadTypingStyle()
    }

    override fun onStop() {
        configJob?.cancel()
        configJob = null
        super.onStop()
    }

    override fun onDestroyView() {
        savedScrollY = pageScroll?.scrollY ?: savedScrollY
        configJob?.cancel()
        configJob = null
        sourcesDialog?.dismiss()
        sourcesDialog = null
        testEditor?.let { editor ->
            if (editor.hasFocus()) {
                inputMethodManager().hideSoftInputFromWindow(editor.windowToken, 0)
            }
            editor.clearFocus()
            editor.text?.clear()
        }
        testEditor = null
        enableSummary = null
        selectSummary = null
        styleStatus = null
        styleGroup = null
        styleRetry = null
        appearanceGroup = null
        languageGroup = null
        clipboardSwitch = null
        autoCapSwitch = null
        doubleSpaceSwitch = null
        numberRowSwitch = null
        spacebarLabelField = null
        voiceModeSwitch = null
        voiceLanguageGroup = null
        advancedTelexSwitch = null
        consonantShortcutSwitch = null
        nextWordSwitch = null
        smartCorrectionSwitch = null
        oneHandGroup = null
        floatingSwitch = null
        lightModeSwitch = null
        personalWordField = null
        settingsSearchResults = null
        pageScroll = null
        currentInputMethod = null
        super.onDestroyView()
    }

    private data class SettingsSearchItem(
        val title: String,
        val summary: String,
        val keywords: List<String>,
        val action: () -> Unit
    )

    private fun normalizeForSearch(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    private fun settingsSearchItems(): List<SettingsSearchItem> {
        fun s(@StringRes id: Int) = getString(id)
        return listOf(
            SettingsSearchItem(s(R.string.giang_enable), s(R.string.giang_enable_summary), listOf("bat ban phim", "enable keyboard", "ime", "android")) {
                systemAction { InputMethodUtil.startSettingsActivity(requireContext()) }
            },
            SettingsSearchItem(s(R.string.giang_select), s(R.string.giang_select_summary), listOf("chon ban phim", "select keyboard", "picker")) {
                if (!InputMethodUtil.isEnabled()) {
                    toast(R.string.giang_enable_first)
                    systemAction { InputMethodUtil.startSettingsActivity(requireContext()) }
                } else {
                    systemAction { InputMethodUtil.showPicker() }
                }
            },
            SettingsSearchItem(s(R.string.giang_style_title), s(R.string.giang_style_vni), listOf("kieu go", "telex", "vni", "viqr", "unikey", "tieng viet")) {
                open(SettingsRoute.InputMethodConfig("UniKey", "unikey"))
            },
            SettingsSearchItem(s(R.string.giang_unikey_details), s(R.string.giang_unikey_details_summary), listOf("unikey chi tiet", "chinh ta", "dat dau")) {
                open(SettingsRoute.InputMethodConfig("UniKey", "unikey"))
            },
            SettingsSearchItem(s(R.string.giang_test_title), s(R.string.giang_test_note), listOf("thu go", "test", "go thu")) {
                scrollToTestEditor()
            },
            SettingsSearchItem(s(R.string.giang_auto_capitalize), s(R.string.giang_auto_capitalize_note), listOf("viet hoa", "tu viet hoa", "dau dong", "dau cham", "auto capitalize")) {
                scrollToViewTag("giang_auto_capitalize")
            },
            SettingsSearchItem(s(R.string.giang_double_space), s(R.string.giang_double_space_note), listOf("hai phim cach", "double space", "dau cham", "period")) {
                scrollToViewTag("giang_double_space")
            },
            SettingsSearchItem(s(R.string.giang_number_row), s(R.string.giang_number_row_note), listOf("hang so", "phim so", "number row", "1-0")) {
                scrollToViewTag("giang_number_row")
            },
            SettingsSearchItem(s(R.string.giang_spacebar_label), s(R.string.giang_spacebar_label_note), listOf("phim cach", "spacebar", "giang.pro.vn", "nhan phim cach")) {
                scrollToViewTag("giang_spacebar_label")
            },
            SettingsSearchItem(s(R.string.giang_advanced_telex), s(R.string.giang_advanced_telex_note), listOf("telex nang cao", "cc", "gg", "kk", "nn", "qq", "pp", "tt", "uu")) {
                scrollToViewTag("giang_advanced_telex")
            },
            SettingsSearchItem(s(R.string.giang_consonant_shortcut), s(R.string.giang_consonant_shortcut_note), listOf("go tat phu am", "consonant", "phu am")) {
                scrollToViewTag("giang_consonant_shortcut")
            },
            SettingsSearchItem(s(R.string.giang_next_word), s(R.string.giang_next_word_note), listOf("goi y tu tiep theo", "next word", "xoa du lieu hoc", "learned")) {
                scrollToViewTag("giang_next_word")
            },
            SettingsSearchItem(s(R.string.giang_logo_title), s(R.string.giang_logo_note), listOf("logo", "anh logo", "keyboard logo", "bieu tuong", "giang_logo_preview")) {
                scrollToViewTag("giang_logo_preview")
            },
            SettingsSearchItem(s(R.string.giang_appearance_title), s(R.string.giang_appearance_note), listOf("giao dien", "sang toi", "theme", "appearance")) {
                open(SettingsRoute.Theme)
            },
            SettingsSearchItem(s(R.string.giang_theme_details), s(R.string.giang_theme_details_summary), listOf("mau ban phim", "chu de", "theme")) {
                open(SettingsRoute.Theme)
            },
            SettingsSearchItem(s(R.string.giang_height), s(R.string.giang_height_summary), listOf("do cao", "chieu cao", "bo cuc", "keyboard height", "padding")) {
                open(SettingsRoute.VirtualKeyboard)
            },
            SettingsSearchItem(s(R.string.giang_macros_title), s(R.string.giang_macros_note), listOf("go tat", "macro", "viet tat", "unikey")) {
                open(SettingsRoute.GiangMacros)
            },
            SettingsSearchItem(s(R.string.giang_quick_title), s(R.string.giang_quick_note), listOf("chen nhanh", "cum tu", "quick phrase", "quickphrase")) {
                open(SettingsRoute.QuickPhraseList)
            },
            SettingsSearchItem(s(R.string.giang_clipboard_title), s(R.string.giang_clipboard_note), listOf("bo nho tam", "clipboard", "lich su sao chep", "dan")) {
                open(SettingsRoute.Clipboard)
            },
            SettingsSearchItem(s(R.string.giang_clipboard_settings), s(R.string.giang_clipboard_settings_summary), listOf("cai dat bo nho tam", "clipboard settings")) {
                open(SettingsRoute.Clipboard)
            },
            SettingsSearchItem(s(R.string.giang_voice_title), s(R.string.giang_voice_note), listOf("giong noi", "voice", "micro", "nhan dang giong noi", "google", "tieng viet", "english", "tu dong")) {
                scrollToViewTag("giang_voice_title")
            },
            SettingsSearchItem(s(R.string.giang_voice_mode), s(R.string.giang_voice_policy), listOf("bat giong noi", "micro", "google", "voice mode")) {
                scrollToViewTag("giang_voice_mode")
            },
            SettingsSearchItem(s(R.string.giang_privacy_title), s(R.string.giang_privacy_note), listOf("rieng tu", "privacy", "khong internet", "analytics")) {
                scrollToViewTag("giang_privacy_title")
            },
            SettingsSearchItem(s(R.string.giang_language_title), s(R.string.giang_language_note), listOf("ngon ngu", "language", "tieng viet", "english")) {
                scrollToViewTag("giang_language_title")
            },
            SettingsSearchItem(s(R.string.giang_about_title), s(R.string.giang_about_summary), listOf("gioi thieu", "ve", "about", "nguon mo")) {
                scrollToViewTag("giang_about_title")
            },
            SettingsSearchItem(s(R.string.giang_licences), s(R.string.giang_licences_summary), listOf("giay phep", "license", "ban quyen", "nguon mo")) {
                open(SettingsRoute.License)
            },
            SettingsSearchItem(s(R.string.giang_advanced_global), s(R.string.giang_advanced_global_summary), listOf("nang cao", "toan cuc", "global", "advanced", "fcitx")) {
                open(SettingsRoute.GlobalConfig)
            },
            SettingsSearchItem(s(R.string.giang_advanced_methods), s(R.string.giang_advanced_methods_summary), listOf("phuong thuc nhap", "bo go", "input method", "fcitx")) {
                open(SettingsRoute.InputMethodList)
            },
            SettingsSearchItem(s(R.string.giang_advanced_addons), s(R.string.giang_advanced_addons_summary), listOf("tien ich", "addon", "fcitx")) {
                open(SettingsRoute.AddonList)
            },
            SettingsSearchItem(s(R.string.giang_advanced_candidates), s(R.string.giang_advanced_candidates_summary), listOf("cua so goi y", "candidates", "goi y")) {
                open(SettingsRoute.CandidatesWindow)
            },
            SettingsSearchItem(s(R.string.giang_advanced_symbols), s(R.string.giang_advanced_symbols_summary), listOf("ky hieu", "emoji", "symbol", "bieu tuong")) {
                open(SettingsRoute.Symbol)
            },
            SettingsSearchItem(s(R.string.giang_advanced_behavior), s(R.string.giang_advanced_behavior_summary), listOf("hanh vi nang cao", "advanced behavior", "tuong thich")) {
                open(SettingsRoute.Advanced)
            }
        )
    }

    private fun scrollToTestEditor() {
        val editor = testEditor ?: return
        pageScroll?.post {
            val y = editor.top - design.dp(24)
            pageScroll?.smoothScrollTo(0, y.coerceAtLeast(0))
            editor.requestFocus()
        }
    }

    private fun scrollToViewTag(tag: String) {
        val target = pageScroll?.findViewWithTag<View>(tag) ?: return
        pageScroll?.post {
            val y = target.top - design.dp(24)
            pageScroll?.smoothScrollTo(0, y.coerceAtLeast(0))
        }
    }

    private fun addSettingsSearch(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_keyboard_24, R.string.giang_search_title)
        val query = AppCompatEditText(requireContext()).apply {
            hint = getString(R.string.giang_search_hint)
            contentDescription = "giang_settings_search"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            textSize = 16f
            setTextColor(design.ink)
            setHintTextColor(design.muted)
            background = design.shape(design.background, 12, design.border)
            setPadding(design.dp(14), design.dp(12), design.dp(14), design.dp(12))
            isSingleLine = true
            setText(savedSearchQuery)
        }
        card.addView(query, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = design.dp(8) })
        val results = design.column().apply {
            visibility = if (query.text.isNullOrEmpty()) View.GONE else View.VISIBLE
        }
        settingsSearchResults = results
        card.addView(results, LinearLayout.LayoutParams(-1, -2))
        query.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                savedSearchQuery = s?.toString()
                renderSettingsSearchResults(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        renderSettingsSearchResults(query.text?.toString().orEmpty())
    }

    private fun renderSettingsSearchResults(rawQuery: String) {
        val results = settingsSearchResults ?: return
        results.removeAllViews()
        val query = normalizeForSearch(rawQuery)
        if (query.isEmpty()) {
            results.visibility = View.GONE
            return
        }
        val matched = settingsSearchItems().filter { item ->
            val haystack = normalizeForSearch(
                (listOf(item.title, item.summary) + item.keywords).joinToString(" ")
            )
            query.split(' ').filter { it.isNotEmpty() }.all { token -> haystack.contains(token) }
        }
        results.visibility = View.VISIBLE
        if (matched.isEmpty()) {
            design.note(results, R.string.giang_search_empty)
            return
        }
        matched.forEach { item ->
            design.actionText(results, item.title, item.summary) { item.action() }
        }
    }

    private fun addCover(parent: LinearLayout) {
        // Nhịp B: thẻ giới thiệu sáng kem/xanh rêu nhạt ngay cả khi hệ thống đang tối,
        // để đầu trang không còn mảng tối lớn. Vẫn dùng nền/chữ theo tông sáng Giang.
        val lightForest = android.graphics.Color.rgb(0x1E, 0x46, 0x34)
        val cover = design.column().apply {
            background = design.shape(
                android.graphics.Color.rgb(0xEE, 0xF1, 0xE4), 24, design.border
            )
            setPadding(design.dp(22), design.dp(24), design.dp(22), design.dp(24))
        }
        val row = LinearLayout(requireContext()).apply { gravity = Gravity.CENTER_VERTICAL }
        val logo = android.widget.ImageView(requireContext()).apply {
            setImageResource(R.drawable.giang_logo)
            contentDescription = getString(R.string.giang_name)
            background = design.shape(
                android.graphics.Color.rgb(0xFA, 0xF6, 0xEA), 18, design.border
            )
            setPadding(design.dp(6), design.dp(6), design.dp(6), design.dp(6))
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        }
        row.addView(logo, LinearLayout.LayoutParams(design.dp(76), design.dp(80)).apply {
            marginEnd = design.dp(18)
        })
        val labels = design.column()
        val name = design.text(R.string.giang_name, 32f, lightForest, serif = true)
        ViewCompat.setAccessibilityHeading(name, true)
        labels.addView(name)
        labels.addView(design.text(R.string.giang_cover_slogan, 15f, lightForest).apply {
            setTypeface(typeface, Typeface.ITALIC)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = design.dp(6) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        cover.addView(row)
        cover.addView(design.text(R.string.giang_version, 12f, lightForest).apply {
            text = getString(R.string.giang_version, BuildConfig.VERSION_NAME)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = design.dp(18) })
        parent.addView(cover, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = design.dp(16) })
    }

    private fun addSetup(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_keyboard_24, R.string.giang_setup_title)
        design.note(card, R.string.giang_setup_note)
        enableSummary = design.action(card, R.string.giang_enable, R.string.giang_enable_summary) {
            systemAction { InputMethodUtil.startSettingsActivity(requireContext()) }
        }.summary
        selectSummary = design.action(card, R.string.giang_select, R.string.giang_select_summary) {
            if (!InputMethodUtil.isEnabled()) {
                toast(R.string.giang_enable_first)
                systemAction { InputMethodUtil.startSettingsActivity(requireContext()) }
            } else {
                systemAction { InputMethodUtil.showPicker() }
            }
        }.summary
    }

    private fun refreshSetup() {
        enableSummary?.setText(if (InputMethodUtil.isEnabled()) R.string.giang_enabled_summary else R.string.giang_enable_summary)
        selectSummary?.setText(if (InputMethodUtil.isSelected()) R.string.giang_selected_summary else R.string.giang_select_summary)
    }

    private fun addTypingStyle(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_language_24, R.string.giang_style_title)
        design.note(card, R.string.giang_style_note)
        styleStatus = design.note(card, R.string.giang_style_loading).apply {
            ViewCompat.setAccessibilityLiveRegion(this, ViewCompat.ACCESSIBILITY_LIVE_REGION_POLITE)
        }
        styleGroup = choices(card, listOf(
            Choice("Telex", R.string.giang_style_telex),
            Choice("VNI", R.string.giang_style_vni),
            Choice("VIQR", R.string.giang_style_viqr)
        ), null, false, ::saveTypingStyle)
        setStyleEnabled(false)
        styleRetry = design.button(card, R.string.giang_style_retry) { loadTypingStyle() }.apply {
            visibility = View.GONE
        }
        design.action(card, R.string.giang_unikey_details, R.string.giang_unikey_details_summary) {
            open(SettingsRoute.InputMethodConfig("UniKey", "unikey"))
        }
    }

    private fun loadTypingStyle() {
        if (configJob?.isActive == true) return
        currentInputMethod = null
        selectChoice(styleGroup, null)
        setStyleEnabled(false)
        styleStatus?.setText(R.string.giang_style_loading)
        styleRetry?.visibility = View.GONE
        configJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val value = withTimeoutOrNull(5_000L) {
                    viewModel.fcitx.runOnReady { readUnikeyInputMethod() }
                }
                if (value.isNullOrBlank()) {
                    styleStatus?.setText(R.string.giang_style_unavailable)
                    styleRetry?.visibility = View.VISIBLE
                } else {
                    currentInputMethod = value
                    val supported = value in setOf("Telex", "VNI", "VIQR")
                    selectChoice(styleGroup, value)
                    setStyleEnabled(true)
                    styleStatus?.text = if (supported) getString(R.string.giang_style_current, value)
                        else getString(R.string.giang_style_other)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                styleStatus?.setText(R.string.giang_style_unavailable)
                styleRetry?.visibility = View.VISIBLE
            }
        }
    }

    private fun saveTypingStyle(value: String) {
        if (value == currentInputMethod || configJob?.isActive == true) return
        setStyleEnabled(false)
        styleStatus?.setText(R.string.giang_style_saving)
        styleRetry?.visibility = View.GONE
        configJob = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val confirmed = withTimeoutOrNull(5_000L) {
                    viewModel.fcitx.runOnReady {
                        updateUnikey(inputMethod = value)
                        readUnikeyInputMethod()
                    }
                }
                if (confirmed != value) {
                    // Không hiển thị thành công nếu native chưa xác nhận giá trị vừa ghi.
                    currentInputMethod = null
                    selectChoice(styleGroup, null)
                    styleStatus?.setText(R.string.giang_style_failed)
                    styleRetry?.visibility = View.VISIBLE
                } else {
                    currentInputMethod = value
                    selectChoice(styleGroup, value)
                    styleStatus?.text = getString(R.string.giang_style_saved, value)
                    setStyleEnabled(true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                currentInputMethod = null
                selectChoice(styleGroup, null)
                styleStatus?.setText(R.string.giang_style_failed)
                styleRetry?.visibility = View.VISIBLE
            }
        }
    }

    private fun setStyleEnabled(enabled: Boolean) {
        styleGroup?.let { group ->
            group.isEnabled = enabled
            for (index in 0 until group.childCount) group.getChildAt(index).isEnabled = enabled
        }
    }

    private fun addTestEditor(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_keyboard_24, R.string.giang_test_title)
        design.note(card, R.string.giang_test_note)
        val editor = AppCompatEditText(requireContext()).apply {
            id = View.generateViewId()
            contentDescription = "giang_test_editor"
            setHint(R.string.giang_test_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING else 0
            gravity = Gravity.TOP or Gravity.START
            minLines = 3
            textSize = 17f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            setHintTextColor(design.muted)
            background = design.shape(design.background, 12, design.border)
            setPadding(design.dp(14), design.dp(14), design.dp(14), design.dp(14))
            isSaveEnabled = false
            isSaveFromParentEnabled = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            }
        }
        testEditor = editor
        card.addView(editor, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = design.dp(8) })
        design.button(card, R.string.giang_test_focus, primary = true) {
            if (!InputMethodUtil.isSelected()) toast(R.string.giang_test_choose)
            editor.requestFocus()
            // Một tác vụ UI gắn với view, không chạy vòng lặp hay thử mở IME ở nền.
            editor.post {
                if (testEditor === editor && isResumed) {
                    inputMethodManager().showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT)
                }
            }
        }
        design.button(card, R.string.giang_test_clear) { editor.text?.clear() }
    }

    private fun addTypingHelpers(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_edit_24, R.string.giang_auto_capitalize).apply { tag = "giang_auto_capitalize" }
        design.note(card, R.string.giang_auto_capitalize_note)
        val autoCapPref = AppPrefs.getInstance().keyboard.autoCapitalize
        autoCapSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_auto_capitalize"
            setText(R.string.giang_auto_capitalize)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = autoCapPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) autoCapPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_double_space_note)
        val doublePref = AppPrefs.getInstance().keyboard.doubleSpaceToPeriod
        doubleSpaceSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_double_space"
            setText(R.string.giang_double_space)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = doublePref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) doublePref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_number_row_note)
        val numberRowPref = AppPrefs.getInstance().keyboard.giangNumberRow
        numberRowSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_number_row"
            setText(R.string.giang_number_row)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = numberRowPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) numberRowPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_spacebar_label_note)
        val spaceLabelPref = AppPrefs.getInstance().keyboard.giangSpacebarLabel
        spacebarLabelField = AppCompatEditText(requireContext()).apply {
            tag = "giang_spacebar_label"
            contentDescription = "giang_spacebar_label"
            hint = getString(R.string.giang_spacebar_label_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            textSize = 16f
            setTextColor(design.ink)
            setHintTextColor(design.muted)
            background = design.shape(design.background, 12, design.border)
            setPadding(design.dp(14), design.dp(12), design.dp(14), design.dp(12))
            isSingleLine = true
            setText(spaceLabelPref.getValue())
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                override fun afterTextChanged(s: Editable?) {
                    if (!bindingControls) spaceLabelPref.setValue(s?.toString().orEmpty())
                }
            })
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_advanced_telex_note)
        val advancedPref = AppPrefs.getInstance().keyboard.giangAdvancedTelex
        advancedTelexSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_advanced_telex"
            setText(R.string.giang_advanced_telex)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = advancedPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) advancedPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_consonant_shortcut_note)
        val consonantPref = AppPrefs.getInstance().keyboard.giangConsonantShortcut
        consonantShortcutSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_consonant_shortcut"
            setText(R.string.giang_consonant_shortcut)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = consonantPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) consonantPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_next_word_note)
        val nextWordPref = AppPrefs.getInstance().keyboard.giangNextWordSuggestions
        nextWordSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_next_word"
            setText(R.string.giang_next_word)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = nextWordPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) nextWordPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.button(card, R.string.giang_next_word_clear) {
            org.fcitx.fcitx5.android.data.giang.GiangNextWordLearner(requireContext()).clear()
            toast(R.string.giang_next_word_cleared)
        }
        design.note(card, R.string.giang_smart_correction_note)
        val smartPref = AppPrefs.getInstance().keyboard.giangSmartCorrection
        smartCorrectionSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_smart_correction"
            setText(R.string.giang_smart_correction)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = smartPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) smartPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_personal_dict_note)
        personalWordField = AppCompatEditText(requireContext()).apply {
            tag = "giang_personal_dict"
            contentDescription = "giang_personal_dict"
            hint = getString(R.string.giang_personal_dict_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            textSize = 16f
            setTextColor(design.ink)
            setHintTextColor(design.muted)
            background = design.shape(design.background, 12, design.border)
            setPadding(design.dp(14), design.dp(12), design.dp(14), design.dp(12))
            isSingleLine = true
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.button(card, R.string.giang_personal_dict_add) {
            val word = personalWordField?.text?.toString().orEmpty()
            if (word.isNotBlank()) {
                org.fcitx.fcitx5.android.data.giang.GiangPersonalDictionary(requireContext()).add(word)
                personalWordField?.text?.clear()
            }
        }
        design.button(card, R.string.giang_personal_dict_clear) {
            org.fcitx.fcitx5.android.data.giang.GiangPersonalDictionary(requireContext()).clear()
            toast(R.string.giang_personal_dict_cleared)
        }
        design.note(card, R.string.giang_local_data_note)
        design.button(card, R.string.giang_local_clear_all) {
            org.fcitx.fcitx5.android.data.giang.GiangNextWordLearner(requireContext()).clear()
            org.fcitx.fcitx5.android.data.giang.GiangPersonalDictionary(requireContext()).clear()
            toast(R.string.giang_local_cleared)
        }
        design.button(card, R.string.giang_local_export) {
            exportLocalLauncher.launch("giang-key-local-backup.json")
        }
        design.button(card, R.string.giang_local_import) {
            importLocalLauncher.launch("application/json")
        }
        design.note(card, R.string.giang_local_diagnostics)
        design.note(card, R.string.giang_logo_note)
        android.widget.ImageView(requireContext()).apply {
            tag = "giang_logo_preview"
            contentDescription = "giang_logo_preview"
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val custom = org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.decoded(requireContext())
            if (custom != null) setImageBitmap(custom) else setImageResource(R.drawable.giang_logo)
            layoutParams = LinearLayout.LayoutParams(design.dp(56), design.dp(56)).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }.also { card.addView(it) }
        design.button(card, R.string.giang_logo_choose) {
            logoImageLauncher.launch("image/*")
        }
        design.button(card, R.string.giang_logo_restore) {
            org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.clear(requireContext())
            toast(R.string.giang_logo_restored)
            onResume()
        }
        design.note(card, R.string.giang_logo_placement)
        choices(card, listOf(
            Choice("toolbar", R.string.giang_logo_toolbar),
            Choice("spacebar", R.string.giang_logo_spacebar),
            Choice("both", R.string.giang_logo_both),
            Choice("hidden", R.string.giang_logo_hidden)
        ), AppPrefs.getInstance().keyboard.giangLogoPlacement.getValue(), false) { value ->
            AppPrefs.getInstance().keyboard.giangLogoPlacement.setValue(value)
        }.apply { tag = "giang_logo_placement" }
        design.note(card, R.string.giang_logo_size)
        choices(card, listOf(
            Choice("small", R.string.giang_logo_small),
            Choice("medium", R.string.giang_logo_medium),
            Choice("large", R.string.giang_logo_large)
        ), AppPrefs.getInstance().keyboard.giangLogoSize.getValue(), false) { value ->
            AppPrefs.getInstance().keyboard.giangLogoSize.setValue(value)
        }.apply { tag = "giang_logo_size" }
        design.note(card, R.string.giang_logo_opacity)
        val opacityPref = AppPrefs.getInstance().keyboard.giangLogoOpacity
        val opacityBar = android.widget.SeekBar(requireContext()).apply {
            tag = "giang_logo_opacity"
            contentDescription = "giang_logo_opacity"
            min = 0; max = 100; progress = opacityPref.getValue()
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
                override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && !bindingControls) opacityPref.setValue(progress)
                }
                override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) = Unit
            })
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_one_hand_note)
        oneHandGroup = choices(card, listOf(
            Choice("none", R.string.giang_one_hand_none),
            Choice("left", R.string.giang_one_hand_left),
            Choice("right", R.string.giang_one_hand_right)
        ), AppPrefs.getInstance().keyboard.giangOneHandMode.getValue(), false) { value ->
            AppPrefs.getInstance().keyboard.giangOneHandMode.setValue(value)
        }.apply { tag = "giang_one_hand" }
        design.note(card, R.string.giang_floating_keyboard_note)
        val floatingPref = AppPrefs.getInstance().keyboard.giangFloatingKeyboard
        floatingSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_floating_keyboard"
            setText(R.string.giang_floating_keyboard)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = floatingPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) floatingPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_light_mode_note)
        val lightPref = AppPrefs.getInstance().keyboard.giangLightMode
        lightModeSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_light_mode"
            setText(R.string.giang_light_mode)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = lightPref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) lightPref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_context_note)
    }

    private fun addAppearance(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_palette_24, R.string.giang_appearance_title)
        design.note(card, R.string.giang_appearance_note)
        appearanceGroup = choices(card, listOf(
            Choice(GiangPreferences.Appearance.System.name, R.string.giang_appearance_system),
            Choice(GiangPreferences.Appearance.Light.name, R.string.giang_appearance_light),
            Choice(GiangPreferences.Appearance.Dark.name, R.string.giang_appearance_dark)
        ), GiangPreferences.appearance().name) {
            GiangPreferences.setAppearance(GiangPreferences.Appearance.valueOf(it))
        }
        design.action(card, R.string.giang_theme_details, R.string.giang_theme_details_summary) {
            open(SettingsRoute.Theme)
        }
        design.action(card, R.string.giang_height, R.string.giang_height_summary) {
            open(SettingsRoute.VirtualKeyboard)
        }
        design.note(card, R.string.giang_appearance_phase_b)
    }

    private fun addMacrosAndQuickPhrases(parent: LinearLayout) {
        val macros = design.card(parent, R.drawable.ic_baseline_format_quote_24, R.string.giang_macros_title)
        design.note(macros, R.string.giang_macros_note)
        design.button(macros, R.string.giang_macros_open) { open(SettingsRoute.GiangMacros) }
        val quick = design.card(parent, R.drawable.ic_baseline_content_paste_24, R.string.giang_quick_title)
        design.note(quick, R.string.giang_quick_note)
        design.button(quick, R.string.giang_quick_open) { open(SettingsRoute.QuickPhraseList) }
    }

    private fun addClipboard(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_clipboard, R.string.giang_clipboard_title)
        design.note(card, R.string.giang_clipboard_note)
        val pref = AppPrefs.getInstance().clipboard.clipboardListening
        clipboardSwitch = SwitchCompat(requireContext()).apply {
            setText(R.string.giang_clipboard_toggle)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = pref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) pref.setValue(enabled)
            }
        }.also { card.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(card, R.string.giang_clipboard_retention)
        design.action(card, R.string.giang_clipboard_settings, R.string.giang_clipboard_settings_summary) {
            open(SettingsRoute.Clipboard)
        }
    }

    private var spacebarLabelField: AppCompatEditText? = null
    private var voiceModeSwitch: SwitchCompat? = null
    private var voiceLanguageGroup: RadioGroup? = null
    private var advancedTelexSwitch: SwitchCompat? = null
    private var consonantShortcutSwitch: SwitchCompat? = null
    private var nextWordSwitch: SwitchCompat? = null
    private var smartCorrectionSwitch: SwitchCompat? = null
    private var oneHandGroup: RadioGroup? = null
    private var floatingSwitch: SwitchCompat? = null
    private var lightModeSwitch: SwitchCompat? = null
    private var personalWordField: AppCompatEditText? = null

    private fun addVoiceAndPrivacy(parent: LinearLayout) {
        val voice = design.card(parent, R.drawable.ic_baseline_keyboard_voice_24, R.string.giang_voice_title).apply { tag = "giang_voice_title" }
        design.note(voice, R.string.giang_voice_note)
        val voicePref = AppPrefs.getInstance().keyboard.giangVoiceMode
        voiceModeSwitch = SwitchCompat(requireContext()).apply {
            tag = "giang_voice_mode"
            setText(R.string.giang_voice_mode)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = voicePref.getValue()
            setOnCheckedChangeListener { _, enabled ->
                if (!bindingControls) voicePref.setValue(enabled)
            }
        }.also { voice.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(voice, R.string.giang_voice_language_note)
        voiceLanguageGroup = choices(voice, listOf(
            Choice("vi", R.string.giang_voice_vi),
            Choice("en", R.string.giang_voice_en),
            Choice("auto", R.string.giang_voice_auto)
        ), AppPrefs.getInstance().keyboard.giangVoiceLanguage.getValue(), false) { value ->
            AppPrefs.getInstance().keyboard.giangVoiceLanguage.setValue(value)
        }
        val autoPeriodPref = AppPrefs.getInstance().keyboard.giangVoiceAutoPeriod
        SwitchCompat(requireContext()).apply {
            tag = "giang_voice_auto_period"
            setText(R.string.giang_voice_auto_period)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = autoPeriodPref.getValue()
            setOnCheckedChangeListener { _, enabled -> if (!bindingControls) autoPeriodPref.setValue(enabled) }
        }.also { voice.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(voice, R.string.giang_voice_auto_period_note)
        val commandsPref = AppPrefs.getInstance().keyboard.giangVoicePunctuationCommands
        SwitchCompat(requireContext()).apply {
            tag = "giang_voice_commands"
            setText(R.string.giang_voice_commands)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = commandsPref.getValue()
            setOnCheckedChangeListener { _, enabled -> if (!bindingControls) commandsPref.setValue(enabled) }
        }.also { voice.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(voice, R.string.giang_voice_commands_note)
        val beepPref = AppPrefs.getInstance().keyboard.giangVoiceBeep
        SwitchCompat(requireContext()).apply {
            tag = "giang_voice_beep"
            setText(R.string.giang_voice_beep)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = beepPref.getValue()
            setOnCheckedChangeListener { _, enabled -> if (!bindingControls) beepPref.setValue(enabled) }
        }.also { voice.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        val hapticPref = AppPrefs.getInstance().keyboard.giangVoiceHaptic
        SwitchCompat(requireContext()).apply {
            tag = "giang_voice_haptic"
            setText(R.string.giang_voice_haptic)
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(design.ink)
            minHeight = design.dp(56)
            thumbTintList = design.controlTint
            trackTintList = ColorStateList.valueOf(design.border)
            isChecked = hapticPref.getValue()
            setOnCheckedChangeListener { _, enabled -> if (!bindingControls) hapticPref.setValue(enabled) }
        }.also { voice.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        design.note(voice, R.string.giang_voice_policy)
        val privacy = design.card(parent, R.drawable.ic_baseline_info_24, R.string.giang_privacy_title).apply { tag = "giang_privacy_title" }
        design.note(privacy, R.string.giang_privacy_note)
        design.note(privacy, R.string.giang_privacy_voice)
    }

    private fun addLanguage(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_language_24, R.string.giang_language_title).apply { tag = "giang_language_title" }
        design.note(card, R.string.giang_language_note)
        languageGroup = choices(card, listOf(
            Choice("vi", R.string.giang_language_vi), Choice("en", R.string.giang_language_en)
        ), GiangPreferences.language(requireContext())) { GiangPreferences.setLanguage(requireContext(), it) }
    }

    private fun addAbout(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_info_24, R.string.giang_about_title).apply { tag = "giang_about_title" }
        design.action(card, R.string.giang_about_sources, R.string.giang_about_summary) { showSources() }
        design.action(card, R.string.giang_licences, R.string.giang_licences_summary) { open(SettingsRoute.License) }
    }

    private fun showSources() {
        sourcesDialog?.dismiss()
        sourcesDialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.giang_sources_title)
            .setMessage(R.string.giang_sources_message)
            .setPositiveButton(R.string.giang_licences) { _, _ -> open(SettingsRoute.License) }
            .setNegativeButton(R.string.giang_close, null)
            .create().also { dialog ->
                dialog.setOnDismissListener { sourcesDialog = null }
                dialog.show()
                dialog.window?.setBackgroundDrawable(design.shape(design.surface, 18, design.border))
                dialog.findViewById<TextView>(android.R.id.message)?.setTextColor(design.ink)
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(design.ink)
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(design.ink)
            }
    }

    private fun addAdvanced(parent: LinearLayout) {
        val card = design.card(parent, R.drawable.ic_baseline_settings_24, R.string.giang_advanced_title)
        design.note(card, R.string.giang_advanced_note)
        val options = design.column().apply {
            visibility = if (savedAdvancedExpanded) View.VISIBLE else View.GONE
        }
        val toggle = design.button(
            card,
            if (savedAdvancedExpanded) R.string.giang_advanced_collapse else R.string.giang_advanced_expand
        ) {}
        toggle.setOnClickListener {
            val expanded = options.visibility != View.VISIBLE
            savedAdvancedExpanded = expanded
            options.visibility = if (expanded) View.VISIBLE else View.GONE
            toggle.setText(if (expanded) R.string.giang_advanced_collapse else R.string.giang_advanced_expand)
        }
        card.addView(options, LinearLayout.LayoutParams(-1, -2))
        design.action(options, R.string.giang_advanced_global, R.string.giang_advanced_global_summary) {
            open(SettingsRoute.GlobalConfig)
        }
        design.action(options, R.string.giang_advanced_methods, R.string.giang_advanced_methods_summary) {
            open(SettingsRoute.InputMethodList)
        }
        design.action(options, R.string.giang_advanced_addons, R.string.giang_advanced_addons_summary) {
            open(SettingsRoute.AddonList)
        }
        design.action(options, R.string.giang_advanced_candidates, R.string.giang_advanced_candidates_summary) {
            open(SettingsRoute.CandidatesWindow)
        }
        design.action(options, R.string.giang_advanced_symbols, R.string.giang_advanced_symbols_summary) {
            open(SettingsRoute.Symbol)
        }
        design.action(options, R.string.giang_advanced_behavior, R.string.giang_advanced_behavior_summary) {
            open(SettingsRoute.Advanced)
        }
    }

    private fun choices(
        parent: LinearLayout,
        options: List<Choice>,
        selected: String?,
        compact: Boolean = true,
        onSelected: (String) -> Unit
    ): RadioGroup {
        val group = RadioGroup(requireContext()).apply {
            // Dọc ở màn nhỏ hoặc chữ lớn để không cắt tiếng Việt.
            orientation = if (compact && resources.configuration.screenWidthDp >= 400 &&
                resources.configuration.fontScale <= 1.1f) RadioGroup.HORIZONTAL else RadioGroup.VERTICAL
        }
        options.forEach { choice ->
            val button = AppCompatRadioButton(requireContext()).apply {
                id = View.generateViewId()
                tag = choice.value
                setText(choice.label)
                textSize = 15f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                setTextColor(design.ink)
                buttonTintList = design.controlTint
                minHeight = design.dp(48)
                setPadding(design.dp(2), design.dp(5), design.dp(6), design.dp(5))
            }
            val horizontal = group.orientation == RadioGroup.HORIZONTAL
            group.addView(button, RadioGroup.LayoutParams(if (horizontal) 0 else -1, -2,
                if (horizontal) 1f else 0f))
            if (choice.value == selected) group.check(button.id)
        }
        group.setOnCheckedChangeListener { radioGroup, id ->
            if (!bindingControls && id != View.NO_ID) {
                (radioGroup.findViewById<View>(id)?.tag as? String)?.let(onSelected)
            }
        }
        parent.addView(group, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = design.dp(6) })
        return group
    }

    private fun selectChoice(group: RadioGroup?, value: String?) {
        group ?: return
        bindingControls = true
        val id = (0 until group.childCount).map { group.getChildAt(it) }
            .firstOrNull { it.tag == value }?.id ?: View.NO_ID
        group.check(id)
        bindingControls = false
    }

    private fun open(route: SettingsRoute) {
        testEditor?.let { editor ->
            inputMethodManager().hideSoftInputFromWindow(editor.windowToken, 0)
            editor.clearFocus()
        }
        navigateWithAnim(route)
    }

    private fun inputMethodManager() = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

    private fun systemAction(action: () -> Unit) {
        try {
            action()
        } catch (_: ActivityNotFoundException) {
            toast(R.string.giang_action_unavailable)
        } catch (_: SecurityException) {
            toast(R.string.giang_action_unavailable)
        }
    }

    private fun toast(@StringRes message: Int) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
    }
}
