# hr-leave-backend

Backend Spring Boot sử dụng Java 21, Maven, Spring Web MVC, Spring Data JPA và MariaDB.

## Chạy trên Windows

Cần cài **JDK 21**. Script tự tìm JDK trong `JAVA_HOME`, `%USERPROFILE%\.jdks` và các thư mục Java thông dụng. Maven được tải tự động bằng Maven Wrapper.

Mở terminal trong thư mục dự án và chạy:

```powershell
.\run-local.cmd
```

Lần đầu, script tải MariaDB 11.4.14 từ kho chính thức, kiểm tra SHA-256, tạo database `hr_leave` cùng tài khoản riêng rồi chạy backend. Cần kết nối Internet để tải MariaDB, Maven và các dependency.

- Backend: `http://localhost:8080`
- MariaDB: `127.0.0.1:3307`, chỉ nhận kết nối từ máy hiện tại.
- Dữ liệu và công cụ local: `.runtime/`.
- Cấu hình kết nối: `src/main/resources/application-local.properties`.

Mật khẩu được sinh ngẫu nhiên. Cấu hình local, dữ liệu database và bộ cài đều được bỏ qua bởi Git. Thông tin kết nối cho client SQL nằm trong `.runtime/client-app.ini`.

Nhấn `Ctrl+C` để dừng backend. Database tiếp tục chạy để dùng trong IDE.

## Chạy trong IntelliJ IDEA

Sau khi đã chạy setup một lần:

1. Chọn Project SDK / Run JRE là **JDK 21**.
2. Nếu vừa khởi động lại máy, chạy database bằng lệnh dưới đây.
3. Run `HrLeaveBackendApplication`. Dừng backend đang chạy ở terminal trước để tránh trùng cổng `8080`.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\start-database.ps1
```

Dự án hiện chưa có controller/API nghiệp vụ. Truy cập `/` nhận HTTP 404 là bình thường. Khởi động thành công khi log có `Started HrLeaveBackendApplication` và không có lỗi dừng ứng dụng phía sau.

## Kiểm tra

Với `JAVA_HOME` trỏ đến JDK 21 và database đang chạy:

```powershell
.\mvnw.cmd test
```

Profile mặc định là `local`. Khi triển khai môi trường khác, chọn profile tương ứng và cung cấp `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.

## Dừng MariaDB local

```powershell
& .\.runtime\mariadb-11.4.14-winx64\bin\mariadb-admin.exe --defaults-file=.\.runtime\client-root.ini shutdown
```
