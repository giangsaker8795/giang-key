# TinyASR (vendored)

Source vendored from https://github.com/dkaraush/tinyasr at commit
c2e03f26442ab2e4b9e14c3919a85eede2f86d84 (2026-12-31), Apache License 2.0
(see LICENSE). Only `src/` and `include/` are vendored; the upstream repo
also carries every language model, which would bloat clones and CI.

Models shipped in the APK assets (`platforms/android/ime/src/main/assets/tinyasr/`):
`vi.tzf.gz` (Vietnamese recognizer) and `silero_vad.onnx.gz` (Silero VAD, MIT),
from https://huggingface.co/TelegramMessenger/TinyASR, Apache-2.0.
