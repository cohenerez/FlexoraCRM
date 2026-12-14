// src/components/BulkWhatsAppDialog.js
import React, { useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Button,
  Chip,
  Dialog,
  DialogActions,
  DialogContent,
  DialogTitle,
  LinearProgress,
  Stack,
  TextField,
  Typography,
} from '@mui/material';
import CheckCircleIcon from '@mui/icons-material/CheckCircle';

import Person from './Person';
import WhatsAppButton from './WhatsAppButton';
import { formatDateTime } from '../labels';
import { toInternational } from '../whatsapp';
import { tokens } from '../theme';

const PLACEHOLDERS = [
  { token: '{שם}', label: 'שם המשתתף' },
  { token: '{מפגש}', label: 'שם המפגש' },
  { token: '{תאריך}', label: 'מועד' },
  { token: '{מיקום}', label: 'מיקום' },
];

const DEFAULT_TEMPLATE = `היי {שם}, מה שלומך?
יש לי מפגש בתאריך {תאריך} ב{מיקום} שאני חושבת שיתאים לך.
מעוניין/ת שאשמור מקום?`;

function fill(template, guest, event) {
  return template
    .replaceAll('{שם}', guest.participantName || '')
    .replaceAll('{מפגש}', event?.title || '')
    .replaceAll('{תאריך}', formatDateTime(event?.startsAt) || '')
    .replaceAll('{מיקום}', event?.location || '');
}

/**
 * Sending the same invitation to a whole guest list, one message at a time.
 *
 * There is no bulk send to be had: WhatsApp will not take a list, and the
 * libraries that pretend otherwise risk the number. So this is a queue -
 * one template, filled with each person's own details, and a button per row.
 * Efrat works down the list and the dialog keeps count.
 *
 * That shape is also the lawful one. Each message is written and sent by her
 * to one person, which is a personal message rather than a mailshot; the
 * consent flag is shown beside anyone who has not agreed to be contacted, and
 * she decides.
 */
export default function BulkWhatsAppDialog({ open, onClose, guests = [], event }) {
  const [template, setTemplate] = useState(DEFAULT_TEMPLATE);
  const [sent, setSent] = useState(() => new Set());

  useEffect(() => {
    if (open) {
      setTemplate(DEFAULT_TEMPLATE);
      setSent(new Set());
    }
  }, [open]);

  // Reachable guests only: a row whose number cannot be dialled is a row that
  // cannot do anything.
  const reachable = useMemo(
    () => guests.filter((guest) => toInternational(guest.participantPhone)),
    [guests],
  );
  const unreachable = guests.length - reachable.length;

  // Not yet messaged first, so the list empties as she goes.
  const ordered = useMemo(() => {
    const pending = reachable.filter((guest) => !sent.has(guest.id));
    const done = reachable.filter((guest) => sent.has(guest.id));
    return [...pending, ...done];
  }, [reachable, sent]);

  const markSent = (guest) => setSent((prev) => new Set(prev).add(guest.id));

  const progress = reachable.length ? (sent.size / reachable.length) * 100 : 0;

  return (
    <Dialog open={open} onClose={onClose} fullWidth maxWidth="sm">
      <DialogTitle>שליחת הזמנות</DialogTitle>
      <DialogContent>
        <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
          כל הודעה נפתחת בוואטסאפ עם השם של המוזמן, ואפשר לערוך אותה לפני השליחה.
        </Typography>

        <TextField
          label="נוסח ההודעה"
          value={template}
          onChange={(changeEvent) => setTemplate(changeEvent.target.value)}
          multiline
          minRows={4}
          fullWidth
          sx={{ mb: 1 }}
        />

        <Stack direction="row" spacing={0.75} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
          {PLACEHOLDERS.map((item) => (
            <Chip
              key={item.token}
              size="small"
              variant="outlined"
              label={item.token}
              title={item.label}
              onClick={() => setTemplate((prev) => `${prev}${item.token}`)}
            />
          ))}
        </Stack>

        {unreachable > 0 && (
          <Alert severity="info" sx={{ mb: 2 }}>
            {unreachable === 1
              ? 'מוזמן אחד ללא מספר תקין ואינו מופיע כאן.'
              : `${unreachable} מוזמנים ללא מספר תקין ואינם מופיעים כאן.`}
          </Alert>
        )}

        <Stack direction="row" alignItems="center" spacing={2} sx={{ mb: 1 }}>
          <Typography variant="body2" sx={{ fontWeight: 500 }}>
            נשלחו {sent.size} מתוך {reachable.length}
          </Typography>
          <Box sx={{ flexGrow: 1 }}>
            <LinearProgress variant="determinate" value={progress} />
          </Box>
        </Stack>

        <Stack divider={<Box sx={{ borderBottom: `1px solid ${tokens.line}` }} />}>
          {ordered.map((guest) => {
            const done = sent.has(guest.id);
            return (
              <Stack
                key={guest.id}
                direction="row"
                spacing={1.5}
                alignItems="center"
                sx={{ py: 1.25, opacity: done ? 0.55 : 1 }}
              >
                <Person
                  name={guest.participantName}
                  detail={guest.participantCity}
                  bold={!done}
                />

                {!guest.participantMarketingConsent && (
                  <Chip size="small" variant="outlined" color="warning" label="ללא אישור דיוור" />
                )}

                <Box sx={{ flexGrow: 1 }} />

                {done ? (
                  <Chip
                    size="small"
                    icon={<CheckCircleIcon />}
                    label="נשלח"
                    color="success"
                    variant="outlined"
                  />
                ) : (
                  <WhatsAppButton
                    phone={guest.participantPhone}
                    label="שליחה"
                    text={fill(template, guest, event)}
                    onClick={() => markSent(guest)}
                  />
                )}
              </Stack>
            );
          })}
        </Stack>
      </DialogContent>
      <DialogActions>
        <Button onClick={onClose}>סגירה</Button>
      </DialogActions>
    </Dialog>
  );
}
