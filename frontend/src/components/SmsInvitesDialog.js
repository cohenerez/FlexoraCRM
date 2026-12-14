// src/components/SmsInvitesDialog.js
import React, { useEffect, useState } from 'react';
import {
  Alert,
  AlertTitle,
  Button,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  Divider,
  Stack,
  TextField,
  Typography,
} from '@mui/material';

import { eventsApi, smsApi } from '../api/resources';
import { formatDateTime, plural } from '../labels';

const DEFAULT_TEMPLATE = 'היי {שם}, יש מפגש בתאריך {תאריך}{מיקום}. מעוניין/ת שאשמור מקום?';

// A datetime-local input wants yyyy-MM-ddTHH:mm and nothing else.
const toInputValue = (iso) => (iso ? String(iso).slice(0, 16) : '');

export default function SmsInvitesDialog({ open, onClose, event, onChanged }) {
  const [template, setTemplate] = useState(DEFAULT_TEMPLATE);
  const [sendAt, setSendAt] = useState('');
  const [configured, setConfigured] = useState(null);
  const [report, setReport] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  // Keyed on `open` alone. Depending on `event` looked harmless and was not:
  // sending calls onChanged, the page reloads the event, a new object arrives,
  // and this effect wiped the report the moment it appeared.
  useEffect(() => {
    if (!open) return;
    setTemplate(DEFAULT_TEMPLATE);
    setReport(null);
    setError(null);
    smsApi.status()
      .then((body) => setConfigured(Boolean(body.configured)))
      .catch(() => setConfigured(false));
  }, [open]);

  // The scheduled time does follow the event, so a save is reflected back.
  useEffect(() => {
    setSendAt(toInputValue(event?.invitesSendAt));
  }, [event?.invitesSendAt]);

  const saveSchedule = () => {
    setBusy(true);
    setError(null);
    eventsApi.update(event.id, { invitesSendAt: sendAt || null })
      .then(() => { onChanged?.(); onClose?.(); })
      .catch(() => setError('שמירת מועד השליחה נכשלה'))
      .finally(() => setBusy(false));
  };

  const sendNow = () => {
    setBusy(true);
    setError(null);
    smsApi.sendForEvent(event.id, template)
      .then((body) => { setReport(body); onChanged?.(); })
      .catch((err) => setError(err.status === 503
        ? 'לא מוגדר ספק SMS בשרת.'
        : 'שליחת ההודעות נכשלה.'))
      .finally(() => setBusy(false));
  };

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>הזמנות ב‑SMS</DialogTitle>
      <DialogContent>
        {configured === false && (
          <Alert severity="warning" sx={{ mb: 2 }}>
            לא מוגדר ספק SMS בשרת, ולכן אי אפשר לשלוח כרגע.
          </Alert>
        )}

        {event?.invitesSentAt && (
          <Alert severity="info" sx={{ mb: 2 }}>
            ההזמנות למפגש הזה כבר נשלחו ב{formatDateTime(event.invitesSentAt)}.
            שליחה נוספת תדלג על מי שכבר קיבל.
          </Alert>
        )}

        <TextField
          label="נוסח ההודעה"
          value={template}
          onChange={(changeEvent) => setTemplate(changeEvent.target.value)}
          multiline
          minRows={3}
          fullWidth
          helperText="אפשר להשתמש ב‑{שם}, {מפגש}, {תאריך}, {מיקום}"
        />

        <Typography variant="body2" color="text.secondary" sx={{ mt: 2 }}>
          נשלח רק למי שאישר/ה קבלת דיוור ושיש לו מספר תקין. מי שכבר קיבל הודעה
          למפגש הזה לא יקבל שוב.
        </Typography>

        {report && (
          <Alert severity="success" sx={{ mt: 2 }}>
            <AlertTitle>
              {plural(report.sent, 'נשלחה הודעה אחת', 'הודעות נשלחו')}
            </AlertTitle>
            <Typography variant="body2">
              {[
                report.failed ? `${report.failed} נכשלו` : null,
                report.skippedNoConsent ? `${report.skippedNoConsent} ללא אישור דיוור` : null,
                report.skippedNoPhone ? `${report.skippedNoPhone} ללא מספר תקין` : null,
                report.skippedAlreadySent ? `${report.skippedAlreadySent} קיבלו כבר` : null,
              ].filter(Boolean).join(' · ') || 'כל המוזמנים קיבלו הודעה.'}
            </Typography>
          </Alert>
        )}

        {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

        <Divider sx={{ my: 3 }} />

        <Typography variant="subtitle2" sx={{ mb: 1 }}>שליחה אוטומטית</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 1.5 }}>
          מועד שבו ההזמנות יישלחו מעצמן, בלי שתצטרכי לעשות דבר. השארת השדה ריק
          משאירה את השליחה בידיים שלך.
        </Typography>
        <TextField
          label="לשלוח בתאריך ובשעה"
          type="datetime-local"
          value={sendAt}
          onChange={(changeEvent) => setSendAt(changeEvent.target.value)}
          InputLabelProps={{ shrink: true }}
          fullWidth
        />
      </DialogContent>

      <DialogActions sx={{ px: 3, pb: 2 }}>
        <Button onClick={onClose} disabled={busy}>סגירה</Button>
        <Stack direction="row" spacing={1} sx={{ flexGrow: 1 }} justifyContent="flex-end">
          <Button onClick={saveSchedule} disabled={busy}>שמירת מועד</Button>
          <Button variant="contained" onClick={sendNow} disabled={busy || configured === false}>
            שליחה עכשיו
          </Button>
        </Stack>
      </DialogActions>
    </Dialog>
  );
}
