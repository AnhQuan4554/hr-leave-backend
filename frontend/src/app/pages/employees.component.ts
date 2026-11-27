import { Component, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ApiService, NoticeService } from "../core/api.service";
import { AuthService } from "../core/auth.service";
import { Department, Employee, User, Page, emptyPage } from "../core/models";
import { ModalComponent, PaginationComponent } from "../shared/ui";
const blank = () => ({
  employeeCode: "",
  fullName: "",
  email: "",
  departmentId: null as number | null,
  managerId: null as number | null,
  active: true,
});

@Component({
  standalone: true,
  imports: [FormsModule, ModalComponent, PaginationComponent],
  template: ` <div class="page-heading">
      <div>
        <p class="eyebrow">ĐỘI NGŨ</p>
        <h1>Nhân sự</h1>
        <p class="muted">
          {{
            isAdmin
              ? "Quản lý hồ sơ, phòng ban và người quản lý của nhân viên."
              : "Danh sách nhân sự thuộc phòng ban của bạn."
          }}
        </p>
      </div>
      @if (isAdmin) {
        <button class="button" (click)="edit()">+ Thêm nhân sự</button>
      }
    </div>
    <section class="panel">
      <form class="filters" (ngSubmit)="load(0)">
        <input
          aria-label="Tìm nhân sự"
          name="q"
          [(ngModel)]="query"
          placeholder="Tìm theo tên, mã hoặc email…"
        />
        @if (isAdmin) {
          <select
            aria-label="Lọc phòng ban"
            name="department"
            [(ngModel)]="departmentFilter"
          >
            <option value="">Tất cả phòng ban</option>
            @for (d of departments(); track d.id) {
              <option [value]="d.id">{{ d.name }}</option>
            }
          </select>
        }
        <select
          aria-label="Trạng thái nhân sự"
          name="active"
          [(ngModel)]="active"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="true">Đang hoạt động</option>
          <option value="false">Ngừng hoạt động</option></select
        ><button class="button secondary">Tìm kiếm</button>
      </form>
      <div class="table-wrap" [attr.aria-busy]="loading()">
        <table>
          <thead>
            <tr>
              <th>Nhân viên</th>
              <th>Phòng ban</th>
              <th>Người quản lý</th>
              <th>Trạng thái</th>
              @if (isAdmin) {
                <th class="align-right">Thao tác</th>
              }
            </tr>
          </thead>
          <tbody>
            @for (row of data().content; track row.id) {
              <tr>
                <td>
                  <div class="person">
                    <span class="person-avatar">{{
                      row.fullName.slice(0, 1)
                    }}</span>
                    <div>
                      <strong>{{ row.fullName }}</strong
                      ><small>{{ row.employeeCode }} · {{ row.email }}</small>
                    </div>
                  </div>
                </td>
                <td>{{ row.departmentName }}</td>
                <td>{{ row.managerName || "Chưa phân công" }}</td>
                <td>
                  <span class="badge" [class.inactive]="!row.active">{{
                    row.active ? "Đang hoạt động" : "Ngừng hoạt động"
                  }}</span>
                </td>
                @if (isAdmin) {
                  <td class="align-right">
                    <button class="text-button" (click)="edit(row)">
                      Chỉnh sửa
                    </button>
                  </td>
                }
              </tr>
            }
            @if (loading()) {
              <tr>
                <td colspan="5" class="empty">Đang tải nhân sự…</td>
              </tr>
            } @else if (!data().content.length) {
              <tr>
                <td colspan="5" class="empty">
                  Chưa tìm thấy nhân sự phù hợp.
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
      <app-pagination
        [total]="data().totalElements"
        [page]="data().page"
        [pages]="data().totalPages"
        [loading]="loading()"
        (change)="load($event)"
      />
    </section>
    <app-modal
      [open]="modal"
      [title]="editId ? 'Chỉnh sửa nhân sự' : 'Thêm nhân sự'"
      (close)="modal = false"
      ><form #editor="ngForm" (ngSubmit)="editor.valid && save()">
        <div class="form-body">
          <div class="form-grid">
            <label
              >Mã nhân viên<input
                name="code"
                [(ngModel)]="form.employeeCode"
                required
                maxlength="30"
                pattern="[A-Za-z0-9_-]+"
                placeholder="Ví dụ: E003" /></label
            ><label
              >Họ và tên<input
                name="name"
                [(ngModel)]="form.fullName"
                required
                maxlength="150"
                placeholder="Nhập họ tên"
            /></label>
          </div>
          <label
            >Email<input
              name="email"
              [(ngModel)]="form.email"
              required
              type="email"
              email
              maxlength="254"
              placeholder="nhanvien@congty.vn"
          /></label>
          <label
            >Phòng ban<select
              name="departmentId"
              [(ngModel)]="form.departmentId"
              (ngModelChange)="form.managerId = null"
              required
            >
              <option [ngValue]="null">Chọn phòng ban</option>
              @for (d of departments(); track d.id) {
                @if (d.active) {
                  <option [ngValue]="d.id">{{ d.name }}</option>
                }
              }
            </select></label
          >
          <label
            >Người quản lý<select name="managerId" [(ngModel)]="form.managerId">
              <option [ngValue]="null">Chưa phân công</option>
              @for (m of managers(); track m.id) {
                @if (
                  m.departmentId === form.departmentId &&
                  m.employeeId !== editId
                ) {
                  <option [ngValue]="m.employeeId">
                    {{ m.fullName }} ({{ m.username }})
                  </option>
                }
              }
            </select></label
          >
          <label class="checkbox"
            ><input type="checkbox" name="active" [(ngModel)]="form.active" />
            Đang hoạt động</label
          >
          @if (!editId) {
            <p class="hint">
              Sau khi lưu hồ sơ, tạo thông tin đăng nhập tại mục Tài khoản.
            </p>
          }
        </div>
        <div class="form-actions">
          <button
            type="button"
            class="button secondary"
            (click)="modal = false"
          >
            Hủy</button
          ><button class="button" [disabled]="saving() || editor.invalid">
            {{ saving() ? "Đang lưu…" : "Lưu nhân sự" }}
          </button>
        </div>
      </form></app-modal
    >`,
})
export class EmployeesComponent {
  readonly auth = inject(AuthService);
  private api = inject(ApiService);
  private notices = inject(NoticeService);
  readonly isAdmin = this.auth.user()?.role === "ADMIN";
  data = signal(emptyPage<Employee>());
  departments = signal<Department[]>([]);
  managers = signal<User[]>([]);
  loading = signal(false);
  saving = signal(false);
  query = "";
  active = "";
  departmentFilter = "";
  modal = false;
  editId: number | null = null;
  form = blank();
  constructor() {
    void this.load();
    if (this.isAdmin) void this.lookups();
  }
  async lookups(): Promise<void> {
    try {
      const [departments, managers] = await Promise.all([
        this.api.all<Department>("departments"),
        this.api.all<User>("users", { role: "MANAGER", active: true }),
      ]);
      this.departments.set(departments);
      this.managers.set(managers);
    } catch {}
  }
  async load(page = 0): Promise<void> {
    this.loading.set(true);
    try {
      this.data.set(
        await this.api.get<Page<Employee>>("employees", {
          q: this.query,
          page,
          size: 10,
          sort: "id,desc",
          ...(this.active ? { active: this.active } : {}),
          ...(this.departmentFilter
            ? { departmentId: this.departmentFilter }
            : {}),
        }),
      );
    } catch {
    } finally {
      this.loading.set(false);
    }
  }
  edit(row?: Employee): void {
    this.editId = row?.id ?? null;
    this.form = row
      ? {
          employeeCode: row.employeeCode,
          fullName: row.fullName,
          email: row.email,
          departmentId: row.departmentId,
          managerId: row.managerId,
          active: row.active,
        }
      : blank();
    this.modal = true;
  }
  async save(): Promise<void> {
    this.saving.set(true);
    try {
      if (this.editId)
        await this.api.put("employees/" + this.editId, this.form);
      else await this.api.post("employees", this.form);
      this.modal = false;
      this.notices.show("Đã lưu hồ sơ nhân sự.");
      await this.load();
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
}
