import { Component, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { ApiService, NoticeService } from "../core/api.service";
import { Department, Page, emptyPage } from "../core/models";
import { ModalComponent, PaginationComponent } from "../shared/ui";

@Component({
  standalone: true,
  imports: [FormsModule, ModalComponent, PaginationComponent],
  template: ` <div class="page-heading">
      <div>
        <p class="eyebrow">TỔ CHỨC</p>
        <h1>Phòng ban</h1>
        <p class="muted">
          Xây dựng cấu trúc và quản lý các phòng ban trong tổ chức.
        </p>
      </div>
      <button class="button" (click)="edit()">+ Thêm phòng ban</button>
    </div>
    <section class="panel">
      <form class="filters" (ngSubmit)="load(0)">
        <input
          aria-label="Tìm phòng ban"
          name="q"
          [(ngModel)]="query"
          placeholder="Tìm mã hoặc tên phòng ban…"
        /><select
          aria-label="Trạng thái phòng ban"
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
              <th>Mã phòng ban</th>
              <th>Tên phòng ban</th>
              <th>Trạng thái</th>
              <th class="align-right">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            @for (row of data().content; track row.id) {
              <tr>
                <td>
                  <span class="code">{{ row.code }}</span>
                </td>
                <td>
                  <strong>{{ row.name }}</strong>
                </td>
                <td>
                  <span class="badge" [class.inactive]="!row.active">{{
                    row.active ? "Đang hoạt động" : "Ngừng hoạt động"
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
                <td colspan="4" class="empty">Đang tải phòng ban…</td>
              </tr>
            } @else if (!data().content.length) {
              <tr>
                <td colspan="4" class="empty">
                  Chưa tìm thấy phòng ban phù hợp.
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
      [title]="editId ? 'Chỉnh sửa phòng ban' : 'Thêm phòng ban'"
      (close)="modal = false"
    >
      <form #editor="ngForm" (ngSubmit)="editor.valid && save()">
        <div class="form-body">
          <label
            >Mã phòng ban<input
              name="code"
              [(ngModel)]="form.code"
              required
              maxlength="30"
              pattern="[A-Za-z0-9_-]+"
              placeholder="Ví dụ: FINANCE"
          /></label>
          <label
            >Tên phòng ban<input
              name="name"
              [(ngModel)]="form.name"
              required
              maxlength="150"
              placeholder="Nhập tên phòng ban"
          /></label>
          <label class="checkbox"
            ><input type="checkbox" name="active" [(ngModel)]="form.active" />
            Đang hoạt động</label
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
            {{ saving() ? "Đang lưu…" : "Lưu phòng ban" }}
          </button>
        </div>
      </form>
    </app-modal>`,
})
export class DepartmentsComponent {
  private api = inject(ApiService);
  private notices = inject(NoticeService);
  data = signal(emptyPage<Department>());
  loading = signal(false);
  saving = signal(false);
  query = "";
  active = "";
  modal = false;
  editId: number | null = null;
  form = { code: "", name: "", active: true };
  constructor() {
    void this.load();
  }
  async load(page = 0): Promise<void> {
    this.loading.set(true);
    try {
      this.data.set(
        await this.api.get<Page<Department>>("departments", {
          q: this.query,
          page,
          size: 10,
          sort: "id,desc",
          ...(this.active ? { active: this.active } : {}),
        }),
      );
    } catch {
    } finally {
      this.loading.set(false);
    }
  }
  edit(row?: Department): void {
    this.editId = row?.id ?? null;
    this.form = row
      ? { code: row.code, name: row.name, active: row.active }
      : { code: "", name: "", active: true };
    this.modal = true;
  }
  async save(): Promise<void> {
    this.saving.set(true);
    try {
      if (this.editId)
        await this.api.put("departments/" + this.editId, this.form);
      else await this.api.post("departments", this.form);
      this.modal = false;
      this.notices.show("Đã lưu phòng ban.");
      await this.load();
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
}
