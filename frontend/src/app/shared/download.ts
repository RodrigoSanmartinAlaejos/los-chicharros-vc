/**
 * Guarda un fichero que ha llegado de la API (por ejemplo, «Descargar mis datos», H36): crea un
 * enlace temporal con `download`, lo pulsa y lo quita. Solo tiene sentido en el navegador, como
 * respuesta a un clic.
 */
export function saveFile(document: Document, blob: Blob, fileName: string): void {
  const url = globalThis.URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  link.hidden = true;
  document.body.appendChild(link);
  link.click();
  link.remove();
  // Después de que el navegador haya empezado la descarga
  setTimeout(() => globalThis.URL.revokeObjectURL(url));
}
