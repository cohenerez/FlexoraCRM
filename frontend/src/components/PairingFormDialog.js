// src/components/PairingFormDialog.js
import React, { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Autocomplete,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material';

import { eventsApi, pairingsApi, participantsApi } from '../api/resources';
import { PAIRING_ORIGIN, PAIRING_STATUS } from '../labels';

const describe = (person) => {
  if (!person) return '';
  const bits = [person.fullName];
  if (person.age) bits.push(`בן/בת ${person.age}`);
  if (person.city) bits.push(person.city);
  return bits.join(' · ');
};

/**
 * Creates a match between two people.
 *
 * The second side is drawn from the candidates endpoint, which already leaves
 * out anyone the first person has met and anyone who should not be offered at
 * all - so the list cannot suggest a repeat by accident.
 */
export default function PairingFormDialog({ open, onClose, onSaved, fixedParticipant }) {
  const [everyone, setEveryone] = useState([]);
  const [events, setEvents] = useState([]);
  const [candidates, setCandidates] = useState([]);
  const [first, setFirst] = useState(null);
  const [second, setSecond] = useState(null);
  const [origin, setOrigin] = useState('MATCHMAKER');
  const [status, setStatus] = useState('SUGGESTED');
  const [sourceEventId, setSourceEventId] = useState('');
  const [notes, setNotes] = useState('');
  const [loadingCandidates, setLoadingCandidates] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  // Reset every time the dialog opens, so a previous attempt never leaks in.
  useEffect(() => {
    if (!open) return;
    setFirst(fixedParticipant || null);
    setSecond(null);
    setOrigin('MATCHMAKER');
    setStatus('SUGGESTED');
    setSourceEventId('');
    setNotes('');
    setError(null);
  }, [open, fixedParticipant]);

  useEffect(() => {
    if (!open || fixedParticipant) return;
    participantsApi.search({ status: 'ACTIVE' })
      .then(setEveryone)
      .catch(() => setError('טעינת המשתתפים נכשלה'));
  }, [open, fixedParticipant]);

  useEffect(() => {
    if (!open) return;
    eventsApi.list().then(setEvents).catch(() => setEvents([]));
  }, [open]);

  // The candidates endpoint leaves out anyone already met, but not anyone who
  // already has an open match with this person - the server would refuse that
  // with a 409. Better to not offer them than to explain the refusal after.
  const loadCandidates = useCallback(async (participantId) => {
    setLoadingCandidates(true);
    const [offered, existing] = await Promise.allSettled([
      participantsApi.candidates(participantId),
      pairingsApi.byParticipant(participantId),
    ]);

    if (offered.status === 'rejected') {
      setError('טעינת המועמדים נכשלה');
      setCandidates([]);
      setLoadingCandidates(false);
      return;
    }

    const spokenFor = new Set(
      (existing.status === 'fulfilled' ? existing.value : [])
        .filter((pairing) => pairing.status !== 'CLOSED')
        .map((pairing) => (pairing.participantAId === participantId
          ? pairing.participantBId
          : pairing.participantAId)),
    );

    setCandidates(offered.value.filter((person) => !spokenFor.has(person.id)));
    setLoadingCandidates(false);
  }, []);

  useEffect(() => {
    if (!open || !first) {
      setCandidates([]);
      return;
    }
    loadCandidates(first.id);
  }, [open, first, loadCandidates]);

  const save = () => {
    if (!first || !second) {
      setError('צריך לבחור שני משתתפים');
      return;
    }
    setSaving(true);
    setError(null);
    pairingsApi.create({
      participantAId: first.id,
      participantBId: second.id,
      origin,
      status,
      sourceEventId: sourceEventId === '' ? null : Number(sourceEventId),
      notes: notes.trim() === '' ? null : notes.trim(),
    })
      .then((created) => { onSaved?.(created); onClose?.(); })
      .catch((err) => setError(
        err.status === 409
          ? 'כבר קיים שידוך פתוח בין השניים'
          : 'שמירת השידוך נכשלה',
      ))
      .finally(() => setSaving(false));
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>שידוך חדש</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          {error && <Alert severity="error" onClose={() => setError(null)}>{error}</Alert>}

          <Autocomplete
            options={everyone}
            value={first}
            disabled={Boolean(fixedParticipant)}
            onChange={(event, value) => { setFirst(value); setSecond(null); }}
            getOptionLabel={describe}
            isOptionEqualToValue={(option, value) => option.id === value.id}
            renderInput={(params) => <TextField {...params} label="צד א׳" />}
          />

          <Autocomplete
            options={candidates}
            value={second}
            disabled={!first}
            loading={loadingCandidates}
            onChange={(event, value) => setSecond(value)}
            getOptionLabel={describe}
            isOptionEqualToValue={(option, value) => option.id === value.id}
            noOptionsText={first ? 'אין מועמדים שעוד לא נפגשו' : 'קודם בחרי צד א׳'}
            renderInput={(params) => (
              <TextField
                {...params}
                label="צד ב׳"
                helperText={first ? 'מוצגים רק מי שעוד לא נפגש/ה עם צד א׳' : ' '}
              />
            )}
          />

          <TextField
            select
            label="מקור"
            value={origin}
            onChange={(event) => setOrigin(event.target.value)}
          >
            {Object.entries(PAIRING_ORIGIN).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>

          {origin === 'EVENT' && (
            <TextField
              select
              label="נוצר במפגש"
              value={sourceEventId}
              onChange={(event) => setSourceEventId(event.target.value)}
            >
              <MenuItem value="">ללא</MenuItem>
              {events.map((item) => (
                <MenuItem key={item.id} value={item.id}>{item.title}</MenuItem>
              ))}
            </TextField>
          )}

          <TextField
            select
            label="סטטוס"
            value={status}
            onChange={(event) => setStatus(event.target.value)}
          >
            {Object.entries(PAIRING_STATUS).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>

          <TextField
            label="הערות"
            value={notes}
            onChange={(event) => setNotes(event.target.value)}
            multiline
            minRows={2}
          />
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={saving}>ביטול</Button>
        <Button variant="contained" onClick={save} disabled={saving || !first || !second}>
          שמירה
        </Button>
      </DialogActions>
    </Dialog>
  );
}
