import { Component, provideZonelessChangeDetection } from "@angular/core";
import { bootstrapApplication } from "@angular/platform-browser";
import { provideHttpClient, withInterceptors } from "@angular/common/http";
import { provideRouter, RouterOutlet } from "@angular/router";
import { routes } from "./app/app.routes";
import { apiInterceptor } from "./app/core/api.service";
import { NoticeComponent } from "./app/shared/ui";
@Component({
  selector: "app-root",
  standalone: true,
  imports: [RouterOutlet, NoticeComponent],
  template: "<router-outlet /><app-notice />",
})
class AppComponent {}
bootstrapApplication(AppComponent, {
  providers: [
    provideZonelessChangeDetection(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([apiInterceptor])),
  ],
}).catch((error) => console.error("Không thể khởi động giao diện", error));
