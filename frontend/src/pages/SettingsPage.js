// src/pages/SettingsPage.js
//
// The only screen that lets a non-technical user connect a Google account.
// It never asks the backend what it *wants* to do - it renders what the
// backend says was actually granted, so a permission unticked on Google's
// consent screen shows up here as a disabled feature instead of a button
// that fails when pressed.
import React, { useCallback, useEffect, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Divider,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import { useSearchParams } from 'react-router-dom';

import { googleApi, mailApi } from '../api/resources';
import PageHeader from '../components/PageHeader';
import RefreshBar from '../components/RefreshBar';
import { formatDateTime } from '../labels';

const CAPABILITIES = [
  { key: 'mailSend', label: 'שליחת מייל' },
  { key: 'fileWrite', label: 'שמירת קבצים' },
  { key: 'fileRead', label: 'קריאת קבצים' },
  { key: 'mailRead', label: 'קריאת תיבת המייל' },
];

// The callback redirects back here with ?google=<outcome>.
const RETURN_NOTICE = {
  connected: { severity: 'success', text: 'חשבון הגוגל חובר בהצלחה.' },
  denied: { severity: 'warning', text: 'החיבור בוטל במסך ההסכמה של גוגל.' },
  invalid: { severity: 'error', text: 'גוגל החזיר תשובה חסרה. כדאי לנסות לחבר שוב.' },
};

export default function SettingsPage() {
  const [status, setStatus] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);
  const [searchParams, setSearchParams] = useSearchParams();

  const load = useCallback(() => {
    setLoading(true);
    googleApi.status()
      .then((body) => { setStatus(body); setError(null); })
      .catch(() => setError('טעינת מצב החיבור נכשלה'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(); }, [load]);

  // Show the outcome of the consent screen once, then drop the parameter so a
  // refresh does not repeat a message about something that already happened.
  useEffect(() => {
    const outcome = searchParams.get('google');
    if (!outcome) return;
    setNotice(RETURN_NOTICE[outcome] || null);
    searchParams.delete('google');
    setSearchParams(searchParams, { replace: true });
  }, [searchParams, setSearchParams]);

  const connect = () => {
    setBusy(true);
    setNotice(null);
    googleApi.connect()
      .then(({ url }) => { window.location.assign(url); })
      .catch((err) => {
        setBusy(false);
        setNotice({
          severity: 'error',
          text: err.status === 503
            ? 'פרטי החיבור לגוגל לא מוגדרים בשרת.'
            : 'פתיחת מסך ההסכמה של גוגל נכשלה.',
        });
      });
  };

  const disconnect = () => {
    setBusy(true);
    setNotice(null);
    googleApi.disconnect()
      .then(() => setNotice({ severity: 'info', text: 'החיבור נותק.' }))
      .catch(() => setNotice({ severity: 'error', text: 'ניתוק החיבור נכשל.' }))
      .finally(() => { setBusy(false); load(); });
  };

  const sendTest = () => {
    setBusy(true);
    setNotice(null);
    mailApi.send(
      [status.googleEmail],
      'בדיקת חיבור - Flexora CRM',
      'אם ההודעה הזו הגיעה, שליחת המיילים מהמערכת עובדת.',
    )
      .then(() => setNotice({
        severity: 'success',
        text: `נשלח מייל בדיקה אל ${status.googleEmail}.`,
      }))
      .catch((err) => setNotice({
        severity: 'error',
        text: err.status === 403
          ? 'חסרה הרשאת שליחת מייל בחיבור הקיים. כדאי לנתק ולחבר מחדש.'
          : 'שליחת מייל הבדיקה נכשלה.',
      }))
      .finally(() => setBusy(false));
  };

  if (error) {
    return (
      <Box>
        <Alert severity="error" action={<Button size="small" onClick={load}>נסי שוב</Button>}>
          {error}
        </Alert>
      </Box>
    );
  }

  // Rendered even before the first answer: the card shows its frame and
  // fills in, rather than the screen being replaced by a spinner.
  const connected = Boolean(status?.connected);
  const capabilities = status?.capabilities || {};

  return (
    <Box sx={{ maxWidth: 760 }}>
      <PageHeader title="הגדרות" subtitle="חיבורים חיצוניים של המערכת" />

      <RefreshBar active={loading} />

      {notice && (
        <Alert severity={notice.severity} sx={{ mb: 2 }} onClose={() => setNotice(null)}>
          {notice.text}
        </Alert>
      )}

      <Paper variant="outlined" sx={{ p: 3.5 }}>
        <Typography variant="h6">חשבון גוגל</Typography>
        <Typography variant="body2" color="text.secondary" sx={{ mt: 0.5 }}>
          חיבור חשבון גוגל מאפשר למערכת לשלוח מיילים ולשמור קבצים בדרייב.
        </Typography>

        {!status?.configured && (
          <Alert severity="warning" sx={{ mt: 2 }}>
            פרטי החיבור לגוגל לא מוגדרים בשרת, ולכן לא ניתן לחבר חשבון כרגע.
          </Alert>
        )}

        <Divider sx={{ my: 2 }} />

        {connected ? (
          <Stack spacing={2}>
            <Box>
              <Typography variant="body2" color="text.secondary">חשבון מחובר</Typography>
              <Typography variant="body1">{status.googleEmail || '—'}</Typography>
            </Box>

            <Box>
              <Typography variant="body2" color="text.secondary">חובר בתאריך</Typography>
              <Typography variant="body1">{formatDateTime(status.connectedAt)}</Typography>
            </Box>

            <Box>
              <Typography variant="body2" color="text.secondary" sx={{ mb: 1 }}>
                הרשאות שאושרו
              </Typography>
              <Stack direction="row" spacing={1} useFlexGap flexWrap="wrap">
                {CAPABILITIES.map(({ key, label: text }) => (
                  <Chip
                    key={key}
                    size="small"
                    label={text}
                    color={capabilities[key] ? 'success' : 'default'}
                    variant={capabilities[key] ? 'filled' : 'outlined'}
                  />
                ))}
              </Stack>
            </Box>

            <Stack direction="row" spacing={1}>
              <Button
                variant="outlined"
                disabled={busy || !capabilities.mailSend || !status.googleEmail}
                onClick={sendTest}
              >
                שליחת מייל בדיקה
              </Button>
              <Button color="error" disabled={busy} onClick={disconnect}>
                ניתוק
              </Button>
            </Stack>
          </Stack>
        ) : (
          <Stack spacing={2} alignItems="flex-start">
            <Typography variant="body2">אין חשבון גוגל מחובר.</Typography>
            <Button
              variant="contained"
              disabled={busy || !status?.configured}
              onClick={connect}
            >
              חיבור חשבון גוגל
            </Button>
          </Stack>
        )}
      </Paper>
    </Box>
  );
}
