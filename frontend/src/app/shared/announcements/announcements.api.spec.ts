import { Announcement, formatAnnouncementDate, readerAudienceLabel } from './announcements.api';

const BASE: Announcement = {
  id: 1,
  audience: 'CLUB',
  team: null,
  recipient: null,
  title: 'Aviso',
  body: '…',
  author: 'Comunicación',
  publishedAt: '2026-12-09T10:15:00Z',
  forPerson: null,
};
const NEREA = { id: 36, displayName: 'Nerea G.', photoUrl: null };

describe('avisos', () => {
  it('dice a quién va desde quien lo lee', () => {
    expect(readerAudienceLabel(BASE)).toBe('Todo el club');
    expect(
      readerAudienceLabel({ ...BASE, audience: 'PERSON', recipient: { ...NEREA, id: 97 } }),
    ).toBe('Para ti');
    expect(
      readerAudienceLabel({ ...BASE, audience: 'PERSON', recipient: NEREA, forPerson: NEREA }),
    ).toBe('Para Nerea G.');
  });

  it('escribe la fecha como «hoy, 10:15», «ayer» o el día', () => {
    const now = new Date('2026-12-09T18:00:00Z');
    expect(formatAnnouncementDate('2026-12-09T10:15:00Z', now)).toBe('hoy, 10:15');
    expect(formatAnnouncementDate('2026-12-08T22:00:00Z', now)).toBe('ayer');
    expect(formatAnnouncementDate('2026-12-02T10:00:00Z', now)).toBe('2 dic');
  });
});
