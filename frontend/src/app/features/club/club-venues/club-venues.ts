import { Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, of, startWith } from 'rxjs';
import { Venue } from '../../configuration/configuration.models';
import { PublicMatchesApi } from '../../matches/matches.api';

type VenuesState =
  { status: 'loading' } | { status: 'error' } | { status: 'ready'; venues: Venue[] };

/** «Instalaciones» (H07): cada pabellón del club con su dirección (`GET /venues`). */
@Component({
  selector: 'cv-club-venues',
  templateUrl: './club-venues.html',
  styleUrl: './club-venues.scss',
})
export class ClubVenues {
  protected readonly state = toSignal(
    inject(PublicMatchesApi)
      .venues()
      .pipe(
        map((venues): VenuesState => ({ status: 'ready', venues })),
        catchError(() => of<VenuesState>({ status: 'error' })),
        startWith<VenuesState>({ status: 'loading' }),
      ),
    { initialValue: { status: 'loading' } as VenuesState },
  );
}
