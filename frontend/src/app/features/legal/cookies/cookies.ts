import { Component } from '@angular/core';
import { LEGAL_UPDATED } from '../legal-updated';
import { LegalPage } from '../legal-page/legal-page';

/** Política de cookies (H08): solo una cookie técnica del panel y borradores en el navegador. */
@Component({
  selector: 'cv-cookies',
  imports: [LegalPage],
  templateUrl: './cookies.html',
  styles: 'code { white-space: nowrap; }',
})
export class Cookies {
  protected readonly updated = LEGAL_UPDATED;
}
