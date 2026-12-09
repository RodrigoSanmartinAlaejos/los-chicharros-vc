import { Component, inject, input, output, signal } from '@angular/core';
import { formatClubDayMonth } from '../../club-time';
import { Announcement, AnnouncementsApi, audienceLabel } from '../announcements.api';

/**
 * «Publicados» (H34, wireframe 14): título, destinatario, firma y fecha de cada aviso, con «Borrar»
 * y su confirmación. Avisa con `removed` cuando se ha borrado.
 */
@Component({
  selector: 'cv-announcement-list',
  templateUrl: './announcement-list.html',
  styleUrl: './announcement-list.scss',
})
export class AnnouncementList {
  private readonly api = inject(AnnouncementsApi);

  readonly announcements = input.required<readonly Announcement[]>();
  /** Si enseña la firma: en el panel, coordinación ve avisos de otros. */
  readonly showAuthor = input(false);
  readonly removed = output<Announcement>();

  protected readonly confirmingId = signal<number | null>(null);
  protected readonly removingId = signal<number | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly expandedId = signal<number | null>(null);

  protected audience(announcement: Announcement): string {
    return audienceLabel(announcement);
  }

  protected date(announcement: Announcement): string {
    return formatClubDayMonth(announcement.publishedAt);
  }

  protected toggle(id: number): void {
    this.expandedId.update((current) => (current === id ? null : id));
  }

  protected remove(announcement: Announcement): void {
    this.removingId.set(announcement.id);
    this.error.set(null);
    this.api.remove(announcement.id).subscribe({
      next: () => {
        this.removingId.set(null);
        this.confirmingId.set(null);
        this.removed.emit(announcement);
      },
      error: () => {
        this.removingId.set(null);
        this.error.set(`No se ha podido borrar «${announcement.title}». Inténtalo de nuevo.`);
      },
    });
  }
}
