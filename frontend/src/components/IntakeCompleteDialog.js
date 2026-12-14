// src/components/IntakeCompleteDialog.js
import React, { useEffect, useState } from 'react';
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  MenuItem,
  Stack,
  TextField,
} from '@mui/material';

import { GENDER } from '../labels';

const EMPTY = { firstName: '', lastName: '', phone: '', email: '', gender: '', city: '' };

/**
 * Fills the gaps a lead form left.
 *
 * A Meta lead form usually asks for a name, a phone and an email and nothing
 * else, while a participant record needs a gender. Rather than loosen the
 * record or guess, the missing fields are asked for here - and only the
 * missing ones, so a complete lead never opens this at all.
 */
export default function IntakeCompleteDialog({ open, submission, onCancel, onConfirm }) {
  const [form, setForm] = useState(EMPTY);

  useEffect(() => {
    if (!open || !submission) return;
    setForm({
      firstName: submission.firstName || '',
      lastName: submission.lastName || '',
      phone: submission.phone || submission.phoneRaw || '',
      email: submission.email || '',
      gender: submission.gender || '',
      city: submission.city || '',
    });
  }, [open, submission]);

  if (!submission) return null;

  const set = (key) => (event) => setForm((f) => ({ ...f, [key]: event.target.value }));
  const ready = form.firstName.trim() && form.phone.trim() && form.gender;

  return (
    <Dialog open={open} onClose={onCancel} maxWidth="xs" fullWidth>
      <DialogTitle>השלמת פרטים</DialogTitle>

      <DialogContent>
        <Stack spacing={2} sx={{ pt: 0.5 }}>
          <DialogContentText variant="caption">
            הטופס לא כלל את כל מה שדרוש לכרטיס משתתפת. מה שחסר מסומן, והשאר הגיע כמו שהוא.
          </DialogContentText>

          <TextField label="שם פרטי" value={form.firstName} onChange={set('firstName')}
                     required error={!form.firstName.trim()} fullWidth />
          <TextField label="שם משפחה" value={form.lastName} onChange={set('lastName')} fullWidth />
          <TextField label="טלפון" value={form.phone} onChange={set('phone')}
                     required error={!form.phone.trim()}
                     helperText="מספר ישראלי, עם או בלי מקפים" fullWidth />
          <TextField select label="מגדר" value={form.gender} onChange={set('gender')}
                     required error={!form.gender} fullWidth>
            {Object.entries(GENDER).map(([key, text]) => (
              <MenuItem key={key} value={key}>{text}</MenuItem>
            ))}
          </TextField>
          <TextField label="מייל" value={form.email} onChange={set('email')} fullWidth />
          <TextField label="עיר" value={form.city} onChange={set('city')} fullWidth />
        </Stack>
      </DialogContent>

      <DialogActions>
        <Button color="inherit" onClick={onCancel}>ביטול</Button>
        <Button variant="contained" disabled={!ready} onClick={() => onConfirm(form)}>
          צירוף למאגר
        </Button>
      </DialogActions>
    </Dialog>
  );
}
