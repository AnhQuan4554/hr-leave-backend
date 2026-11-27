# Đối chiếu SRS BT02 v1.0

## Phạm vi triển khai

| Yêu cầu | Backend | Angular |
| --- | --- | --- |
| UC01 | JWT, role và quyền dữ liệu, 401/403, BCrypt | Login/logout, guard, điều hướng theo role |
| UC02 | Thêm/sửa/danh sách phòng ban, unique code | Tìm kiếm, form tạo/sửa, trạng thái |
| UC03 | Tạo/sửa/tìm nhân sự, gán phòng/manager, quản lý user | Danh sách/lọc, form hồ sơ và tài khoản |
| UC04 | PENDING, validate ngày/lý do, chống trùng | Form ngày/lý do, thông báo |
| UC05 | Duyệt/từ chối theo manager_id, audit quyết định | Danh sách phòng, nút theo quyền, form từ chối |
| UC06 | Lịch sử đúng phạm vi, phân trang/filter | Lọc ngày/trạng thái/nhân viên và chi tiết |

## UAT tự động

Chạy `test-local.cmd`. **16 test đã qua**, gồm 15 test API/nghiệp vụ và một test khởi động context/migration. Test gọi MockMvc với JWT thật và ghi/đọc MariaDB test riêng; không dùng mock repository thay kết quả nghiệp vụ.

| SRS | Test | Kết quả |
| --- | --- | --- |
| TC-01 | tc01_employeeCannotCreateEmployee | EMPLOYEE tạo nhân sự nhận 403 |
| TC-02 | tc02_reversedDateRangeRejected | Ngày ngược nhận 400 |
| TC-03 | tc03_pendingOverlapRejectedIncludingBoundaries | Trùng PENDING, kể cả biên ngày, nhận 409 |
| TC-04 | tc04_managerCanOnlyApproveDirectReports | Manager ngoài phạm vi nhận 403; đúng người duyệt thành công |
| TC-05 | tc05_approvedRequestCannotBeApprovedAgain | Duyệt lần hai nhận 409 |

Test bổ sung: cùng phòng nhưng chưa được gán quản lý; tự duyệt; APPROVED vẫn chặn trùng; REJECTED bắt buộc có lý do và cho gửi lại; bảo vệ lịch sử/danh sách nhân sự; JWT thiếu/sai và user khóa; unique code/password hash; sort/status sai; HTTP method sai; hai request tạo trùng đồng thời chỉ một request nhận 201.

## Kiểm tra trình duyệt

Đã chạy trực tiếp với dữ liệu local do kiểm thử tạo:

1. Admin tạo phòng ban DEMO, tạo nhân sự E003 thuộc IT và gán Manager; tạo user EMPLOYEE cho hồ sơ.
2. User mới đăng nhập, tạo đơn ngày 01–02/12/2026, nhận PENDING.
3. Manager đăng nhập, thấy đơn và duyệt thành APPROVED.
4. Nhân viên đăng nhập lại, xem APPROVED cùng tên/thời điểm xử lý trong Chi tiết.
5. Tạo đơn một ngày 07/12/2026; Manager từ chối và nhập lý do; nhân viên xem lại đúng REJECTED và lý do.

Bản ghi kiểm thử trình duyệt chỉ nằm trong database local, không phải seed bắt buộc của bản clone mới.

## Quyết định thiết kế

- Tra cứu Manager theo phòng; duyệt theo manager_id trực tiếp, cùng phòng và không tự duyệt. Cách này giải quyết hai phạm vi được nhắc trong SRS.
- Chỉ EMPLOYEE tạo đơn theo UC04; chưa mở rộng cho Manager.
- Không giới hạn ngày quá khứ, tính quỹ phép hay thêm trạng thái hủy/nháp vì SRS chưa yêu cầu.
- Bổ sung API sửa phòng ban, hồ sơ /me, quản lý user để hoàn thành nghiệp vụ dù danh sách endpoint tối thiểu chưa liệt kê hết.
- Dùng active để giữ lịch sử; kiểm tra vòng lặp quản lý. Transaction/khóa bảo vệ thao tác đồng thời.

Bản cơ bản đã sẵn sàng để demo và mentor review. Review mentor, phần giải thích trực tiếp của học viên và video demo là bước bàn giao của người dùng; bộ test không đánh dấu những hoạt động này là đã diễn ra.
