import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CLUB_INFO } from '../../club/club-info';
import { LEGAL_UPDATED } from '../legal-updated';
import { LegalPage } from '../legal-page/legal-page';

/** Política de privacidad (H08): qué datos se guardan, también de menores, y cómo ejercer los derechos. */
@Component({
  selector: 'cv-privacy',
  imports: [LegalPage, RouterLink],
  templateUrl: './privacy.html',
})
export class Privacy {
  protected readonly club = CLUB_INFO;
  protected readonly updated = LEGAL_UPDATED;
}
