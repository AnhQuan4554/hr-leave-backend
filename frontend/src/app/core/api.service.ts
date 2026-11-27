import { Injectable, inject, signal } from "@angular/core";
import {
  HttpClient,
  HttpErrorResponse,
  HttpInterceptorFn,
} from "@angular/common/http";
import { catchError, firstValueFrom, throwError } from "rxjs";
import { AuthService } from "./auth.service";
import { Page } from "./models";

@Injectable({ providedIn: "root" })
export class NoticeService {
  readonly notice = signal<{ text: string; error: boolean } | null>(null);
  private timer?: ReturnType<typeof setTimeout>;
  show(text: string, error = false): void {
    clearTimeout(this.timer);
    this.notice.set({ text, error });
    this.timer = setTimeout(() => this.notice.set(null), error ? 10000 : 4500);
  }
}
export const apiInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const notices = inject(NoticeService);
  const isApi = request.url.startsWith("/api/");
  const isLogin = request.url === "/api/auth/login";
  if (isApi && !isLogin && auth.token)
    request = request.clone({
      setHeaders: { Authorization: `Bearer ${auth.token}` },
    });
  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (isApi) {
        if (error.status === 401 && !isLogin) auth.logout();
        const details = error.error?.details
          ? Object.values(error.error.details).join(" · ")
          : "";
        notices.show(
          error.status === 0
            ? "Không kết nối được backend. Kiểm tra backend đang chạy ở cổng 8080."
            : `${error.error?.message || "Không thể thực hiện thao tác"}${details ? ": " + details : ""}`,
          true,
        );
      }
      return throwError(() => error);
    }),
  );
};
@Injectable({ providedIn: "root" })
export class ApiService {
  private http = inject(HttpClient);
  get<T>(
    url: string,
    params: Record<string, string | number | boolean> = {},
  ): Promise<T> {
    return firstValueFrom(this.http.get<T>("/api/" + url, { params }));
  }
  post<T>(url: string, body: unknown): Promise<T> {
    return firstValueFrom(this.http.post<T>("/api/" + url, body));
  }
  put<T>(url: string, body: unknown): Promise<T> {
    return firstValueFrom(this.http.put<T>("/api/" + url, body));
  }
  patch<T>(url: string, body: unknown = {}): Promise<T> {
    return firstValueFrom(this.http.patch<T>("/api/" + url, body));
  }
  async all<T>(
    url: string,
    params: Record<string, string | number | boolean> = {},
  ): Promise<T[]> {
    const result: T[] = [];
    let index = 0;
    while (true) {
      const page = await this.get<Page<T>>(url, {
        ...params,
        size: 100,
        page: index,
        sort: "id,asc",
      });
      result.push(...page.content);
      if (++index >= page.totalPages) return result;
    }
  }
}
