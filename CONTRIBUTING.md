# Làm việc với Git trong monorepo

Repository có **một `.git` tại gốc `hr-leave-management/`**. Backend và frontend không tạo Git con. Cùng một clone có cả hai phần, nhưng mỗi phần có công cụ build và CI riêng.

Remote hiện tại vẫn là [AnhQuan4554/hr-leave-backend](https://github.com/AnhQuan4554/hr-leave-backend). Tên thư mục clone là `hr-leave-management`; lịch sử commit trước khi chuyển được giữ nguyên. Không cần tạo repository mới hoặc force-push.

## Nhánh và commit

- `main`: phiên bản đã kiểm tra, dùng để demo.
- `feature/be-<ten-viec>`: tính năng backend, ví dụ `feature/be-leave-filter`.
- `feature/fe-<ten-viec>`: tính năng frontend, ví dụ `feature/fe-leave-calendar`.
- `fix/be-<loi>` hoặc `fix/fe-<loi>`: sửa lỗi.

Chạy Git từ gốc monorepo. Ví dụ làm backend:

```powershell
git switch main
git pull --ff-only
git switch -c feature/be-leave-filter

# Sau khi sửa code và chạy test
git add backend/
git diff --cached
git commit -m "feat(be): add leave date filter"
git push -u origin feature/be-leave-filter
```

Với frontend, dùng nhánh `feature/fe-...`, stage `git add frontend/` và commit `feat(fe): ...`. Thay đổi cả hai phần có thể dùng một nhánh tính năng chung, tách commit BE/FE khi các thay đổi độc lập. Stage thêm tài liệu hoặc script nếu tính năng cần chúng.

Mở Pull Request vào main, mô tả thay đổi và cách kiểm tra; merge khi CI liên quan đã qua. Không cần tách nhánh `backend`/`frontend` tồn tại vĩnh viễn: thư mục phân chia mã nguồn, còn nhánh biểu diễn công việc đang làm.

## Kiểm tra theo phần thay đổi

| Phạm vi | Lệnh tại gốc | CI |
| --- | --- | --- |
| Backend | `test-local.cmd` | Backend CI: Java 21, MariaDB, UAT, package |
| Frontend | `run-frontend.cmd -Build` | Frontend CI: npm ci, Angular build |
| Luồng FE–BE | Chạy hai server và thử luồng liên quan | Kiểm tra local cùng các test backend |
| docs | Review nội dung và link | Không chạy build chỉ vì sửa docs |

Workflow được lọc theo đường dẫn: thay đổi FE không tự chạy backend CI, và ngược lại. File dùng chung như `.gitignore`/`.gitattributes` chạy cả hai. Có thể chạy thủ công từng workflow trên GitHub Actions.

Khi thay dependency FE, dùng npm 11.19.1 như script setup/CI và commit `package.json` cùng `package-lock.json`. CI dùng `npm ci` để kiểm tra việc cài đúng dependency trên Linux; local dùng cùng phiên bản npm trên Windows.

## File local

Không commit `.runtime/`, `backend/target/`, `frontend/node_modules/`, `frontend/dist/`, cache IDE hoặc `backend/src/main/resources/application-local.properties`. Chúng chứa dữ liệu, công cụ hoặc cấu hình riêng của máy và đã có trong `.gitignore`.

Git nhận biết việc chuyển source thành `backend/` là rename. Xem lịch sử một file đã chuyển bằng:

```powershell
git log --follow -- backend/src/main/java/com/example/hrleavebackend/leave/LeaveService.java
```
