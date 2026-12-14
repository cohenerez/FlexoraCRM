// src/pages/IntakePage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  Paper,
  Stack,
  Tab,
  Tabs,
  Typography,
} from '@mui/material';

import { intakeApi } from '../api/resources';
import IntakeCompleteDialog from '../components/IntakeCompleteDialog';
import PageHeader from '../components/PageHeader';
import { PersonAvatar } from '../components/Person';
import RefreshBar from '../components/RefreshBar';
import useIsPhone from '../hooks/useIsPhone';
import { GENDER, INTAKE_SOURCE, INTAKE_STATUS, formatDateTime, ltr } from '../labels';
import { tokens } from '../theme';

const TABS = [
  { key: 'NEEDS_REVIEW', label: 'ממתינים' },
  { key: '', label: 'הכול' },
];

function fullName(row) {
  return [row.firstName, row.lastName].filter(Boolean).join(' ') || 'ללא שם';
}

/** One field, shown side by side with what the system already has. */
function Field({ label, incoming, stored }) {
  if (!incoming && !stored) return null;
  const clash = incoming && stored
    && String(incoming).trim().toLowerCase() !== String(stored).trim().toLowerCase();

  // Half a row each only when there are two sides; otherwise the value runs
  // the full width instead of stopping in the middle for no reason.
  const compared = stored !== undefined;

  return (
    <Stack direction="row" spacing={1} sx={{ py: 0.4 }}>
      <Typography variant="caption" sx={{ width: 78, flexShrink: 0, color: tokens.inkMuted, pt: 0.2 }}>
        {label}
      </Typography>
      <Typography
        variant="body2"
        sx={{
          flex: compared ? 1 : '1 1 100%',
          minWidth: 0,
          color: tokens.ink,
          fontWeight: clash ? 600 : 400,
        }}
      >
        {incoming || '—'}
      </Typography>
      {compared && (
        <Typography
          variant="body2"
          sx={{
            flex: 1,
            minWidth: 0,
            color: clash ? tokens.warning : tokens.inkMuted,
            fontWeight: clash ? 600 : 400,
          }}
        >
          {stored || '—'}
        </Typography>
      )}
    </Stack>
  );
}

function Submission({ row, busy, onCreate, onApply, onDismiss }) {
  const pending = row.status === 'NEEDS_REVIEW';
  const matched = Boolean(row.matchedParticipantId);

  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Stack direction="row" spacing={1.5} alignItems="flex-start">
        <PersonAvatar name={fullName(row)} size={36} />
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography variant="subtitle2" sx={{ fontWeight: 600, color: tokens.ink }}>
            {fullName(row)}
          </Typography>
          <Typography variant="caption" sx={{ color: tokens.inkMuted }}>
            {`${INTAKE_SOURCE[row.source] || row.source} · ${formatDateTime(row.receivedAt)}`}
          </Typography>
        </Box>
        {!pending && (
          <Chip size="small" variant="outlined" label={INTAKE_STATUS[row.status] || row.status} />
        )}
      </Stack>

      {row.reason && pending && (
        <Alert severity="warning" sx={{ mt: 1.5, py: 0.5 }}>
          {row.reason}
        </Alert>
      )}

      <Box sx={{ mt: 1.5 }}>
        {matched && (
          <Stack direction="row" spacing={1} sx={{ pb: 0.5 }}>
            <Box sx={{ width: 78, flexShrink: 0 }} />
            <Typography variant="caption" sx={{ flex: 1, color: tokens.inkMuted }}>
              מהטופס
            </Typography>
            <Typography variant="caption" sx={{ flex: 1, color: tokens.inkMuted }}>
              {`במאגר · ${row.matchedParticipantName}`}
            </Typography>
          </Stack>
        )}
        <Divider sx={{ mb: 0.5 }} />

        <Field label="טלפון" incoming={ltr(row.phone || row.phoneRaw)}
               stored={matched ? ltr(row.matchedParticipantPhone) : undefined} />
        <Field label="מייל" incoming={row.email}
               stored={matched ? row.matchedParticipantEmail : undefined} />
        <Field label="עיר" incoming={row.city}
               stored={matched ? row.matchedParticipantCity : undefined} />
        <Field label="מגדר" incoming={GENDER[row.gender] || ''} />
        <Field label="דיוור" incoming={row.marketingConsent ? 'אישרה' : 'לא אישרה'} />
      </Box>

      {pending && (
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ mt: 2 }}>
          <Button variant="contained" disabled={busy} onClick={() => onCreate(row)}>
            צירוף כמשתתף חדש
          </Button>
          {matched && (
            <Button variant="outlined" disabled={busy}
                    onClick={() => onApply(row, row.matchedParticipantId)}>
              {`עדכון ${row.matchedParticipantName}`}
            </Button>
          )}
          <Box sx={{ flexGrow: 1 }} />
          <Button color="inherit" disabled={busy} onClick={() => onDismiss(row)}>
            התעלמות
          </Button>
        </Stack>
      )}
    </Paper>
  );
}

/**
 * Leads waiting for a decision.
 *
 * Nothing arrives here that the system could settle on its own. A lead with a
 * clean, unknown phone number and the fields a participant needs becomes a
 * participant without anyone looking; what lands in this queue is a number
 * that cannot be read, a detail that contradicts what Efrat already has, or a
 * form that did not ask for something the record requires.
 */
export default function IntakePage() {
  const isPhone = useIsPhone();
  const [tab, setTab] = useState('NEEDS_REVIEW');
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const [notice, setNotice] = useState(null);
  const [completing, setCompleting] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    intakeApi.list(tab ? { status: tab } : {})
      .then((data) => { setRows(data); setError(null); })
      .catch(() => setError('טעינת הקליטה נכשלה'))
      .finally(() => setLoading(false));
  }, [tab]);

  useEffect(() => { load(); }, [load]);

  const run = useCallback((promise, ok) => {
    setBusy(true);
    setNotice(null);
    return promise
      .then(() => { setNotice(ok); load(); })
      .catch((err) => setNotice(err?.message || 'הפעולה נכשלה'))
      .finally(() => setBusy(false));
  }, [load]);

  // A lead missing something a participant must have cannot be created
  // silently; the dialog asks for exactly what is absent and nothing else.
  const create = useCallback((row) => {
    if (!row.gender || !row.firstName || !row.phone) {
      setCompleting(row);
      return;
    }
    run(intakeApi.create(row.id, {}), 'הליד נוסף למאגר');
  }, [run]);

  const pending = useMemo(() => rows.filter((r) => r.status === 'NEEDS_REVIEW').length, [rows]);

  return (
    <Box>
      <PageHeader
        title="קליטת לידים"
        subtitle={pending ? `${pending} ממתינים לבדיקה` : 'אין לידים שממתינים'}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {notice && <Alert severity="info" sx={{ mb: 2 }} onClose={() => setNotice(null)}>{notice}</Alert>}

      <Tabs
        value={tab}
        onChange={(event, next) => setTab(next)}
        sx={{ mb: 2, minHeight: 40 }}
        variant={isPhone ? 'fullWidth' : 'standard'}
      >
        {TABS.map((t) => <Tab key={t.key} value={t.key} label={t.label} sx={{ minHeight: 40 }} />)}
      </Tabs>

      <RefreshBar active={loading || busy} />

      {!loading && rows.length === 0 ? (
        <Paper variant="outlined" sx={{ p: 4, textAlign: 'center' }}>
          <Typography variant="body2" sx={{ color: tokens.inkMuted }}>
            {tab ? 'אין לידים שממתינים לבדיקה' : 'עדיין לא נקלטו לידים'}
          </Typography>
        </Paper>
      ) : (
        <Stack spacing={1.5}>
          {rows.map((row) => (
            <Submission
              key={row.id}
              row={row}
              busy={busy}
              onCreate={create}
              onApply={(r, id) => run(intakeApi.applyTo(r.id, id), 'הפרטים עודכנו')}
              onDismiss={(r) => run(intakeApi.dismiss(r.id), 'הליד נדחה')}
            />
          ))}
        </Stack>
      )}

      <IntakeCompleteDialog
        open={Boolean(completing)}
        submission={completing}
        onCancel={() => setCompleting(null)}
        onConfirm={(overrides) => {
          const row = completing;
          setCompleting(null);
          if (row) run(intakeApi.create(row.id, overrides), 'הליד נוסף למאגר');
        }}
      />
    </Box>
  );
}
