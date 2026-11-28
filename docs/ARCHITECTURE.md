# Kiến trúc HR Leave Management

Ứng dụng monolith chia package theo nghiệp vụ. Mỗi module giữ Controller → Service → Repository; DTO tách biệt JPA Entity. Giao diện và API giao tiếp bằng JSON, JWT được gửi qua `Authorization: Bearer`.

Git root ở `hr-leave-management/`. Mã Java nằm trong `backend/src/`, Angular trong `frontend/`, tài liệu trong `docs/`. Root `pom.xml` chỉ làm Maven aggregator; dependency Spring Boot thuộc `backend/pom.xml`. Hai ứng dụng vẫn có quy trình chạy/build riêng; chỉ có một lịch sử Git dùng chung. Quy trình branch/commit/CI được mô tả trong `CONTRIBUTING.md` ở gốc.

```mermaid
flowchart LR
  UI[Angular pages] --> API[HTTP service và interceptor]
  API --> SEC[Spring Security và JWT]
  SEC --> CTRL[REST controllers]
  CTRL --> SVC[Business services và transaction]
  SVC --> REPO[Spring Data repositories]
  REPO --> DB[(MariaDB)]
```

## Dữ liệu

```mermaid
erDiagram
  departments ||--o{ employees : contains
  employees o|--o{ employees : manages
  employees o|--o| users : authenticates
  employees ||--o{ leave_requests : submits
  employees o|--o{ leave_requests : decides
```

| Bảng | Ràng buộc và index |
| --- | --- |
| departments | PK id, unique code |
| employees | unique employee_code/email, FK department_id/manager_id; index phòng và quản lý |
| users | unique username/employee_id; role chỉ nhận ADMIN/MANAGER/EMPLOYEE; non-admin phải gắn nhân sự |
| leave_requests | FK nhân viên/người xử lý; CHECK ngày/trạng thái/quyết định; index (employee_id,status,from_date,to_date) và status |

`BaseEntity` dùng chung id, createdAt, updatedAt, version. Mốc thời gian lưu UTC; ngày nghỉ là LocalDate. Hai đầu khoảng ngày đều được tính trong điều kiện giao nhau. Không tính quỹ phép hoặc loại ngày cuối tuần vì SRS chưa quy định.

Flyway chạy `V1__create_hr_schema.sql` trước Hibernate; Hibernate dùng `ddl-auto=validate`. Những lần đổi schema sau phải thêm migration mới, không sửa migration đã áp dụng. `db/demo/seed.sql` chứa dữ liệu minh họa; `DemoDataInitializer` chỉ chạy profile local và tạo password hash khi seed user.

## Bảo mật

- Spring Resource Server kiểm tra chữ ký HS256, issuer và hạn JWT. Secret sinh riêng ở setup; hạn mặc định 1 giờ.
- Mỗi request dùng ID từ JWT để đọc lại tài khoản, role và trạng thái. Khóa user hoặc nhân sự sẽ chặn token đã cấp.
- Controller chặn role; service giới hạn phạm vi dữ liệu. Không dùng employee ID từ client làm danh tính người tạo đơn.
- Manager xem cùng phòng; duyệt yêu cầu đồng thời cùng phòng, đúng manager_id trực tiếp và không tự duyệt.
- Password dùng BCrypt; API không trả hash. Log nghiệp vụ chỉ ghi ID/trạng thái, không ghi token/password/lý do.
- CORS giới hạn origin cấu hình; API stateless. Lỗi ứng dụng và lỗi Security cùng cấu trúc code/message/details.

## Tính nhất quán

Tạo đơn: transaction khóa hàng nhân viên bằng PESSIMISTIC_WRITE, kiểm tra khoảng ngày với PENDING/APPROVED, rồi insert. Hai yêu cầu đồng thời của cùng người sẽ kiểm tra tuần tự.

Duyệt/từ chối: transaction khóa hàng đơn, kiểm tra phạm vi rồi kiểm tra PENDING. Lưu trạng thái, người và thời điểm xử lý. Xử lý lần hai nhận 409. `@Version` bổ sung kiểm soát cập nhật trên entity.

Dùng active để giữ lịch sử. Unique constraint là lớp bảo vệ cuối cùng khi có race. Quan hệ quản lý kiểm tra tự quản lý, vòng lặp và phòng ban. Cần gán lại nhân viên thuộc quyền trước khi chuyển phòng hoặc bỏ vai trò quản lý của Manager.

## Thành phần tái sử dụng

Backend: BaseEntity, PageResponse, Paging, AppException, ApiError, GlobalExceptionHandler, AppPrincipal. Module giữ nghiệp vụ riêng; không ép quy trình nghỉ phép vào CRUD generic.

Angular: AuthService, ApiService, interceptor, route guard và DTO models; ModalComponent, PaginationComponent, StatusComponent, NoticeComponent. Trang tải riêng bằng lazy route. Token nằm trong sessionStorage của tab và được xóa khi logout/401.

Thêm module bằng entity/migration, repository, service transactional, DTO và controller theo các quy ước lỗi/phân trang hiện có. Thêm trang và quyền route Angular; quyền cuối cùng vẫn kiểm tra ở backend.
