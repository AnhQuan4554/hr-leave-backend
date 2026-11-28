# HR Leave Management

Ứng dụng quản lý nhân sự và nghỉ phép theo BT02 / SRS v1.0. Bản cơ bản có đủ UC01–UC06: đăng nhập JWT, quản lý phòng ban/nhân sự/tài khoản, tạo đơn, duyệt hoặc từ chối và xem lịch sử theo quyền.

Đây là monorepo: `backend/` chứa Spring Boot, `frontend/` chứa Angular, `docs/` chứa tài liệu. Một Git repository ở gốc quản lý cả hai; BE và FE có lệnh build và CI riêng. Xem [quy trình Git](CONTRIBUTING.md) để làm việc theo nhánh và commit theo từng phần.

| Thành phần | Công nghệ |
| --- | --- |
| Backend | Java 21, Spring Boot **3.5.16**, Spring Security, Spring Data JPA |
| Database | MariaDB **11.4.14**, Flyway SQL migration |
| Frontend | Angular 21, TypeScript, standalone components |
| Tài liệu API | Swagger UI / OpenAPI 3 |
| Kiểm thử | JUnit, Spring Boot Test, MockMvc, MariaDB thật |

## Chạy local trên Windows

Cần có **JDK 21** và **Node.js 24 LTS**. Các script tự chọn JDK 21 trong `JAVA_HOME`, `%USERPROFILE%\.jdks` hoặc thư mục Java thông dụng. Không cần tự cài Maven, MariaDB service hay Angular CLI toàn cục.

```powershell
git clone https://github.com/AnhQuan4554/hr-leave-backend.git hr-leave-management
cd hr-leave-management
```

Terminal thứ nhất:

```powershell
.\run-local.cmd
```

Terminal thứ hai, tại cùng thư mục dự án:

```powershell
.\run-frontend.cmd
```

Lần đầu cần Internet: backend tải Maven và MariaDB; frontend tải npm **11.19.1** riêng cùng dependency trong `package-lock.json`. Phiên bản npm được đồng bộ với CI và khai báo trong `frontend/package.json`. Bộ tải MariaDB kiểm tra SHA-256, bộ tải npm kiểm tra SHA-512. npm riêng trong `.runtime/` giúp tránh xung đột npm/NVM toàn cục của máy.

| Địa chỉ | Nội dung |
| --- | --- |
| [http://127.0.0.1:4200](http://127.0.0.1:4200) | Giao diện Angular |
| [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) | Swagger; dùng Authorize với JWT từ login |
| [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs) | OpenAPI JSON |
| `127.0.0.1:3307` | MariaDB riêng cho dự án, chỉ nghe trên loopback |

Backend thành công khi log có `Started HrLeaveBackendApplication`. Đường dẫn `/` của backend không có trang web; truy cập giao diện tại cổng `4200`.

## Tài khoản demo

Khi database local chưa có user, hệ thống tạo các tài khoản dưới đây. Mật khẩu chung là **`Demo@12345`**; database chỉ lưu BCrypt hash.

| Tài khoản | Vai trò | Phạm vi |
| --- | --- | --- |
| `admin` | ADMIN | Quản lý phòng ban, nhân sự, tài khoản |
| `manager` | MANAGER | Phòng IT; quản lý trực tiếp E001 |
| `employee` | EMPLOYEE | Nhân viên E001 thuộc phòng IT |
| `manager2` | MANAGER | Phòng HR; quản lý trực tiếp E002 |
| `employee2` | EMPLOYEE | Nhân viên E002 thuộc phòng HR |

Seed chỉ chạy trong profile `local`, không ghi đè tài khoản đã tồn tại. Có thể đặt `APP_DEMO_PASSWORD` trước lần khởi tạo đầu tiên để thay mật khẩu seed. Những dữ liệu được tạo thêm khi thử demo trên máy không được đưa vào Git.

Luồng demo: Admin tạo phòng ban → tạo nhân sự và gán Manager → tạo tài khoản EMPLOYEE tại mục Tài khoản → nhân viên đăng nhập/gửi đơn → Manager duyệt hoặc nhập lý do từ chối → nhân viên mở Chi tiết để xem kết quả.

## Chạy trong IntelliJ IDEA

1. Mở thư mục `hr-leave-management` hoặc `pom.xml` ở gốc. Maven aggregator tự nhận module `backend/`; **Reload All Maven Projects** để nạp Spring Boot 3.5.16. Nếu chỉ làm BE, mở `backend/pom.xml`.
2. Chọn Project SDK, Run JRE và Maven Runner là **JDK 21**.
3. Chạy `run-local.cmd` một lần để hoàn tất setup. Những lần sau, nếu vừa khởi động lại máy, khởi động database bằng lệnh bên dưới.
4. Run `HrLeaveBackendApplication`. Dừng phiên backend ở terminal trước để tránh trùng cổng `8080`.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\start-database.ps1
```

## Kiểm tra và build

```powershell
.\test-local.cmd
.\run-frontend.cmd -Build
```

`test-local.cmd` chọn JDK 21, khởi động database và chạy Maven `verify`. Test dùng **`hr_leave_test`**, tách biệt database ứng dụng `hr_leave`. Các thao tác test được rollback; test đồng thời tự dọn dữ liệu do nó tạo.

Kết quả: JAR trong `backend/target/`, bản frontend trong `frontend/dist/hr-leave/browser/`. Có thể chạy `backend/mvnw.cmd -f backend/pom.xml test` tại gốc khi `JAVA_HOME` trỏ đúng JDK 21 và database đang chạy.

Trên GitHub, **Backend CI** chạy Maven verify với MariaDB test riêng; **Frontend CI** cài dependency từ lockfile và build Angular. Hai workflow được lọc theo đường dẫn thay đổi để BE/FE được kiểm tra độc lập. Remote hiện vẫn là repository bạn cung cấp `AnhQuan4554/hr-leave-backend`; tên thư mục local mới là `hr-leave-management`.

## Cấu hình và dữ liệu local

- `.runtime/`: MariaDB, dữ liệu, log, Maven và npm; được Git bỏ qua.
- `backend/src/main/resources/application-local.properties`: mật khẩu DB/JWT secret sinh ngẫu nhiên; được Git bỏ qua.
- `.runtime/client-app.ini`: thông tin kết nối cho client SQL.
- `.runtime/client-root.ini`: tài khoản quản trị của MariaDB riêng này.
- `setup-local.ps1`: cài hoặc cập nhật cấu hình local mà không xóa dữ liệu hiện có.

Nhấn `Ctrl+C` để dừng từng server. MariaDB tiếp tục chạy để dùng trong IDE. Dừng database khi không cần:

```powershell
& .\.runtime\mariadb-11.4.14-winx64\bin\mariadb-admin.exe --defaults-file=.\.runtime\client-root.ini shutdown
```

Nếu tự cấp database, cấu hình `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (ít nhất 32 byte). `TEST_DB_URL` trỏ tới database riêng có hậu tố `_test`. Cấu hình CORS qua `APP_CORS_ALLOWED_ORIGINS`. Profile mặc định `local` phục vụ bài tập chạy trên máy.

## Cấu trúc và tài liệu

```text
hr-leave-management/
  .git/          một repository, giữ lịch sử BE và FE
  .github/       CI riêng cho backend và frontend
  backend/       Spring Boot, Maven Wrapper và source Java
  frontend/      Angular và package-lock.json
  docs/          API, kiến trúc, đối chiếu SRS
  scripts/       công cụ chạy dùng chung
  pom.xml        Maven aggregator để IDE nhận module backend
  README.md
  CONTRIBUTING.md

backend/src/main/java/com/example/hrleavebackend/
  auth/          đăng nhập và cấp JWT
  security/      xác thực, phân quyền và principal hiện tại
  common/        base entity, phân trang, lỗi và exception handler
  department/    controller, service, repository, DTO, entity
  employee/      hồ sơ và quan hệ quản lý
  user/          tài khoản và vai trò
  leave/         đơn nghỉ phép và quy tắc nghiệp vụ
  config/        OpenAPI và seed local
backend/src/main/resources/db/
  migration/     schema do Flyway quản lý
  demo/          dữ liệu phòng ban, nhân sự mẫu
frontend/src/app/
  core/          models, auth, HTTP API và interceptor
  shared/        modal, phân trang, trạng thái và thông báo
  pages/         màn hình theo nghiệp vụ
scripts/         chọn JDK dùng chung
```

- [Kiến trúc, ERD và transaction](docs/ARCHITECTURE.md)
- [API, phân quyền và mã lỗi](docs/API.md)
- [Đối chiếu SRS và kiểm thử](docs/ACCEPTANCE.md)
- [Nhánh, commit và CI trong monorepo](CONTRIBUTING.md)
