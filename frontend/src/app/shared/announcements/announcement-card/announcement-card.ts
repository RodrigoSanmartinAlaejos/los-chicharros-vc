import { Component, computed, input } from '@angular/core';
import { Announcement, formatAnnouncementDate, readerAudienceLabel } from '../announcements.api';

/**
 * Un aviso tal como lo lee quien lo recibe (H35, wireframe 11): título, a quién va, firma y fecha,
 * y el mensaje en texto plano.
 */
@Component({
  selector: 'cv-announcement-card',
  templateUrl: './announcement-card.html',
  styleUrl: './announcement-card.scss',
})
export class AnnouncementCard {
  readonly announcement = input.required<Announcement>();
  /** En el inicio solo cabe el comienzo del mensaje. */
  readonly compact = input(false);

  protected readonly audience = computed(() => readerAudienceLabel(this.announcement()));
  protected readonly date = computed(() => formatAnnouncementDate(this.announcement().publishedAt));
}
