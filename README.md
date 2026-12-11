# Giang Key

Ứng dụng bàn phím Android cho tiếng Việt, phát triển dựa trên **Fcitx5 for Android** và bộ gõ **UniKey cho Fcitx5**. Telex là kiểu gõ mặc định; VNI và VIQR có thể chọn trong phần cấu hình kiểu gõ của UniKey.

Package: `vn.giang.key`
Phiên bản đầu: `0.1.0-alpha.1` (nhịp A)

## Nhịp A

- UniKey được đóng gói trực tiếp trong cùng APK Giang Key — không cần cài thêm Fcitx5 hay plugin UniKey riêng.
- Giao diện sáng/kem và tối/xanh rêu tự đổi theo hệ thống.
- Màn hình thiết lập chính bằng tiếng Việt; tiếng Anh vẫn có thể chọn.
- Gõ tắt dùng cơ chế macro gốc của UniKey.
- Clipboard chỉ hoạt động khi được bật trong cài đặt; mục không ghim tự bị xoá sau 24 giờ khi ứng dụng khởi động.

Thanh công cụ trượt, sóng giọng nói và phím cách tuỳ biến thuộc **nhịp B**, không nằm trong bản nhịp A này.

## Riêng tư

Phần gõ phím và clipboard lưu ngay trên máy. Ứng dụng không có quyền Internet, không quảng cáo và không analytics. Nhập bằng giọng nói sẽ dùng dịch vụ nhận dạng giọng nói của hệ thống/Google mỗi khi người dùng chủ động bấm micro; âm thanh không được ghi âm nền và không lưu thành tệp.

## Giấy phép

- Fcitx5 for Android: **LGPL-2.1-or-later**
- UniKey engine: **LGPL-2.0-or-later**
- Wrapper UniKey cho Fcitx5: **GPL-2.0-or-later**

Kho này là bản fork private phục vụ phát triển Giang Key. Khi phát hành APK công khai, toàn bộ mã nguồn sửa chữa thuộc các thành phần trên phải được cung cấp kèm theo đúng điều kiện giấy phép tương ứng.
