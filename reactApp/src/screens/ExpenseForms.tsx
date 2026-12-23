import { useEffect, useRef, useState } from 'react';
import {
  Box,
  Button,
  ButtonBase,
  Checkbox,
  CircularProgress,
  Divider,
  IconButton,
  InputAdornment,
  Menu,
  MenuItem,
  TextField,
  Typography,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import CheckIcon from '@mui/icons-material/Check';
import CalendarTodayOutlinedIcon from '@mui/icons-material/CalendarTodayOutlined';
import DoNotDisturbOnOutlinedIcon from '@mui/icons-material/DoNotDisturbOnOutlined';
import ArrowDropDownIcon from '@mui/icons-material/ArrowDropDown';
import DeleteOutlinedIcon from '@mui/icons-material/DeleteOutlined';
import {
  ConfirmDeleteDialog,
  ExpenseIconGlyph,
  EXPENSE_ICON_OPTIONS,
  FormTopBar,
  IconTile,
  ParticipantAvatar,
} from '../components';
import {
  currencySymbol,
  todayIso,
} from '../currencies';
import {
  createExpense,
  deleteExpense,
  errorMessage,
  formatAmountInput,
  getExpenseForEdit,
  getGroup,
  parseMinorUnits,
  splitEqually,
  updateExpense,
} from '../kmp/bridge';
import { useDecimalMark, useFormatMoney } from '../settings';
import { C } from '../theme';
import type { DecimalMark, Expense, ExpenseDraftInput, ExpenseIcon, Group } from '../types';
import { useI18n } from '../i18n';
import { useFormatDate } from '../i18n/dates';

interface FormPayer {
  key: number;
  participantId: string;
  amountText: string;
}

interface ExpenseFormValues {
  group: Group;
  /** The number format's own, to read and fill in amounts. */
  decimalMark: DecimalMark;
  icon: ExpenseIcon;
  name: string;
  date: string;
  payers: FormPayer[];
  checkedIds: string[];
}

function totalOf(values: ExpenseFormValues): number {
  return values.payers.reduce((sum, payer) => sum + (parseMinorUnits(payer.amountText, values.decimalMark) ?? 0), 0);
}

/** Something is typed, but it can't be read as an amount. */
function isAmountInvalid(values: ExpenseFormValues, payer: FormPayer): boolean {
  return payer.amountText.trim() !== '' && parseMinorUnits(payer.amountText, values.decimalMark) == null;
}

function sharesOf(values: ExpenseFormValues, total: number): Map<string, number> {
  const checked = values.group.participants.filter((p) => values.checkedIds.includes(p.id));
  if (checked.length === 0) return new Map();
  const shares = splitEqually(total, checked.length);
  return new Map(checked.map((participant, index) => [participant.id, shares[index]]));
}

function toDraft(values: ExpenseFormValues): ExpenseDraftInput {
  return {
    groupId: values.group.id,
    name: values.name,
    icon: values.icon,
    date: values.date,
    payers: values.payers.map((payer) => ({
      participantId: payer.participantId,
      minorUnits: parseMinorUnits(payer.amountText, values.decimalMark) ?? 0,
    })),
    beneficiaryIds: values.checkedIds,
  };
}

function DateField({ date, onChange }: { date: string; onChange: (date: string) => void }) {
  const { t } = useI18n();
  const inputRef = useRef<HTMLInputElement | null>(null);
  const dateText = useFormatDate().date(date);
  const openPicker = () => {
    const input = inputRef.current;
    if (!input) return;
    const picker = input as HTMLInputElement & { showPicker?: () => void };
    if (picker.showPicker) {
      try {
        picker.showPicker();
        return;
      } catch {
        // Fall through to click.
      }
    }
    input.click();
  };
  return (
    <ButtonBase
      component="div"
      aria-label={`${t('expense_form_date')}: ${dateText}`}
      onClick={openPicker}
      // Never too narrow for the date, which the icon makes room for.
      sx={{ position: 'relative', flex: 1, minWidth: 136, containerType: 'inline-size', borderRadius: '16px' }}
    >
      <TextField
        fullWidth
        label={t('expense_form_date')}
        value={dateText}
        slotProps={{
          htmlInput: { tabIndex: -1 },
          input: {
            readOnly: true,
            startAdornment: (
              <InputAdornment position="start" sx={{ '@container (max-width: 155px)': { display: 'none' } }}>
                <CalendarTodayOutlinedIcon sx={{ fontSize: 20 }} />
              </InputAdornment>
            ),
          },
        }}
        sx={{ pointerEvents: 'none' }}
      />
      <input
        ref={inputRef}
        type="date"
        value={date}
        onChange={(event) => {
          if (event.target.value) onChange(event.target.value);
        }}
        style={{ position: 'absolute', opacity: 0, pointerEvents: 'none', width: 0, height: 0 }}
        tabIndex={-1}
        aria-hidden="true"
        onClick={(event) => event.stopPropagation()}
      />
    </ButtonBase>
  );
}

function ExpenseFormContent({
  values,
  onChange,
  focusNameOnOpen,
}: {
  values: ExpenseFormValues;
  onChange: (next: ExpenseFormValues) => void;
  focusNameOnOpen: boolean;
}) {
  const formatMoney = useFormatMoney();
  const { t, tn } = useI18n();
  const [iconMenu, setIconMenu] = useState<HTMLElement | null>(null);
  const group = values.group;
  const byId = new Map(group.participants.map((p) => [p.id, p]));
  const total = totalOf(values);
  const shares = sharesOf(values, total);
  const symbol = currencySymbol(group.currency);
  const checkedCount = group.participants.filter((p) => values.checkedIds.includes(p.id)).length;
  const allChecked = checkedCount === group.participants.length;
  const payingIds = values.payers.map((p) => p.participantId);
  const freeParticipants = group.participants.filter((p) => !payingIds.includes(p.id));
  const canAddPayer = freeParticipants.length > 0;

  const update = (patch: Partial<ExpenseFormValues>) => onChange({ ...values, ...patch });

  const updatePayer = (key: number, patch: Partial<FormPayer>) => {
    update({ payers: values.payers.map((p) => (p.key === key ? { ...p, ...patch } : p)) });
  };

  const addPayer = () => {
    const next = freeParticipants[0];
    if (!next) return;
    const key = Math.max(0, ...values.payers.map((p) => p.key)) + 1;
    update({ payers: [...values.payers, { key, participantId: next.id, amountText: '' }] });
  };

  const removePayer = (key: number) => {
    if (values.payers.length <= 1) return;
    update({ payers: values.payers.filter((p) => p.key !== key) });
  };

  const toggleBeneficiary = (participantId: string) => {
    const checked = values.checkedIds.includes(participantId);
    update({
      checkedIds: checked
        ? values.checkedIds.filter((id) => id !== participantId)
        : [...values.checkedIds, participantId],
    });
  };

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
          gap: '20px',
        }}
      >
        <Box
          sx={{
            display: "flex",
            gap: 1.5,
            alignItems: "flex-start"
          }}>
          <Box sx={{
            position: "relative"
          }}>
            <ButtonBase
              component="div"
              aria-label={t('expense_form_change_icon')}
              onClick={(event) => setIconMenu(event.currentTarget)}
              sx={{ cursor: 'pointer', display: 'inline-flex' }}
            >
              <IconTile
                containerColor={C.secondaryContainer}
                contentColor={C.onSecondaryContainer}
                size={56}
                iconSize={28}
              >
                <ExpenseIconGlyph icon={values.icon} />
              </IconTile>
            </ButtonBase>
            <Menu anchorEl={iconMenu} open={iconMenu != null} onClose={() => setIconMenu(null)}>
              {EXPENSE_ICON_OPTIONS.map((option) => (
                <MenuItem
                  key={option.key}
                  selected={option.key === values.icon}
                  onClick={() => {
                    update({ icon: option.key });
                    setIconMenu(null);
                  }}
                >
                  <Box
                    sx={{
                      mr: 1.5,
                      display: "flex"
                    }}>
                    <ExpenseIconGlyph icon={option.key} fontSize={20} />
                  </Box>
                  <Typography
                    sx={{
                      flex: 1,
                      mr: 2
                    }}>
                    {t(option.labelKey)}
                  </Typography>
                  {option.key === values.icon && <CheckIcon sx={{ fontSize: 18 }} />}
                </MenuItem>
              ))}
            </Menu>
          </Box>
          <TextField
            fullWidth
            autoFocus={focusNameOnOpen}
            label={t('expense_form_name')}
            placeholder={t('expense_form_name_placeholder')}
            value={values.name}
            onChange={(event) => update({ name: event.target.value })}
          />
        </Box>

        <Box
          sx={{
            display: "flex",
            gap: 1.5,
            alignItems: "flex-end"
          }}>
          <DateField date={values.date} onChange={(date) => update({ date })} />
          <Box
            sx={{
              flex: 1,
              height: 56,
              borderRadius: '12px',
              backgroundColor: C.primaryContainer,
              color: C.onPrimaryContainer,
              px: 2,
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'center',
              alignItems: 'flex-end',
              minWidth: 0,
            }}
          >
            <Typography sx={{ fontSize: 12, lineHeight: '16px', fontWeight: 500 }}>
              {t('expense_form_total', group.currency)}
            </Typography>
            <Typography
              noWrap
              sx={{
                fontSize: 20,
                lineHeight: '28px',
                fontWeight: 600,
                fontVariantNumeric: 'tabular-nums',
                maxWidth: '100%',
              }}
            >
              {formatMoney(total, group.currency)}
            </Typography>
          </Box>
        </Box>

        <Box
          sx={{
            display: "flex",
            flexDirection: "column",
            gap: 1
          }}>
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              minHeight: 40
            }}>
            <Typography
              sx={{
                flex: 1,
                fontSize: 14,
                fontWeight: 500,
                color: C.primary
              }}>
              {t('expense_form_paid_by')}
            </Typography>
            {canAddPayer && (
              <Button size="small" startIcon={<AddIcon sx={{ fontSize: 18 }} />} onClick={addPayer}>
                {t('expense_form_add_payer')}
              </Button>
            )}
          </Box>
          {values.payers.map((payer, index) => {
            const participant = byId.get(payer.participantId);
            if (!participant) return null;
            const takenElsewhere = new Set(
              values.payers.filter((p) => p.key !== payer.key).map((p) => p.participantId),
            );
            const choices = group.participants.filter((p) => !takenElsewhere.has(p.id));
            const removable = values.payers.length > 1;
            const invalid = isAmountInvalid(values, payer);
            return (
              <Box key={payer.key}>
                <Box
                  sx={{
                    display: "flex",
                    alignItems: "center",
                    gap: "10px"
                  }}>
                  <ParticipantAvatar
                    initials={participant.initials}
                    color={participant.color}
                    size={40}
                    borderWidth={0}
                  />
                  <TextField
                    select
                    fullWidth
                    value={payer.participantId}
                    onChange={(event) => updatePayer(payer.key, { participantId: event.target.value })}
                    slotProps={{
                      select: {
                        IconComponent: ArrowDropDownIcon,
                      },
                      input: {
                        'aria-label': t('expense_form_payer', index + 1),
                      } as object,
                    }}
                    sx={{ flex: 1, minWidth: 0 }}
                  >
                    {choices.map((choice) => (
                      <MenuItem key={choice.id} value={choice.id}>
                        <Box
                          sx={{
                            display: "flex",
                            alignItems: "center",
                            gap: 1
                          }}>
                          <ParticipantAvatar
                            initials={choice.initials}
                            color={choice.color}
                            size={28}
                            borderWidth={0}
                          />
                          <Typography noWrap>{choice.name}</Typography>
                        </Box>
                      </MenuItem>
                    ))}
                  </TextField>
                  <TextField
                    value={payer.amountText}
                    onChange={(event) => updatePayer(payer.key, { amountText: event.target.value })}
                    placeholder={formatAmountInput(0, values.decimalMark)}
                    error={invalid}
                    slotProps={{
                      htmlInput: {
                        inputMode: 'decimal',
                        style: { textAlign: 'right' },
                        'aria-label': t('expense_form_amount_paid_by', participant.name),
                        'aria-describedby': invalid ? `amount-error-${payer.key}` : undefined,
                      },
                      input: {
                        startAdornment: (
                          <InputAdornment position="start" sx={{ minWidth: 14 }}>
                            {symbol}
                          </InputAdornment>
                        ),
                      },
                    }}
                    sx={{ width: 112, flexShrink: 0 }}
                  />
                  {removable && (
                    <IconButton
                      aria-label={t('expense_form_remove_payer', participant.name)}
                      onClick={() => removePayer(payer.key)}
                      sx={{ width: 32, height: 40 }}
                    >
                      <DoNotDisturbOnOutlinedIcon sx={{ fontSize: 20, color: C.onSurfaceVariant }} />
                    </IconButton>
                  )}
                </Box>
                {invalid && (
                  <Typography
                    id={`amount-error-${payer.key}`}
                    color="error"
                    sx={{ pt: 0.5, fontSize: 12, lineHeight: '16px', textAlign: 'right' }}
                  >
                    {t('expense_form_amount_invalid')}
                  </Typography>
                )}
              </Box>
            );
          })}
        </Box>

        <Divider sx={{ borderColor: C.outlineVariant }} />

        <Box
          sx={{
            display: "flex",
            flexDirection: "column"
          }}>
          <Box
            sx={{
              display: "flex",
              alignItems: "center",
              minHeight: 40,
              mb: 0.5
            }}>
            <Typography
              sx={{
                flex: 1,
                fontSize: 14,
                fontWeight: 500,
                color: C.primary
              }}>
              {t('expense_form_for_whom')}
            </Typography>
            <Button
              size="small"
              onClick={() =>
                update({ checkedIds: allChecked ? [] : group.participants.map((p) => p.id) })
              }
            >
              {allChecked ? t('expense_form_clear_all') : t('expense_form_select_all')}
            </Button>
          </Box>
          {group.participants.map((participant) => {
            const checked = values.checkedIds.includes(participant.id);
            const share = shares.get(participant.id);
            return (
              <ButtonBase
                component="div"
                key={participant.id}
                role="checkbox"
                aria-checked={checked}
                onClick={() => toggleBeneficiary(participant.id)}
                sx={{
                  height: 56,
                  display: 'flex',
                  alignItems: 'center',
                  gap: 1.5,
                  cursor: 'pointer',
                }}
              >
                <Box sx={{ width: 40, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  <Checkbox checked={checked} tabIndex={-1} disableRipple />
                </Box>
                <ParticipantAvatar
                  initials={participant.initials}
                  color={participant.color}
                  size={36}
                  borderWidth={0}
                />
                <Typography
                  noWrap
                  sx={{
                    flex: 1,
                    fontSize: 16,
                    lineHeight: '24px',
                    color: C.onSurface
                  }}>
                  {participant.name}
                </Typography>
                <Typography
                  sx={{
                    fontSize: 14,
                    lineHeight: '20px',
                    fontVariantNumeric: 'tabular-nums',
                    color: share != null ? C.onSurface : C.onSurfaceVariant,
                  }}
                >
                  {share != null ? formatMoney(share, group.currency) : t('expense_form_no_share')}
                </Typography>
              </ButtonBase>
            );
          })}
          <Typography
            sx={{
              pl: '52px',
              pt: 0.5,
              fontSize: 12,
              lineHeight: '16px',
              color: checkedCount === 0 ? C.error : C.onSurfaceVariant,
            }}
          >
            {checkedCount === 0
              ? t('expense_form_nobody')
              : tn('expense_form_split_between', checkedCount, checkedCount)}
          </Typography>
        </Box>
      </Box>
    </Box>
  );
}

function initialValues(group: Group, decimalMark: DecimalMark): ExpenseFormValues {
  const me = group.participants.find((p) => p.id === group.meParticipantId) ?? group.participants[0];
  return {
    group,
    decimalMark,
    icon: 'Receipt',
    name: '',
    date: todayIso(),
    payers: [{ key: 1, participantId: me.id, amountText: '' }],
    checkedIds: group.participants.map((p) => p.id),
  };
}

function valuesFromExpense(group: Group, expense: Expense, decimalMark: DecimalMark): ExpenseFormValues {
  return {
    group,
    decimalMark,
    icon: expense.icon,
    name: expense.name,
    date: expense.date,
    payers: expense.payers.map((payer, index) => ({
      key: index + 1,
      participantId: payer.participantId,
      amountText: formatAmountInput(payer.amount.minorUnits, decimalMark),
    })),
    checkedIds: expense.beneficiaryIds,
  };
}

function canSave(values: ExpenseFormValues): boolean {
  return (
    values.name.trim().length > 0 &&
    !values.payers.some((payer) => isAmountInvalid(values, payer)) &&
    totalOf(values) > 0 &&
    values.checkedIds.length > 0
  );
}

export function NewExpenseScreen({
  groupId,
  onClose,
  onSaved,
}: {
  groupId: string;
  onClose: () => void;
  onSaved: () => void;
}) {
  const { t } = useI18n();
  const decimalMark = useDecimalMark();
  const [values, setValues] = useState<ExpenseFormValues | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    setValues(null);
    (async () => {
      try {
        const group = await getGroup(groupId);
        if (!alive) return;
        if (!group) {
          onClose();
          return;
        }
        setValues(initialValues(group, decimalMark));
      } catch (e) {
        if (alive) {
          console.error('Could not load group', errorMessage(e));
          onClose();
        }
      }
    })();
    return () => {
      alive = false;
    };
  }, [groupId, onClose, decimalMark]);

  const save = async () => {
    if (!values || !canSave(values) || saving) return;
    setSaving(true);
    setError(null);
    try {
      await createExpense(toDraft(values));
      onSaved();
    } catch (e) {
      console.error('Could not create expense', errorMessage(e));
      setSaving(false);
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

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title={t('new_expense_title')}
        actionLabel={t('new_expense_save')}
        actionEnabled={canSave(values) && !saving}
        onClose={onClose}
        onAction={save}
      />
      {error && (
        <Typography color="error" variant="body2" sx={{ textAlign: 'center', px: 2 }}>
          {error}
        </Typography>
      )}
      <ExpenseFormContent values={values} onChange={setValues} focusNameOnOpen />
    </Box>
  );
}

export function EditExpenseScreen({
  groupId,
  expenseId,
  onClose,
  onSaved,
  onDeleted,
}: {
  groupId: string;
  expenseId: string;
  onClose: () => void;
  onSaved: () => void;
  onDeleted: () => void;
}) {
  const { t } = useI18n();
  const decimalMark = useDecimalMark();
  const [values, setValues] = useState<ExpenseFormValues | null>(null);
  const [expenseName, setExpenseName] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [deleteVisible, setDeleteVisible] = useState(false);

  useEffect(() => {
    let alive = true;
    setValues(null);
    (async () => {
      try {
        const editable = await getExpenseForEdit(groupId, expenseId);
        if (!alive) return;
        if (!editable) {
          onClose();
          return;
        }
        setExpenseName(editable.expense.name);
        setValues(valuesFromExpense(editable.group, editable.expense, decimalMark));
      } catch (e) {
        if (alive) {
          console.error('Could not load expense', errorMessage(e));
          onClose();
        }
      }
    })();
    return () => {
      alive = false;
    };
  }, [groupId, expenseId, onClose, decimalMark]);

  const save = async () => {
    if (!values || !canSave(values) || saving) return;
    setSaving(true);
    setError(null);
    try {
      await updateExpense(groupId, expenseId, toDraft(values));
      onSaved();
    } catch (e) {
      console.error('Could not update expense', errorMessage(e));
      setSaving(false);
      setError(t('error_generic'));
    }
  };

  const confirmDelete = async () => {
    setDeleteVisible(false);
    setSaving(true);
    try {
      await deleteExpense(groupId, expenseId);
      onDeleted();
    } catch (e) {
      console.error('Could not delete expense', errorMessage(e));
      setSaving(false);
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

  return (
    <Box sx={{ height: '100%', backgroundColor: C.surface, display: 'flex', flexDirection: 'column' }}>
      <FormTopBar
        title={t('edit_expense_title')}
        actionLabel={t('edit_expense_save')}
        actionEnabled={canSave(values) && !saving}
        onClose={onClose}
        onAction={save}
        actions={
          <IconButton aria-label={t('edit_expense_delete')} onClick={() => setDeleteVisible(true)} disabled={saving}>
            <DeleteOutlinedIcon sx={{ color: C.onSurfaceVariant }} />
          </IconButton>
        }
      />
      {error && (
        <Typography color="error" variant="body2" sx={{ textAlign: 'center', px: 2 }}>
          {error}
        </Typography>
      )}
      <ExpenseFormContent values={values} onChange={setValues} focusNameOnOpen={false} />
      <ConfirmDeleteDialog
        open={deleteVisible}
        title={t('edit_expense_delete_title', expenseName)}
        body={t('edit_expense_delete_body')}
        confirmLabel={t('edit_expense_delete_confirm')}
        dismissLabel={t('edit_expense_delete_cancel')}
        onConfirm={confirmDelete}
        onDismiss={() => setDeleteVisible(false)}
      />
    </Box>
  );
}
