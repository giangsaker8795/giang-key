# Phát hành Giang Key — keystore cố định và GitHub Secrets

Bản release chính thức phải ký bằng **keystore cố định do Giảng tự tạo và
tự giữ**. Không gửi file keystore, mật khẩu keystore hay mật khẩu khóa qua
chat. Mất keystore = không cập nhật đè được bản đã phát hành nữa, nên sao
lưu keystore + mật khẩu ở 2 nơi ngoại tuyến riêng nhau.

## 1. Tạo keystore (làm 1 lần, trên máy của Giảng)

Cần JDK (có sẵn `keytool`). Chạy:

```
keytool -genkeypair -v -keystore giang-key-release.jks -alias giangkey -keyalg RSA -keysize 2048 -validity 10000
```

`keytool` sẽ hỏi mật khẩu keystore, tên/tổ chức và mật khẩu khóa — tự đặt,
tự ghi lại ở nơi an toàn.

## 2. Đưa vào GitHub Secrets

Trang đúng: https://github.com/giangsaker8795/giang-key/settings/secrets/actions
→ **New repository secret**, tạo đủ 4 secret:

| Tên secret | Giá trị |
|---|---|
| `GIANG_KEYSTORE_BASE64` | Nội dung file `.jks` mã hoá base64 (xem dưới) |
| `GIANG_KEYSTORE_PASSWORD` | Mật khẩu keystore |
| `GIANG_KEY_ALIAS` | `giangkey` (alias đã tạo ở bước 1) |
| `GIANG_KEY_PASSWORD` | Mật khẩu khóa |

Mã hoá base64 file keystore:

- Windows PowerShell:
  `[Convert]::ToBase64String([IO.File]::ReadAllBytes("giang-key-release.jks")) | Set-Clipboard`
  rồi dán vào secret `GIANG_KEYSTORE_BASE64`.
- Linux/macOS: `base64 -w0 giang-key-release.jks`

## 3. CI tự ký khi đủ secret

Workflow `.github/workflows/giang-key.yml`: khi gắn tag `v*`, CI build
APK debug arm64 (để test cài trực tiếp) + APK/AAB release R8 arm64.
Nếu đủ 4 secret trên, bản release được ký bằng keystore cố định
(`GiangKey-RELEASE.apk`, `GiangKey-RELEASE.aab`). Nếu thiếu secret, CI vẫn
build nhưng đặt tên rõ `GiangKey-RC-UNSIGNED.apk/.aab` — bản chưa ký không
cài đè lên bản debug và không đưa lên Google Play được; chỉ dùng kiểm tra
R8/kích thước.

## 4. Kiểm tra trước bản 1.0

1. Xuất cấu hình từ bản đang dùng (Cài đặt → Dữ liệu).
2. Cài bản release đã ký đè lên bản cũ cùng chữ ký (hoặc gỡ bản debug,
   cài release, nhập lại cấu hình) — gõ tắt/cài đặt phải còn nguyên.
3. Dùng thật vài ngày: độ trễ phím, RAM/pin, mic mẫu B, clipboard,
   xoay màn hình, ô mật khẩu/email/code.
4. Khôi phục cấu hình trên máy thứ 2 nếu có.
