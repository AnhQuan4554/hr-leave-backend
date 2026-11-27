import { inject } from "@angular/core";
import { CanActivateFn, Router, Routes } from "@angular/router";
import { AuthService } from "./core/auth.service";
import { LayoutComponent } from "./layout.component";
const access: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.user()) return router.createUrlTree(["/login"]);
  const roles = route.data["roles"] as string[] | undefined;
  return (
    !roles || roles.includes(auth.user()!.role) || router.parseUrl(auth.home)
  );
};
export const routes: Routes = [
  {
    path: "login",
    loadComponent: () =>
      import("./pages/login.component").then((m) => m.LoginComponent),
  },
  {
    path: "",
    component: LayoutComponent,
    canActivate: [access],
    children: [
      {
        path: "",
        pathMatch: "full",
        redirectTo: () => inject(AuthService).home,
      },
      {
        path: "employees",
        canActivate: [access],
        data: { roles: ["ADMIN", "MANAGER"] },
        loadComponent: () =>
          import("./pages/employees.component").then(
            (m) => m.EmployeesComponent,
          ),
      },
      {
        path: "departments",
        canActivate: [access],
        data: { roles: ["ADMIN"] },
        loadComponent: () =>
          import("./pages/departments.component").then(
            (m) => m.DepartmentsComponent,
          ),
      },
      {
        path: "users",
        canActivate: [access],
        data: { roles: ["ADMIN"] },
        loadComponent: () =>
          import("./pages/users.component").then((m) => m.UsersComponent),
      },
      {
        path: "leaves",
        canActivate: [access],
        data: { roles: ["EMPLOYEE", "MANAGER"] },
        loadComponent: () =>
          import("./pages/leaves.component").then((m) => m.LeavesComponent),
      },
      {
        path: "profile",
        canActivate: [access],
        data: { roles: ["EMPLOYEE", "MANAGER"] },
        loadComponent: () =>
          import("./pages/profile.component").then((m) => m.ProfileComponent),
      },
    ],
  },
  { path: "**", redirectTo: "" },
];
