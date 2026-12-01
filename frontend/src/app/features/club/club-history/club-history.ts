import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CLUB_INFO } from '../club-info';

/** «El club» (H07): la historia, el escudo, los colores y las redes sociales. */
@Component({
  selector: 'cv-club-history',
  imports: [RouterLink],
  templateUrl: './club-history.html',
  styleUrl: './club-history.scss',
})
export class ClubHistory {
  protected readonly club = CLUB_INFO;
}
