import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Dependant, MeApi } from '../me.api';
import { YOU_ARE, initials, teamSummary } from './dependants.shared';

/**
 * «Mis menores» (H32, wireframe 11): los menores de los que soy tutor, con sus equipos y el enlace a
 * su ficha. Solo sale la pestaña a quien tiene el rol de tutor; si otro llega por la URL, se lo dice.
 */
@Component({
  selector: 'cv-dependants',
  imports: [RouterLink],
  templateUrl: './dependants.html',
  styleUrl: './dependants.scss',
})
export class Dependants implements OnInit {
  private readonly api = inject(MeApi);

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'forbidden'>('loading');
  protected readonly dependants = signal<Dependant[]>([]);
  protected readonly initials = initials;
  protected readonly teamSummary = teamSummary;
  protected readonly youAre = YOU_ARE;

  ngOnInit(): void {
    this.load();
  }

  protected load(): void {
    this.status.set('loading');
    this.api.dependants().subscribe({
      next: (dependants) => {
        this.dependants.set(dependants);
        this.status.set('ready');
      },
      error: (error: unknown) =>
        this.status.set(
          error instanceof HttpErrorResponse && error.status === 403 ? 'forbidden' : 'error',
        ),
    });
  }
}
