import { Component, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ApiService, NoticeService } from "../core/api.service";
import {
  Employee,
  User,
  Role,
  Page,
  emptyPage,
  roleLabels,
} from "../core/models";
import { ModalComponent, PaginationComponent } from "../shared/ui";
const blank = () => ({
  username: "",
  password: "",
  role: "EMPLOYEE" as Role,
  employeeId: null as number | null,
  active: true,
});

@Component({
  standalone: true,
  imports: [FormsModule, ModalComponent, PaginationComponent],
  template: ` <div class="page-heading">
      <div>
        <p class="eyebrow">QUYỀN TRUY CẬP</p>
        <h1>Tài khoản</h1>
        <p class="muted">
          Cấp tài khoản, phân quyền và quản lý trạng thái đăng nhập.
        </p>
      </div>
      <button class="button" (click)="edit()">+ Tạo tài khoản</button>
    </div>
    <section class="panel">
      <form class="filters" (ngSubmit)="load(0)">
        <input
          aria-label="Tìm tài khoản"
          name="q"
          [(ngModel)]="query"
          placeholder="Tìm tên đăng nhập…"
        /><select name="role" aria-label="Lọc vai trò" [(ngModel)]="roleFilter">
          <option value="">Tất cả vai trò</option>
          <option value="ADMIN">Quản trị viên</option>
          <option value="MANAGER">Quản lý</option>
          <option value="EMPLOYEE">Nhân viên</option></select
        ><button class="button secondary">Tìm kiếm</button>
      </form>
      <div class="table-wrap" [attr.aria-busy]="loading()">
        <table>
          <thead>
            <tr>
              <th>Tên đăng nhập</th>
              <th>Hồ sơ nhân sự</th>
              <th>Vai trò</th>
              <th>Trạng thái</th>
              <th class="align-right">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            @for (row of data().content; track row.id) {
              <tr>
                <td>
                  <strong>{{ row.username }}</strong>
                </td>
                <td>{{ row.fullName || "Tài khoản quản trị" }}</td>
                <td>
                  <span class="role-badge">{{ labels[row.role] }}</span>
                </td>
                <td>
                  <span class="badge" [class.inactive]="!row.active">{{
                    row.active ? "Đang hoạt động" : "Đã khóa"
                  }}</span>
                </td>
                <td class="align-right">
                  <button class="text-button" (click)="edit(row)">
                    Chỉnh sửa
                  </button>
                </td>
              </tr>
            }
            @if (loading()) {
              <tr>
                <td colspan="5" class="empty">Đang tải tài khoản…</td>
              </tr>
            } @else if (!data().content.length) {
              <tr>
                <td colspan="5" class="empty">
                  Chưa tìm thấy tài khoản phù hợp.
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
      [title]="editId ? 'Chỉnh sửa tài khoản' : 'Tạo tài khoản'"
      (close)="modal = false"
      ><form #editor="ngForm" (ngSubmit)="editor.valid && save()">
        <div class="form-body">
          <label
            >Tên đăng nhập<input
              name="username"
              [(ngModel)]="form.username"
              required
              pattern="[A-Za-z0-9._-]{3,60}"
              [disabled]="!!editId"
              autocomplete="off"
          /></label>
          @if (!editId) {
            <label
              >Hồ sơ nhân sự<select
                name="employeeId"
                [(ngModel)]="form.employeeId"
                [required]="form.role !== 'ADMIN'"
              >
                <option [ngValue]="null">
                  Chọn nhân sự (bắt buộc với Quản lý / Nhân viên)
                </option>
                @for (e of employees(); track e.id) {
                  <option [ngValue]="e.id">
                    {{ e.employeeCode }} · {{ e.fullName }}
                  </option>
                }
              </select></label
            >
          }
          <label
            >Vai trò<select name="role" [(ngModel)]="form.role">
              <option value="ADMIN">Quản trị viên</option>
              <option value="MANAGER">Quản lý</option>
              <option value="EMPLOYEE">Nhân viên</option>
            </select></label
          >
          <label
            >{{ editId ? "Mật khẩu mới (để trống để giữ nguyên)" : "Mật khẩu"
            }}<input
              name="password"
              [(ngModel)]="form.password"
              type="password"
              [required]="!editId"
              minlength="8"
              maxlength="72"
              autocomplete="new-password"
          /></label>
          <label class="checkbox"
            ><input type="checkbox" name="active" [(ngModel)]="form.active" />
            Cho phép đăng nhập</label
          >
        </div>
        <div class="form-actions">
          <button
            type="button"
            class="button secondary"
            (click)="modal = false"
          >
            Hủy</button
          ><button class="button" [disabled]="saving() || editor.invalid">
            {{ saving() ? "Đang lưu…" : "Lưu tài khoản" }}
          </button>
        </div>
      </form></app-modal
    >`,
})
export class UsersComponent {
  private api = inject(ApiService);
  private notices = inject(NoticeService);
  readonly labels = roleLabels;
  data = signal(emptyPage<User>());
  employees = signal<Employee[]>([]);
  loading = signal(false);
  saving = signal(false);
  query = "";
  roleFilter = "";
  modal = false;
  editId: number | null = null;
  form = blank();
  constructor() {
    void this.load();
    void this.api
      .all<Employee>("employees", { active: true })
      .then((rows) => this.employees.set(rows))
      .catch(() => {});
  }
  async load(page = 0): Promise<void> {
    this.loading.set(true);
    try {
      this.data.set(
        await this.api.get<Page<User>>("users", {
          q: this.query,
          page,
          size: 10,
          sort: "id,desc",
          ...(this.roleFilter ? { role: this.roleFilter } : {}),
        }),
      );
    } catch {
    } finally {
      this.loading.set(false);
    }
  }
  edit(row?: User): void {
    this.editId = row?.id ?? null;
    this.form = row
      ? {
          username: row.username,
          role: row.role,
          employeeId: row.employeeId,
          password: "",
          active: row.active,
        }
      : blank();
    this.modal = true;
  }
  async save(): Promise<void> {
    this.saving.set(true);
    try {
      if (this.editId)
        await this.api.put("users/" + this.editId, {
          role: this.form.role,
          active: this.form.active,
          ...(this.form.password ? { password: this.form.password } : {}),
        });
      else await this.api.post("users", this.form);
      this.modal = false;
      this.form.password = "";
      this.notices.show("Đã lưu tài khoản.");
      await this.load();
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
}
