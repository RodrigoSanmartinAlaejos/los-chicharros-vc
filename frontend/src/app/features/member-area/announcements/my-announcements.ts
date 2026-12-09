import { Component, inject, signal } from '@angular/core';
import { AnnouncementCard } from '../../../shared/announcements/announcement-card/announcement-card';
import { Announcement } from '../../../shared/announcements/announcements.api';
import { MeApi } from '../me.api';

/** Avisos por página. */
const PAGE_SIZE = 20;

/**
 * «Avisos» de «Mi área» (H35): los del club, los de mis equipos y los de mis menores, y los
 * dirigidos a mí o a ellos, del más reciente al más antiguo, con «Ver más».
 */
@Component({
  selector: 'cv-my-announcements',
  imports: [AnnouncementCard],
  templateUrl: './my-announcements.html',
  styleUrl: './my-announcements.scss',
})
export class MyAnnouncements {
  private readonly api = inject(MeApi);

  protected readonly status = signal<'loading' | 'ready' | 'error'>('loading');
  protected readonly announcements = signal<Announcement[]>([]);
  protected readonly total = signal(0);
  protected readonly loadingMore = signal(false);
  private page = 0;

  constructor() {
    this.load();
  }

  protected load(): void {
    this.page = 0;
    this.status.set('loading');
    this.api.announcements(0, PAGE_SIZE).subscribe({
      next: (page) => {
        this.announcements.set(page.content);
        this.total.set(page.totalElements);
        this.status.set('ready');
      },
      error: () => this.status.set('error'),
    });
  }

  protected more(): void {
    this.loadingMore.set(true);
    this.api.announcements(this.page + 1, PAGE_SIZE).subscribe({
      next: (page) => {
        this.page++;
        this.announcements.update((list) => [...list, ...page.content]);
        this.total.set(page.totalElements);
        this.loadingMore.set(false);
      },
      error: () => this.loadingMore.set(false),
    });
  }
}
