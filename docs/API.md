# API và phân quyền

Base URL local: `http://localhost:8080`. Swagger UI: `/swagger-ui/index.html`; OpenAPI JSON: `/v3/api-docs`. Body dùng JSON.

| Method | Endpoint | Quyền / phạm vi |
| --- | --- | --- |
| POST | `/api/auth/login` | Public; username, password |
| GET | `/api/auth/me` | Đã đăng nhập |
| GET, POST | `/api/departments` | ADMIN |
| PUT | `/api/departments/{id}` | ADMIN |
| GET | `/api/employees` | ADMIN: tất cả; MANAGER: cùng phòng |
| POST, PUT | `/api/employees`, `/api/employees/{id}` | ADMIN |
| GET | `/api/employees/me` | Hồ sơ của chính user; admin không gắn nhân sự nhận 404 |
| GET, POST | `/api/users` | ADMIN |
| PUT | `/api/users/{id}` | ADMIN; role/active và mật khẩu mới tùy chọn |
| GET | `/api/leave-requests` | EMPLOYEE: của mình; MANAGER: cùng phòng |
| POST | `/api/leave-requests` | EMPLOYEE; danh tính lấy từ JWT |
| PATCH | `/api/leave-requests/{id}/approve` | MANAGER, nhân viên trực tiếp thuộc quyền |
| PATCH | `/api/leave-requests/{id}/reject` | MANAGER; rejectionReason bắt buộc |

## Đăng nhập

```json
{"username":"employee","password":"Demo@12345"}
```

Response: accessToken, tokenType, expiresIn (giây), user (id, username, role, employeeId, departmentId). API được bảo vệ nhận header `Authorization: Bearer <accessToken>`.

## Phân trang và lọc

Danh sách nhận page (từ 0), size (tối đa 100), sort=field,asc|desc; có thể gửi nhiều sort. Trường sort sai nhận 400.

```json
{"content":[],"page":0,"size":10,"totalElements":0,"totalPages":0}
```

| Danh sách | Bộ lọc | Trường sort |
| --- | --- | --- |
| departments | q theo code/name, active | id, code, name, active, createdAt, updatedAt |
| employees | q theo mã/tên/email, departmentId, active | id, employeeCode, fullName, email, active, createdAt, updatedAt |
| users | q theo username, role, active | id, username, role, active, createdAt, updatedAt |
| leave-requests | status, employeeId, fromDate, toDate | id, fromDate, toDate, status, createdAt, updatedAt |

Lọc ngày lấy các khoảng giao nhau. Filter không mở rộng quyền: Employee truyền employeeId khác chỉ nhận rỗng; Manager lọc departmentId ngoài phòng mình nhận 403.

## Body nghiệp vụ

Phòng ban: code (30, chữ/số/gạch nối/gạch dưới), name (150), active boolean.

Nhân sự: employeeCode (30), fullName (150), email (254), departmentId, managerId (có thể null), active. Manager phải có tài khoản MANAGER active và cùng phòng.

Tài khoản mới: username (3–60 chữ/số/`.`/`_`/`-`), password (8–72 ký tự, tối đa 72 byte UTF-8), role, employeeId, active. ADMIN có thể không gắn hồ sơ. Mỗi nhân sự tối đa một tài khoản. Sửa tài khoản nhận role, active, password tùy chọn; không đổi username/employeeId.

Tạo đơn:

```json
{"fromDate":"2026-12-01","toDate":"2026-12-02","reason":"Việc gia đình"}
```

Ngày dùng yyyy-MM-dd; lý do tối đa 1000 ký tự. Từ chối nhận `{"rejectionReason":"Cần hoàn tất bàn giao"}`. Duyệt không cần body. Response có thông tin nhân viên, trạng thái, người/thời điểm xử lý, canApprove để UI hiển thị thao tác phù hợp.

## Lỗi

```json
{"code":"LEAVE_DATE_OVERLAP","message":"Khoảng thời gian nghỉ phép bị trùng với đơn đang chờ hoặc đã duyệt","details":{}}
```

| HTTP | Mã lỗi chính |
| --- | --- |
| 400 | VALIDATION_ERROR, INVALID_REQUEST, INVALID_SORT, INVALID_DATE_RANGE, INVALID_DEPARTMENT, INVALID_MANAGER, MANAGER_CYCLE, EMPLOYEE_REQUIRED, INVALID_PASSWORD |
| 401 | INVALID_CREDENTIALS, UNAUTHORIZED |
| 403 | FORBIDDEN |
| 404 | NOT_FOUND |
| 405 / 415 | METHOD_NOT_ALLOWED / UNSUPPORTED_MEDIA_TYPE |
| 409 | DEPARTMENT_CODE_EXISTS, USERNAME_EXISTS, EMPLOYEE_ACCOUNT_EXISTS, LEAVE_DATE_OVERLAP, LEAVE_ALREADY_PROCESSED, MANAGER_HAS_REPORTS, CANNOT_DISABLE_SELF, DATA_CONFLICT, CONCURRENT_UPDATE |

VALIDATION_ERROR.details ánh xạ trường sang thông báo. Lỗi không dự kiến trả 500 INTERNAL_ERROR, không trả SQL/stack trace cho client.
