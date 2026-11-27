import { Injectable, inject, signal } from "@angular/core";
import { HttpClient } from "@angular/common/http";
import { Router } from "@angular/router";
import { firstValueFrom } from "rxjs";
import { Principal, Session } from "./models";

@Injectable({ providedIn: "root" })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);
  readonly user = signal<Principal | null>(null);
  private accessToken = "";
  constructor() {
    try {
      const cached = JSON.parse(sessionStorage.getItem("hr-session") || "null");
      if (cached && cached.expiresAt > Date.now()) {
        this.user.set(cached.user);
        this.accessToken = cached.accessToken;
      } else sessionStorage.removeItem("hr-session");
    } catch {
      sessionStorage.removeItem("hr-session");
    }
  }
  get token(): string {
    return this.accessToken;
  }
  get home(): string {
    return !this.user()
      ? "/login"
      : this.user()?.role === "ADMIN"
        ? "/employees"
        : "/leaves";
  }
  async login(username: string, password: string): Promise<void> {
    const session = await firstValueFrom(
      this.http.post<Session>("/api/auth/login", { username, password }),
    );
    this.accessToken = session.accessToken;
    this.user.set(session.user);
    sessionStorage.setItem(
      "hr-session",
      JSON.stringify({
        ...session,
        expiresAt: Date.now() + session.expiresIn * 1000,
      }),
    );
    await this.router.navigateByUrl(this.home);
  }
  logout(): void {
    this.accessToken = "";
    this.user.set(null);
    sessionStorage.removeItem("hr-session");
    void this.router.navigateByUrl("/login");
  }
}
