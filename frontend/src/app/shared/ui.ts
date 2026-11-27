import {
  Component,
  ElementRef,
  EventEmitter,
  Input,
  Output,
  ViewChild,
  OnChanges,
  AfterViewInit,
  inject,
} from "@angular/core";
import { NoticeService } from "../core/api.service";
import { LeaveStatus } from "../core/models";

@Component({
  selector: "app-notice",
  standalone: true,
  template: ` @if (service.notice(); as notice) {
    <div class="toast" [class.toast-error]="notice.error" role="status">
      <span>{{ notice.text }}</span
      ><button
        class="icon-button"
        aria-label="Đóng thông báo"
        (click)="service.notice.set(null)"
      >
        ×
      </button>
    </div>
  }`,
})
export class NoticeComponent {
  readonly service = inject(NoticeService);
}

@Component({
  selector: "app-status",
  standalone: true,
  template: `<span class="badge" [class]="'badge ' + value">{{
    labels[value] || value
  }}</span>`,
})
export class StatusComponent {
  @Input() value: LeaveStatus = "PENDING";
  readonly labels: Record<string, string> = {
    PENDING: "Chờ duyệt",
    APPROVED: "Đã duyệt",
    REJECTED: "Từ chối",
  };
}

@Component({
  selector: "app-pagination",
  standalone: true,
  template: ` <div class="pagination">
    <span>{{ total }} kết quả</span>
    <div>
      <button
        class="button secondary small"
        [disabled]="page <= 0 || loading"
        (click)="change.emit(page - 1)"
      >
        Trang trước
      </button>
      <span>Trang {{ pages ? page + 1 : 0 }} / {{ pages }}</span>
      <button
        class="button secondary small"
        [disabled]="page + 1 >= pages || loading"
        (click)="change.emit(page + 1)"
      >
        Trang sau
      </button>
    </div>
  </div>`,
})
export class PaginationComponent {
  @Input() total = 0;
  @Input() page = 0;
  @Input() pages = 0;
  @Input() loading = false;
  @Output() change = new EventEmitter<number>();
}

@Component({
  selector: "app-modal",
  standalone: true,
  template: ` <dialog
    #dialog
    class="modal"
    (cancel)="$event.preventDefault(); close.emit()"
    (click)="backdrop($event)"
    aria-labelledby="modal-title"
  >
    <header>
      <h2 id="modal-title">{{ title }}</h2>
      <button
        type="button"
        class="icon-button"
        aria-label="Đóng"
        (click)="close.emit()"
      >
        ×
      </button>
    </header>
    <ng-content />
  </dialog>`,
})
export class ModalComponent implements OnChanges, AfterViewInit {
  @Input() open = false;
  @Input() title = "";
  @Output() close = new EventEmitter<void>();
  @ViewChild("dialog", { static: true }) dialog?: ElementRef<HTMLDialogElement>;
  ngOnChanges(): void {
    this.sync();
  }
  ngAfterViewInit(): void {
    this.sync();
  }
  private sync(): void {
    const dialog = this.dialog?.nativeElement;
    if (!dialog) return;
    if (this.open && !dialog.open) dialog.showModal();
    else if (!this.open && dialog.open) dialog.close();
  }
  backdrop(event: MouseEvent): void {
    if (event.target === this.dialog?.nativeElement) {
      const rect = this.dialog.nativeElement.getBoundingClientRect();
      if (
        event.clientX < rect.left ||
        event.clientX > rect.right ||
        event.clientY < rect.top ||
        event.clientY > rect.bottom
      )
        this.close.emit();
    }
  }
}
