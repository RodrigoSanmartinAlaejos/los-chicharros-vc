import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CLUB_INFO } from '../../club/club-info';
import { LEGAL_UPDATED } from '../legal-updated';
import { LegalPage } from '../legal-page/legal-page';

/** Aviso legal (H08): titular, objeto de la web y aviso de que el club es ficticio. */
@Component({
  selector: 'cv-legal-notice',
  imports: [LegalPage, RouterLink],
  templateUrl: './legal-notice.html',
})
export class LegalNotice {
  protected readonly club = CLUB_INFO;
  protected readonly updated = LEGAL_UPDATED;
}
