# Release & Installation Guide (P7)

Hướng dẫn cài đặt, đóng gói và phát hành dành cho người dùng thao tác trên điện thoại (vivo X200s / Android + Chrome + GitHub).

**Xuất JSON trước khi gỡ bản cũ. Khóa ký debug có thể thay đổi. Gỡ ứng dụng sẽ xóa dữ liệu.**

## 1. Cách lấy file APK từ GitHub Actions (không cần máy tính)

1. Mở repository trên Chrome: https://github.com/ArtwidJQK/genshin-rotation-macro
2. Chuyển sang tab **Actions**.
3. Chọn workflow **Android Build** ở danh sách bên trái.
4. Bấm **Run workflow** → chọn nhánh `redesign/v0.4-elegant-builder`:
   - `debug`: bản test nhanh (đã ký debug key tự động, cài trực tiếp lên máy).
   - `release_unsigned`: bản kiểm tra đóng gói release (chưa ký keystore, **không thể cài trực tiếp** nếu chưa ký).
5. Chờ workflow hiện dấu tích xanh (**Success**).
6. Mở lần chạy vừa xong, kéo xuống mục **Artifacts**, tải file `genshin-rotation-macro-test-batch-run-<số>`.
7. Giải nén file `.zip` bằng trình quản lý tệp trên vivo X200s, sau đó cài đặt file `.apk` (cho phép cài từ nguồn không xác định nếu Android hỏi).

> Lưu ý: Các commit đẩy lên `main` chỉ chạy kiểm thử JVM và kiểm tra biên dịch Gradle — **không tự tạo file APK tải về**. Push mã nguồn trên nhánh thiết kế và chạy thủ công đều tạo APK (lưu 30 ngày).

## 2. Chiến lược ký bản Release (không lưu khóa bí mật trong repo)

`app/build.gradle.kts` đã cấu hình `signingConfigs.releaseEnv` đọc từ biến môi trường:

- `GRM_KEYSTORE_PATH` — đường dẫn tới file `.jks` / `.keystore`
- `GRM_KEYSTORE_PASSWORD` — mật khẩu keystore
- `GRM_KEY_ALIAS` — alias của key
- `GRM_KEY_PASSWORD` — mật khẩu key

Không bao giờ commit file `.jks`, mật khẩu, hoặc token vào Git repository. Khi sẵn sàng phát hành chính thức, lưu keystore dưới dạng **GitHub Actions Secrets** (mã hóa Base64) và chỉ kích hoạt khi có sự đồng ý của chủ dự án.

## 3. Versioning

- Hiện tại: `versionName = "0.4.0"`, `versionCode = 4` (hoàn thiện source P2–P7, chờ nghiệm thu thực tế trên vivo X200s).
- Tăng `versionCode` (+1) cho mỗi bản cài đè mới; không hạ `versionCode` khi nâng cấp để tránh lỗi `INSTALL_FAILED_VERSION_DOWNGRADE`.

## 4. Rủi ro & giới hạn cần công bố khi phát hành

- Ứng dụng không đọc bộ nhớ trò chơi, không OCR, không gửi dữ liệu ra ngoài và không có quyền `INTERNET`.
- Việc sử dụng công cụ tự động chạm với trò chơi bên thứ ba (ví dụ Genshin Impact) có thể vi phạm điều khoản của nhà phát hành và gây rủi ro tài khoản. Không có cam kết an toàn hay không bị phát hiện.
- Trạng thái `foregroundServiceType="specialUse"` phù hợp cho bản sideload kiểm thử nhưng cần đánh giá chính sách riêng nếu đưa lên Google Play.
- Chưa công bố GitHub Release công khai khi chưa có sự phê duyệt rõ ràng từ chủ dự án.
