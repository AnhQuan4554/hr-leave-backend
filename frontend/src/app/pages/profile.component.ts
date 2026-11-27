import { Component, inject, signal } from "@angular/core";
import { ApiService } from "../core/api.service";
import { Employee } from "../core/models";
@Component({
  standalone: true,
  template: ` <div class="page-heading">
      <div>
        <p class="eyebrow">THÔNG TIN CÁ NHÂN</p>
        <h1>Hồ sơ của tôi</h1>
        <p class="muted">
          Thông tin nhân sự và người quản lý trực tiếp của bạn.
        </p>
      </div>
    </div>
    @if (employee(); as person) {
      <section class="panel profile">
        <div class="profile-heading">
          <span class="profile-avatar">{{ person.fullName.slice(0, 1) }}</span>
          <div>
            <h2>{{ person.fullName }}</h2>
            <p class="muted">
              {{ person.employeeCode }} · {{ person.departmentName }}
            </p>
          </div>
          <span class="badge">Đang hoạt động</span>
        </div>
        <dl class="detail-grid">
          <dt>Mã nhân viên</dt>
          <dd>{{ person.employeeCode }}</dd>
          <dt>Email</dt>
          <dd>{{ person.email }}</dd>
          <dt>Phòng ban</dt>
          <dd>{{ person.departmentName }}</dd>
          <dt>Người quản lý</dt>
          <dd>{{ person.managerName || "Chưa phân công" }}</dd>
        </dl>
        <p class="hint">
          Liên hệ quản trị viên nếu cần cập nhật thông tin hồ sơ.
        </p>
      </section>
    } @else {
      <section class="panel empty">Đang tải hồ sơ…</section>
    }`,
})
export class ProfileComponent {
  private api = inject(ApiService);
  employee = signal<Employee | null>(null);
  constructor() {
    void this.api
      .get<Employee>("employees/me")
      .then((person) => this.employee.set(person))
      .catch(() => {});
  }
}
