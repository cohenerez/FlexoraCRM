// src/components/PairingShareDialog.js
import React, { useEffect, useState } from 'react';
import {
  Alert,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  Stack,
  TextField,
} from '@mui/material';

import { pairingsApi } from '../api/resources';
import Person from './Person';
import WhatsAppButton from './WhatsAppButton';
import { messages } from '../whatsapp';

/**
 * Passing each side the other's details.
 *
 * Two separate messages on purpose: there is one for each person, each
 * carrying the other's number, and Efrat sends them one at a time. Opening two
 * WhatsApp windows at once would be blocked by the browser anyway, and more to
 * the point this is a moment worth doing deliberately - it is the first time
 * two strangers get each other's phone number.
 *
 * The date is recorded on the server when the dialog is confirmed, which is
 * what the pairing's detailsSharedAt column is for.
 */
export default function PairingShareDialog({ open, onClose, onShared, pairing }) {
  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(null);

  useEffect(() => {
    if (open) {
      setNote('');
      setError(null);
    }
  }, [open]);

  if (!pairing) return null;

  const sides = [
    {
      key: 'a',
      name: pairing.participantAName,
      phone: pairing.participantAPhone,
      city: pairing.participantACity,
      otherName: pairing.participantBName,
      otherPhone: pairing.participantBPhone,
    },
    {
      key: 'b',
      name: pairing.participantBName,
      phone: pairing.participantBPhone,
      city: pairing.participantBCity,
      otherName: pairing.participantAName,
      otherPhone: pairing.participantAPhone,
    },
  ];

  const confirm = () => {
    setSaving(true);
    setError(null);
    pairingsApi.shareDetails(pairing.id)
      .then(() => { onShared?.(); onClose?.(); })
      .catch(() => setError('רישום העברת הפרטים נכשל'))
      .finally(() => setSaving(false));
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>העברת פרטים</DialogTitle>
      <DialogContent>
        <DialogContentText variant="body2" sx={{ mb: 2 }}>
          כל צד מקבל הודעה נפרדת עם הפרטים של הצד השני. ההודעה נפתחת בוואטסאפ
          ואפשר לערוך אותה לפני השליחה.
        </DialogContentText>

        {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}

        <TextField
          label="משפט אישי להוסיף לשתי ההודעות"
          value={note}
          onChange={(event) => setNote(event.target.value)}
          fullWidth
          size="small"
          sx={{ mb: 2 }}
        />

        <Stack spacing={1.5}>
          {sides.map((side) => (
            <Stack
              key={side.key}
              direction="row"
              spacing={2}
              alignItems="center"
              sx={{ p: 1.5, border: 1, borderColor: 'divider', borderRadius: 2 }}
            >
              <Person name={side.name} detail={side.city} />
              <div style={{ flexGrow: 1 }} />
              <WhatsAppButton
                phone={side.phone}
                label={`הודעה ל${side.name}`}
                text={messages.introduce(side.name, side.otherName, side.otherPhone, note.trim())}
              />
            </Stack>
          ))}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose} disabled={saving}>סגירה</Button>
        <Button variant="contained" onClick={confirm} disabled={saving}>
          שלחתי לשניהם
        </Button>
      </DialogActions>
    </Dialog>
  );
}
