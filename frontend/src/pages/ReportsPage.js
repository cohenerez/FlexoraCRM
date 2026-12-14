// src/pages/ReportsPage.js
import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Box,
  Paper,
  Stack,
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableRow,
  Typography,
} from '@mui/material';

import { eventsApi, pairingsApi, participantsApi } from '../api/resources';
import PageHeader from '../components/PageHeader';
import RefreshBar from '../components/RefreshBar';
import { AgePyramid, BarList, Funnel } from '../components/ReportCharts';
import useIsPhone from '../hooks/useIsPhone';
import { formatDate, ltr } from '../labels';
import { tokens } from '../theme';

const AGE_BANDS = [
  [18, 24], [25, 29], [30, 34], [35, 39],
  [40, 44], [45, 49], [50, 54], [55, 120],
];

const bandLabel = ([from, to]) => (to >= 120 ? `${from}+` : `${from}-${to}`);

const number = (value) => ltr(new Intl.NumberFormat('he-IL').format(value));

// Intl's currency style wraps the sign in its own direction marks, which
// fight the LTR isolate around the digits and land the shekel in odd places.
// The number is isolated and the sign is plain Hebrew text beside it.
const shekels = (value) => `${number(Math.round(value || 0))} \u20AA`;

function Section({ title, note, children }) {
  return (
    <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
      <Typography variant="subtitle1" sx={{ fontWeight: 600, color: tokens.ink }}>
        {title}
      </Typography>
      {note && (
        <Typography variant="caption" sx={{ display: 'block', color: tokens.inkMuted, mt: 0.25, mb: 2 }}>
          {note}
        </Typography>
      )}
      <Box sx={{ mt: note ? 0 : 2 }}>{children}</Box>
    </Paper>
  );
}

function Figure({ value, label }) {
  return (
    <Box sx={{ flex: 1, minWidth: 110 }}>
      <Typography sx={{ fontSize: '1.75rem', fontWeight: 600, color: tokens.ink, lineHeight: 1.1 }}>
        {value}
      </Typography>
      <Typography variant="caption" sx={{ color: tokens.inkMuted }}>{label}</Typography>
    </Box>
  );
}

export default function ReportsPage() {
  const isPhone = useIsPhone();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    Promise.all([participantsApi.search({}), eventsApi.list(), pairingsApi.list({})])
      .then(([participants, events, pairings]) => {
        setData({ participants, events, pairings });
        setError(null);
      })
      .catch(() => setError('טעינת הדוחות נכשלה'))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => { load(); }, [load]);

  const report = useMemo(() => {
    if (!data) return null;
    const { participants, events, pairings } = data;
    const now = new Date();

    // The pool she can actually match from - leads and paused people would
    // make every ratio on this page look better than it is.
    const active = participants.filter((p) => p.status === 'ACTIVE');

    const buckets = AGE_BANDS.map((band) => ({
      label: bandLabel(band),
      right: active.filter((p) => p.gender === 'FEMALE' && p.age >= band[0] && p.age <= band[1]).length,
      left: active.filter((p) => p.gender === 'MALE' && p.age >= band[0] && p.age <= band[1]).length,
    }));
    const placed = buckets.reduce((sum, b) => sum + b.left + b.right, 0);
    const unknownAge = active.filter((p) => p.gender === 'FEMALE' || p.gender === 'MALE').length - placed;

    const held = events
      .filter((event) => event.status !== 'CANCELLED' && event.startsAt && new Date(event.startsAt) < now)
      .sort((a, b) => String(b.startsAt).localeCompare(String(a.startsAt)));

    const occupancy = held.slice(0, 8).map((event) => ({
      key: event.id,
      label: event.title,
      value: Number(event.attendedCount || 0),
      total: Number(event.capacity || 0),
      valueText: `${number(event.attendedCount || 0)} / ${number(event.capacity || 0)}`,
      hint: `${event.title} · ${formatDate(event.startsAt)}`,
    }));

    // Only facts that survive: a pairing that closed after meeting still has
    // its date, so "met" stays true. "Continuing" does not survive closing,
    // which is why it is not a step here.
    const sharedDetails = pairings.filter((p) => p.detailsSharedAt).length;
    const met = pairings.filter((p) => (
      p.status === 'MET' || p.status === 'CONTINUING' || p.metOn
    )).length;

    const revenue = held.reduce((sum, event) => (
      sum + Number(event.price || 0) * Number(event.attendedCount || 0)
    ), 0);

    return {
      activeCount: active.length,
      heldCount: held.length,
      pairingCount: pairings.length,
      metCount: met,
      continuing: pairings.filter((p) => p.status === 'CONTINUING').length,
      buckets,
      unknownAge: Math.max(0, unknownAge),
      occupancy,
      revenue,
      funnel: [
        { label: 'שידוכים שהוצעו', value: pairings.length },
        { label: 'פרטים הועברו', value: sharedDetails },
        { label: 'נפגשו', value: met },
      ],
      rows: [...events].sort((a, b) => String(b.startsAt).localeCompare(String(a.startsAt))),
      now,
    };
  }, [data]);

  return (
    <Box>
      <PageHeader title="דוחות" subtitle="נבנה מהנתונים שבמערכת, מתעדכן בכל טעינה" />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <RefreshBar active={loading} />

      {report && (
        <Stack spacing={2}>
          <Paper variant="outlined" sx={{ p: { xs: 2, sm: 2.5 } }}>
            <Stack direction="row" flexWrap="wrap" rowGap={2} justifyContent="space-between">
              <Figure value={number(report.activeCount)} label="משתתפים פעילים" />
              <Figure value={number(report.heldCount)} label="מפגשים שהתקיימו" />
              <Figure value={number(report.pairingCount)} label="שידוכים" />
              <Figure value={number(report.metCount)} label="זוגות שנפגשו" />
              <Figure value={shekels(report.revenue)} label="הכנסה ממפגשים" />
            </Stack>
          </Paper>

          <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} alignItems="flex-start">
            <Box sx={{ flex: 1, minWidth: 0, width: '100%' }}>
              <Section
                title="גיל ומגדר במאגר הפעיל"
                note="רק משתתפים בסטטוס פעיל. הפער בין הצדדים באותו טווח גיל הוא מה שמגביל שידוכים."
              >
                <AgePyramid
                  buckets={report.buckets}
                  rightLabel="נשים"
                  leftLabel="גברים"
                  unknown={report.unknownAge}
                />
              </Section>
            </Box>

            <Box sx={{ flex: 1, minWidth: 0, width: '100%' }}>
              <Stack spacing={2}>
                <Section
                  title="משפך השידוכים"
                  note="כל שלב סופר זוגות שהגיעו אליו אי פעם, לא כמה יושבים בו עכשיו."
                >
                  <Funnel steps={report.funnel} />
                  <Typography variant="caption" sx={{ display: 'block', mt: 2, color: tokens.inkMuted }}>
                    {`"ממשיכים" אינו שלב כאן: ברגע ששידוך נסגר המידע הזה לא נשמר. כרגע ${number(report.continuing)} בסטטוס הזה.`}
                  </Typography>
                </Section>

                <Section
                  title="תפוסת מפגשים"
                  note="נוכחים מתוך קיבולת, שמונת המפגשים האחרונים שהתקיימו."
                >
                  <BarList rows={report.occupancy} emptyText="עדיין לא התקיימו מפגשים" />
                </Section>
              </Stack>
            </Box>
          </Stack>

          <Section
            title="כל המפגשים"
            note="ההכנסה היא אומדן: מחיר המפגש כפול מספר הנוכחים. היא לא מביאה בחשבון הנחות או מי ששילם ולא הגיע."
          >
            {/* One line per event and scroll sideways: wrapped Hebrew titles
                turn every row into three lines and the table stops being
                scannable, which is the only thing a table is for. */}
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small" sx={{ '& td, & th': { whiteSpace: 'nowrap' } }}>
                <TableHead>
                  <TableRow>
                    <TableCell>מפגש</TableCell>
                    <TableCell>תאריך</TableCell>
                    {!isPhone && <TableCell align="center">קיבולת</TableCell>}
                    <TableCell align="center">אישרו</TableCell>
                    <TableCell align="center">הגיעו</TableCell>
                    <TableCell align="center">תפוסה</TableCell>
                    <TableCell align="center">הכנסה</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {report.rows.map((event) => {
                    const future = event.startsAt && new Date(event.startsAt) >= report.now;
                    const capacity = Number(event.capacity || 0);
                    const attended = Number(event.attendedCount || 0);
                    return (
                      <TableRow key={event.id} hover>
                        <TableCell sx={{ fontWeight: 500 }}>{event.title}</TableCell>
                        <TableCell>{event.startsAt ? formatDate(event.startsAt) : '—'}</TableCell>
                        {!isPhone && <TableCell align="center">{capacity ? number(capacity) : '—'}</TableCell>}
                        <TableCell align="center">{number(event.confirmedCount || 0)}</TableCell>
                        <TableCell align="center">{future ? '—' : number(attended)}</TableCell>
                        <TableCell align="center">
                          {future || !capacity ? '—' : ltr(`${Math.round((attended / capacity) * 100)}%`)}
                        </TableCell>
                        <TableCell align="center">
                          {future ? '—' : shekels(Number(event.price || 0) * attended)}
                        </TableCell>
                      </TableRow>
                    );
                  })}
                </TableBody>
              </Table>
            </Box>
          </Section>
        </Stack>
      )}
    </Box>
  );
}
