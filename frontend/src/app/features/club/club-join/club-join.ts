import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CLUB_INFO, JOIN_CATEGORIES } from '../club-info';

/** «Apúntate» (H07): las categorías con sus años de nacimiento y cómo contactar. */
@Component({
  selector: 'cv-club-join',
  imports: [RouterLink],
  templateUrl: './club-join.html',
  styleUrl: './club-join.scss',
})
export class ClubJoin {
  protected readonly club = CLUB_INFO;
  protected readonly categories = JOIN_CATEGORIES;
}
