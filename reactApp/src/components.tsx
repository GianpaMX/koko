import type { ReactNode } from 'react';
import {
  Box,
  Button,
  CircularProgress,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  IconButton,
  SvgIcon,
  Tooltip,
  Typography,
} from '@mui/material';
import type { SvgIconComponent } from '@mui/icons-material';
import CloseIcon from '@mui/icons-material/Close';
import DeleteOutlineIcon from '@mui/icons-material/DeleteOutline';
import CloudUploadOutlinedIcon from '@mui/icons-material/CloudUploadOutlined';
import LandscapeOutlinedIcon from '@mui/icons-material/LandscapeOutlined';
import HomeOutlinedIcon from '@mui/icons-material/HomeOutlined';
import FlightOutlinedIcon from '@mui/icons-material/FlightOutlined';
import RestaurantOutlinedIcon from '@mui/icons-material/RestaurantOutlined';
import SportsTennisOutlinedIcon from '@mui/icons-material/SportsTennisOutlined';
import CelebrationOutlinedIcon from '@mui/icons-material/CelebrationOutlined';
import DirectionsCarOutlinedIcon from '@mui/icons-material/DirectionsCarOutlined';
import ShoppingCartOutlinedIcon from '@mui/icons-material/ShoppingCartOutlined';
import ReceiptLongOutlinedIcon from '@mui/icons-material/ReceiptLongOutlined';
import ConfirmationNumberOutlinedIcon from '@mui/icons-material/ConfirmationNumberOutlined';
import LocalBarOutlinedIcon from '@mui/icons-material/LocalBarOutlined';
import LocalGasStationOutlinedIcon from '@mui/icons-material/LocalGasStationOutlined';
import BedOutlinedIcon from '@mui/icons-material/BedOutlined';
import LocalCafeOutlinedIcon from '@mui/icons-material/LocalCafeOutlined';
import TrainOutlinedIcon from '@mui/icons-material/TrainOutlined';
import LocalTaxiOutlinedIcon from '@mui/icons-material/LocalTaxiOutlined';
import LocalParkingOutlinedIcon from '@mui/icons-material/LocalParkingOutlined';
import MovieOutlinedIcon from '@mui/icons-material/MovieOutlined';
import MusicNoteOutlinedIcon from '@mui/icons-material/MusicNoteOutlined';
import { AVATAR_COLORS } from './currencies';
import type { AvatarColorName, ExpenseIcon, GroupIcon, Participant } from './types';
import { C } from './theme';
import { useI18n, type MessageKey, type Translate } from './i18n';

export function KokoSymbol({ width, height, left = C.onBackground }: { width: number; height: number; left?: string }) {
  // Colors sit on the <svg> itself: exporting to an image drops CSS variables from its children.
  return (
    <svg
      width={width}
      height={height}
      viewBox="0 0 138 84"
      aria-hidden="true"
      style={{ display: 'block', color: left, fill: C.kokoLavender }}
    >
      <circle cx="42" cy="42" r="42" fill="currentColor" />
      <circle cx="96" cy="42" r="42" />
    </svg>
  );
}

export function KokoWordmark({ fontSize = 26, color = C.onBackground }: { fontSize?: number; color?: string }) {
  return (
    <span
      aria-hidden="true"
      style={{
        fontFamily: 'Manrope, Inter, sans-serif',
        fontWeight: 700,
        fontSize,
        letterSpacing: '-0.055em',
        lineHeight: 1,
        color,
      }}
    >
      koko
    </span>
  );
}

export function KokoLogo() {
  const { t } = useI18n();
  return (
    <Box component="span" role="img" aria-label={t('koko_logo')} display="inline-flex" alignItems="center" gap="8px">
      <KokoSymbol width={40} height={24} />
      <KokoWordmark />
    </Box>
  );
}

export type LockupSize = 'phone' | 'landscape' | 'tablet' | 'wide';

const LOCKUP_SIZES: Record<
  LockupSize,
  { symbolWidth: number; symbolHeight: number; wordmarkSize: number; wordmarkGap: number; taglineSize: number; taglineGap: number }
> = {
  phone: { symbolWidth: 116, symbolHeight: 70, wordmarkSize: 60, wordmarkGap: 14, taglineSize: 17, taglineGap: 8 },
  landscape: { symbolWidth: 76, symbolHeight: 46, wordmarkSize: 44, wordmarkGap: 8, taglineSize: 15, taglineGap: 4 },
  tablet: { symbolWidth: 150, symbolHeight: 91, wordmarkSize: 80, wordmarkGap: 18, taglineSize: 20, taglineGap: 10 },
  wide: { symbolWidth: 160, symbolHeight: 97, wordmarkSize: 88, wordmarkGap: 20, taglineSize: 22, taglineGap: 10 },
};

export function KokoLockup({ size = 'phone' }: { size?: LockupSize }) {
  const { t } = useI18n();
  const s = LOCKUP_SIZES[size];
  return (
    <Box
      role="img"
      aria-label={t('koko_lockup')}
      display="flex"
      flexDirection="column"
      alignItems="center"
    >
      <KokoSymbol width={s.symbolWidth} height={s.symbolHeight} />
      <div style={{ paddingTop: s.wordmarkGap }}>
        <KokoWordmark fontSize={s.wordmarkSize} />
      </div>
      <div
        style={{
          paddingTop: s.taglineGap,
          fontFamily: 'Inter, sans-serif',
          fontWeight: 500,
          fontSize: s.taglineSize,
          lineHeight: `${s.taglineSize + 8}px`,
          color: C.onBackground,
        }}
      >
        {t('koko_tagline')}
      </div>
    </Box>
  );
}

const GROUP_ICONS: Record<GroupIcon, SvgIconComponent> = {
  Landscape: LandscapeOutlinedIcon,
  Home: HomeOutlinedIcon,
  Flight: FlightOutlinedIcon,
  Restaurant: RestaurantOutlinedIcon,
  SportsTennis: SportsTennisOutlinedIcon,
  Celebration: CelebrationOutlinedIcon,
  DirectionsCar: DirectionsCarOutlinedIcon,
  ShoppingCart: ShoppingCartOutlinedIcon,
};

const EXPENSE_ICONS: Record<ExpenseIcon, SvgIconComponent> = {
  Receipt: ReceiptLongOutlinedIcon,
  Restaurant: RestaurantOutlinedIcon,
  Coffee: LocalCafeOutlinedIcon,
  Drinks: LocalBarOutlinedIcon,
  Groceries: ShoppingCartOutlinedIcon,
  Lodging: BedOutlinedIcon,
  Travel: FlightOutlinedIcon,
  Transit: TrainOutlinedIcon,
  Taxi: LocalTaxiOutlinedIcon,
  Car: DirectionsCarOutlinedIcon,
  Gas: LocalGasStationOutlinedIcon,
  Parking: LocalParkingOutlinedIcon,
  Ticket: ConfirmationNumberOutlinedIcon,
  Movies: MovieOutlinedIcon,
  Music: MusicNoteOutlinedIcon,
  Party: CelebrationOutlinedIcon,
  Sports: SportsTennisOutlinedIcon,
};

export function GroupIconGlyph({ icon, fontSize = 28 }: { icon: GroupIcon; fontSize?: number }) {
  const Icon = GROUP_ICONS[icon] ?? LandscapeOutlinedIcon;
  return <Icon sx={{ fontSize }} />;
}

export function ExpenseIconGlyph({ icon, fontSize = 28 }: { icon: ExpenseIcon; fontSize?: number }) {
  const Icon = EXPENSE_ICONS[icon] ?? ReceiptLongOutlinedIcon;
  return <Icon sx={{ fontSize }} />;
}

export const GROUP_ICON_OPTIONS: { key: GroupIcon; labelKey: MessageKey }[] = [
  { key: 'Landscape', labelKey: 'group_icon_outdoors' },
  { key: 'Home', labelKey: 'group_icon_home' },
  { key: 'Flight', labelKey: 'group_icon_travel' },
  { key: 'Restaurant', labelKey: 'group_icon_food' },
  { key: 'SportsTennis', labelKey: 'group_icon_sports' },
  { key: 'Celebration', labelKey: 'group_icon_party' },
  { key: 'DirectionsCar', labelKey: 'group_icon_car' },
  { key: 'ShoppingCart', labelKey: 'group_icon_shopping' },
];

export const EXPENSE_ICON_OPTIONS: { key: ExpenseIcon; labelKey: MessageKey }[] = [
  { key: 'Receipt', labelKey: 'expense_icon_general' },
  { key: 'Restaurant', labelKey: 'expense_icon_food' },
  { key: 'Coffee', labelKey: 'expense_icon_coffee' },
  { key: 'Drinks', labelKey: 'expense_icon_drinks' },
  { key: 'Groceries', labelKey: 'expense_icon_groceries' },
  { key: 'Lodging', labelKey: 'expense_icon_lodging' },
  { key: 'Travel', labelKey: 'expense_icon_travel' },
  { key: 'Transit', labelKey: 'expense_icon_transit' },
  { key: 'Taxi', labelKey: 'expense_icon_taxi' },
  { key: 'Car', labelKey: 'expense_icon_car' },
  { key: 'Gas', labelKey: 'expense_icon_gas' },
  { key: 'Parking', labelKey: 'expense_icon_parking' },
  { key: 'Ticket', labelKey: 'expense_icon_tickets' },
  { key: 'Movies', labelKey: 'expense_icon_movies' },
  { key: 'Music', labelKey: 'expense_icon_music' },
  { key: 'Party', labelKey: 'expense_icon_party' },
  { key: 'Sports', labelKey: 'expense_icon_sports' },
];

export function IconTile({
  children,
  containerColor = C.primaryContainer,
  contentColor = C.onPrimaryContainer,
  size = 52,
  iconSize = 28,
  cornerRadius = 16,
}: {
  children: ReactNode;
  containerColor?: string;
  contentColor?: string;
  size?: number;
  iconSize?: number;
  cornerRadius?: number;
}) {
  return (
    <Box
      sx={{
        width: size,
        height: size,
        flexShrink: 0,
        borderRadius: `${cornerRadius}px`,
        backgroundColor: containerColor,
        color: contentColor,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        '& svg': { fontSize: iconSize },
      }}
    >
      {children}
    </Box>
  );
}

export function ParticipantAvatar({
  initials,
  color,
  size = 28,
  borderColor = C.surface,
  borderWidth = 2,
}: {
  initials: string;
  color: AvatarColorName;
  size?: number;
  borderColor?: string;
  borderWidth?: number;
}) {
  const palette = AVATAR_COLORS[color] ?? AVATAR_COLORS.Pink;
  return (
    <Box
      aria-hidden="true"
      sx={{
        width: size,
        height: size,
        flexShrink: 0,
        boxSizing: 'border-box',
        borderRadius: '50%',
        backgroundColor: borderWidth > 0 ? borderColor : palette.container,
        display: 'inline-flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <Box
        sx={{
          width: size - borderWidth * 2,
          height: size - borderWidth * 2,
          borderRadius: '50%',
          backgroundColor: palette.container,
          color: palette.content,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          fontSize: Math.round(size * 0.36),
          fontWeight: 600,
          lineHeight: 1,
          overflow: 'hidden',
        }}
      >
        {initials}
      </Box>
    </Box>
  );
}

export function AvatarStack({
  participants,
  max = 4,
  size = 28,
  borderColor = C.surface,
  borderWidth = 2,
}: {
  participants: Participant[];
  max?: number;
  size?: number;
  borderColor?: string;
  borderWidth?: number;
}) {
  const { tn } = useI18n();
  const overflow = participants.length - max;
  const overlap = Math.round((size * 2) / 7);
  return (
    <Box
      role="img"
      aria-label={tn('participants_count', participants.length, participants.length)}
      display="flex"
      alignItems="center"
    >
      {participants.slice(0, max).map((participant, index) => (
        <Box key={participant.id} sx={{ marginLeft: index === 0 ? 0 : `-${overlap}px`, display: 'flex' }}>
          <ParticipantAvatar
            initials={participant.initials}
            color={participant.color}
            size={size}
            borderColor={borderColor}
            borderWidth={borderWidth}
          />
        </Box>
      ))}
      {overflow > 0 && (
        <Box sx={{ marginLeft: `-${overlap}px`, display: 'flex' }}>
          <Box
            aria-hidden="true"
            sx={{
              width: size,
              height: size,
              boxSizing: 'border-box',
              borderRadius: '50%',
              backgroundColor: borderWidth > 0 ? borderColor : C.surfaceContainerHighest,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Box
              sx={{
                width: size - borderWidth * 2,
                height: size - borderWidth * 2,
                borderRadius: '50%',
                backgroundColor: C.surfaceContainerHighest,
                color: C.onSurfaceVariant,
                fontSize: Math.round(size * 0.36),
                fontWeight: 600,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              +{overflow}
            </Box>
          </Box>
        </Box>
      )}
    </Box>
  );
}

export function CurrencyBadge({ code }: { code: string }) {
  return (
    <Box
      component="span"
      sx={{
        height: 24,
        padding: '0 8px',
        borderRadius: '8px',
        border: `1px solid ${C.outlineVariant}`,
        display: 'inline-flex',
        alignItems: 'center',
        fontSize: 12,
        fontWeight: 500,
        letterSpacing: '0.5px',
        color: C.onSurfaceVariant,
      }}
    >
      {code}
    </Box>
  );
}

export function SyncPendingIcon() {
  const { t } = useI18n();
  return (
    <Tooltip title={t('sync_pending')}>
      <CloudUploadOutlinedIcon
        aria-label={t('sync_pending')}
        sx={{ fontSize: 16, color: C.onSurfaceVariant, flexShrink: 0 }}
      />
    </Tooltip>
  );
}

export function FormTopBar({
  title,
  actionLabel,
  actionEnabled,
  onClose,
  onAction,
  maxContentWidth = 664,
  actions,
}: {
  title: string;
  actionLabel: string;
  actionEnabled: boolean;
  onClose: () => void;
  onAction: () => void;
  maxContentWidth?: number;
  actions?: ReactNode;
}) {
  const { t } = useI18n();
  return (
    <Box sx={{ width: '100%', backgroundColor: C.surface, display: 'flex', justifyContent: 'center', flexShrink: 0 }}>
      <Box
        sx={{
          width: '100%',
          maxWidth: maxContentWidth,
          height: 64,
          display: 'flex',
          alignItems: 'center',
          gap: 0.5,
          paddingLeft: 0.5,
          paddingRight: 1.5,
        }}
      >
        <IconButton aria-label={t('form_close')} onClick={onClose}>
          <CloseIcon />
        </IconButton>
        <Typography component="h1" noWrap sx={{ flex: 1, fontSize: 22, fontWeight: 500, ml: 0.5 }}>
          {title}
        </Typography>
        {actions}
        <Button variant="contained" onClick={onAction} disabled={!actionEnabled}>
          {actionLabel}
        </Button>
      </Box>
    </Box>
  );
}

export function ConfirmDeleteDialog({
  open,
  title,
  body,
  confirmLabel,
  dismissLabel,
  onConfirm,
  onDismiss,
}: {
  open: boolean;
  title: string;
  body: string;
  confirmLabel: string;
  dismissLabel: string;
  onConfirm: () => void;
  onDismiss: () => void;
}) {
  return (
    <Dialog open={open} onClose={onDismiss} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 1.5, pt: 3 }}>
        <DeleteOutlineIcon sx={{ fontSize: 28, color: C.onSurfaceVariant }} />
        <Typography component="span" sx={{ fontSize: 24, lineHeight: '32px', textAlign: 'center', fontWeight: 400 }}>
          {title}
        </Typography>
      </DialogTitle>
      <DialogContent>
        <Typography variant="body2" color="text.secondary">
          {body}
        </Typography>
      </DialogContent>
      <DialogActions sx={{ justifyContent: 'flex-end', px: 3, pb: 2 }}>
        <Button onClick={onDismiss} color="primary">
          {dismissLabel}
        </Button>
        <Button onClick={onConfirm} color="error">
          {confirmLabel}
        </Button>
      </DialogActions>
    </Dialog>
  );
}

export function ConfirmDialog({
  open,
  icon,
  title,
  body,
  confirmLabel,
  dismissLabel,
  onConfirm,
  onDismiss,
}: {
  open: boolean;
  icon?: ReactNode;
  title: string;
  body: string;
  confirmLabel: string;
  dismissLabel: string;
  onConfirm: () => void;
  onDismiss: () => void;
}) {
  return (
    <Dialog open={open} onClose={onDismiss} maxWidth="xs" fullWidth>
      <DialogTitle sx={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 1.5, pt: 3 }}>
        {icon}
        <Typography component="span" sx={{ fontSize: 24, lineHeight: '32px', textAlign: 'center', fontWeight: 400 }}>
          {title}
        </Typography>
      </DialogTitle>
      <DialogContent>
        <Typography variant="body2" color="text.secondary">
          {body}
        </Typography>
      </DialogContent>
      <DialogActions sx={{ justifyContent: 'flex-end', px: 3, pb: 2 }}>
        <Button onClick={onDismiss}>{dismissLabel}</Button>
        <Button onClick={onConfirm}>{confirmLabel}</Button>
      </DialogActions>
    </Dialog>
  );
}

export function GlyphIcon({ icon: Icon, fontSize = 24 }: { icon: SvgIconComponent; fontSize?: number }) {
  return (
    <SvgIcon component={Icon} sx={{ fontSize }} />
  );
}

export function ErrorText({ children }: { children: ReactNode }) {
  return (
    <Typography variant="body2" color="error" sx={{ textAlign: 'center' }}>
      {children}
    </Typography>
  );
}

/** What a screen shows instead of its content: a spinner, or why it failed and a way to retry. */
export function LoadingState({ failed, onRetry }: { failed: boolean; onRetry: () => void }) {
  const { t } = useI18n();
  return (
    <Box
      sx={{
        height: '100%',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 2,
        p: 4,
      }}
    >
      {failed ? (
        <>
          <Typography role="alert" sx={{ fontSize: 16, lineHeight: '24px', textAlign: 'center' }}>
            {t('error_generic')}
          </Typography>
          <Button variant="contained" onClick={onRetry}>
            {t('sign_in_retry')}
          </Button>
        </>
      ) : (
        <CircularProgress />
      )}
    </Box>
  );
}

/** "Ana", "Ana and Luis", "Ana, Luis and Sofía". */
export function joinNames(names: string[], t: Translate): string {
  if (names.length === 0) return '';
  if (names.length === 1) return names[0];
  return t('list_last_two', names.slice(0, -1).join(t('list_separator')), names[names.length - 1]);
}
