// src/components/EventFormDialog.js
import React, { useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Grid,
  MenuItem,
  TextField,
} from '@mui/material';

import { eventsApi } from '../api/resources';
import { EVENT_STATUS } from '../labels';

const BLANK = {
  title: '',
  startsAt: '',
  location: '',
  capacity: '',
  targetAgeMin: '',
  targetAgeMax: '',
  price: '',
  status: 'DRAFT',
  notes: '',
};

const clean = (value) => (value === '' ? null : value);

// The API speaks ISO local date-time; the native input omits the seconds.
const toInput = (iso) => (iso ? iso.slice(0, 16) : '');

export default function EventFormDialog({ open, onClose, event, onSaved }) {
  const [form, setForm] = useState(BLANK);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const editing = Boolean(event?.id);

  useEffect(() => {
    if (!open) return;
    setError(null);
    setForm(event ? {
      ...BLANK,
      ...event,
      startsAt: toInput(event.startsAt),
      location: event.location ?? '',
      capacity: event.capacity ?? '',
      targetAgeMin: event.targetAgeMin ?? '',
      targetAgeMax: event.targetAgeMax ?? '',
      price: event.price ?? '',
      notes: event.notes ?? '',
    } : BLANK);
  }, [open, event]);

  const set = (field) => (e) => setForm((prev) => ({ ...prev, [field]: e.target.value }));

  const handleSave = async () => {
    setSaving(true);
    setError(null);
    const payload = {
      title: form.title,
      startsAt: clean(form.startsAt),
      location: clean(form.location),
      capacity: clean(form.capacity),
      targetAgeMin: clean(form.targetAgeMin),
      targetAgeMax: clean(form.targetAgeMax),
      price: clean(form.price),
      status: form.status,
      notes: clean(form.notes),
    };
    try {
      if (editing) {
        await eventsApi.update(event.id, payload);
      } else {
        await eventsApi.create(payload);
      }
      onSaved();
      onClose();
    } catch (err) {
      setError(err.status === 400 ? 'חסרים שדות חובה: שם המפגש ומועד' : 'השמירה נכשלה');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>{editing ? 'עריכת מפגש' : 'מפגש חדש'}</DialogTitle>
      <DialogContent>
        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
        <Grid container spacing={2} sx={{ mt: 0 }}>
          <Grid size={12}>
            <TextField label="שם המפגש" value={form.title} onChange={set('title')} required fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField
              label="מועד"
              type="datetime-local"
              value={form.startsAt}
              onChange={set('startsAt')}
              required
              fullWidth
              size="small"
              slotProps={{ inputLabel: { shrink: true } }}
            />
          </Grid>
          <Grid size={6}>
            <TextField select label="סטטוס" value={form.status} onChange={set('status')} fullWidth size="small">
              {Object.entries(EVENT_STATUS).map(([key, text]) => (
                <MenuItem key={key} value={key}>{text}</MenuItem>
              ))}
            </TextField>
          </Grid>
          <Grid size={12}>
            <TextField label="מיקום" value={form.location} onChange={set('location')} fullWidth size="small" />
          </Grid>
          <Grid size={4}>
            <TextField label="קיבולת" type="number" value={form.capacity} onChange={set('capacity')} fullWidth size="small" />
          </Grid>
          <Grid size={4}>
            <TextField label="גיל יעד מ-" type="number" value={form.targetAgeMin} onChange={set('targetAgeMin')} fullWidth size="small" />
          </Grid>
          <Grid size={4}>
            <TextField label="גיל יעד עד" type="number" value={form.targetAgeMax} onChange={set('targetAgeMax')} fullWidth size="small" />
          </Grid>
          <Grid size={6}>
            <TextField label="מחיר" type="number" value={form.price} onChange={set('price')} fullWidth size="small" />
          </Grid>
          <Grid size={12}>
            <TextField label="הערות" value={form.notes} onChange={set('notes')} fullWidth size="small" multiline rows={2} />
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
