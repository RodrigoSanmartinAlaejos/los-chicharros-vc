import { convertToParamMap } from '@angular/router';
import { pageNumbers, parseNewsQuery } from './news-query';

describe('news-query', () => {
  it('lee el tipo y la página de la URL', () => {
    expect(parseNewsQuery(convertToParamMap({}))).toEqual({ type: null, page: 1 });
    expect(parseNewsQuery(convertToParamMap({ tipo: 'cronicas', pagina: '3' }))).toEqual({
      type: 'MATCH_REPORT',
      page: 3,
    });
    expect(parseNewsQuery(convertToParamMap({ tipo: 'comunicados' })).type).toBe('STATEMENT');
    expect(parseNewsQuery(convertToParamMap({ tipo: 'eventos' })).type).toBe('EVENT');
  });

  it('enseña todas y la primera página si la URL trae algo que no vale', () => {
    for (const pagina of ['0', '-2', 'dos', '1.5', '', '99999999']) {
      expect(parseNewsQuery(convertToParamMap({ pagina })).page).toBe(1);
    }
    expect(parseNewsQuery(convertToParamMap({ tipo: 'MATCH_REPORT' })).type).toBeNull();
  });

  it('enseña todas las páginas si son pocas', () => {
    expect(pageNumbers(1, 1)).toEqual([1]);
    expect(pageNumbers(2, 3)).toEqual([1, 2, 3]);
    expect(pageNumbers(4, 7)).toEqual([1, 2, 3, 4, 5, 6, 7]);
  });

  it('salta páginas lejanas a la actual', () => {
    expect(pageNumbers(1, 12)).toEqual([1, 2, null, 12]);
    expect(pageNumbers(5, 12)).toEqual([1, null, 4, 5, 6, null, 12]);
    expect(pageNumbers(3, 12)).toEqual([1, 2, 3, 4, null, 12]);
    expect(pageNumbers(12, 12)).toEqual([1, null, 11, 12]);
  });
});
