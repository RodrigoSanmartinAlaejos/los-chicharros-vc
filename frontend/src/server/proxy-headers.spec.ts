import { forwardedRequestHeaders, forwardedResponseHeaders, isBodyTooLarge } from './proxy-headers';

describe('forwardedRequestHeaders', () => {
  const client = { ip: '203.0.113.7', protocol: 'https', host: 'chicharros.example.com' };

  it('sustituye X-Forwarded-For por la IP real, sin fiarse de la que manda el navegador', () => {
    const headers = forwardedRequestHeaders(
      { 'x-forwarded-for': '1.2.3.4', host: 'chicharros.example.com', accept: 'application/json' },
      client,
    );

    expect(headers).toEqual({
      accept: 'application/json',
      'x-forwarded-for': '203.0.113.7',
      'x-forwarded-proto': 'https',
      'x-forwarded-host': 'chicharros.example.com',
      'x-forwarded-port': '443',
    });
  });

  it('manda la IP en X-Client-IP con el secreto compartido solo si hay secreto', () => {
    const fake = { 'x-client-ip': '1.2.3.4', 'x-proxy-secret': 'inventado' };
    const secret = 's'.repeat(32);

    const withSecret = forwardedRequestHeaders(fake, { ...client, proxySecret: secret });
    expect(withSecret['x-client-ip']).toBe('203.0.113.7');
    expect(withSecret['x-proxy-secret']).toBe(secret);

    // Sin secreto (en local) no sale ninguna de las dos, aunque las mande el navegador
    const withoutSecret = forwardedRequestHeaders(fake, client);
    expect(withoutSecret['x-client-ip']).toBeUndefined();
    expect(withoutSecret['x-proxy-secret']).toBeUndefined();
  });

  it('reenvía el puerto del Host para que la API construya bien las URL absolutas', () => {
    const local = { ip: '127.0.0.1', protocol: 'http', host: 'localhost:4000' };

    expect(forwardedRequestHeaders({ 'x-forwarded-port': '1' }, local)['x-forwarded-port']).toBe(
      '4000',
    );
    expect(forwardedRequestHeaders({}, { ...local, host: 'localhost' })['x-forwarded-port']).toBe(
      '80',
    );
  });

  it('mantiene las cookies y la autorización, y quita las cabeceras de un solo salto', () => {
    const headers = forwardedRequestHeaders(
      {
        cookie: 'refresh=abc',
        authorization: 'Bearer token',
        connection: 'keep-alive, x-salto',
        'keep-alive': 'timeout=5',
        'x-salto': '1',
        'transfer-encoding': 'chunked',
      },
      client,
    );

    expect(headers['cookie']).toBe('refresh=abc');
    expect(headers['authorization']).toBe('Bearer token');
    expect(headers).not.toHaveProperty('connection');
    expect(headers).not.toHaveProperty('keep-alive');
    expect(headers).not.toHaveProperty('x-salto');
    expect(headers).not.toHaveProperty('transfer-encoding');
  });
});

describe('forwardedResponseHeaders', () => {
  it('devuelve las cabeceras de la API salvo las de un solo salto', () => {
    expect(
      forwardedResponseHeaders({ 'set-cookie': ['refresh=abc'], connection: 'close' }),
    ).toEqual({ 'set-cookie': ['refresh=abc'] });
  });
});

describe('isBodyTooLarge', () => {
  it('compara el Content-Length con el máximo', () => {
    expect(isBodyTooLarge('100', 50)).toBe(true);
    expect(isBodyTooLarge('50', 50)).toBe(false);
    expect(isBodyTooLarge(undefined, 50)).toBe(false);
  });
});
