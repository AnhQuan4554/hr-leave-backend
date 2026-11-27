import { Component, inject, signal } from "@angular/core";
import { FormsModule } from "@angular/forms";
import { AuthService } from "../core/auth.service";

@Component({
  standalone: true,
  imports: [FormsModule],
  template: ` <main class="login">
    <section class="login-story">
      <div class="brand">
        <span class="brand-icon">hr</span><span>HR Leave</span>
      </div>
      <div>
        <p class="eyebrow">PEOPLE & TIME</p>
        <h1>Một không gian.<br />Đội ngũ kết nối.</h1>
        <p>
          Quản lý nhân sự, gửi đơn nghỉ phép và theo dõi phê duyệt trong cùng
          một nơi.
        </p>
        <div class="story-line"></div>
        <span
          >Rõ ràng trong từng yêu cầu.<br />Chủ động trong từng kế hoạch.</span
        >
      </div>
      <small>HR Leave Management · Không gian làm việc của bạn</small>
    </section>
    <section class="login-form">
      <form #form="ngForm" (ngSubmit)="form.valid && submit()">
        <p class="eyebrow">CHÀO MỪNG TRỞ LẠI</p>
        <h2>Đăng nhập workspace</h2>
        <p class="muted">Sử dụng tài khoản được quản trị viên cấp.</p>
        <label
          >Tên đăng nhập<input
            name="username"
            [(ngModel)]="username"
            required
            maxlength="60"
            autocomplete="username"
            placeholder="Nhập tên đăng nhập"
        /></label>
        <label
          >Mật khẩu<input
            name="password"
            [(ngModel)]="password"
            required
            maxlength="72"
            type="password"
            autocomplete="current-password"
            placeholder="Nhập mật khẩu"
        /></label>
        <button class="button" [disabled]="busy() || form.invalid">
          {{ busy() ? "Đang đăng nhập…" : "Đăng nhập" }}
        </button>
        <p class="login-note">
          Quyền truy cập được xác định theo vai trò của tài khoản.
        </p>
      </form>
    </section>
  </main>`,
})
export class LoginComponent {
  private auth = inject(AuthService);
  username = "";
  password = "";
  busy = signal(false);
  async submit(): Promise<void> {
    this.busy.set(true);
    try {
      await this.auth.login(this.username, this.password);
    } catch {
      this.password = "";
    } finally {
      this.busy.set(false);
    }
  }
}
