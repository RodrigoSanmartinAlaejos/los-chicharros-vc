import { Location } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import {
  Observable,
  catchError,
  debounceTime,
  distinctUntilChanged,
  map,
  of,
  switchMap,
} from 'rxjs';
import {
  formatClubDate,
  formatClubDateTime,
  formatClubTime,
} from '../../../../shared/admin/club-time';
import { ImagePicker, imageUploadError } from '../../../../shared/admin/image-picker/image-picker';
import { applyProblem, errorMessage } from '../../../../shared/admin/problem';
import { NewsApi } from '../news.api';
import { NewsDraft, NewsDrafts } from './news-drafts';
import {
  NEWS_STATE_LABELS,
  NEWS_TYPES,
  News,
  NewsPatch,
  NewsRequest,
  NewsType,
  newsState,
} from '../news.models';

/** Ruta del editor para una noticia nueva (`/gestion/noticias/nueva`). */
export const NEW_NEWS = 'nueva';

/**
 * Editor de una noticia (H12, wireframe 09): título, resumen, tipo, destacada y cuerpo en Markdown.
 * Se guarda como borrador y se publica o se retira desde aquí; publicar guarda antes los cambios.
 * La imagen (H14) se sube aparte, en cuanto se elige, cuando la noticia ya está guardada.
 *
 * H13: la vista previa la convierte y la sanea la API mientras se escribe (el navegador no sanea por
 * su cuenta), y lo escrito se copia en el navegador cada segundo sin guardar: si la sesión caduca o
 * se cierra la pestaña, al volver se ofrece recuperarlo.
 */
@Component({
  selector: 'cv-news-editor',
  imports: [ReactiveFormsModule, RouterLink, ImagePicker],
  templateUrl: './news-editor.html',
  styleUrls: ['../../../../shared/admin/crud-panel.scss', './news-editor.scss'],
})
export class NewsEditor implements OnInit {
  private readonly api = inject(NewsApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly location = inject(Location);
  private readonly drafts = inject(NewsDrafts);

  protected readonly types = NEWS_TYPES;
  protected readonly stateLabels = NEWS_STATE_LABELS;
  protected readonly form = inject(NonNullableFormBuilder).group({
    title: ['', [Validators.required, Validators.maxLength(150)]],
    summary: ['', [Validators.required, Validators.maxLength(300)]],
    type: ['' as NewsType | '', Validators.required],
    featured: [false],
    content: ['', [Validators.required, Validators.maxLength(50_000)]],
  });

  protected readonly status = signal<'loading' | 'ready' | 'error' | 'not-found'>('loading');
  /** La noticia tal como está guardada; `null` mientras es nueva. */
  protected readonly news = signal<News | null>(null);
  protected readonly state = computed(() => {
    const news = this.news();
    return news === null ? 'draft' : newsState(news);
  });
  protected readonly publishedAt = computed(() => {
    const date = this.news()?.publishedAt;
    return date ? formatClubDateTime(date) : null;
  });
  protected readonly saving = signal(false);
  protected readonly confirmingDelete = signal(false);
  protected readonly uploadingImage = signal(false);
  protected readonly imageError = signal<string | null>(null);
  protected readonly formError = signal<string | null>(null);
  /**
   * Aviso tras guardar, publicar o cambiar la imagen. Sale abajo, fijo en la pantalla, porque los
   * botones quedan al final del formulario; se va solo a los pocos segundos.
   */
  protected readonly notice = signal('');
  private noticeTimer: ReturnType<typeof setTimeout> | undefined;

  /** Cuerpo convertido por la API para la vista previa. */
  protected readonly previewHtml = signal('');
  protected readonly previewFailed = signal(false);
  /** Título que se ve en la vista previa, mientras se escribe. */
  protected readonly previewTitle = signal('');
  /** Borrador del navegador distinto de lo guardado, pendiente de recuperar o descartar. */
  protected readonly pendingDraft = signal<NewsDraft | null>(null);
  protected readonly pendingDraftDate = computed(() => {
    const draft = this.pendingDraft();
    return draft ? `${formatClubDate(draft.savedAt)} a las ${formatClubTime(draft.savedAt)}` : null;
  });
  /** Hora de la última copia en el navegador, para decirlo bajo el cuerpo. */
  protected readonly draftSavedAt = signal<string | null>(null);

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.noticeTimer));

    this.form.controls.title.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((title) => this.previewTitle.set(title));

    // Vista previa: la API convierte y sanea; una petición anterior que llegue tarde se descarta
    this.form.controls.content.valueChanges
      .pipe(
        debounceTime(400),
        distinctUntilChanged(),
        switchMap((content) =>
          content.trim()
            ? this.api.preview(content).pipe(
                map((html): string | null => html),
                catchError(() => of(null)),
              )
            : of(''),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((html) => {
        this.previewFailed.set(html === null);
        if (html !== null) {
          this.previewHtml.set(html);
        }
      });

    // Copia en el navegador de lo que se escribe, solo si hay cambios sin guardar
    this.form.valueChanges.pipe(debounceTime(1000), takeUntilDestroyed()).subscribe(() => {
      if (!this.form.dirty || this.status() !== 'ready') {
        return;
      }
      const savedAt = new Date().toISOString();
      if (this.drafts.save(this.draftKey(), { ...this.form.getRawValue(), savedAt })) {
        this.draftSavedAt.set(formatClubTime(savedAt));
      }
    });
  }

  ngOnInit(): void {
    const param = this.route.snapshot.paramMap.get('id');
    if (param === NEW_NEWS) {
      this.status.set('ready');
      this.offerDraft();
      return;
    }
    this.api.get(Number(param)).subscribe({
      next: (news) => {
        this.load(news);
        this.status.set('ready');
        this.offerDraft();
      },
      error: (error: unknown) =>
        this.status.set(
          error instanceof HttpErrorResponse && error.status === 404 ? 'not-found' : 'error',
        ),
    });
  }

  /** Pasa al formulario lo que se había escrito en este navegador sin guardar. */
  protected recoverDraft(): void {
    const draft = this.pendingDraft();
    if (draft === null) {
      return;
    }
    const { title, summary, type, featured, content } = draft;
    this.form.patchValue({ title, summary, type, featured, content });
    this.form.markAsDirty();
    this.pendingDraft.set(null);
    this.showNotice('Se ha recuperado el borrador: revísalo y guarda.');
  }

  protected discardDraft(): void {
    this.drafts.clear(this.draftKey());
    this.pendingDraft.set(null);
  }

  /** Guarda sin cambiar si está publicada o no. */
  protected save(): void {
    const isDraft = this.state() === 'draft';
    this.run(
      this.saved(),
      isDraft ? 'Se ha guardado el borrador.' : 'Se han guardado los cambios.',
    );
  }

  /** Guarda los cambios y la publica con la fecha de ahora. */
  protected publish(): void {
    this.run(
      this.saved({ publishedAt: new Date().toISOString() }),
      'Se ha publicado la noticia: ya se ve en la web.',
    );
  }

  /** Guarda los cambios y la vuelve a borrador: deja de verse en la web. */
  protected withdraw(): void {
    this.run(
      this.saved({ publishedAt: null }),
      'Se ha retirado la noticia: vuelve a ser un borrador.',
    );
  }

  /** Sube la imagen sin tocar el formulario: lo que se esté escribiendo no se pierde. */
  protected uploadImage(file: File): void {
    const news = this.news();
    if (news === null) {
      return;
    }
    this.uploadingImage.set(true);
    this.imageError.set(null);
    this.showNotice('');
    this.api.uploadImage(news.id, file).subscribe({
      next: (saved) => {
        this.uploadingImage.set(false);
        this.news.update((current) => current && { ...current, imageUrl: saved.imageUrl });
        this.showNotice('Se ha cambiado la imagen.');
      },
      error: (error: unknown) => {
        this.uploadingImage.set(false);
        this.imageError.set(imageUploadError(error));
      },
    });
  }

  protected confirmDelete(): void {
    const news = this.news();
    if (news === null) {
      return;
    }
    this.saving.set(true);
    this.api.remove(news.id).subscribe({
      next: () => {
        this.drafts.clear(news.id);
        void this.router.navigate(['/gestion/noticias']);
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.confirmingDelete.set(false);
        this.formError.set(
          error instanceof HttpErrorResponse && error.error?.detail
            ? error.error.detail
            : 'No se ha podido borrar la noticia.',
        );
      },
    });
  }

  /** Quita la imagen sin tocar el formulario. */
  protected removeImage(): void {
    const news = this.news();
    if (news === null) {
      return;
    }
    this.uploadingImage.set(true);
    this.imageError.set(null);
    this.api.removeImage(news.id).subscribe({
      next: () => {
        this.uploadingImage.set(false);
        this.news.update((current) => current && { ...current, imageUrl: null });
        this.showNotice('Se ha quitado la imagen.');
      },
      error: (error: unknown) => {
        this.uploadingImage.set(false);
        this.imageError.set(imageUploadError(error));
      },
    });
  }

  protected errorOf(name: string): string | null {
    return errorMessage(this.form.get(name));
  }

  /**
   * Guarda el formulario (alta o edición) y, si hace falta, aplica después el cambio de
   * publicación. Si el formulario no es válido, no envía nada.
   */
  private saved(patch?: NewsPatch): Observable<News> | null {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return null;
    }
    const { title, summary, type, featured, content } = this.form.getRawValue();
    const request: NewsRequest = {
      title: title.trim(),
      summary: summary.trim(),
      type: type as NewsType,
      featured,
      content,
    };
    const current = this.news();
    const save = current === null ? this.api.create(request) : this.api.update(current.id, request);
    return patch === undefined
      ? save
      : save.pipe(switchMap((news) => this.api.change(news.id, patch)));
  }

  private run(call: Observable<News> | null, message: string): void {
    if (call === null) {
      this.formError.set('Revisa los campos marcados.');
      return;
    }
    this.saving.set(true);
    this.formError.set(null);
    this.showNotice('');
    call.subscribe({
      next: (news) => {
        const wasNew = this.news() === null;
        this.saving.set(false);
        // Lo guardado ya está en la API: la copia del navegador sobra
        this.drafts.clear(wasNew ? NEW_NEWS : news.id);
        this.draftSavedAt.set(null);
        this.pendingDraft.set(null);
        this.load(news);
        this.showNotice(message);
        if (wasNew) {
          // A partir de ahora, editar esta noticia: la URL ya es la suya
          this.location.replaceState(`/gestion/noticias/${news.id}`);
        }
      },
      error: (error: unknown) => {
        this.saving.set(false);
        this.formError.set(applyProblem(this.form, error) ?? 'Revisa los campos marcados.');
      },
    });
  }

  /** Muestra el aviso unos segundos; uno nuevo sustituye al anterior. */
  private showNotice(message: string): void {
    clearTimeout(this.noticeTimer);
    this.notice.set(message);
    if (message) {
      this.noticeTimer = setTimeout(() => this.notice.set(''), 6000);
    }
  }

  private draftKey(): string | number {
    return this.news()?.id ?? NEW_NEWS;
  }

  /** Si este navegador tiene una copia distinta de lo guardado, la ofrece. */
  private offerDraft(): void {
    const draft = this.drafts.load(this.draftKey());
    if (draft === null) {
      return;
    }
    const current = this.form.getRawValue();
    const fields = ['title', 'summary', 'type', 'featured', 'content'] as const;
    if (fields.some((field) => draft[field] !== current[field])) {
      this.pendingDraft.set(draft);
    } else {
      this.drafts.clear(this.draftKey());
    }
  }

  private load(news: News): void {
    this.news.set(news);
    this.form.reset(
      {
        title: news.title,
        summary: news.summary,
        type: news.type,
        featured: news.featured,
        content: news.contentMarkdown ?? '',
      },
      // Lo cargado ya trae el HTML de la API: no hace falta pedir la vista previa ni copiarlo
      { emitEvent: false },
    );
    this.previewTitle.set(news.title);
    this.previewHtml.set(news.contentHtml);
    this.previewFailed.set(false);
  }
}
