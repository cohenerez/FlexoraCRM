// src/components/TaskFormDialog.js
import React, { useEffect, useState } from 'react';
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

import { participantsApi, tasksApi } from '../api/resources';
import { TASK_PRIORITY } from '../labels';

/**
 * A task is usually about somebody, so the person field sits right under the
 * title rather than behind an "advanced" disclosure. When the dialog is opened
 * from a person's own page that field is filled in and locked.
 */
export default function TaskFormDialog({ open, onClose, onSaved, fixedParticipant }) {
  const [title, setTitle] = useState('');
  const [notes, setNotes] = useState('');
  const [dueOn, setDueOn] = useState('');
  const [priority, setPriority] = useState('NORMAL');
  const [person, setPerson] = useState(null);
  const [people, setPeople] = useState([]);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (!open) return;
    setTitle('');
    setNotes('');
    setDueOn('');
    setPriority('NORMAL');
    setPerson(fixedParticipant || null);
    setError(null);
  }, [open, fixedParticipant]);

  useEffect(() => {
    if (!open || fixedParticipant) return;
    participantsApi.search({})
      .then(setPeople)
      .catch(() => setPeople([]));
  }, [open, fixedParticipant]);

  const save = () => {
    if (!title.trim()) {
      setError('צריך כותרת למשימה');
      return;
    }
    setSaving(true);
    setError(null);
    tasksApi.create({
      title: title.trim(),
      notes: notes.trim() || null,
      dueOn: dueOn || null,
      priority,
      participantId: person ? person.id : null,
    })
      .then((created) => { onSaved?.(created); onClose?.(); })
      .catch(() => setError('שמירת המשימה נכשלה'))
      .finally(() => setSaving(false));
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>משימה חדשה</DialogTitle>
      <DialogContent>
        <Stack spacing={2} sx={{ mt: 1 }}>
          {error && <Alert severity="error" onClose={() => setError(null)}>{error}</Alert>}

          <TextField
            label="מה צריך לעשות"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            autoFocus
            placeholder="להתקשר לדנה אחרי המפגש"
          />

          <Autocomplete
            options={people}
            value={person}
            disabled={Boolean(fixedParticipant)}
            onChange={(event, value) => setPerson(value)}
            getOptionLabel={(option) => option.fullName || ''}
            isOptionEqualToValue={(option, value) => option.id === value.id}
            renderInput={(params) => <TextField {...params} label="קשור למשתתף" />}
          />

          <Stack direction="row" spacing={2}>
            <TextField
              label="עד מתי"
              type="date"
              value={dueOn}
              onChange={(event) => setDueOn(event.target.value)}
              InputLabelProps={{ shrink: true }}
              sx={{ flex: 1 }}
            />
            <TextField
              select
              label="דחיפות"
              value={priority}
              onChange={(event) => setPriority(event.target.value)}
              sx={{ flex: 1 }}
            >
              {Object.entries(TASK_PRIORITY).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Stack>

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
        <Button variant="contained" onClick={save} disabled={saving || !title.trim()}>
          שמירה
        </Button>
      </DialogActions>
    </Dialog>
  );
}
