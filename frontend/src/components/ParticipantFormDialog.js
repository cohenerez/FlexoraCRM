// src/components/ParticipantFormDialog.js
import React, { useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Checkbox,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  FormControlLabel,
  Grid,
  MenuItem,
  TextField,
  Typography,
} from '@mui/material';

import { participantsApi } from '../api/resources';
import { GENDER, PARTICIPANT_SOURCE, PARTICIPANT_STATUS } from '../labels';

const BLANK = {
  firstName: '',
  lastName: '',
  phone: '',
  email: '',
  gender: '',
  birthDate: '',
  city: '',
  status: 'LEAD',
  source: 'MANUAL',
  notes: '',
  marketingConsent: false,
  preferences: { preferredGender: '', ageMin: '', ageMax: '', areas: '' },
};

/** Empty strings must not be sent as values; the API treats null as "leave alone". */
const clean = (value) => (value === '' ? null : value);

export default function ParticipantFormDialog({ open, onClose, participant, onSaved }) {
  const [form, setForm] = useState(BLANK);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const editing = Boolean(participant?.id);

  useEffect(() => {
    if (!open) return;
    setError(null);
    setForm(participant ? {
      ...BLANK,
      ...participant,
      email: participant.email ?? '',
      lastName: participant.lastName ?? '',
      city: participant.city ?? '',
      notes: participant.notes ?? '',
      birthDate: participant.birthDate ?? '',
      preferences: {
        preferredGender: participant.preferences?.preferredGender ?? '',
        ageMin: participant.preferences?.ageMin ?? '',
        ageMax: participant.preferences?.ageMax ?? '',
        areas: participant.preferences?.areas ?? '',
      },
    } : BLANK);
  }, [open, participant]);

  const set = (field) => (event) =>
    setForm((prev) => ({ ...prev, [field]: event.target.value }));

  const setPref = (field) => (event) =>
    setForm((prev) => ({ ...prev, preferences: { ...prev.preferences, [field]: event.target.value } }));

  const handleSave = async () => {
    setSaving(true);
    setError(null);
    const payload = {
      firstName: form.firstName,
      lastName: clean(form.lastName),
      phone: form.phone,
      email: clean(form.email),
      gender: clean(form.gender),
      birthDate: clean(form.birthDate),
      city: clean(form.city),
      status: form.status,
      source: form.source,
      notes: clean(form.notes),
      marketingConsent: form.marketingConsent,
      preferences: {
        preferredGender: clean(form.preferences.preferredGender),
        ageMin: clean(form.preferences.ageMin),
        ageMax: clean(form.preferences.ageMax),
        areas: clean(form.preferences.areas),
      },
    };
    try {
      if (editing) {
        await participantsApi.update(participant.id, payload);
      } else {
        await participantsApi.create(payload);
      }
      onSaved();
      onClose();
    } catch (err) {
      if (err.status === 409) {
        setError('כבר קיים משתתף עם מספר הטלפון הזה');
      } else if (err.status === 400) {
        setError('חסרים שדות חובה: שם פרטי, טלפון ומגדר');
      } else {
        setError('השמירה נכשלה');
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>{editing ? 'עריכת משתתף' : 'משתתף חדש'}</DialogTitle>
      <DialogContent>
        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <Grid container spacing={2} sx={{ mt: 0 }}>
          <Grid size={6}>
            <TextField label="שם פרטי" value={form.firstName} onChange={set('firstName')} required fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField label="שם משפחה" value={form.lastName} onChange={set('lastName')} fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField label="טלפון" value={form.phone} onChange={set('phone')} required fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField label="מייל" value={form.email} onChange={set('email')} fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField select label="מגדר" value={form.gender} onChange={set('gender')} required fullWidth size="small">
              {Object.entries(GENDER).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={6}>
            <TextField
              label="תאריך לידה"
              type="date"
              value={form.birthDate}
              onChange={set('birthDate')}
              fullWidth
              size="small"
              slotProps={{ inputLabel: { shrink: true } }}
            />
          </Grid>
          <Grid size={6}>
            <TextField label="עיר" value={form.city} onChange={set('city')} fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField select label="סטטוס" value={form.status} onChange={set('status')} fullWidth size="small">
              {Object.entries(PARTICIPANT_STATUS).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={6}>
            <TextField select label="מקור" value={form.source} onChange={set('source')} fullWidth size="small">
              {Object.entries(PARTICIPANT_SOURCE).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Grid>

          <Grid size={12}>
            <Divider sx={{ my: 1 }} />
            <Typography variant="subtitle2" color="text.secondary">מה מחפש/ת</Typography>
          </Grid>

          <Grid size={4}>
            <TextField select label="מגדר מועדף" value={form.preferences.preferredGender} onChange={setPref('preferredGender')} fullWidth size="small">
              <MenuItem value="">ללא העדפה</MenuItem>
              {Object.entries(GENDER).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={4}>
            <TextField label="מגיל" type="number" value={form.preferences.ageMin} onChange={setPref('ageMin')} fullWidth size="small" />
          </Grid>
          <Grid size={4}>
            <TextField label="עד גיל" type="number" value={form.preferences.ageMax} onChange={setPref('ageMax')} fullWidth size="small" />
          </Grid>
          <Grid size={12}>
            <TextField label="אזורים" value={form.preferences.areas} onChange={setPref('areas')} fullWidth size="small" placeholder="מרכז, שפלה" />
          </Grid>

          <Grid size={12}>
            <TextField label="הערות" value={form.notes} onChange={set('notes')} fullWidth size="small" multiline rows={2} />
          </Grid>
          <Grid size={12}>
            <FormControlLabel
              control={
                <Checkbox
                  checked={form.marketingConsent}
                  onChange={(e) => setForm((prev) => ({ ...prev, marketingConsent: e.target.checked }))}
                />
              }
              label="אישר/ה קבלת הודעות"
            />
          </Grid>
        </Grid>
      </DialogContent>
      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose}>ביטול</Button>
        <Button variant="contained" onClick={handleSave} disabled={saving}>
          {saving ? 'שומר…' : 'שמירה'}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
