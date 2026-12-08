// src/components/ChangePasswordDialog.js
import React, { useState } from 'react';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Stack,
  TextField,
} from '@mui/material';

import { ApiError, apiFetch } from '../api/client';

const MIN_LENGTH = 10;

export default function ChangePasswordDialog({ open, onClose }) {
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  const reset = () => {
    setCurrentPassword('');
    setNewPassword('');
    setConfirmPassword('');
    setError(null);
    setDone(false);
  };

  const handleClose = () => {
    reset();
    onClose();
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError(null);

    if (newPassword.length < MIN_LENGTH) {
      setError(`הסיסמה החדשה חייבת להכיל לפחות ${MIN_LENGTH} תווים`);
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('אישור הסיסמה אינו תואם');
      return;
    }

    setBusy(true);
    try {
      await apiFetch('/api/auth/password', {
        method: 'POST',
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      setDone(true);
    } catch (err) {
      if (err instanceof ApiError && err.status === 403) {
        setError('הסיסמה הנוכחית שגויה');
      } else if (err instanceof ApiError && err.status === 400) {
        setError(`הסיסמה החדשה חייבת להכיל לפחות ${MIN_LENGTH} תווים`);
      } else {
        setError('שינוי הסיסמה נכשל. נסה שוב.');
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <Dialog open={open} onClose={handleClose} fullWidth maxWidth="xs">
      <form onSubmit={handleSubmit}>
        <DialogTitle>שינוי סיסמה</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {error && <Alert severity="error">{error}</Alert>}
            {done && <Alert severity="success">הסיסמה שונתה בהצלחה</Alert>}

            {!done && (
              <>
                <TextField
                  label="סיסמה נוכחית"
                  type="password"
                  value={currentPassword}
                  onChange={(e) => setCurrentPassword(e.target.value)}
                  autoComplete="current-password"
                  required
                  fullWidth
                />
                <TextField
                  label="סיסמה חדשה"
                  type="password"
                  value={newPassword}
                  onChange={(e) => setNewPassword(e.target.value)}
                  autoComplete="new-password"
                  helperText={`לפחות ${MIN_LENGTH} תווים`}
                  required
                  fullWidth
                />
                <TextField
                  label="אישור סיסמה חדשה"
                  type="password"
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  autoComplete="new-password"
                  required
                  fullWidth
                />
              </>
            )}
          </Stack>
        </DialogContent>
        <DialogActions sx={{ px: 3, pb: 2 }}>
          <Button onClick={handleClose}>{done ? 'סגירה' : 'ביטול'}</Button>
          {!done && (
            <Button type="submit" variant="contained" disabled={busy}>
              {busy ? 'שומר…' : 'שמירה'}
            </Button>
          )}
        </DialogActions>
      </form>
    </Dialog>
  );
}
