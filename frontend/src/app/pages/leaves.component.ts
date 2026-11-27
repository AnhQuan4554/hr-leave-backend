import { Component, inject, signal } from "@angular/core";
import { DatePipe } from "@angular/common";
import { FormsModule } from "@angular/forms";
import { ApiService, NoticeService } from "../core/api.service";
import { AuthService } from "../core/auth.service";
import { Employee, Leave, Page, emptyPage } from "../core/models";
import {
  ModalComponent,
  PaginationComponent,
  StatusComponent,
} from "../shared/ui";

@Component({
  standalone: true,
  imports: [
    FormsModule,
    DatePipe,
    ModalComponent,
    PaginationComponent,
    StatusComponent,
  ],
  template: ` <div class="page-heading">
      <div>
        <p class="eyebrow">THỜI GIAN & KẾ HOẠCH</p>
        <h1>Đơn nghỉ phép</h1>
        <p class="muted">
          {{
            isManager
              ? "Theo dõi đơn của phòng ban và xử lý yêu cầu thuộc quyền quản lý."
              : "Gửi yêu cầu và theo dõi lịch sử nghỉ phép của bạn."
          }}
        </p>
      </div>
      @if (!isManager) {
        <button class="button" (click)="openCreate()">
          + Tạo đơn nghỉ phép
        </button>
      }
    </div>
    <div class="info-strip">
      <span class="info-icon">i</span
      ><span>{{
        isManager
          ? "Bạn chỉ có thể duyệt nhân viên được gán trực tiếp cho mình."
          : "Đơn mới sẽ ở trạng thái chờ duyệt cho đến khi người quản lý xử lý."
      }}</span>
    </div>
    <section class="panel">
      <form class="filters" (ngSubmit)="load(0)">
        <select
          name="status"
          aria-label="Lọc trạng thái đơn"
          [(ngModel)]="statusFilter"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="PENDING">Chờ duyệt</option>
          <option value="APPROVED">Đã duyệt</option>
          <option value="REJECTED">Từ chối</option>
        </select>
        @if (isManager) {
          <select
            name="employee"
            aria-label="Lọc nhân viên"
            [(ngModel)]="employeeFilter"
          >
            <option value="">Tất cả nhân viên</option>
            @for (e of employees(); track e.id) {
              <option [value]="e.id">{{ e.fullName }}</option>
            }
          </select>
        }
        <label class="filter-date"
          >Từ ngày<input
            type="date"
            name="from"
            [(ngModel)]="fromFilter"
            aria-label="Lọc từ ngày" /></label
        ><label class="filter-date"
          >Đến ngày<input
            type="date"
            name="to"
            [(ngModel)]="toFilter"
            [min]="fromFilter"
            aria-label="Lọc đến ngày"
        /></label>
        <button class="button secondary">Lọc đơn</button
        ><button type="button" class="text-button" (click)="clearFilters()">
          Đặt lại
        </button>
      </form>
      <div class="table-wrap" [attr.aria-busy]="loading()">
        <table>
          <thead>
            <tr>
              <th>{{ isManager ? "Nhân viên" : "Đơn nghỉ phép" }}</th>
              <th>Thời gian nghỉ</th>
              <th>Lý do</th>
              <th>Trạng thái</th>
              <th class="align-right">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            @for (row of data().content; track row.id) {
              <tr>
                <td>
                  <strong>{{
                    isManager ? row.employeeName : "#" + row.id
                  }}</strong
                  ><small>{{
                    isManager
                      ? row.employeeCode
                      : "Gửi ngày " + (row.createdAt | date: "dd/MM/yyyy")
                  }}</small>
                </td>
                <td class="nowrap">
                  {{ row.fromDate | date: "dd/MM/yyyy"
                  }}<small>đến {{ row.toDate | date: "dd/MM/yyyy" }}</small>
                </td>
                <td class="reason-cell">{{ row.reason }}</td>
                <td><app-status [value]="row.status" /></td>
                <td class="align-right">
                  <div class="row-actions">
                    <button class="text-button" (click)="showDetail(row)">
                      Chi tiết
                    </button>
                    @if (row.canApprove) {
                      <button
                        class="button small"
                        [disabled]="saving()"
                        (click)="approve(row)"
                      >
                        Duyệt</button
                      ><button
                        class="button small danger-outline"
                        [disabled]="saving()"
                        (click)="openReject(row)"
                      >
                        Từ chối
                      </button>
                    }
                  </div>
                </td>
              </tr>
            }
            @if (loading()) {
              <tr>
                <td colspan="5" class="empty">Đang tải đơn nghỉ phép…</td>
              </tr>
            } @else if (!data().content.length) {
              <tr>
                <td colspan="5" class="empty">
                  <span class="empty-symbol">▤</span
                  ><strong>Chưa có đơn nghỉ phép</strong>
                  <p>
                    {{
                      statusFilter || fromFilter || toFilter
                        ? "Thử thay đổi điều kiện lọc để xem thêm kết quả."
                        : isManager
                          ? "Yêu cầu của nhân viên sẽ xuất hiện tại đây."
                          : "Tạo yêu cầu đầu tiên để bắt đầu lên kế hoạch nghỉ phép."
                    }}
                  </p>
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
      [title]="
        mode === 'create'
          ? 'Tạo đơn nghỉ phép'
          : mode === 'reject'
            ? 'Từ chối đơn #' + selected?.id
            : 'Chi tiết đơn #' + selected?.id
      "
      (close)="modal = false"
    >
      @if (mode === "create") {
        <form #editor="ngForm" (ngSubmit)="editor.valid && create()">
          <div class="form-body">
            <div class="form-grid">
              <label
                >Từ ngày<input
                  type="date"
                  name="fromDate"
                  [(ngModel)]="form.fromDate"
                  required /></label
              ><label
                >Đến ngày<input
                  type="date"
                  name="toDate"
                  [(ngModel)]="form.toDate"
                  [min]="form.fromDate"
                  required
              /></label>
            </div>
            <label
              >Lý do nghỉ<textarea
                name="reason"
                [(ngModel)]="form.reason"
                required
                maxlength="1000"
                rows="4"
                placeholder="Mô tả ngắn gọn lý do nghỉ phép…"
              ></textarea>
            </label>
            <p class="hint">
              Khoảng thời gian không được trùng với đơn đang chờ hoặc đã được
              duyệt.
            </p>
          </div>
          <div class="form-actions">
            <button
              type="button"
              class="button secondary"
              (click)="modal = false"
            >
              Hủy</button
            ><button class="button" [disabled]="saving() || editor.invalid">
              {{ saving() ? "Đang gửi…" : "Gửi yêu cầu" }}
            </button>
          </div>
        </form>
      }
      @if (mode === "reject") {
        <form #rejectForm="ngForm" (ngSubmit)="rejectForm.valid && reject()">
          <div class="form-body">
            <p>
              Từ chối yêu cầu nghỉ phép của
              <strong>{{ selected?.employeeName }}</strong
              >.
            </p>
            <label
              >Lý do từ chối<textarea
                name="rejectionReason"
                [(ngModel)]="rejectionReason"
                required
                maxlength="1000"
                rows="4"
                placeholder="Nhập lý do để nhân viên biết và điều chỉnh…"
              ></textarea>
            </label>
          </div>
          <div class="form-actions">
            <button
              type="button"
              class="button secondary"
              (click)="modal = false"
            >
              Hủy</button
            ><button
              class="button danger"
              [disabled]="saving() || rejectForm.invalid"
            >
              {{ saving() ? "Đang xử lý…" : "Xác nhận từ chối" }}
            </button>
          </div>
        </form>
      }
      @if (mode === "detail" && selected; as row) {
        <div class="form-body">
          <app-status [value]="row.status" />
          <dl class="detail-grid">
            <dt>Nhân viên</dt>
            <dd>{{ row.employeeName }} · {{ row.employeeCode }}</dd>
            <dt>Phòng ban</dt>
            <dd>{{ row.departmentName }}</dd>
            <dt>Thời gian nghỉ</dt>
            <dd>
              {{ row.fromDate | date: "dd/MM/yyyy" }} –
              {{ row.toDate | date: "dd/MM/yyyy" }}
            </dd>
            <dt>Lý do</dt>
            <dd class="preserve-text">{{ row.reason }}</dd>
            <dt>Ngày gửi</dt>
            <dd>{{ row.createdAt | date: "dd/MM/yyyy HH:mm" }}</dd>
            @if (row.approverName) {
              <dt>Người xử lý</dt>
              <dd>{{ row.approverName }}</dd>
              <dt>Thời điểm xử lý</dt>
              <dd>{{ row.approvedAt | date: "dd/MM/yyyy HH:mm" }}</dd>
            }
            @if (row.rejectionReason) {
              <dt>Lý do từ chối</dt>
              <dd class="preserve-text rejection">{{ row.rejectionReason }}</dd>
            }
          </dl>
        </div>
        <div class="form-actions">
          <button class="button secondary" (click)="modal = false">Đóng</button>
        </div>
      }
    </app-modal>`,
})
export class LeavesComponent {
  private api = inject(ApiService);
  private notices = inject(NoticeService);
  readonly auth = inject(AuthService);
  readonly isManager = this.auth.user()?.role === "MANAGER";
  data = signal(emptyPage<Leave>());
  employees = signal<Employee[]>([]);
  loading = signal(false);
  saving = signal(false);
  statusFilter = "";
  employeeFilter = "";
  fromFilter = "";
  toFilter = "";
  modal = false;
  mode: "create" | "reject" | "detail" = "create";
  selected: Leave | null = null;
  rejectionReason = "";
  form = { fromDate: "", toDate: "", reason: "" };
  constructor() {
    void this.load();
    if (this.isManager)
      void this.api
        .all<Employee>("employees")
        .then((rows) => this.employees.set(rows))
        .catch(() => {});
  }
  async load(page = 0): Promise<void> {
    this.loading.set(true);
    try {
      this.data.set(
        await this.api.get<Page<Leave>>("leave-requests", {
          page,
          size: 10,
          sort: "createdAt,desc",
          ...(this.statusFilter ? { status: this.statusFilter } : {}),
          ...(this.employeeFilter ? { employeeId: this.employeeFilter } : {}),
          ...(this.fromFilter ? { fromDate: this.fromFilter } : {}),
          ...(this.toFilter ? { toDate: this.toFilter } : {}),
        }),
      );
    } catch {
    } finally {
      this.loading.set(false);
    }
  }
  clearFilters(): void {
    this.statusFilter =
      this.employeeFilter =
      this.fromFilter =
      this.toFilter =
        "";
    void this.load();
  }
  openCreate(): void {
    this.mode = "create";
    this.form = { fromDate: "", toDate: "", reason: "" };
    this.modal = true;
  }
  showDetail(row: Leave): void {
    this.selected = row;
    this.mode = "detail";
    this.modal = true;
  }
  openReject(row: Leave): void {
    this.selected = row;
    this.rejectionReason = "";
    this.mode = "reject";
    this.modal = true;
  }
  async create(): Promise<void> {
    if (!this.form.reason.trim()) {
      this.notices.show("Vui lòng nhập lý do nghỉ.", true);
      return;
    }
    this.saving.set(true);
    try {
      await this.api.post("leave-requests", this.form);
      this.modal = false;
      this.notices.show("Đã gửi yêu cầu nghỉ phép.");
      await this.load();
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
  async approve(row: Leave): Promise<void> {
    this.saving.set(true);
    try {
      await this.api.patch("leave-requests/" + row.id + "/approve");
      this.notices.show("Đã duyệt đơn nghỉ phép.");
      await this.load(this.data().page);
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
  async reject(): Promise<void> {
    if (!this.rejectionReason.trim()) {
      this.notices.show("Vui lòng nhập lý do từ chối.", true);
      return;
    }
    this.saving.set(true);
    try {
      await this.api.patch("leave-requests/" + this.selected!.id + "/reject", {
        rejectionReason: this.rejectionReason,
      });
      this.modal = false;
      this.notices.show("Đã từ chối đơn và lưu lý do.");
      await this.load(this.data().page);
    } catch {
    } finally {
      this.saving.set(false);
    }
  }
}
