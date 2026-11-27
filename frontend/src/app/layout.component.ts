import { Component, inject } from "@angular/core";
import { RouterLink, RouterLinkActive, RouterOutlet } from "@angular/router";
import { AuthService } from "./core/auth.service";
import { roleLabels } from "./core/models";

@Component({
  selector: "app-layout",
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: ` <div class="workspace">
    <aside class="sidebar">
      <a class="brand" routerLink="/"
        ><span class="brand-icon">hr</span
        ><span>HR Leave<small>Không gian nhân sự</small></span></a
      >
      <p class="nav-label">KHÔNG GIAN LÀM VIỆC</p>
      <nav aria-label="Điều hướng chính">
        @if (auth.user()?.role !== "ADMIN") {
          <a routerLink="/leaves" routerLinkActive="selected"
            ><span>▤</span> Đơn nghỉ phép</a
          >
        }
        @if (auth.user()?.role !== "EMPLOYEE") {
          <a routerLink="/employees" routerLinkActive="selected"
            ><span>♙</span> Nhân sự</a
          >
        }
        @if (auth.user()?.role === "ADMIN") {
          <a routerLink="/departments" routerLinkActive="selected"
            ><span>▦</span> Phòng ban</a
          >
          <a routerLink="/users" routerLinkActive="selected"
            ><span>◈</span> Tài khoản</a
          >
        } @else {
          <a routerLink="/profile" routerLinkActive="selected"
            ><span>◎</span> Hồ sơ của tôi</a
          >
        }
      </nav>
      <div class="sidebar-footer">
        <span class="avatar">{{
          auth.user()?.username?.slice(0, 1)?.toUpperCase()
        }}</span>
        <div>
          <strong>{{ auth.user()?.username }}</strong
          ><small>{{ labels[auth.user()!.role] }}</small>
        </div>
        <button class="logout" (click)="auth.logout()" aria-label="Đăng xuất">
          Thoát
        </button>
      </div>
    </aside>
    <main class="main">
      <header class="topbar">
        <span>Workspace <span class="slash">/</span> HR Leave Management</span
        ><span class="environment">LOCAL WORKSPACE</span>
      </header>
      <div class="page"><router-outlet /></div>
      <footer class="page-footer">
        HR Leave Management <span>Nhân sự · Phòng ban · Nghỉ phép</span>
      </footer>
    </main>
  </div>`,
})
export class LayoutComponent {
  readonly auth = inject(AuthService);
  readonly labels = roleLabels;
}
