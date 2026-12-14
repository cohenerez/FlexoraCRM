// src/components/PairingMetDialog.js
import React, { useEffect, useState } from 'react';
import {
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogContentText,
  DialogTitle,
  Stack,
  TextField,
} from '@mui/material';

import Person from './Person';
import { PAIRING_STATUS } from '../labels';

// Local calendar date, not UTC: toISOString() would hand back yesterday for
// anyone working in the evening.
// The native date field renders in the browser's locale, so a machine set to
// English shows 12/10 for the tenth of December. The date is echoed back in
// words underneath, where it cannot be read two ways.
const LONG_DATE = new Intl.DateTimeFormat('he-IL', {
  weekday: 'long', day: 'numeric', month: 'long', year: 'numeric',
});

function spellOut(value) {
  const parts = String(value || '').split('-').map(Number);
  if (parts.length !== 3 || parts.some(Number.isNaN)) return null;
  const date = new Date(parts[0], parts[1] - 1, parts[2]);
  if (Number.isNaN(date.getTime())) return null;
  return LONG_DATE.format(date);
}

function today() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

/**
 * When a couple is moved to a stage that says they met, this asks when.
 *
 * It is one click of friction and it buys something real: a closed pairing
 * with no date looks, to the rest of the system, like two people who never
 * met - so they can be suggested to each other again later. The date is what
 * survives the pairing being closed.
 *
 * Skipping is always allowed. Efrat does not always know the date, and a
 * dialog that will not let you past is worse than a missing field.
 */
export default function PairingMetDialog({ open, pairing, nextStatus, onCancel, onConfirm }) {
  const [date, setDate] = useState(today);

  useEffect(() => {
    if (open) setDate(today());
  }, [open]);

  if (!pairing) return null;

  return (
    <Dialog open={open} onClose={onCancel} maxWidth="xs" fullWidth>
      <DialogTitle>מתי נפגשו?</DialogTitle>

      <DialogContent>
        <Stack spacing={2} sx={{ pt: 0.5 }}>
          <Stack spacing={1}>
            <Person name={pairing.participantAName} detail={pairing.participantACity} />
            <Person name={pairing.participantBName} detail={pairing.participantBCity} />
          </Stack>

          <TextField
            type="date"
            label="תאריך המפגש"
            value={date}
            onChange={(event) => setDate(event.target.value)}
            slotProps={{
              inputLabel: { shrink: true },
              htmlInput: { max: today() },
            }}
            fullWidth
            helperText={spellOut(date) || ' '}
          />

          <DialogContentText variant="caption" sx={{ mt: -1 }}>
            התאריך נשמר כדי שהמערכת תזכור שהם נפגשו גם אחרי שהשידוך יסתיים, ולא תציע
            אותם זה לזה שוב.
          </DialogContentText>
        </Stack>
      </DialogContent>

      <DialogActions>
        <Button color="inherit" onClick={() => onConfirm(null)}>
          דילוג
        </Button>
        <Button variant="contained" disabled={!date} onClick={() => onConfirm(date)}>
          {`שמירה כ${PAIRING_STATUS[nextStatus] || ''}`}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
