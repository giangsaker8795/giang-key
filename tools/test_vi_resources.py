#!/usr/bin/env python3
"""Kiểm tra tài nguyên tiếng Việt, không cần Android SDK hay gói ngoài.

Chạy từ bất kỳ thư mục nào: python3 tools/test_vi_resources.py
Đọc values/*.xml và values-vi/*.xml của app và lib/common (nếu có).
Không ghi tệp, không sửa tài nguyên và không gọi công cụ build.
"""

from collections import Counter
from pathlib import Path
import re
import sys
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
KINDS = frozenset({"string", "plurals", "string-array"})
MODULES = ("app", "lib/common")
FORMAT = re.compile(
    r"%(?:[1-9]\d*\$)?[-#+ 0,(<]*\d*(?:\.\d+)?"
    r"(?:[tT][A-Za-z]|[bBhHsScCdoxXeEfgGaAn%])"
)
ESCAPED_TAG = re.compile(r"</?[A-Za-z][^>]*>")
CONTROLS = re.compile(r"\\(?:[nrt\\]|u[0-9a-fA-F]{4})")
PROTECTED = re.compile(
    r"Resources\.getDisplayMetrics|Display\.getRealSize|data/rime|"
    r"(?<!\w)\.(?:conf\.in|conf|dict|txt|zip)\b|"
    r"\b(?:fcitx5-android|Fcitx5|Fcitx|UniKey|Telex|VNI|VIQR|Pinyin|"
    r"libime|sogou|Logcat|RIME|EditorInfo|EditText|WindowInsets|GitHub|"
    r"Git|API|JSON|vivo|Origin OS)\b",
    re.IGNORECASE,
)
# Nhãn kỹ thuật/thương hiệu và ghi công pháp lý được giữ nguyên.
TECHNICAL_ONLY = frozenset({
    "Giang Key", "Fcitx5", "Fcitx", "UniKey", "Telex", "VNI", "VIQR", "Pinyin",
    "UTF-8", "ASCII", "Unicode", "API", "JSON", "Git", "GitHub",
    "EditorInfo", "EditText", "WindowInsets", "libime", "sogou", "RIME",
    "English",  # Tên tự gọi của ngôn ngữ trong bộ chọn ngôn ngữ.
    "Giang.Pro.VN",  # Tên riêng Giang.Pro.VN giữ nguyên ở mọi ngôn ngữ.
    "Fcitx5 for Android: LGPL-2.1-or-later. UniKey engine: LGPL-2.0-or-later. "
    "Wrapper UniKey cho Fcitx: GPL-2.0-or-later.",
})
VIETNAMESE_LETTERS = re.compile(
    "[ăâđêôơưĂÂĐÊÔƠƯàáảãạằắẳẵặầấẩẫậèéẻẽẹềếểễệìíỉĩị"
    "òóỏõọồốổỗộờớởỡợùúủũụừứửữựỳýỷỹỵ"
    "ÀÁẢÃẠẰẮẲẴẶẦẤẨẪẬÈÉẺẼẸỀẾỂỄỆÌÍỈĨỊ"
    "ÒÓỎÕỌỒỐỔỖỘỜỚỞỠỢÙÚỦŨỤỪỨỬỮỰỲÝỶỸỴ]"
)


def read_resources(directory):
    """Trả về (loại, tên) -> phần tử; không âm thầm ghi đè khóa trùng."""
    result = {}
    for path in sorted(directory.glob("*.xml")):
        root = ET.parse(path).getroot()
        if root.tag != "resources":
            raise ValueError(f"{path}: phần tử gốc phải là resources")
        for node in root:
            if node.tag not in KINDS:
                continue
            name = node.get("name")
            if not name:
                raise ValueError(f"{path}: tài nguyên thiếu name")
            key = (node.tag, name)
            if key in result:
                raise ValueError(f"{path}: khóa trùng {key}")
            result[key] = node
    return result


def text(node):
    return "".join(node.itertext())


def variants(node):
    if node.tag == "string":
        return {"value": node}
    children = list(node)
    if any(child.tag != "item" for child in children):
        raise ValueError(f"{node.get('name')}: chỉ được chứa item")
    if node.tag == "string-array":
        return {str(index): item for index, item in enumerate(children)}
    quantities = [item.get("quantity") for item in children]
    if len(set(quantities)) != len(quantities):
        raise ValueError(f"{node.get('name')}: quantity bị trùng")
    if not set(quantities) <= {"zero", "one", "two", "few", "many", "other"}:
        raise ValueError(f"{node.get('name')}: quantity không hợp lệ")
    if "other" not in quantities:
        raise ValueError(f"{node.get('name')}: plurals thiếu other")
    return dict(zip(quantities, children))


def format_signature(value):
    # Giữ nguyên toàn bộ token: chỉ số, kiểu, flags, width và precision.
    # Cho phép đảo vị trí token có chỉ số; token ngầm định phải giữ thứ tự.
    tokens = FORMAT.findall(value)
    implicit = tuple(t for t in tokens if not re.match(r"%[1-9]\d*\$", t))
    literal_percents = FORMAT.sub("", value).count("%")
    return Counter(tokens), implicit, literal_percents


def markup_signature(node):
    # Phân biệt &lt;b&gt; với thẻ XML <b> thật; không làm mất markup.
    inline = tuple(
        (child.tag, tuple(sorted(child.attrib.items())), markup_signature(child))
        for child in node
    )
    escaped = tuple(ESCAPED_TAG.findall(text(node)))
    return inline, escaped


def android_escape_errors(value):
    errors = []
    index = 0
    quoted = False
    while index < len(value):
        char = value[index]
        if char == "\\":
            if index + 1 == len(value):
                errors.append("dấu gạch chéo ngược ở cuối chuỗi")
                break
            following = value[index + 1]
            if following == "u":
                digits = value[index + 2:index + 6]
                if not re.fullmatch(r"[0-9a-fA-F]{4}", digits):
                    errors.append("escape Unicode không hợp lệ")
                index += 6
                continue
            if following not in "nrt\\\'\"@?":
                errors.append(f"escape không hợp lệ: \\{following}")
            index += 2
            continue
        if char == '"':
            quoted = not quoted
        elif char == "'" and not quoted:
            errors.append("apostrophe chưa escape bằng \\ trước dấu nháy")
        index += 1
    if quoted:
        errors.append("dấu nháy kép chưa đóng")
    return errors


def technical_only(value):
    value = value.strip()
    return (
        value in TECHNICAL_ONLY
        or bool(re.fullmatch(r"[@?](?:[\w.]+:)?[\w./]+", value))
        or bool(re.fullmatch(r"[\w./-]+\.(?:conf|in|dict|txt|zip|json)", value))
        or not any(char.isalpha() for char in FORMAT.sub("", value))
    )


class VietnameseResources(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.modules = {}
        for module in MODULES:
            res = ROOT / module / "src/main/res"
            source_dir = res / "values"
            if not source_dir.is_dir():
                if module == "app":
                    raise AssertionError("Không tìm thấy app/src/main/res/values")
                continue
            source = {
                key: node for key, node in read_resources(source_dir).items()
                if node.get("translatable", "true").lower() != "false"
            }
            cls.modules[module] = (source, read_resources(res / "values-vi"))

    def pairs(self):
        for module, (source, translated) in self.modules.items():
            for key in sorted(source.keys() & translated.keys()):
                a, b = source[key], translated[key]
                va, vb = variants(a), variants(b)
                for variant in sorted(va.keys() & vb.keys()):
                    yield module, key, variant, a, b, va[variant], vb[variant]

    def test_01_xml_and_key_coverage(self):
        self.assertTrue(self.modules.get("app", ({}, {}))[0], "app rỗng")
        for module, (source, translated) in self.modules.items():
            with self.subTest(module=module):
                self.assertEqual(
                    set(source), set(translated),
                    f"Thiếu: {sorted(source.keys() - translated.keys())}; "
                    f"thừa hoặc không được dịch: {sorted(translated.keys() - source.keys())}",
                )
                for node in translated.values():
                    self.assertNotEqual(node.get("translatable"), "false")

    def test_02_arrays_and_plurals(self):
        for module, (source, translated) in self.modules.items():
            for key in source.keys() & translated.keys():
                with self.subTest(module=module, key=key):
                    self.assertEqual(set(variants(source[key])), set(variants(translated[key])))

    def test_03_placeholders(self):
        for module, key, variant, a, b, va, vb in self.pairs():
            with self.subTest(module=module, key=key, variant=variant):
                self.assertEqual(a.get("formatted", "true"), b.get("formatted", "true"))
                if a.get("formatted", "true") != "false":
                    self.assertEqual(format_signature(text(va)), format_signature(text(vb)))

    def test_04_markup_and_control_escapes(self):
        for module, key, variant, _, _, va, vb in self.pairs():
            with self.subTest(module=module, key=key, variant=variant):
                self.assertEqual(markup_signature(va), markup_signature(vb))
                self.assertEqual(Counter(CONTROLS.findall(text(va))),
                                 Counter(CONTROLS.findall(text(vb))))
                self.assertFalse(android_escape_errors(text(vb)),
                                 android_escape_errors(text(vb)))

    def test_05_nonempty_and_not_stub_or_english_fallback(self):
        for module, key, variant, _, _, va, vb in self.pairs():
            with self.subTest(module=module, key=key, variant=variant):
                value = text(vb).strip()
                self.assertTrue(value, "Bản dịch rỗng")
                self.assertIsNone(re.search(
                    r"\b(?:TODO|TBD|FIXME|PLACEHOLDER|TRANSLATE_ME)\b", value,
                    re.IGNORECASE,
                ), "Bản dịch giữ chỗ")
                if key[1] not in {"app_name_release", "app_name_debug"}:
                    if value == text(va).strip():
                        self.assertTrue(
                            technical_only(value) or VIETNAMESE_LETTERS.search(value),
                            "Vẫn giữ nguyên tiếng Anh",
                        )

    def test_06_protected_technical_tokens(self):
        for module, key, variant, _, _, va, vb in self.pairs():
            if key[1] in {"app_name_release", "app_name_debug"}:
                continue
            with self.subTest(module=module, key=key, variant=variant):
                self.assertEqual(
                    Counter(token.lower() for token in PROTECTED.findall(text(va))),
                    Counter(token.lower() for token in PROTECTED.findall(text(vb))),
                    "Đã đổi tên kỹ thuật, thương hiệu, đường dẫn hoặc đuôi tệp",
                )

    def test_07_giang_key_names(self):
        translated = self.modules["app"][1]
        self.assertEqual(text(translated[("string", "app_name_release")]), "Giang Key")
        self.assertEqual(text(translated[("string", "app_name_debug")]),
                         "Giang Key (Kiểm thử)")

    def test_08_checker_regressions(self):
        self.assertNotEqual(format_signature("%1$s"), format_signature("%s"))
        self.assertNotEqual(format_signature("%d"), format_signature("%s"))
        self.assertNotEqual(format_signature("%1$s %1$s"), format_signature("%1$s"))
        self.assertNotEqual(format_signature("%s %d"), format_signature("%d %s"))
        self.assertNotEqual(format_signature("%1$.2f"), format_signature("%1$f"))
        self.assertEqual(format_signature("%1$s %2$d"),
                         format_signature("%2$d %1$s"))
        self.assertEqual(format_signature("%% %n %1$tm %1$tY")[2], 0)
        self.assertTrue(android_escape_errors("don't"))
        self.assertFalse(android_escape_errors("don\\'t"))
        self.assertFalse(android_escape_errors('"don\'t"'))
        self.assertFalse(android_escape_errors(r'nhấn \"phím\"\n'))
        self.assertTrue(android_escape_errors(r"\q"))
        self.assertTrue(android_escape_errors(r"\u123"))
        self.assertFalse(android_escape_errors(r"\u1EBF"))
        escaped = ET.fromstring("<string>&lt;b&gt;x&lt;/b&gt;</string>")
        inline = ET.fromstring("<string><b>x</b></string>")
        self.assertNotEqual(markup_signature(escaped), markup_signature(inline))
        plural = ET.fromstring('<plurals><item quantity="other">%d</item></plurals>')
        self.assertEqual(set(variants(plural)), {"other"})
        array = ET.fromstring('<string-array><item>A</item><item>B</item></string-array>')
        self.assertEqual(set(variants(array)), {"0", "1"})


def report():
    for module in MODULES:
        if module not in VietnameseResources.modules:
            print(f"{module}: không có res/values, không có tài nguyên cần dịch.")
            continue
        source, translated = VietnameseResources.modules[module]
        count = len(source.keys() & translated.keys())
        kinds = Counter(key[0] for key in source)
        units = sum(len(variants(node)) for node in source.values())
        print(f"{module}: coverage {count}/{len(source)} khóa; "
              f"string={kinds['string']}, plurals={kinds['plurals']}, "
              f"string-array={kinds['string-array']}; {units} mục văn bản.")
    print("PASS: XML, độ phủ khóa, placeholders, markup, Android escapes, "
          "tên kỹ thuật và tên Giang Key.")


if __name__ == "__main__":
    suite = unittest.defaultTestLoader.loadTestsFromTestCase(VietnameseResources)
    result = unittest.TextTestRunner(verbosity=2).run(suite)
    if result.wasSuccessful():
        report()
    sys.exit(0 if result.wasSuccessful() else 1)
