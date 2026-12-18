import { useEffect, useState, type ReactNode } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import {
  Box,
  Button,
  Chip,
  CircularProgress,
  IconButton,
  InputAdornment,
  MenuItem,
  TextField,
  Typography,
} from '@mui/material';
import CloseIcon from '@mui/icons-material/Close';
import LockOutlinedIcon from '@mui/icons-material/LockOutlined';
import PersonAddOutlinedIcon from '@mui/icons-material/PersonAddOutlined';
import PersonPinOutlinedIcon from '@mui/icons-material/PersonPinOutlined';
import CheckIcon from '@mui/icons-material/Check';
import DeleteOutlinedIcon from '@mui/icons-material/DeleteOutlined';
import LinkOutlinedIcon from '@mui/icons-material/LinkOutlined';
import DoNotDisturbOnOutlinedIcon from '@mui/icons-material/DoNotDisturbOnOutlined';
import {
  ConfirmDeleteDialog,
  ConfirmDialog,
  FormTopBar,
  GroupIconGlyph,
  GROUP_ICON_OPTIONS,
  IconTile,
  ParticipantAvatar,
} from '../components';
import {
  AVATAR_COLOR_ORDER,
  CURRENCIES,
  DEFAULT_CURRENCY,
  firstNameOf,
  initialsOf,
} from '../currencies';
import {
  deleteGroup,
  errorMessage,
  getGroupForEdit,
  observeGroupMembers,
  removeMember,
  resetInviteLink,
  updateGroup,
} from '../kmp/bridge';
import { createGroup } from '../kmp/bridge';
import { C } from '../theme';
import type { AvatarColorName, GroupIcon, GroupMember } from '../types';
import type { GroupTemplate } from './WelcomeContent';

interface FormMember {
  key: number;
  id: string | null;
  name: string;
  color: AvatarColorName;
  locked: boolean;
}

interface GroupFormValues {
  icon: GroupIcon;
  name: string;
  description: string;
  currency: string;
  members: FormMember[];
  draftName: string;
  meKey: number | null;
}

function nextColor(index: number): AvatarColorName {
  return AVATAR_COLOR_ORDER[index % AVATAR_COLOR_ORDER.length];
}

function cycleColor(color: AvatarColorName): AvatarColorName {
  const index = AVATAR_COLOR_ORDER.indexOf(color);
  return nextColor(index + 1);
}

const TEMPLATES: Record<GroupTemplate, { icon: GroupIcon; name: string }> = {
  trip: { icon: 'Flight', name: 'Trip' },
  home: { icon: 'Home', name: 'Home' },
  night: { icon: 'Restaurant', name: 'Night out' },
  event: { icon: 'Celebration', name: 'Event' },
};

function GroupFormContent({
  values,
  onChange,
  participantsFootnote,
  meTitle,
  meBody,
  footer,
}: {
  values: GroupFormValues;
  onChange: (next: GroupFormValues) => void;
  participantsFootnote: string;
  meTitle: string;
  meBody: string;
  footer?: ReactNode;
}) {
  const [nameFocused, setNameFocused] = useState(false);
  const [nameVisited, setNameVisited] = useState(false);
  const showNameError = nameVisited && !nameFocused && values.name.trim() === '';

  const update = (patch: Partial<GroupFormValues>) => onChange({ ...values, ...patch });

  const addDraft = () => {
    const name = values.draftName.trim();
    if (!name) return;
    const next: FormMember = {
      key: Math.max(0, ...values.members.map((m) => m.key)) + 1,
      id: null,
      name,
      color: nextColor(values.members.length),
      locked: false,
    };
    update({ members: [...values.members, next], draftName: '' });
  };

  const removeMember = (key: number) => {
    const member = values.members.find((m) => m.key === key);
    if (!member || member.locked) return;
    update({
      members: values.members.filter((m) => m.key !== key),
      meKey: values.meKey === key ? null : values.meKey,
    });
  };

  const cycleMemberColor = (key: number) => {
    update({
      members: values.members.map((m) => (m.key === key ? { ...m, color: cycleColor(m.color) } : m)),
    });
  };

  const selectedCurrency = CURRENCIES.find((c) => c.code === values.currency) ?? DEFAULT_CURRENCY;
  const draftColor = nextColor(values.members.length);

  return (
    <Box className="scroll" sx={{ flex: 1, overflowY: 'auto', display: 'flex', justifyContent: 'center' }}>
      <Box
        sx={{
          width: '100%',
          maxWidth: 632,
          px: 2,
          pt: 1,
          pb: 4,
          display: 'flex',
          flexDirection: 'column',
          gap: 3,
        }}
      >
        <Box display="flex" flexDirection="column" alignItems="center" gap={2}>
          <IconTile size={96} iconSize={48} cornerRadius={28}>
            <GroupIconGlyph icon={values.icon} />
          </IconTile>
          <Box display="flex" width="100%" gap="6px">
            {GROUP_ICON_OPTIONS.map((option) => {
              const selected = option.key === values.icon;
              return (
                <Box
                  key={option.key}
                  role="radio"
                  aria-checked={selected}
                  aria-label={option.label}
                  tabIndex={0}
                  onClick={() => update({ icon: option.key })}
                  onKeyDown={(event) => {
                    if (event.key === 'Enter' || event.key === ' ') update({ icon: option.key });
                  }}
                  sx={{
                    flex: 1,
                    height: 40,
                    borderRadius: '12px',
                    backgroundColor: selected ? C.primary : C.surfaceContainerHigh,
                    color: selected ? C.onPrimary : C.onSurfaceVariant,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    cursor: 'pointer',
                    '& svg': { fontSize: 22 },
                  }}
                >
                  <GroupIconGlyph icon={option.key} fontSize={22} />
                </Box>
              );
            })}
          </Box>
        </Box>

        <Box display="flex" flexDirection="column" gap={2}>
          <TextField
            fullWidth
            label="Name"
            value={values.name}
            onChange={(event) => update({ name: event.target.value })}
            onFocus={() => setNameFocused(true)}
            onBlur={() => {
              setNameFocused(false);
              setNameVisited(true);
            }}
            error={showNameError}
            helperText={showNameError ? 'Name is required' : undefined}
          />
          <TextField
            fullWidth
            label="Description"
            placeholder="What is this group for?"
            helperText="Optional"
            value={values.description}
            onChange={(event) => update({ description: event.target.value })}
          />
          <TextField
            select
            fullWidth
            label="Currency"
            value={selectedCurrency.code}
            onChange={(event) => update({ currency: event.target.value })}
          >
            {CURRENCIES.map((currency) => (
              <MenuItem key={currency.code} value={currency.code}>
                {`${currency.symbol} ${currency.code} · ${currency.name}`}
              </MenuItem>
            ))}
          </TextField>
        </Box>

        <Box display="flex" flexDirection="column" gap={0.5}>
          <Box display="flex" alignItems="center" justifyContent="space-between" pb={0.5}>
            <Typography sx={{ fontSize: 14, fontWeight: 500, color: C.primary }}>Participants</Typography>
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              Tap an icon to change its color
            </Typography>
          </Box>
          {values.members.map((member) => (
            <Box key={member.key} minHeight={56} display="flex" alignItems="center" gap={2}>
              <Box
                role="button"
                tabIndex={0}
                aria-label={`Change color for ${member.name}`}
                onClick={() => cycleMemberColor(member.key)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter' || event.key === ' ') cycleMemberColor(member.key);
                }}
                sx={{ cursor: 'pointer', display: 'flex', borderRadius: '50%' }}
              >
                <ParticipantAvatar
                  initials={initialsOf(member.name)}
                  color={member.color}
                  size={40}
                  borderWidth={0}
                />
              </Box>
              <Box flex={1} minWidth={0} display="flex" alignItems="center" gap={1}>
                <Typography noWrap sx={{ fontSize: 16, lineHeight: '24px', color: C.onSurface }}>
                  {member.name}
                </Typography>
                {member.key === values.meKey && (
                  <Box
                    component="span"
                    sx={{
                      height: 20,
                      px: 1,
                      borderRadius: '10px',
                      backgroundColor: C.primaryContainer,
                      color: C.onPrimaryContainer,
                      display: 'inline-flex',
                      alignItems: 'center',
                      fontSize: 11,
                      fontWeight: 500,
                    }}
                  >
                    You
                  </Box>
                )}
              </Box>
              {member.locked ? (
                <Box sx={{ width: 48, height: 48, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  <LockOutlinedIcon
                    aria-label="Has expenses, can’t be removed"
                    sx={{ fontSize: 18, color: C.onSurfaceVariant }}
                  />
                </Box>
              ) : (
                <IconButton aria-label={`Remove ${member.name}`} onClick={() => removeMember(member.key)}>
                  <CloseIcon sx={{ fontSize: 20, color: C.onSurfaceVariant }} />
                </IconButton>
              )}
            </Box>
          ))}
          <Box display="flex" gap={1.5} alignItems="flex-end">
            <TextField
              fullWidth
              label="Add participant"
              placeholder="Name"
              value={values.draftName}
              onChange={(event) => update({ draftName: event.target.value })}
              onKeyDown={(event) => {
                if (event.key === 'Enter') addDraft();
              }}
              InputProps={{
                startAdornment: (
                  <InputAdornment position="start">
                    <ParticipantAvatar
                      initials={initialsOf(values.draftName)}
                      color={draftColor}
                      size={32}
                      borderWidth={0}
                    />
                  </InputAdornment>
                ),
              }}
            />
            <Button
              variant="contained"
              aria-label="Add participant"
              onClick={addDraft}
              sx={{
                minWidth: 56,
                width: 56,
                height: 56,
                p: 0,
                borderRadius: '16px',
                backgroundColor: C.secondaryContainer,
                color: C.onSecondaryContainer,
                '&:hover': { backgroundColor: C.secondaryContainer },
              }}
            >
              <PersonAddOutlinedIcon />
            </Button>
          </Box>
          <Typography sx={{ px: 2, pt: 0.5, fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
            {participantsFootnote}
          </Typography>
        </Box>

        <Box sx={{ backgroundColor: C.surfaceContainerLow, borderRadius: '16px', p: 2, display: 'flex', flexDirection: 'column', gap: 1.5 }}>
          <Box display="flex" gap={1.5}>
            <PersonPinOutlinedIcon sx={{ color: C.primary }} />
            <Box display="flex" flexDirection="column" gap="2px">
              <Typography component="h2" sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 500 }}>
                {meTitle}
              </Typography>
              <Typography sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>{meBody}</Typography>
            </Box>
          </Box>
          {values.members.length > 0 && (
            <Box display="flex" flexWrap="wrap" gap={1} pl="36px">
              {values.members.map((member) => {
                const selected = member.key === values.meKey;
                return (
                  <Chip
                    key={member.key}
                    label={firstNameOf(member.name)}
                    onClick={() => update({ meKey: member.key })}
                    variant="outlined"
                    icon={
                      selected ? (
                        <CheckIcon sx={{ fontSize: 18 }} />
                      ) : (
                        <Box sx={{ ml: 0.5, display: 'flex' }}>
                          <ParticipantAvatar
                            initials={initialsOf(member.name)}
                            color={member.color}
                            size={24}
                            borderWidth={0}
                          />
                        </Box>
                      )
                    }
                    sx={{
                      pl: 0.5,
                      backgroundColor: selected ? C.secondaryContainer : 'transparent',
                      borderColor: selected ? 'transparent' : C.outline,
                      color: selected ? C.onSecondaryContainer : C.onSurface,
                    }}
                  />
                );
              })}
            </Box>
          )}
          {!values.members.some((m) => m.key === values.meKey) && (
            <Typography sx={{ pl: '36px', fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              Not on the list? Add yourself above first.
            </Typography>
          )}
        </Box>
        {footer}
      </Box>
    </Box>
  );
}

export function NewGroupScreen() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const templateParam = searchParams.get('template') as GroupTemplate | null;
  const template = templateParam && templateParam in TEMPLATES ? TEMPLATES[templateParam] : null;
  const [values, setValues] = useState<GroupFormValues>({
    icon: template?.icon ?? 'Landscape',
    name: template?.name ?? '',
    description: '',
    currency: DEFAULT_CURRENCY.code,
    members: [],
    draftName: '',
    meKey: null,
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const meIndex = values.members.findIndex((m) => m.key === values.meKey);
  const canCreate = values.name.trim().length > 0 && meIndex >= 0 && !saving;

  const create = async () => {
    if (!canCreate) return;
    setSaving(true);
    setError(null);
    try {
      await createGroup({
        name: values.name,
        description: values.description,
        icon: values.icon,
        currency: values.currency,
        participants: values.members.map((m) => ({ name: m.name, color: m.color })),
        meIndex,
      });
      navigate('/', { replace: true });
    } catch (e) {
      setSaving(false);
      setError(errorMessage(e));
    }
  };

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title="New group"
        actionLabel="Create"
        actionEnabled={canCreate}
        onClose={() => navigate(-1)}
        onAction={create}
      />
      {error && (
        <Typography color="error" variant="body2" sx={{ textAlign: 'center', px: 2 }}>
          {error}
        </Typography>
      )}
      <GroupFormContent
        values={values}
        onChange={setValues}
        participantsFootnote="You can add more people later from the group."
        meTitle="Who are you?"
        meBody="Balances will show what you owe and what you’re owed."
      />
    </Box>
  );
}

export function EditGroupScreen({ groupId }: { groupId: string }) {
  const navigate = useNavigate();
  const [values, setValues] = useState<GroupFormValues | null>(null);
  const [groupName, setGroupName] = useState('');
  const [isOwner, setIsOwner] = useState(false);
  const [members, setMembers] = useState<GroupMember[]>([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [memberToRemove, setMemberToRemove] = useState<GroupMember | null>(null);
  const [resetVisible, setResetVisible] = useState(false);
  const [wasReset, setWasReset] = useState(false);
  const [deleteVisible, setDeleteVisible] = useState(false);

  useEffect(() => {
    let alive = true;
    setValues(null);
    (async () => {
      try {
        const editable = await getGroupForEdit(groupId);
        if (!alive) return;
        if (!editable) {
          navigate('/', { replace: true });
          return;
        }
        const group = editable.group;
        const formMembers: FormMember[] = group.participants.map((participant, index) => ({
          key: index + 1,
          id: participant.id,
          name: participant.name,
          color: participant.color,
          locked: editable.lockedParticipantIds.includes(participant.id),
        }));
        const meKey = formMembers.find((m) => m.id === group.meParticipantId)?.key ?? null;
        setGroupName(group.name);
        setIsOwner(group.isOwner);
        setValues({
          icon: group.icon,
          name: group.name,
          description: group.description,
          currency: CURRENCIES.some((c) => c.code === group.currency) ? group.currency : DEFAULT_CURRENCY.code,
          members: formMembers,
          draftName: '',
          meKey,
        });
      } catch (e) {
        if (alive) {
          setError(errorMessage(e));
          navigate(`/groups/${groupId}`, { replace: true });
        }
      }
    })();
    return () => {
      alive = false;
    };
  }, [groupId, navigate]);

  useEffect(() => {
    if (!isOwner) return;
    let alive = true;
    const sub = observeGroupMembers(groupId, (next) => {
      if (alive) setMembers(next);
    });
    return () => {
      alive = false;
      sub.cancel();
    };
  }, [groupId, isOwner]);

  const meIndex = values ? values.members.findIndex((m) => m.key === values.meKey) : -1;
  const canSave = values != null && values.name.trim().length > 0 && meIndex >= 0 && !busy;

  const save = async () => {
    if (!values || !canSave) return;
    setBusy(true);
    setError(null);
    try {
      await updateGroup({
        id: groupId,
        name: values.name,
        description: values.description,
        icon: values.icon,
        currency: values.currency,
        participants: values.members.map((m) => ({ id: m.id, name: m.name, color: m.color })),
        meIndex,
      });
      navigate(`/groups/${groupId}`, { replace: true });
    } catch (e) {
      setBusy(false);
      setError(errorMessage(e));
    }
  };

  const confirmDelete = async () => {
    setDeleteVisible(false);
    setBusy(true);
    try {
      await deleteGroup(groupId);
      navigate('/', { replace: true });
    } catch (e) {
      setBusy(false);
      setError(errorMessage(e));
    }
  };

  const confirmReset = async () => {
    setResetVisible(false);
    try {
      await resetInviteLink(groupId);
      setWasReset(true);
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  const confirmRemove = async () => {
    const target = memberToRemove;
    setMemberToRemove(null);
    if (!target) return;
    try {
      await removeMember(groupId, target.member.uid);
    } catch (e) {
      setError(errorMessage(e));
    }
  };

  if (!values) {
    return (
      <Box display="flex" alignItems="center" justifyContent="center" height="100%">
        <CircularProgress />
      </Box>
    );
  }

  const footer = (
    <Box display="flex" flexDirection="column" gap={3}>
      {isOwner && (
        <Box display="flex" flexDirection="column" gap={1}>
          <Typography sx={{ fontSize: 14, fontWeight: 500, color: C.onSurfaceVariant }}>People with access</Typography>
          <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
            Anyone with the group’s link can join. Reset it to stop links you’ve already shared from letting anyone else in.
          </Typography>
          {members.map((entry) => {
            const participant = entry.participant;
            const name = participant?.name ?? 'Hasn’t said who they are yet';
            return (
              <Box key={entry.member.uid} minHeight={48} display="flex" alignItems="center" gap={1.5}>
                {participant ? (
                  <ParticipantAvatar
                    initials={participant.initials}
                    color={participant.color}
                    size={32}
                    borderWidth={0}
                  />
                ) : (
                  <ParticipantAvatar initials="?" color="Gray" size={32} borderWidth={0} />
                )}
                <Typography
                  flex={1}
                  sx={{ fontSize: 16, lineHeight: '24px', color: participant ? C.onSurface : C.onSurfaceVariant }}
                >
                  {entry.member.isMe ? `${participant?.name ?? 'Hasn’t said who they are yet'} (you)` : name}
                </Typography>
                {!entry.member.isMe && (
                  <IconButton aria-label="Remove access" onClick={() => setMemberToRemove(entry)}>
                    <DoNotDisturbOnOutlinedIcon sx={{ color: C.error }} />
                  </IconButton>
                )}
              </Box>
            );
          })}
          <Button
            variant="outlined"
            startIcon={<LinkOutlinedIcon />}
            onClick={() => {
              setResetVisible(true);
              setWasReset(false);
            }}
            sx={{ alignSelf: 'flex-start', borderColor: C.outline }}
          >
            Reset invite link
          </Button>
          {wasReset && (
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.primary }}>
              Link reset. Share the group again to send the new one.
            </Typography>
          )}
        </Box>
      )}
      <Box>
        <Button
          variant="outlined"
          color="error"
          startIcon={<DeleteOutlinedIcon />}
          onClick={() => setDeleteVisible(true)}
          disabled={busy}
          sx={{ borderColor: C.outline }}
        >
          Delete group
        </Button>
      </Box>
    </Box>
  );

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title="Edit group"
        actionLabel="Save"
        actionEnabled={canSave}
        onClose={() => navigate(-1)}
        onAction={save}
      />
      {error && (
        <Typography color="error" variant="body2" sx={{ textAlign: 'center', px: 2 }}>
          {error}
        </Typography>
      )}
      <GroupFormContent
        values={values}
        onChange={setValues}
        participantsFootnote="Participants who already have expenses can’t be removed."
        meTitle="You are"
        meBody="Change this if the group was set up on someone else’s phone. It only affects your view."
        footer={footer}
      />

      <ConfirmDeleteDialog
        open={deleteVisible}
        title={`Delete ${groupName}?`}
        body="It will be removed from this device, and you’ll need a new link to come back. Everyone else in the group keeps it."
        confirmLabel="Delete"
        dismissLabel="Cancel"
        onConfirm={confirmDelete}
        onDismiss={() => setDeleteVisible(false)}
      />
      <ConfirmDeleteDialog
        open={memberToRemove != null}
        title={`Remove ${memberToRemove?.participant?.name ?? 'this person'}?`}
        body="They won’t see the group any more, and need a new link to come back. What they paid or owe stays."
        confirmLabel="Remove"
        dismissLabel="Cancel"
        onConfirm={confirmRemove}
        onDismiss={() => setMemberToRemove(null)}
      />
      <ConfirmDialog
        open={resetVisible}
        icon={<LinkOutlinedIcon sx={{ fontSize: 28, color: C.onSurfaceVariant }} />}
        title="Reset the invite link?"
        body="Links you’ve already shared will stop letting people join. Everyone already in the group keeps access."
        confirmLabel="Reset"
        dismissLabel="Cancel"
        onConfirm={confirmReset}
        onDismiss={() => setResetVisible(false)}
      />
    </Box>
  );
}
