const PNG = 'image/png';

/** How [shareImage] passed the image on; the screen should say so when there was no share sheet. */
export type ShareImageResult = 'shared' | 'cancelled' | 'copied' | 'downloaded';

/** `koko-<name>.png`, with the name reduced to lowercase letters and digits joined by dashes. */
export function imageFileName(name: string): string {
  const slug = name
    .normalize('NFKD')
    .replace(/\p{M}+/gu, '')
    .normalize('NFC')
    .toLowerCase()
    .replace(/[^\p{L}\p{N}]+/gu, '-')
    .replace(/^-/, '')
    .slice(0, 40)
    .replace(/-$/, '');
  return `koko-${slug || 'receipt'}.png`;
}

function canShareFiles(fileName: string): boolean {
  const probe = new File([], fileName, { type: PNG });
  return typeof navigator.share === 'function' && navigator.canShare?.({ files: [probe] }) === true;
}

/** Takes the promise, not the blob: browsers only allow the write right after the user's click. */
async function copyImage(image: Promise<Blob>): Promise<boolean> {
  if (typeof ClipboardItem === 'undefined' || !navigator.clipboard?.write) return false;
  try {
    await navigator.clipboard.write([new ClipboardItem({ [PNG]: image })]);
    return true;
  } catch {
    return false;
  }
}

function downloadImage(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/**
 * Shares the PNG that [render] draws: the share sheet where the browser can share files, else the
 * clipboard, else a download. Call it straight from the click handler. Rejects if [render] does.
 */
export async function shareImage(
  render: () => Promise<Blob>,
  fileName: string,
  title: string,
): Promise<ShareImageResult> {
  const image = render();
  if (canShareFiles(fileName)) {
    const file = new File([await image], fileName, { type: PNG });
    try {
      await navigator.share({ files: [file], title });
      return 'shared';
    } catch (error) {
      if (error instanceof DOMException && error.name === 'AbortError') return 'cancelled';
    }
  }
  if (await copyImage(image)) return 'copied';
  downloadImage(await image, fileName);
  return 'downloaded';
}
