import { Box, Button, Divider, Typography } from '@mui/material';
import LinkOutlinedIcon from '@mui/icons-material/LinkOutlined';
import AddIcon from '@mui/icons-material/Add';
import { IconTile, KokoLockup, GroupIconGlyph } from '../components';
import { C } from '../theme';
import { useWindowLayout } from '../hooks';
import type { GroupIcon } from '../types';

export type GroupTemplate = 'trip' | 'home' | 'night' | 'event';

const TEMPLATES: Record<
  GroupTemplate,
  { icon: GroupIcon; title: string; hint: string; bg: string; fg: string }
> = {
  trip: { icon: 'Flight', title: 'Trip', hint: 'Travel, road trips', bg: C.primaryContainer, fg: C.onPrimaryContainer },
  home: { icon: 'Home', title: 'Home', hint: 'Rent, bills', bg: C.tertiaryContainer, fg: C.onTertiaryContainer },
  night: {
    icon: 'Restaurant',
    title: 'Night out',
    hint: 'Dinners, drinks',
    bg: C.secondaryContainer,
    fg: C.onSecondaryContainer,
  },
  event: {
    icon: 'Celebration',
    title: 'Event',
    hint: 'Parties, gifts',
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
      <Box display="flex" flexDirection="column" alignItems={isCentered ? 'center' : 'flex-start'}>
        <Typography sx={{ fontSize: 16, lineHeight: '22px', fontWeight: 500, color: C.onSurface }}>
          {t.title}
        </Typography>
        <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>{t.hint}</Typography>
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
    <Box display="grid" gridTemplateColumns={`repeat(${columns}, minmax(0, 1fr))`} gap="12px">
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
  return (
    <Box textAlign={center ? 'center' : 'left'}>
      <Typography
        component="h1"
        sx={{ fontSize: headlineSize, lineHeight: `${headlineSize + 8}px`, fontWeight: 400, color: C.onSurface }}
      >
        Share expenses with anyone
      </Typography>
      <Typography sx={{ mt: 1.5, fontSize: bodySize, lineHeight: `${bodySize + 8}px`, color: C.onSurfaceVariant }}>
        Log who paid, split it fairly, and see who owes whom.
      </Typography>
    </Box>
  );
}

function JoinText({ titleSize = 14, bodySize = 12 }: { titleSize?: number; bodySize?: number }) {
  return (
    <Box flex={1}>
      <Typography sx={{ fontSize: titleSize, lineHeight: `${titleSize + 6}px`, fontWeight: 500, color: C.onSurface }}>
        Joining an existing group?
      </Typography>
      <Typography sx={{ fontSize: bodySize, lineHeight: `${bodySize + 4}px`, color: C.onSurfaceVariant }}>
        Use the link a member shared with you.
      </Typography>
    </Box>
  );
}

export function WelcomeContent({
  onTemplateClick,
  onBlankGroupClick,
  onJoinClick,
}: {
  onTemplateClick: (template: GroupTemplate) => void;
  onBlankGroupClick: () => void;
  onJoinClick: () => void;
}) {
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
        <Box display="flex" gap={5} alignItems="center" width="100%" maxWidth={1100}>
          <Box flex={1} display="flex" flexDirection="column" alignItems="center">
            <Box mb={2.5}>
              <KokoLockup size="landscape" />
            </Box>
            <Intro headlineSize={24} bodySize={14} />
          </Box>
          <Box flex={1} display="flex" flexDirection="column" gap={1.25}>
            <Box display="flex" alignItems="center">
              <Typography flex={1} sx={{ fontSize: 16, fontWeight: 500 }}>
                Pick a starting point
              </Typography>
              <Button onClick={onBlankGroupClick} size="small">
                Blank group
              </Button>
            </Box>
            <TemplateGrid shape="side" columns={2} onTemplateClick={onTemplateClick} />
            <Box>
              <Divider sx={{ borderColor: C.outlineVariant }} />
              <Box display="flex" alignItems="center" gap={1.5} mt={1}>
                <JoinText />
                <Button variant="outlined" size="small" startIcon={<LinkOutlinedIcon />} onClick={onJoinClick}>
                  Join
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
          <Box display="flex" justifyContent="center" mb={5}>
            <KokoLockup size="tablet" />
          </Box>
          <Intro headlineSize={36} bodySize={18} />
          <Box mt={6} display="flex" flexDirection="column" gap={2}>
            <Box display="flex" alignItems="center">
              <Typography flex={1} sx={{ fontSize: 18, fontWeight: 500 }}>
                Pick a starting point
              </Typography>
              <Button onClick={onBlankGroupClick} size="small">
                Blank group
              </Button>
            </Box>
            <TemplateGrid shape="centered" columns={4} onTemplateClick={onTemplateClick} />
          </Box>
          <Box
            mt={5}
            px={2.5}
            py={2}
            border={`1px solid ${C.outlineVariant}`}
            borderRadius="20px"
            display="flex"
            alignItems="center"
            gap={2}
          >
            <LinkOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
            <JoinText titleSize={16} bodySize={14} />
            <Button variant="outlined" onClick={onJoinClick} sx={{ px: 2.5 }}>
              Join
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
            <Box mb={5}>
              <KokoLockup size="wide" />
            </Box>
            <Intro headlineSize={40} bodySize={18} />
          </Box>
        </Box>
        <Box sx={{ flex: 1, height: '100%', display: 'flex', alignItems: 'center', justifyContent: 'center', overflowY: 'auto' }}>
          <Box sx={{ width: '100%', maxWidth: 584, px: 4, py: 6, display: 'flex', flexDirection: 'column', gap: 3 }}>
            <Box>
              <Typography component="h2" sx={{ fontSize: 28, lineHeight: '36px', fontWeight: 400, color: C.onSurface }}>
                Get started
              </Typography>
              <Typography sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurfaceVariant }}>
                Pick a starting point. You can rename it and add people next.
              </Typography>
            </Box>
            <TemplateGrid shape="side" columns={2} onTemplateClick={onTemplateClick} />
            <Button
              variant="outlined"
              startIcon={<AddIcon />}
              onClick={onBlankGroupClick}
              sx={{ alignSelf: 'flex-start', px: 2.5 }}
            >
              Blank group
            </Button>
            <Box>
              <Divider sx={{ borderColor: C.outlineVariant }} />
              <Box display="flex" alignItems="center" gap={2} mt={2.5}>
                <LinkOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
                <JoinText titleSize={16} bodySize={14} />
                <Button variant="outlined" onClick={onJoinClick} sx={{ px: 2.5 }}>
                  Join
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
        <Box display="flex" justifyContent="center" pt={2} pb={3}>
          <KokoLockup size="phone" />
        </Box>
        <Intro headlineSize={28} bodySize={16} />
        <Box mt={3.5} display="flex" flexDirection="column" gap={1.5}>
          <Box display="flex" alignItems="center">
            <Typography flex={1} sx={{ fontSize: 16, fontWeight: 500 }}>
              Pick a starting point
            </Typography>
            <Button onClick={onBlankGroupClick} size="small" sx={{ mr: -1.5 }}>
              Blank group
            </Button>
          </Box>
          <TemplateGrid shape="stacked" columns={2} onTemplateClick={onTemplateClick} />
        </Box>
        <Box flex={1} />
        <Box mt={3}>
          <Divider sx={{ borderColor: C.outlineVariant }} />
          <Box display="flex" alignItems="center" gap={1.5} mt={1.5}>
            <JoinText />
            <Button variant="outlined" size="small" startIcon={<LinkOutlinedIcon />} onClick={onJoinClick}>
              Join
            </Button>
          </Box>
        </Box>
      </Box>
    </Box>
  );
}
