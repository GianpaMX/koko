import { Box, Button, Divider, Typography } from '@mui/material';
import LinkOutlinedIcon from '@mui/icons-material/LinkOutlined';
import AddIcon from '@mui/icons-material/Add';
import { IconButton } from '@mui/material';
import SettingsOutlinedIcon from '@mui/icons-material/SettingsOutlined';
import { IconTile, KokoLockup, GroupIconGlyph } from '../components';
import { C } from '../theme';
import { useWindowLayout } from '../hooks';
import type { GroupIcon } from '../types';
import { useI18n, type MessageKey } from '../i18n';

export type GroupTemplate = 'trip' | 'home' | 'night' | 'event';

const TEMPLATES: Record<
  GroupTemplate,
  { icon: GroupIcon; titleKey: MessageKey; hintKey: MessageKey; bg: string; fg: string }
> = {
  trip: {
    icon: 'Flight',
    titleKey: 'template_trip',
    hintKey: 'template_trip_hint',
    bg: C.primaryContainer,
    fg: C.onPrimaryContainer,
  },
  home: {
    icon: 'Home',
    titleKey: 'template_home',
    hintKey: 'template_home_hint',
    bg: C.tertiaryContainer,
    fg: C.onTertiaryContainer,
  },
  night: {
    icon: 'Restaurant',
    titleKey: 'template_night_out',
    hintKey: 'template_night_out_hint',
    bg: C.secondaryContainer,
    fg: C.onSecondaryContainer,
  },
  event: {
    icon: 'Celebration',
    titleKey: 'template_event',
    hintKey: 'template_event_hint',
    bg: C.tertiaryContainer,
    fg: C.onTertiaryContainer,
  },
};

const TEMPLATE_ORDER: GroupTemplate[] = ['trip', 'home', 'night', 'event'];

function TemplateCard({
  template,
  shape,
  minHeight,
  onClick,
}: {
  template: GroupTemplate;
  shape: 'stacked' | 'side' | 'centered';
  minHeight?: number;
  onClick: () => void;
}) {
  const { t: translate } = useI18n();
  const t = TEMPLATES[template];
  const isSide = shape === 'side';
  const isCentered = shape === 'centered';
  return (
    <Button
      variant="outlined"
      onClick={onClick}
      sx={{
        display: 'flex',
        flexDirection: isSide ? 'row' : 'column',
        alignItems: isCentered ? 'center' : 'flex-start',
        justifyContent: 'flex-start',
        gap: isSide ? '10px' : '10px',
        padding: isSide ? '12px 14px' : isCentered ? '16px 12px' : '14px',
        minHeight: minHeight ?? 0,
        height: '100%',
        borderRadius: shape === 'centered' ? '20px' : '16px',
        borderColor: C.outlineVariant,
        backgroundColor: C.surfaceContainerLow,
        color: C.onSurface,
        textAlign: 'left',
        lineHeight: 1.2,
        '&:hover': { borderColor: C.outline, backgroundColor: C.surfaceContainerLow },
      }}
    >
      <IconTile
        containerColor={t.bg}
        contentColor={t.fg}
        size={isSide ? 48 : shape === 'centered' ? 48 : 40}
        iconSize={isSide || shape === 'centered' ? 26 : 22}
        cornerRadius={shape === 'centered' ? 14 : 12}
      >
        <GroupIconGlyph icon={t.icon} />
      </IconTile>
      <Box
        sx={{
          display: "flex",
          flexDirection: "column",
          alignItems: isCentered ? 'center' : 'flex-start'
        }}>
        <Typography sx={{ fontSize: 16, lineHeight: '22px', fontWeight: 500, color: C.onSurface }}>
          {translate(t.titleKey)}
        </Typography>
        <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
          {translate(t.hintKey)}
        </Typography>
      </Box>
    </Button>
  );
}

function TemplateGrid({
  shape,
  columns,
  onTemplateClick,
}: {
  shape: 'stacked' | 'side' | 'centered';
  columns: number;
  onTemplateClick: (template: GroupTemplate) => void;
}) {
  return (
    <Box
      sx={{
        display: "grid",
        gridTemplateColumns: `repeat(${columns}, minmax(0, 1fr))`,
        gap: "12px"
      }}>
      {TEMPLATE_ORDER.map((template) => (
        <Box key={template} sx={{ display: 'flex', '& > button': { width: '100%' } }}>
          <TemplateCard
            template={template}
            shape={shape}
            minHeight={shape === 'side' ? 60 : undefined}
            onClick={() => onTemplateClick(template)}
          />
        </Box>
      ))}
    </Box>
  );
}

function Intro({
  headlineSize,
  bodySize,
  center = true,
}: {
  headlineSize: number;
  bodySize: number;
  center?: boolean;
}) {
  const { t } = useI18n();
  return (
    <Box sx={{
      textAlign: center ? 'center' : 'left'
    }}>
      <Typography
        component="h1"
        sx={{ fontSize: headlineSize, lineHeight: `${headlineSize + 8}px`, fontWeight: 400, color: C.onSurface }}
      >
        {t('welcome_title')}
      </Typography>
      <Typography sx={{ mt: 1.5, fontSize: bodySize, lineHeight: `${bodySize + 8}px`, color: C.onSurfaceVariant }}>
        {t('welcome_body')}
      </Typography>
    </Box>
  );
}

function JoinText({ titleSize = 14, bodySize = 12 }: { titleSize?: number; bodySize?: number }) {
  const { t } = useI18n();
  return (
    <Box sx={{
      flex: 1
    }}>
      <Typography sx={{ fontSize: titleSize, lineHeight: `${titleSize + 6}px`, fontWeight: 500, color: C.onSurface }}>
        {t('welcome_join_title')}
      </Typography>
      <Typography sx={{ fontSize: bodySize, lineHeight: `${bodySize + 4}px`, color: C.onSurfaceVariant }}>
        {t('welcome_join_body')}
      </Typography>
    </Box>
  );
}

export function WelcomeContent({
  onTemplateClick,
  onBlankGroupClick,
  onJoinClick,
  onSettingsClick,
}: {
  onTemplateClick: (template: GroupTemplate) => void;
  onBlankGroupClick: () => void;
  onJoinClick: () => void;
  onSettingsClick: () => void;
}) {
  const { t } = useI18n();
  return (
    <Box sx={{ height: '100%', position: 'relative' }}>
      <WelcomeLayout onTemplateClick={onTemplateClick} onBlankGroupClick={onBlankGroupClick} onJoinClick={onJoinClick} />
      <IconButton
        aria-label={t('settings_title')}
        onClick={onSettingsClick}
        sx={{ position: 'absolute', top: 8, right: 8 }}
      >
        <SettingsOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
      </IconButton>
    </Box>
  );
}

function WelcomeLayout({
  onTemplateClick,
  onBlankGroupClick,
  onJoinClick,
}: {
  onTemplateClick: (template: GroupTemplate) => void;
  onBlankGroupClick: () => void;
  onJoinClick: () => void;
}) {
  const { t } = useI18n();
  const layout = useWindowLayout();

  if (layout === 'landscape') {
    return (
      <Box
        sx={{
          height: '100%',
          overflowY: 'auto',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          px: 5,
          py: 3,
          backgroundColor: C.surface,
        }}
      >
        <Box
          sx={{
            display: "flex",
            gap: 5,
            alignItems: "center",
            width: "100%",
            maxWidth: 1100
          }}>
          <Box
            sx={{
              flex: 1,
              display: "flex",
              flexDirection: "column",
              alignItems: "center"
            }}>
            <Box sx={{
              mb: 2.5
            }}>
              <KokoLockup size="landscape" />
            </Box>
            <Intro headlineSize={24} bodySize={14} />
          </Box>
          <Box
            sx={{
              flex: 1,
              display: "flex",
              flexDirection: "column",
              gap: 1.25
            }}>
            <Box
              sx={{
                display: "flex",
                alignItems: "center"
              }}>
              <Typography
                sx={{
                  flex: 1,
                  fontSize: 16,
                  fontWeight: 500
                }}>
                {t('welcome_starting_point')}
              </Typography>
              <Button onClick={onBlankGroupClick} size="small">
                {t('welcome_blank_group')}
              </Button>
            </Box>
            <TemplateGrid shape="side" columns={2} onTemplateClick={onTemplateClick} />
            <Box>
              <Divider sx={{ borderColor: C.outlineVariant }} />
              <Box
                sx={{
                  display: "flex",
                  alignItems: "center",
                  gap: 1.5,
                  mt: 1
                }}>
                <JoinText />
                <Button variant="outlined" size="small" startIcon={<LinkOutlinedIcon />} onClick={onJoinClick}>
                  {t('groups_join_confirm')}
                </Button>
              </Box>
            </Box>
          </Box>
        </Box>
      </Box>
    );
  }

  if (layout === 'tablet') {
    return (
      <Box sx={{ height: '100%', overflowY: 'auto', backgroundColor: C.surface, display: 'flex', justifyContent: 'center' }}>
        <Box sx={{ width: '100%', maxWidth: 560, px: 5, py: 6 }}>
          <Box
            sx={{
              display: "flex",
              justifyContent: "center",
              mb: 5
            }}>
            <KokoLockup size="tablet" />
          </Box>
          <Intro headlineSize={36} bodySize={18} />
          <Box
            sx={{
              mt: 6,
              display: "flex",
              flexDirection: "column",
              gap: 2
            }}>
            <Box
              sx={{
                display: "flex",
                alignItems: "center"
              }}>
              <Typography
                sx={{
                  flex: 1,
                  fontSize: 18,
                  fontWeight: 500
                }}>
                {t('welcome_starting_point')}
              </Typography>
              <Button onClick={onBlankGroupClick} size="small">
                {t('welcome_blank_group')}
              </Button>
            </Box>
            <TemplateGrid shape="centered" columns={4} onTemplateClick={onTemplateClick} />
          </Box>
          <Box
            sx={{
              mt: 5,
              px: 2.5,
              py: 2,
              border: `1px solid ${C.outlineVariant}`,
              borderRadius: "20px",
              display: "flex",
              alignItems: "center",
              gap: 2
            }}>
            <LinkOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
            <JoinText titleSize={16} bodySize={14} />
            <Button variant="outlined" onClick={onJoinClick} sx={{ px: 2.5 }}>
              {t('groups_join_confirm')}
            </Button>
          </Box>
        </Box>
      </Box>
    );
  }

  if (layout === 'wide') {
    return (
      <Box sx={{ height: '100%', display: 'flex', backgroundColor: C.surface }}>
        <Box
          sx={{
            flex: 1,
            height: '100%',
            backgroundColor: C.surfaceContainer,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            overflowY: 'auto',
          }}
        >
          <Box sx={{ px: 4, py: 6, display: 'flex', flexDirection: 'column', alignItems: 'center' }}>
            <Box sx={{
              mb: 5
            }}>
              <KokoLockup size="wide" />
            </Box>
            <Intro headlineSize={40} bodySize={18} />
          </Box>
        </Box>
        <Box sx={{ flex: 1, height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', overflowY: 'auto' }}>
          <Box sx={{ width: '100%', maxWidth: 584, px: 4, py: 6, display: 'flex', flexDirection: 'column', gap: 3 }}>
            <Box>
              <Typography component="h2" sx={{ fontSize: 28, lineHeight: '36px', fontWeight: 400, color: C.onSurface }}>
                {t('welcome_get_started')}
              </Typography>
              <Typography sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurfaceVariant }}>
                {t('welcome_get_started_body')}
              </Typography>
            </Box>
            <TemplateGrid shape="side" columns={2} onTemplateClick={onTemplateClick} />
            <Button
              variant="outlined"
              startIcon={<AddIcon />}
              onClick={onBlankGroupClick}
              sx={{ alignSelf: 'flex-start', px: 2.5 }}
            >
              {t('welcome_blank_group')}
            </Button>
            <Box>
              <Divider sx={{ borderColor: C.outlineVariant }} />
              <Box
                sx={{
                  display: "flex",
                  alignItems: "center",
                  gap: 2,
                  mt: 2.5
                }}>
                <LinkOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
                <JoinText titleSize={16} bodySize={14} />
                <Button variant="outlined" onClick={onJoinClick} sx={{ px: 2.5 }}>
                  {t('groups_join_confirm')}
                </Button>
              </Box>
            </Box>
          </Box>
        </Box>
      </Box>
    );
  }

  return (
    <Box sx={{ height: '100%', overflowY: 'auto', backgroundColor: C.surface, display: 'flex', justifyContent: 'center' }}>
      <Box
        sx={{
          width: '100%',
          maxWidth: 480,
          minHeight: '100%',
          px: 3,
          pt: 4,
          pb: 3,
          display: 'flex',
          flexDirection: 'column',
        }}
      >
        <Box
          sx={{
            display: "flex",
            justifyContent: "center",
            pt: 2,
            pb: 3
          }}>
          <KokoLockup size="phone" />
        </Box>
        <Intro headlineSize={28} bodySize={16} />
        <Box
          sx={{
            mt: 3.5,
            display: "flex",
            flexDirection: "column",
            gap: 1.5
          }}>
          <Box
            sx={{
              display: "flex",
              alignItems: "center"
            }}>
            <Typography
              sx={{
                flex: 1,
                fontSize: 16,
                fontWeight: 500
              }}>
              {t('welcome_starting_point')}
            </Typography>
            <Button onClick={onBlankGroupClick} size="small" sx={{ mr: -1.5 }}>
              {t('welcome_blank_group')}
            </Button>
          </Box>
          <TemplateGrid shape="stacked" columns={2} onTemplateClick={onTemplateClick} />
        </Box>
        <Box sx={{
          flex: 1
        }} />
        <Box sx={{
          mt: 3
        }}>
          <Divider sx={{ borderColor: C.outlineVariant }} />
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              gap: 1.5,
              mt: 1.5
            }}>
            <JoinText />
            <Button variant="outlined" size="small" startIcon={<LinkOutlinedIcon />} onClick={onJoinClick}>
              {t('groups_join_confirm')}
            </Button>
          </Box>
        </Box>
      </Box>
    </Box>
  );
}
