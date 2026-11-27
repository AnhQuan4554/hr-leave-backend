export type Role = "ADMIN" | "MANAGER" | "EMPLOYEE";
export type LeaveStatus = "PENDING" | "APPROVED" | "REJECTED";
export interface Principal {
  id: number;
  username: string;
  role: Role;
  employeeId: number | null;
  departmentId: number | null;
}
export interface Session {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: Principal;
}
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
export const emptyPage = <T>(): Page<T> => ({
  content: [],
  page: 0,
  size: 10,
  totalElements: 0,
  totalPages: 0,
});
export interface Department {
  id: number;
  code: string;
  name: string;
  active: boolean;
}
export interface Employee {
  id: number;
  employeeCode: string;
  fullName: string;
  email: string;
  departmentId: number;
  departmentName: string;
  managerId: number | null;
  managerName: string | null;
  active: boolean;
}
export interface User {
  id: number;
  username: string;
  role: Role;
  active: boolean;
  employeeId: number | null;
  fullName: string | null;
  departmentId: number | null;
}
export interface Leave {
  id: number;
  employeeId: number;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  fromDate: string;
  toDate: string;
  reason: string;
  status: LeaveStatus;
  approverName: string | null;
  approvedAt: string | null;
  rejectionReason: string | null;
  createdAt: string;
  canApprove: boolean;
}
export const roleLabels: Record<Role, string> = {
  ADMIN: "Quản trị viên",
  MANAGER: "Quản lý",
  EMPLOYEE: "Nhân viên",
};
