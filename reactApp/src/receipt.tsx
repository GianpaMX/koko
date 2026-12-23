import { useCallback, useRef, useState, type CSSProperties, type ReactNode } from 'react';
import { Box, ButtonBase, IconButton, Snackbar, Typography } from '@mui/material';
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import ShareOutlinedIcon from '@mui/icons-material/ShareOutlined';
import { toBlob } from 'html-to-image';
import { KokoLogo, ParticipantAvatar, SyncPendingIcon } from './components';
import { useI18n } from './i18n';
import { imageFileName, shareImage } from './shareImage';
import { C, themeCssVariables } from './theme';
import type { Participant } from './types';

const LIGHT_THEME_STYLE = themeCssVariables('light') as CSSProperties;

const PAPER_MAX_WIDTH = 400;
const PAGE_MARGIN = 16;
const PAGE_WIDTH = PAPER_MAX_WIDTH + PAGE_MARGIN * 2;
const TOOTH = 8;
/** Browsers can't draw a canvas taller than 16384 px or so, so longer receipts are shared smaller. */
const MAX_IMAGE_HEIGHT = 16000;

/** As a receipt printer would set it: every character as wide as the next. */
const PRINTED = {
  fontFamily: "ui-monospace, 'Roboto Mono', Menlo, Consolas, 'DejaVu Sans Mono', monospace",
  letterSpacing: 0,
  overflowWrap: 'anywhere',
} as const;

async function renderReceipt(node: HTMLElement): Promise<Blob> {
  const blob = await toBlob(node, { pixelRatio: Math.min(3, MAX_IMAGE_HEIGHT / node.offsetHeight) });
  if (!blob) throw new Error('Could not render receipt image');
  return blob;
}

/** The zigzag where the paper was torn off the roll, along its top or bottom. */
function TornEdge({ bottom = false }: { bottom?: boolean }) {
  const teeth = 25;
  const points = Array.from({ length: teeth }, (_, i) => `L${i * 2 + 1} 0 L${i * 2 + 2} 1`).join(' ');
  // Colors sit on the <svg> itself: exporting to an image drops CSS variables from its children.
  return (
    <svg
      viewBox={`0 0 ${teeth * 2} 1`}
      preserveAspectRatio="none"
      aria-hidden="true"
      style={{
        display: 'block',
        width: '100%',
        height: TOOTH,
        fill: C.surface,
        // Overlaps the paper a little, so no line shows between them.
        margin: bottom ? '-0.5px 0 0' : '0 0 -0.5px',
        transform: bottom ? 'scaleY(-1)' : undefined,
      }}
    >
      <path d={`M0 1 ${points} Z`} />
    </svg>
  );
}

/** The paper, with the Koko logo at its foot, on the page it lies on. */
function ReceiptPage({ children }: { children: ReactNode }) {
  return (
    <Box sx={{ width: '100%', backgroundColor: C.surfaceContainerHigh, p: `${PAGE_MARGIN}px` }}>
      <TornEdge />
      <Box
        sx={{
          backgroundColor: C.surface,
          p: '20px',
          display: 'flex',
          flexDirection: 'column',
          gap: '16px',
        }}
      >
        {children}
        <Box
          sx={{
            display: "flex",
            justifyContent: "center",
            pt: "8px"
          }}>
          <KokoLogo />
        </Box>
      </Box>
      <TornEdge bottom />
    </Box>
  );
}

/** [picture], then what the receipt is for, centered. */
export function ReceiptHeader({
  picture,
  title,
  subtitle,
  description,
}: {
  picture: ReactNode;
  title: string;
  subtitle: string;
  /** Between the title and the subtitle. */
  description?: string;
}) {
  return (
    <Box
      sx={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: "4px",
        textAlign: "center"
      }}>
      {picture}
      <Typography
        component="h2"
        sx={{ ...PRINTED, mt: '8px', fontSize: 20, lineHeight: '28px', fontWeight: 700, color: C.onSurface }}
      >
        {title}
      </Typography>
      {description && <ReceiptNote>{description}</ReceiptNote>}
      <ReceiptNote>{subtitle}</ReceiptNote>
    </Box>
  );
}

/** A dashed line between two parts of the receipt. */
export function ReceiptDivider() {
  return <Box sx={{ borderTop: `1px dashed ${C.onSurfaceVariant}` }} />;
}

/** The double line above the receipt's total. */
export function ReceiptTotalDivider() {
  return (
    <Box
      sx={{ height: 4, borderTop: `1px solid ${C.onSurfaceVariant}`, borderBottom: `1px solid ${C.onSurfaceVariant}` }}
    />
  );
}

/** A remark in small print. */
export function ReceiptNote({ children }: { children: ReactNode }) {
  return (
    <Typography sx={{ ...PRINTED, fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>{children}</Typography>
  );
}

/** A titled part of the receipt; [note] goes under the title. */
export function ReceiptSection({ title, note, children }: { title: string; note?: string; children: ReactNode }) {
  return (
    <Box
      sx={{
        display: "flex",
        flexDirection: "column",
        gap: "8px"
      }}>
      <Typography
        component="h3"
        sx={{
          ...PRINTED,
          fontSize: 14,
          lineHeight: '20px',
          fontWeight: 700,
          color: C.onSurface,
          textTransform: 'uppercase',
        }}
      >
        {title}
      </Typography>
      {note && <ReceiptNote>{note}</ReceiptNote>}
      {children}
    </Box>
  );
}

/**
 * A printed line: what it is, and its amount at the right edge. The label wraps; the amount never
 * does. [detail] is smaller text under the label, and [onClick] makes the line a button.
 */
export function ReceiptLine({
  label,
  amount,
  detail,
  participant,
  isSubtotal = false,
  amountColor = C.onSurface,
  onClick,
}: {
  label: string;
  amount: string;
  detail?: string;
  participant?: Participant;
  isSubtotal?: boolean;
  amountColor?: string;
  onClick?: () => void;
}) {
  const text = {
    ...PRINTED,
    fontSize: 14,
    lineHeight: '20px',
    fontWeight: isSubtotal ? 700 : 400,
    color: C.onSurface,
  };
  const layout = {
    display: 'flex',
    alignItems: detail ? 'flex-start' : 'center',
    gap: '12px',
    width: '100%',
    textAlign: 'left',
  } as const;
  const content = (
    <>
      {participant && (
        <ParticipantAvatar initials={participant.initials} color={participant.color} size={28} borderWidth={0} />
      )}
      <Box
        sx={{
          flex: 1,
          minWidth: 0
        }}>
        <Typography sx={text}>{label}</Typography>
        {detail && <ReceiptNote>{detail}</ReceiptNote>}
      </Box>
      <Typography sx={{ ...text, color: amountColor, whiteSpace: 'nowrap' }}>{amount}</Typography>
    </>
  );
  if (!onClick) return <Box sx={layout}>{content}</Box>;
  return (
    <ButtonBase component="div" onClick={onClick} sx={{ ...layout, py: '6px' }}>
      {content}
    </ButtonBase>
  );
}

/** What it all comes to, in large print. */
export function ReceiptTotal({ label, amount, color = C.onSurface }: { label: string; amount: string; color?: string }) {
  return (
    <Box
      sx={{
        display: "flex",
        alignItems: "baseline",
        gap: "12px"
      }}>
      <Typography
        sx={{
          ...PRINTED,
          flex: 1,
          fontSize: 16,
          lineHeight: '24px',
          fontWeight: 700,
          color: C.onSurface,
          textTransform: 'uppercase',
        }}
      >
        {label}
      </Typography>
      <Typography sx={{ ...PRINTED, fontSize: 20, lineHeight: '28px', fontWeight: 700, color, whiteSpace: 'nowrap' }}>
        {amount}
      </Typography>
    </Box>
  );
}

/**
 * A screen that is one receipt: a top bar with back, share and [actions], and the paper under it.
 * [receipt] draws what's printed on it, from the Receipt… components above. It's drawn a second
 * time for the shared image, with `interactive` false: nothing may be clickable there. [below]
 * goes under the paper, on screen only.
 */
export function ReceiptScreen({
  title,
  shareLabel,
  shareName,
  isPending,
  onBack,
  actions,
  below,
  receipt,
}: {
  title: string;
  shareLabel: string;
  /** Names the shared image. */
  shareName: string;
  isPending: boolean;
  onBack: () => void;
  actions?: ReactNode;
  below?: ReactNode;
  receipt: (interactive: boolean) => ReactNode;
}) {
  const { t } = useI18n();
  const exportRef = useRef<HTMLDivElement | null>(null);
  const [sharing, setSharing] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  const share = useCallback(async () => {
    const node = exportRef.current;
    if (sharing || !node) return;
    setSharing(true);
    try {
      const result = await shareImage(() => renderReceipt(node), imageFileName(shareName), shareName);
      if (result === 'copied') setMessage(t('receipt_image_copied'));
      if (result === 'downloaded') setMessage(t('receipt_image_downloaded'));
    } catch (error) {
      console.error('Could not share receipt image', error);
      setMessage(t('error_generic'));
    } finally {
      setSharing(false);
    }
  }, [shareName, sharing, t]);

  return (
    <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column', backgroundColor: C.surfaceContainerHigh }}>
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          height: 64,
          px: 0.5,
          gap: 0.5,
          flexShrink: 0,
          backgroundColor: C.surface
        }}>
        <IconButton aria-label={t('group_detail_back')} onClick={onBack}>
          <ArrowBackIcon />
        </IconButton>
        <Typography
          component="h1"
          noWrap
          sx={{ flex: 1, fontSize: 22, lineHeight: '28px', fontWeight: 500, ml: 0.5, color: C.onSurface }}
        >
          {title}
        </Typography>
        {isPending && <SyncPendingIcon />}
        {/* Not disabled while sharing: Firefox sends no keys, Escape included, from a disabled button. */}
        <IconButton aria-label={shareLabel} onClick={() => void share()}>
          <ShareOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
        </IconButton>
        {actions}
      </Box>
      <Box className="scroll" sx={{ flex: 1, minHeight: 0, overflowY: 'auto', pb: 4 }}>
        <Box sx={{ width: '100%', maxWidth: PAGE_WIDTH, mx: 'auto' }}>
          <ReceiptPage>{receipt(true)}</ReceiptPage>
          {below}
        </Box>
      </Box>
      {/* A light copy of the receipt, off-screen. Only the inner element is exported: the image
          keeps the exported element's own position, so it must not be the one moved away. */}
      <Box
        aria-hidden="true"
        style={LIGHT_THEME_STYLE}
        sx={{ position: 'fixed', left: -10000, top: 0, width: PAGE_WIDTH, pointerEvents: 'none' }}
      >
        <div ref={exportRef}>
          <ReceiptPage>{receipt(false)}</ReceiptPage>
        </div>
      </Box>
      <Snackbar
        open={message !== null}
        autoHideDuration={2500}
        onClose={() => setMessage(null)}
        message={message}
      />
    </Box>
  );
}
