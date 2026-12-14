/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.annotation.Keep
import androidx.core.view.allViews
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.KeyState
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.data.giang.GiangAutoCapRules
import org.fcitx.fcitx5.android.data.giang.GiangQuickRules
import org.fcitx.fcitx5.android.data.giang.GiangQuickTransform
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.core.CapabilityFlags
import org.fcitx.fcitx5.android.input.broadcast.InputBroadcastReceiver
import org.fcitx.fcitx5.android.input.popup.PopupAction
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class TextKeyboard(
    context: Context,
    theme: Theme,
    private val service: org.fcitx.fcitx5.android.input.FcitxInputMethodService? = null
) : BaseKeyboard(context, theme, Layout), InputBroadcastReceiver {

    private var broadcastEditorInfo: EditorInfo? = null
    private var broadcastCapabilityFlags: CapabilityFlags = CapabilityFlags.DefaultFlags
    private var currentLanguageCode: String = ""

    // TextKeyboard không nằm trong danh sách receiver của InputBroadcaster,
    // nên đọc EditorInfo/CapabilityFlags trực tiếp từ service đang chạy.
    private val editorInfo: EditorInfo?
        get() = try {
            service?.currentInputEditorInfo ?: broadcastEditorInfo
        } catch (_: Exception) {
            broadcastEditorInfo
        }
    private val capabilityFlags: CapabilityFlags
        get() = broadcastCapabilityFlags

    override fun onStartInput(info: EditorInfo, capFlags: CapabilityFlags) {
        broadcastEditorInfo = info
        broadcastCapabilityFlags = capFlags
        post { refreshAutoCapitalizeLabel() }
    }

    override fun onSelectionUpdate(start: Int, end: Int) {
        // Con trỏ đổi vị trí có thể vào/ra đầu dòng/đầu câu; tính lại nhãn ngay.
        post { refreshAutoCapitalizeLabel() }
    }

    enum class CapsState { None, Once, Lock }

    companion object {
        const val Name = "Text"

        val NumberRowLayout: List<List<KeyDef>> = listOf(
            listOf(
                SymbolKey("1", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("2", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("3", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("4", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("5", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("6", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("7", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("8", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("9", 0.1f, KeyDef.Appearance.Variant.Alternative, null),
                SymbolKey("0", 0.1f, KeyDef.Appearance.Variant.Alternative, null)
            )
        )

        val Layout: List<List<KeyDef>> = listOf(
            listOf(
                AlphabetKey("Q", "1"),
                AlphabetKey("W", "2"),
                AlphabetKey("E", "3"),
                AlphabetKey("R", "4"),
                AlphabetKey("T", "5"),
                AlphabetKey("Y", "6"),
                AlphabetKey("U", "7"),
                AlphabetKey("I", "8"),
                AlphabetKey("O", "9"),
                AlphabetKey("P", "0")
            ),
            listOf(
                AlphabetKey("A", "@"),
                AlphabetKey("S", "*"),
                AlphabetKey("D", "+"),
                AlphabetKey("F", "-"),
                AlphabetKey("G", "="),
                AlphabetKey("H", "/"),
                AlphabetKey("J", "#"),
                AlphabetKey("K", "("),
                AlphabetKey("L", ")")
            ),
            listOf(
                CapsKey(),
                AlphabetKey("Z", "'"),
                AlphabetKey("X", ":"),
                AlphabetKey("C", "\""),
                AlphabetKey("V", "?"),
                AlphabetKey("B", "!"),
                AlphabetKey("N", "~"),
                AlphabetKey("M", "\\"),
                BackspaceKey()
            ),
            listOf(
                LayoutSwitchKey("?123", ""),
                CommaKey(0.1f, KeyDef.Appearance.Variant.Alternative),
                LanguageKey(),
                SpaceKey(),
                SymbolKey(".", 0.1f, KeyDef.Appearance.Variant.Alternative),
                ReturnKey()
            )
        )
    }

    val caps: ImageKeyView by lazy { findViewById(R.id.button_caps) }
    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val quickphrase: ImageKeyView by lazy { findViewById(R.id.button_quickphrase) }
    val lang: ImageKeyView by lazy { findViewById(R.id.button_lang) }
    val space: TextKeyView by lazy { findViewById(R.id.button_space) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    private val showLangSwitchKey = AppPrefs.getInstance().keyboard.showLangSwitchKey

    @Keep
    private val showLangSwitchKeyListener = ManagedPreference.OnChangeListener<Boolean> { _, v ->
        updateLangSwitchKey(v)
    }

    private val keepLettersUppercase by AppPrefs.getInstance().keyboard.keepLettersUppercase

    private val giangNumberRowPref = AppPrefs.getInstance().keyboard.giangNumberRow

    @Keep
    private val giangNumberRowListener = ManagedPreference.OnChangeListener<Boolean> { _, v ->
        updateGiangNumberRow(v)
    }

    // Tạo trực tiếp (không lazy): attachGiangNumberRowAboveKeyboard() chạy trong init,
    // lazy delegate chưa kịp khởi tạo sẽ NPE đã thấy trong crash log 18:35/18:36.
    private val giangNumberRowView: BaseKeyboard =
        object : BaseKeyboard(context, theme, NumberRowLayout) {}

    init {
        updateLangSwitchKey(showLangSwitchKey.getValue())
        showLangSwitchKey.registerOnChangeListener(showLangSwitchKeyListener)
        giangNumberRowPref.registerOnChangeListener(giangNumberRowListener)
        attachGiangNumberRowAboveKeyboard()
    }

    private fun updateGiangNumberRow(enabled: Boolean) {
        giangNumberRowView.visibility = if (enabled) View.VISIBLE else View.GONE
        giangNumberRowView.keyActionListener = keyActionListener
        giangNumberRowView.popupActionListener = popupActionListener
        requestLayout()
    }

    // Bọc hàng số + thân bàn phím trong một cột dọc có trọng số chiều cao bằng nhau.
    // Không dùng WRAP_CONTENT cho các hàng con: ConstraintLayout con tự nó không có
    // chiều cao nội tại và sẽ sập xuống 0 khi nằm trong LinearLayout wrap-content.
    private fun attachGiangNumberRowAboveKeyboard() {
        if (parent is android.widget.LinearLayout) return
        val rows = (0 until childCount)
            .map { getChildAt(it) }
            .filterIsInstance<androidx.constraintlayout.widget.ConstraintLayout>()
            .toList()
        if (rows.isEmpty()) return
        rows.forEach { removeView(it) }
        val wrapper = android.widget.LinearLayout(context).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            layoutParams = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams(
                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_PARENT,
                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.MATCH_CONSTRAINT
            ).apply {
                topToTop = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID
                startToStart = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID
                endToEnd = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID
                bottomToBottom = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID
            }
        }
        addView(wrapper)
        fun weightedChild(child: android.view.View) {
            wrapper.addView(
                child,
                android.widget.LinearLayout.LayoutParams(
                    android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            )
        }
        weightedChild(giangNumberRowView)
        rows.forEach { weightedChild(it) }
        updateGiangNumberRow(giangNumberRowPref.getValue())
    }

    private val textKeys: List<TextKeyView> by lazy {
        allViews.filterIsInstance(TextKeyView::class.java).toList()
    }

    private var capsState: CapsState = CapsState.None

    private fun transformAlphabet(c: String): String {
        return when (capsState) {
            CapsState.None ->
                if (autoCapitalizePending) c.uppercase() else c.lowercase()
            else -> c.uppercase()
        }
    }

    private fun giangQuickTransformFor(action: KeyAction.FcitxKeyAction): GiangQuickTransform? {
        if (action.act.length != 1) return null
        val nextChar = action.act.single()
        if (!nextChar.isLetter() || nextChar.isUpperCase()) return null
        val typedWord = giangCurrentAsciiWord()
        val prefs = AppPrefs.getInstance().keyboard
        if (prefs.giangAdvancedTelex.getValue()) {
            GiangQuickRules.advancedTelexTransform(typedWord, nextChar)?.let { return it }
        }
        if (prefs.giangConsonantShortcut.getValue()) {
            // Đầu từ: áp dụng ngay. Cuối từ chỉ áp khi phím hiện tại tự nó là phím cuối,
            // tức người dùng vừa gõ một phụ âm có thể kết thúc từ; ở bàn phím ảo không có
            // tín hiệu biên từ tiếp theo nên chỉ áp dụng ở đầu từ để tránh biến đổi sai.
            GiangQuickRules.consonantShortcutTransform(typedWord, nextChar, false)?.let { return it }
        }
        return null
    }

    private fun giangCurrentAsciiWord(): String {
        val before = try {
            service?.currentInputConnection?.getTextBeforeCursor(96, 0)?.toString().orEmpty()
        } catch (_: Exception) {
            ""
        }
        val start = before.indexOfLast { it.isWhitespace() } + 1
        return before.substring(start).takeWhile { it.isLetter() && it.code < 128 }
    }

    // Nhãn phím HOA chỉ khi CapsLock/Shift đang bật, hoặc Giang vừa xác định con trỏ
    // ở đầu dòng/đầu câu cần tự viết hoa. Không lưu cờ chốt cứng: mỗi lần cập nhật nhãn
    // đều tính lại từ ngữ cảnh hiện tại nên di chuyển con trỏ/xóa chữ vẫn đúng.
    private var autoCapitalizePending: Boolean = false

    private fun refreshAutoCapitalizeLabel() {
        val next = capsState == CapsState.None && shouldAutoCapitalize()
        if (next == autoCapitalizePending) return
        autoCapitalizePending = next
        if (next) {
            caps.img.imageResource = R.drawable.ic_capslock_once
        } else {
            updateCapsButtonIcon()
        }
        updateAlphabetKeys()
    }

    /**
     * Tự viết hoa chỉ khi: công tắc Giang bật, IME đang là tiếng Việt/Anh (Latin),
     * ô không thuộc nhóm cấm sửa (mật khẩu/email/URI/số/điện thoại/ngày giờ/TYPE_NULL),
     * và ngữ cảnh ngay trước con trỏ thuộc đầu dòng/đầu câu. Tính lại mỗi phím bấm
     * nên đúng cả khi di chuyển con trỏ/xóa chữ; không dùng cờ pending chốt cứng.
     */
    private fun shouldAutoCapitalize(): Boolean {
        if (!AppPrefs.getInstance().keyboard.autoCapitalize.getValue()) return false
        val lang = currentLanguageCode.lowercase()
        if (lang.isNotEmpty() && !(lang.startsWith("vi") || lang.startsWith("en"))) return false
        val info = editorInfo ?: return false
        val inputType = info.inputType
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        if (typeClass == InputType.TYPE_NULL ||
            typeClass == InputType.TYPE_CLASS_NUMBER ||
            typeClass == InputType.TYPE_CLASS_PHONE ||
            typeClass == InputType.TYPE_CLASS_DATETIME
        ) return false
        if (typeClass == InputType.TYPE_CLASS_TEXT) {
            val variation = inputType and InputType.TYPE_MASK_VARIATION
            if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI
            ) return false
            val flags = inputType and InputType.TYPE_MASK_FLAGS
            if (flags and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0) return false
            // Không chặn theo NO_PERSONALIZED_LEARNING: cờ đó chỉ cấm học từ điển cá nhân,
            // không đồng nghĩa ô mật khẩu. Ô mật khẩu đã bị loại ở variation phía trên.
        }
        // Sensitive ở đây được suy từ NO_PERSONALIZED_LEARNING; không dùng nó để chặn tự viết hoa.
        // Mật khẩu thật đã bị loại theo variation Password ở trên và cờ Password dưới đây.
        if (capabilityFlags.has(org.fcitx.fcitx5.android.core.CapabilityFlag.Password) ||
            capabilityFlags.has(org.fcitx.fcitx5.android.core.CapabilityFlag.NoAutoUpperCase)
        ) return false
        val before = try {
            service?.currentInputConnection?.getTextBeforeCursor(
                GiangAutoCapRules.CONTEXT_LENGTH, 0
            )
        } catch (_: Exception) {
            null
        }
        return GiangAutoCapRules.shouldCapitalize(before)
    }

    private var punctuationMapping: Map<String, String> = mapOf()
    private fun transformPunctuation(p: String) = punctuationMapping.getOrDefault(p, p)

    override fun onAction(action: KeyAction, source: KeyActionListener.Source) {
        var transformed = action
        when (action) {
            is KeyAction.FcitxKeyAction -> when (source) {
                KeyActionListener.Source.Keyboard -> {
                    val quick = giangQuickTransformFor(action)
                    if (quick != null) {
                        transformed = KeyAction.CommitAction(quick.insertion)
                        // Xóa các ký tự ASCII đã gõ của quy tắc ngay trên máy rồi chèn kết quả;
                        // không gửi chuỗi thô xuống engine để Telex chuẩn không xử lý lại.
                        service?.postQuickTransform(quick)
                        post { refreshAutoCapitalizeLabel() }
                        post { service?.hideGiangNextWordSuggestions() }
                        return
                    }
                    val autoCaps = capsState == CapsState.None &&
                        action.act.length == 1 && action.act.single().isLetter() &&
                        shouldAutoCapitalize()
                    if (autoCaps) {
                        transformed = action.copy(
                            act = action.act.uppercase(),
                            states = KeyStates(KeyState.Virtual, KeyState.Shift)
                        )
                        // Đã gõ chữ đầu HOA: tính lại nhãn ngay, ngữ cảnh mới ở giữa từ/câu
                        // nên nhãn quay về thường thay vì giữ HOA như bản trước.
                        post { refreshAutoCapitalizeLabel() }
                    } else when (capsState) {
                        CapsState.None -> {
                            transformed = action.copy(act = action.act.lowercase())
                        }
                        CapsState.Once -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.Shift)
                            )
                            switchCapsState()
                        }
                        CapsState.Lock -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.CapsLock)
                            )
                        }
                    }
                }
                KeyActionListener.Source.Popup -> {
                    if (capsState == CapsState.Once) {
                        switchCapsState()
                    }
                }
            }
            is KeyAction.CapsAction -> switchCapsState(action.lock)
            else -> {}
        }
        super.onAction(transformed, source)
        // Mọi phím đều có thể đổi ngữ cảnh ngay trước con trỏ (dấu chấm, khoảng trắng,
        // Enter, Backspace, di chuyển/xóa vùng chọn...). Tính lại nhãn sau khi phím đã
        // được chuyển xuống tầng dưới để nhãn HOA/thường luôn khớp chữ sắp gõ tiếp theo.
        post { refreshAutoCapitalizeLabel() }
        // Gợi ý từ tiếp theo chỉ hiện sau phím cách hoàn chỉnh; sửa lỗi an toàn cũng chạy
        // ngay sau phím cách. Mọi phím khác đều ẩn gợi ý để không gợi ý giữa từ.
        if (transformed is KeyAction.FcitxKeyAction && transformed.act == " ") {
            post {
                val corrected = service?.applyGiangSmartCorrectionAfterSpace() == true
                if (!corrected) service?.showGiangNextWordSuggestions()
            }
        } else {
            post { service?.hideGiangNextWordSuggestions() }
        }
    }

    override fun onAttach() {
        capsState = CapsState.None
        autoCapitalizePending = false
        updateCapsButtonIcon()
        updateAlphabetKeys()
        updateGiangNumberRow(giangNumberRowPref.getValue())
        post { refreshAutoCapitalizeLabel() }
    }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }

    override fun onPunctuationUpdate(mapping: Map<String, String>) {
        punctuationMapping = mapping
        updatePunctuationKeys()
    }

    override fun onInputMethodUpdate(ime: InputMethodEntry) {
        currentLanguageCode = ime.languageCode
        applyGiangSpacebarLogo()
        if (capsState != CapsState.None) {
            switchCapsState()
        }
    }

    private fun applyGiangSpacebarLogo() {
        val prefs = AppPrefs.getInstance().keyboard
        val placement = prefs.giangLogoPlacement.getValue()
        val showOnSpacebar = placement == "spacebar" || placement == "both"
        val configured = prefs.giangSpacebarLabel.getValue().trim()
        val custom = if (showOnSpacebar) {
            org.fcitx.fcitx5.android.data.giang.GiangKeyboardLogoStore.decoded(context)
        } else null
        if (custom != null) {
            val drawable = android.graphics.drawable.BitmapDrawable(resources, custom)
            val sizeDp = when (prefs.giangLogoSize.getValue()) { "small" -> 18; "large" -> 30; else -> 24 }
            val sizePx = (sizeDp * resources.displayMetrics.density).toInt()
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.alpha = (prefs.giangLogoOpacity.getValue().coerceIn(0, 100) * 255 / 100)
            space.mainText.text = ""
            space.mainText.setCompoundDrawables(drawable, null, null, null)
            space.mainText.compoundDrawablePadding = (4 * resources.displayMetrics.density).toInt()
            space.mainText.alpha = 1f
        } else {
            space.mainText.setCompoundDrawables(null, null, null, null)
            space.mainText.text = configured
            space.mainText.alpha = 1f
        }
    }

    private fun transformPopupPreview(c: String): String {
        if (c.length != 1) return c
        if (c[0].isLetter()) return transformAlphabet(c)
        return transformPunctuation(c)
    }

    override fun onPopupAction(action: PopupAction) {
        val newAction = when (action) {
            is PopupAction.PreviewAction -> action.copy(content = transformPopupPreview(action.content))
            is PopupAction.PreviewUpdateAction -> action.copy(content = transformPopupPreview(action.content))
            is PopupAction.ShowKeyboardAction -> {
                when (action.keyboard) {
                    is KeyDef.Popup.Keyboard.Preset -> {
                        val label = action.keyboard.label
                        if (label.length == 1 && label[0].isLetter())
                            action.copy(
                                keyboard = action.keyboard.copy(label = transformAlphabet(label))
                            )
                        else action
                    }
                    is KeyDef.Popup.Keyboard.Explicit -> action
                }
            }
            else -> action
        }
        super.onPopupAction(newAction)
    }

    private fun switchCapsState(lock: Boolean = false) {
        capsState =
            if (lock) {
                when (capsState) {
                    CapsState.Lock -> CapsState.None
                    else -> CapsState.Lock
                }
            } else {
                when (capsState) {
                    CapsState.None -> CapsState.Once
                    else -> CapsState.None
                }
            }
        if (capsState != CapsState.None) autoCapitalizePending = false
        updateCapsButtonIcon()
        updateAlphabetKeys()
        if (capsState == CapsState.None) {
            post { refreshAutoCapitalizeLabel() }
        }
    }

    private fun updateCapsButtonIcon() {
        caps.img.apply {
            imageResource = when (capsState) {
                CapsState.None -> R.drawable.ic_capslock_none
                CapsState.Once -> R.drawable.ic_capslock_once
                CapsState.Lock -> R.drawable.ic_capslock_lock
            }
        }
    }

    private fun updateLangSwitchKey(visible: Boolean) {
        lang.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun updateAlphabetKeys() {
        // Nhãn phím chữ luôn đổi theo chế độ Caps hiện tại (None=thường, Once/Lock=HOA).
        // Chỉ khi người dùng tự bật "luôn hiện chữ hoa" trong cài đặt nâng cao mới ép HOA cố định;
        // mặc định của Giang là tắt nên gõ thường nhìn thấy chữ thường, bấm Shift nhìn thấy chữ HOA.
        // Lỗi cũ: dùng `return` trong forEach khi gặp phím không phải AltText sẽ thoát khỏi callback
        // của phím đó nhưng vẫn bỏ qua việc cập nhật các phím chữ chính nếu thứ tự lặp không đúng;
        // thực tế AltTextKeyView kế thừa TextKeyView nên phải xử lý mọi TextKeyView có nhãn 1 chữ cái.
        textKeys.forEach { keyView ->
            val appearance = keyView.def as? KeyDef.Appearance.AltText ?: return@forEach
            val str = appearance.displayText
            if (str.length != 1 || !str[0].isLetter()) return@forEach
            keyView.mainText.isAllCaps = false
            keyView.mainText.text =
                if (keepLettersUppercase) str.uppercase() else transformAlphabet(str)
        }
    }

    private fun updatePunctuationKeys() {
        textKeys.forEach {
            if (it is AltTextKeyView) {
                it.def as KeyDef.Appearance.AltText
                it.altText.text = transformPunctuation(it.def.altText)
            } else {
                it.def as KeyDef.Appearance.Text
                it.mainText.text = it.def.displayText.let { str ->
                    if (str[0].run { isLetter() || isWhitespace() }) return@forEach
                    transformPunctuation(str)
                }
            }
        }
    }

}