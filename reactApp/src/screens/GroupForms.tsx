import { useEffect, useRef, useState, type ReactNode } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Box,
  Button,
  ButtonBase,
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
  currencyNameKey,
  firstNameOf,
} from '../currencies';
import {
  createGroup,
  deleteGroup,
  errorMessage,
  getGroupForEdit,
  initialsOf,
  observeGroupMembers,
  removeMember,
  resetInviteLink,
  updateGroup,
} from '../kmp/bridge';
import { C } from '../theme';
import type { AvatarColorName, GroupIcon, GroupMember } from '../types';
import { useI18n, type MessageKey } from '../i18n';
import { useAppSettings } from '../settings';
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

const TEMPLATES: Record<GroupTemplate, { icon: GroupIcon; nameKey: MessageKey }> = {
  trip: { icon: 'Flight', nameKey: 'template_trip' },
  home: { icon: 'Home', nameKey: 'template_home' },
  night: { icon: 'Restaurant', nameKey: 'template_night_out' },
  event: { icon: 'Celebration', nameKey: 'template_event' },
};

function GroupFormContent({
  values,
  onChange,
  participantsFootnote,
  meTitle,
  meBody,
  failedSubmits,
  footer,
}: {
  values: GroupFormValues;
  onChange: (next: GroupFormValues) => void;
  participantsFootnote: string;
  meTitle: string;
  meBody: string;
  /** How many times Create/Save was tapped with something missing; from the first, it's marked. */
  failedSubmits: number;
  footer?: ReactNode;
}) {
  const { t } = useI18n();
  const [nameFocused, setNameFocused] = useState(false);
  const [nameVisited, setNameVisited] = useState(false);
  const nameMissing = failedSubmits > 0 && values.name.trim() === '';
  const meMissing = failedSubmits > 0 && values.meKey == null;
  const showNameError = ((nameVisited && !nameFocused) || nameMissing) && values.name.trim() === '';
  const nameRef = useRef<HTMLInputElement>(null);
  const meRef = useRef<HTMLDivElement>(null);

  // On every such tap, bring what's missing into view: the name first, then "Who are you?".
  useEffect(() => {
    if (failedSubmits === 0) return;
    if (nameMissing) nameRef.current?.focus();
    else if (meMissing) meRef.current?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    // Only on a new failed tap, not as the fields change.
  }, [failedSubmits]);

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
    // While nobody is "me", the one added is: people are asked to add themselves first.
    update({ members: [...values.members, next], draftName: '', meKey: values.meKey ?? next.key });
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
  const typed = values.draftName.trim() !== '';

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
        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 2
          }}>
          <IconTile size={96} iconSize={48} cornerRadius={28}>
            <GroupIconGlyph icon={values.icon} />
          </IconTile>
          <Box
            role="radiogroup"
            sx={{
              display: "flex",
              width: "100%",
              gap: "6px"
            }}>
            {GROUP_ICON_OPTIONS.map((option) => {
              const selected = option.key === values.icon;
              return (
                <ButtonBase
                  component="div"
                  key={option.key}
                  role="radio"
                  aria-checked={selected}
                  aria-label={t(option.labelKey)}
                  onClick={() => update({ icon: option.key })}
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
                </ButtonBase>
              );
            })}
          </Box>
        </Box>

        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            gap: 2
          }}>
          <TextField
            fullWidth
            label={t('group_form_name')}
            value={values.name}
            onChange={(event) => update({ name: event.target.value })}
            onFocus={() => setNameFocused(true)}
            onBlur={() => {
              setNameFocused(false);
              setNameVisited(true);
            }}
            inputRef={nameRef}
            error={showNameError}
            helperText={showNameError ? t('group_form_name_required') : undefined}
          />
          <TextField
            fullWidth
            label={t('group_form_description')}
            placeholder={t('group_form_description_placeholder')}
            helperText={t('group_form_optional')}
            value={values.description}
            onChange={(event) => update({ description: event.target.value })}
          />
          <TextField
            select
            fullWidth
            label={t('group_form_currency')}
            value={selectedCurrency.code}
            onChange={(event) => update({ currency: event.target.value })}
          >
            {CURRENCIES.map((currency) => {
              const nameKey = currencyNameKey(currency.code);
              const name = nameKey ? t(nameKey) : currency.code;
              return (
                <MenuItem key={currency.code} value={currency.code}>
                  {t('group_form_currency_option', currency.symbol, currency.code, name)}
                </MenuItem>
              );
            })}
          </TextField>
        </Box>

        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            gap: 0.5
          }}>
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              justifyContent: "space-between",
              pb: 0.5
            }}>
            <Typography sx={{ fontSize: 14, fontWeight: 500, color: C.primary }}>
              {t('group_form_participants')}
            </Typography>
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
              {t('group_form_participants_hint')}
            </Typography>
          </Box>
          {values.members.map((member) => (
            <Box
              key={member.key}
              sx={{
                minHeight: 56,
                display: "flex",
                alignItems: "center",
                gap: 2
              }}>
              <ButtonBase
                component="div"
                aria-label={t('group_form_change_color', member.name)}
                onClick={() => cycleMemberColor(member.key)}
                sx={{ cursor: 'pointer', display: 'flex', borderRadius: '50%' }}
              >
                <ParticipantAvatar
                  initials={initialsOf(member.name)}
                  color={member.color}
                  size={40}
                  borderWidth={0}
                />
              </ButtonBase>
              <Box
                sx={{
                  flex: 1,
                  minWidth: 0,
                  display: "flex",
                  alignItems: "center",
                  gap: 1
                }}>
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
                    {t('group_form_you')}
                  </Box>
                )}
              </Box>
              {member.locked ? (
                <Box sx={{ width: 48, height: 48, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  <LockOutlinedIcon
                    aria-label={t('group_form_participant_locked')}
                    sx={{ fontSize: 18, color: C.onSurfaceVariant }}
                  />
                </Box>
              ) : (
                <IconButton
                  aria-label={t('group_form_remove_participant', member.name)}
                  onClick={() => removeMember(member.key)}
                >
                  <CloseIcon sx={{ fontSize: 20, color: C.onSurfaceVariant }} />
                </IconButton>
              )}
            </Box>
          ))}
          <Box
            sx={{
              display: "flex",
              gap: 1.5,
              alignItems: "flex-end"
            }}>
            <TextField
              fullWidth
              label={t('group_form_add_participant')}
              placeholder={t('group_form_add_participant_placeholder')}
              value={values.draftName}
              onChange={(event) => update({ draftName: event.target.value })}
              onKeyDown={(event) => {
                if (event.key === 'Enter') addDraft();
              }}
              slotProps={{
                input: {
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
                },
              }}
            />
            <Button
              variant="contained"
              aria-label={t('group_form_add_participant')}
              onClick={addDraft}
              sx={{
                minWidth: 56,
                width: 56,
                height: 56,
                p: 0,
                borderRadius: '16px',
                // Filled once a name is typed, so adding it reads as the next step.
                backgroundColor: typed ? C.primary : C.secondaryContainer,
                color: typed ? C.onPrimary : C.onSecondaryContainer,
                '&:hover': { backgroundColor: typed ? C.primary : C.secondaryContainer },
              }}
            >
              <PersonAddOutlinedIcon />
            </Button>
          </Box>
          <Typography sx={{ px: 2, pt: 0.5, fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
            {participantsFootnote}
          </Typography>
        </Box>

        <Box
          ref={meRef}
          sx={{
            backgroundColor: C.surfaceContainerLow,
            borderRadius: '16px',
            border: '1px solid',
            borderColor: meMissing ? C.error : 'transparent',
            p: 2,
            display: 'flex',
            flexDirection: 'column',
            gap: 1.5,
          }}
        >
          <Box
            sx={{
              display: "flex",
              gap: 1.5
            }}>
            <PersonPinOutlinedIcon sx={{ color: C.primary }} />
            <Box
              sx={{
                display: "flex",
                flexDirection: "column",
                gap: "2px"
              }}>
              <Typography component="h2" sx={{ fontSize: 16, lineHeight: '24px', fontWeight: 500 }}>
                {meTitle}
              </Typography>
              <Typography sx={{ fontSize: 14, lineHeight: '20px', color: C.onSurfaceVariant }}>{meBody}</Typography>
            </Box>
          </Box>
          {values.members.length > 0 && (
            <Box
              sx={{
                display: "flex",
                flexWrap: "wrap",
                gap: 1,
                pl: "36px"
              }}>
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
            <Typography sx={{ pl: '36px', fontSize: 12, lineHeight: '16px', color: meMissing ? C.error : C.onSurfaceVariant }}>
              {t(meMissing ? 'group_form_me_required' : 'group_form_not_on_list')}
            </Typography>
          )}
        </Box>
        {footer}
      </Box>
    </Box>
  );
}

export function NewGroupScreen({
  onClose,
  onCreated,
}: {
  onClose: () => void;
  onCreated: () => void;
}) {
  const { t } = useI18n();
  const { defaultCurrency: preferredCurrency } = useAppSettings();
  const [searchParams] = useSearchParams();
  const templateParam = searchParams.get('template') as GroupTemplate | null;
  const template = templateParam && templateParam in TEMPLATES ? TEMPLATES[templateParam] : null;
  const [values, setValues] = useState<GroupFormValues>({
    icon: template?.icon ?? 'Landscape',
    name: template ? t(template.nameKey) : '',
    description: '',
    currency: CURRENCIES.some((c) => c.code === preferredCurrency) ? preferredCurrency : DEFAULT_CURRENCY.code,
    members: [],
    draftName: '',
    meKey: null,
  });
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const meIndex = values.members.findIndex((m) => m.key === values.meKey);
  const [failedSubmits, setFailedSubmits] = useState(0);

  const create = async () => {
    if (saving) return;
    if (values.name.trim() === '' || meIndex < 0) {
      setFailedSubmits((n) => n + 1);
      return;
    }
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
      onCreated();
    } catch (e) {
      console.error('Could not create group', errorMessage(e));
      setSaving(false);
      setError(t('error_generic'));
    }
  };

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title={t('new_group_title')}
        actionLabel={t('new_group_create')}
        actionEnabled={!saving}
        onClose={onClose}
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
        participantsFootnote={t('new_group_add_later')}
        meTitle={t('new_group_who_are_you')}
        meBody={t('new_group_who_are_you_body')}
        failedSubmits={failedSubmits}
      />
    </Box>
  );
}

export function EditGroupScreen({
  groupId,
  onClose,
  onSaved,
  onDeleted,
}: {
  groupId: string;
  onClose: () => void;
  onSaved: () => void;
  onDeleted: () => void;
}) {
  const { t } = useI18n();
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
          onClose();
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
          console.error('Could not load group for edit', errorMessage(e));
          onClose();
        }
      }
    })();
    return () => {
      alive = false;
    };
  }, [groupId, onClose]);

  useEffect(() => {
    if (!isOwner) return;
    let alive = true;
    const sub = observeGroupMembers(
      groupId,
      (next) => {
        if (alive) setMembers(next);
      },
      () => setError(t('error_generic')),
    );
    return () => {
      alive = false;
      sub.cancel();
    };
  }, [groupId, isOwner, t]);

  const meIndex = values ? values.members.findIndex((m) => m.key === values.meKey) : -1;
  const [failedSubmits, setFailedSubmits] = useState(0);

  const save = async () => {
    if (!values || busy) return;
    if (values.name.trim() === '' || meIndex < 0) {
      setFailedSubmits((n) => n + 1);
      return;
    }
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
      onSaved();
    } catch (e) {
      console.error('Could not update group', errorMessage(e));
      setBusy(false);
      setError(t('error_generic'));
    }
  };

  const confirmDelete = async () => {
    setDeleteVisible(false);
    setBusy(true);
    try {
      await deleteGroup(groupId);
      onDeleted();
    } catch (e) {
      console.error('Could not delete group', errorMessage(e));
      setBusy(false);
      setError(t('error_generic'));
    }
  };

  const confirmReset = async () => {
    setResetVisible(false);
    try {
      await resetInviteLink(groupId);
      setWasReset(true);
    } catch (e) {
      console.error('Could not reset invite link', errorMessage(e));
      setError(t('error_generic'));
    }
  };

  const confirmRemove = async () => {
    const target = memberToRemove;
    setMemberToRemove(null);
    if (!target) return;
    try {
      await removeMember(groupId, target.member.uid);
    } catch (e) {
      console.error('Could not remove member', errorMessage(e));
      setError(t('error_generic'));
    }
  };

  if (!values) {
    return (
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          height: "100%"
        }}>
        <CircularProgress />
      </Box>
    );
  }

  const footer = (
    <Box
      sx={{
        display: "flex",
        flexDirection: "column",
        gap: 3
      }}>
      {isOwner && (
        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            gap: 1
          }}>
          <Typography sx={{ fontSize: 14, fontWeight: 500, color: C.onSurfaceVariant }}>
            {t('edit_group_access')}
          </Typography>
          <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.onSurfaceVariant }}>
            {t('edit_group_access_body')}
          </Typography>
          {members.map((entry) => {
            const participant = entry.participant;
            const name = participant?.name;
            const displayName = name == null
              ? t('edit_group_access_unknown')
              : entry.member.isMe
                ? t('edit_group_access_you', name)
                : name;
            return (
              <Box
                key={entry.member.uid}
                sx={{
                  minHeight: 48,
                  display: "flex",
                  alignItems: "center",
                  gap: 1.5
                }}>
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
                  sx={{
                    flex: 1,
                    fontSize: 16,
                    lineHeight: '24px',
                    color: participant ? C.onSurface : C.onSurfaceVariant
                  }}>
                  {displayName}
                </Typography>
                {!entry.member.isMe && (
                  <IconButton aria-label={t('edit_group_access_remove')} onClick={() => setMemberToRemove(entry)}>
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
            {t('edit_group_reset_link')}
          </Button>
          {wasReset && (
            <Typography sx={{ fontSize: 12, lineHeight: '16px', color: C.primary }}>
              {t('edit_group_reset_done')}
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
          {t('edit_group_delete')}
        </Button>
      </Box>
    </Box>
  );

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title={t('edit_group_title')}
        actionLabel={t('edit_group_save')}
        actionEnabled={values != null && !busy}
        onClose={onClose}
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
        participantsFootnote={t('edit_group_locked_note')}
        meTitle={t('edit_group_you_are')}
        meBody={t('edit_group_you_are_body')}
        failedSubmits={failedSubmits}
        footer={footer}
      />

      <ConfirmDeleteDialog
        open={deleteVisible}
        title={t('edit_group_delete_title', groupName)}
        body={t('edit_group_delete_body')}
        confirmLabel={t('edit_group_delete_confirm')}
        dismissLabel={t('edit_group_delete_cancel')}
        onConfirm={confirmDelete}
        onDismiss={() => setDeleteVisible(false)}
      />
      <ConfirmDeleteDialog
        open={memberToRemove != null}
        title={t(
          'edit_group_access_remove_title',
          memberToRemove?.participant?.name ?? t('edit_group_access_remove_someone'),
        )}
        body={t('edit_group_access_remove_body')}
        confirmLabel={t('edit_group_access_remove_confirm')}
        dismissLabel={t('edit_group_access_cancel')}
        onConfirm={confirmRemove}
        onDismiss={() => setMemberToRemove(null)}
      />
      <ConfirmDialog
        open={resetVisible}
        icon={<LinkOutlinedIcon sx={{ fontSize: 28, color: C.onSurfaceVariant }} />}
        title={t('edit_group_reset_title')}
        body={t('edit_group_reset_body')}
        confirmLabel={t('edit_group_reset_confirm')}
        dismissLabel={t('edit_group_access_cancel')}
        onConfirm={confirmReset}
        onDismiss={() => setResetVisible(false)}
      />
    </Box>
  );
}
